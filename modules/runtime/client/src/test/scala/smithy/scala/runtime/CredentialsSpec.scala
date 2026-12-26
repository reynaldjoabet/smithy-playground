package smithy.scala.runtime

import java.net.InetSocketAddress
import java.net.URLDecoder
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.HexFormat

import scala.jdk.CollectionConverters.*

import smithy.scala.runtime.auth.*
import smithy.scala.runtime.http.*
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer

class CredentialsSpec extends munit.FunSuite {

  // ------------------------------------------------------------------------------------------- fixtures

  /**
    * What a stub server saw: method, path with query, headers (lower-case names) and body.
    */
  final case class Seen(method: String, path: String, headers: Map[String, String], body: String) {

    def form: Map[String, String] =
      body
        .split("&")
        .filter(_.nonEmpty)
        .map(_.split("=", 2))
        .map(a => a(0) -> URLDecoder.decode(a(1), UTF_8))
        .toMap

  }

  /**
    * A local HTTP server answering every request with `respond`.
    */
  final class Stub(respond: Seen => (Int, String)) extends AutoCloseable {

    val seen   = new ConcurrentLinkedQueue[Seen]()
    val server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext(
      "/",
      (x: HttpExchange) => {
        val s = Seen(
          x.getRequestMethod,
          x.getRequestURI.toString,
          x.getRequestHeaders.asScala.map((k, v) => k.toLowerCase -> v.asScala.mkString(",")).toMap,
          new String(x.getRequestBody.readAllBytes(), UTF_8)
        )
        seen.add(s)
        val (status, body) = respond(s)
        val bytes          = body.getBytes(UTF_8)
        x.sendResponseHeaders(status, if (bytes.isEmpty) -1 else bytes.length)
        if (bytes.nonEmpty) x.getResponseBody.write(bytes)
        x.close()
      }
    )
    server.start()
    val url: String          = s"http://127.0.0.1:${server.getAddress.getPort}"
    def requests: List[Seen] = seen.asScala.toList
    def close(): Unit        = server.stop(0)

  }

  private def withStub[A](respond: Seen => (Int, String))(f: Stub => A): A = {
    val stub = new Stub(respond)
    try f(stub)
    finally stub.close()
  }

  private def tempDir(): Path = Files.createTempDirectory("creds")

  private def file(dir: Path, name: String, content: String): Path = {
    val p = dir.resolve(name)
    Files.createDirectories(p.getParent)
    Files.writeString(p, content)
  }

  private def write(dir: Path, name: String, content: String): Unit = file(dir, name, content): Unit

  /**
    * An environment with no AWS variables, its home in `dir`: nothing leaks in from the machine
    * running the tests.
    */
  private def isolated(dir: Path, extra: (String, String)*): Map[String, String] =
    Map("HOME" -> dir.toString, "AWS_EC2_METADATA_DISABLED" -> "true") ++ extra

  private val transport = JavaHttpTransport(timeout = Duration.ofSeconds(5))

  private def stsResponse(
      action: String,
      key: String,
      expiration: String = "2030-01-01T00:00:00Z"
  ): String =
    s"""<${action}Response xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
       |  <${action}Result>
       |    <Credentials>
       |      <AccessKeyId>$key</AccessKeyId>
       |      <SecretAccessKey>secret-$key</SecretAccessKey>
       |      <SessionToken>token-$key</SessionToken>
       |      <Expiration>$expiration</Expiration>
       |    </Credentials>
       |  </${action}Result>
       |</${action}Response>""".stripMargin

  // ------------------------------------------------------------------------------------------- environment, chain, cache

  test("environment: the three variables; unavailable without the key pair") {
    val c = CredentialsProvider
      .fromEnvironment(
        Map(
          "AWS_ACCESS_KEY_ID"     -> "AK",
          "AWS_SECRET_ACCESS_KEY" -> "SK",
          "AWS_SESSION_TOKEN"     -> "T"
        )
      )
      .resolve()
    assertEquals(c, Credentials("AK", "SK", Some("T")))
    intercept[CredentialsUnavailable](
      CredentialsProvider.fromEnvironment(Map("AWS_ACCESS_KEY_ID" -> "AK")).resolve()
    ): Unit
  }

  test("chain: skips unavailable providers, stops at a failing one, and says what it tried") {
    val none: CredentialsProvider   = () => throw new CredentialsUnavailable("a: not set")
    val broken: CredentialsProvider = () => throw new CredentialsException("b: STS said no")
    val good                        = CredentialsProvider.static(Credentials("AK", "SK"))
    assertEquals(CredentialsProvider.chain(none, good).resolve().accessKeyId, "AK")
    // A configured source that fails is reported, rather than falling through to another identity.
    assertEquals(
      intercept[CredentialsException](
        CredentialsProvider.chain(none, broken, good).resolve()
      ).getMessage,
      "b: STS said no"
    )
    val all = intercept[CredentialsUnavailable](CredentialsProvider.chain(none, none).resolve())
    assertEquals(all.getMessage, "No AWS credentials found. Tried: a: not set; a: not set")
  }

  test("cached: reused until 5 minutes before expiry; a failed refresh keeps valid credentials, not expired ones") {
    // Refreshes run on the calling thread here, so each step is deterministic.
    var now                         = Instant.parse("2030-01-01T00:00:00Z")
    val calls                       = new AtomicInteger
    var failing                     = false
    val source: CredentialsProvider = () => {
      if (failing) throw new CredentialsException("down")
      Credentials(s"AK${calls.incrementAndGet()}", "SK", expiration = Some(now.plusSeconds(3600)))
    }
    val cached = CredentialsProvider.cached(source, clock = () => now, background = _.run())
    assertEquals(cached.resolve().accessKeyId, "AK1")
    now = now.plusSeconds(3600 - 301)
    assertEquals(cached.resolve().accessKeyId, "AK1")
    now = now.plusSeconds(2) // inside the 5-minute window: refresh
    assertEquals(cached.resolve().accessKeyId, "AK2")

    failing = true
    now = now.plusSeconds(3600 - 60) // in the window, not expired: the old ones still work
    assertEquals(cached.resolve().accessKeyId, "AK2")
    now = now.plusSeconds(120) // expired
    intercept[CredentialsException](cached.resolve()): Unit
    failing = false
    assertEquals(cached.resolve().accessKeyId, "AK3")
  }

  test("cached: credentials without an expiration are resolved once") {
    val calls  = new AtomicInteger
    val cached =
      CredentialsProvider.cached(() => Credentials(s"AK${calls.incrementAndGet()}", "SK"))
    (1 to 5).foreach(_ => cached.resolve())
    assertEquals(calls.get, 1)
  }

  test(
    "cached: by default, one call in the refresh window refreshes; with refreshThread, none waits"
  ) {
    val now                         = Instant.parse("2030-01-01T00:00:00Z")
    var clock                       = now
    val calls                       = new AtomicInteger
    val source: CredentialsProvider = () =>
      Credentials(s"AK${calls.incrementAndGet()}", "SK", expiration = Some(clock.plusSeconds(3600)))
    val cached = CredentialsProvider.cached(source, clock = () => clock)
    assertEquals(cached.resolve().accessKeyId, "AK1")
    clock = now.plusSeconds(3600 - 60)
    assertEquals(cached.resolve().accessKeyId, "AK2") // this call did the refresh itself
    assert(CredentialsProvider.refreshThread ne null)
  }

  test("cached: in the refresh window, calls get the current credentials while one refresh runs in the background") {
    val now                         = Instant.parse("2030-01-01T00:00:00Z")
    var clock                       = now
    val calls                       = new AtomicInteger
    val scheduled                   = new ConcurrentLinkedQueue[Runnable]()
    val source: CredentialsProvider = () =>
      Credentials(s"AK${calls.incrementAndGet()}", "SK", expiration = Some(clock.plusSeconds(3600)))
    val cached =
      CredentialsProvider.cached(source, clock = () => clock, background = scheduled.add(_): Unit)

    assertEquals(cached.resolve().accessKeyId, "AK1") // none yet: fetched on the calling thread
    clock = now.plusSeconds(3600 - 60)                // inside the window, not expired
    (1 to 10).foreach(_ => assertEquals(cached.resolve().accessKeyId, "AK1"))
    assertEquals(scheduled.size, 1) // ten calls, one refresh
    assertEquals(calls.get, 1)      // and nobody waited for it

    scheduled.poll().run()
    assertEquals(cached.resolve().accessKeyId, "AK2")
    assertEquals(calls.get, 2)
  }

  test("cached: a failed background refresh keeps the credentials, and the next call tries again") {
    val now                         = Instant.parse("2030-01-01T00:00:00Z")
    var clock                       = now
    var failing                     = false
    val calls                       = new AtomicInteger
    val scheduled                   = new ConcurrentLinkedQueue[Runnable]()
    val source: CredentialsProvider = () => {
      calls.incrementAndGet()
      if (failing) throw new CredentialsException("down")
      Credentials(s"AK${calls.get}", "SK", expiration = Some(clock.plusSeconds(3600)))
    }
    val cached =
      CredentialsProvider.cached(source, clock = () => clock, background = scheduled.add(_): Unit)

    cached.resolve(): Unit
    clock = now.plusSeconds(3600 - 60)
    failing = true
    assertEquals(cached.resolve().accessKeyId, "AK1")
    scheduled.poll().run() // fails quietly
    assertEquals(cached.resolve().accessKeyId, "AK1")
    assertEquals(scheduled.size, 1) // a new refresh was started
  }

  // ------------------------------------------------------------------------------------------- profiles

  test("profile: keys from both files, the credentials file wins, [profile x] in config, sub-properties skipped") {
    val dir = tempDir()
    write(
      dir,
      ".aws/credentials",
      """# comment
        |[default]
        |aws_access_key_id = AKCRED
        |aws_secret_access_key = SKCRED
        |
        |[dev]
        |aws_secret_access_key = SKDEV-CRED
        |""".stripMargin
    )
    write(
      dir,
      ".aws/config",
      """[default]
        |aws_access_key_id = AKCONFIG
        |region = eu-west-1
        |s3 =
        |  aws_access_key_id = NOT-A-KEY
        |
        |[profile dev]
        |aws_access_key_id = AKDEV
        |aws_secret_access_key = SKDEV-CONFIG
        |aws_session_token = TDEV
        |""".stripMargin
    )
    val env = isolated(dir)
    assertEquals(CredentialsProvider.profile(env = env).resolve(), Credentials("AKCRED", "SKCRED"))
    assertEquals(
      CredentialsProvider.profile(env = env + ("AWS_PROFILE" -> "dev")).resolve(),
      Credentials("AKDEV", "SKDEV-CRED", Some("TDEV"))
    )
    assertEquals(CredentialsProvider.profile(Some("dev"), env = env).resolve().accessKeyId, "AKDEV")
  }

  test("profile: a missing default is unavailable; a missing named profile is an error; AWS_*_FILE paths are used") {
    val dir = tempDir()
    intercept[CredentialsUnavailable](
      CredentialsProvider.profile(env = isolated(dir)).resolve()
    ): Unit
    val e = intercept[CredentialsException](
      CredentialsProvider.profile(env = isolated(dir, "AWS_PROFILE" -> "nope")).resolve()
    )
    assert(e.getMessage.contains("no profile [nope]"), e.getMessage)

    val creds = file(
      dir,
      "elsewhere/creds",
      "[default]\naws_access_key_id = AK\naws_secret_access_key = SK\n"
    )
    val env = isolated(
      dir,
      "AWS_SHARED_CREDENTIALS_FILE" -> creds.toString,
      "AWS_CONFIG_FILE"             -> dir.resolve("none").toString
    )
    assertEquals(CredentialsProvider.profile(env = env).resolve().accessKeyId, "AK")
  }

  test(
    "profile: credential_process runs the command and reads its JSON; a failure carries stderr"
  ) {
    val dir = tempDir()
    val ok  =
      """{"Version": 1, "AccessKeyId": "AKP", "SecretAccessKey": "SKP", "SessionToken": "TP", "Expiration": "2030-01-01T00:00:00Z"}"""
    write(
      dir,
      ".aws/config",
      s"""[profile ok]
         |credential_process = printf '%s' '$ok'
         |[profile bad]
         |credential_process = sh -c 'echo nope >&2; exit 3'
         |[profile v2]
         |credential_process = echo '{"Version": 2}'
         |""".stripMargin
    )
    val env = isolated(dir)
    assertEquals(
      CredentialsProvider.profile(Some("ok"), env = env).resolve(),
      Credentials("AKP", "SKP", Some("TP"), Some(Instant.parse("2030-01-01T00:00:00Z")))
    )
    val bad =
      intercept[CredentialsException](CredentialsProvider.profile(Some("bad"), env = env).resolve())
    assert(bad.getMessage.contains("exited with 3: nope"), bad.getMessage)
    intercept[CredentialsException](
      CredentialsProvider.profile(Some("v2"), env = env).resolve()
    ): Unit
  }

  test("credential_process: the timeout holds while the output stays open, and kills what the command started") {
    val dir = tempDir()
    // Many times: a shell whose child is killed before it is may go on with its next command.
    for (i <- 1 to 20) {
      val start = System.nanoTime()
      val e     = intercept[CredentialsException](
        CredentialsProvider.credentialProcess(
          s"(sleep 2; touch '$dir/child-$i'); touch '$dir/shell-$i'",
          timeout = Duration.ofMillis(100)
        )
      )
      val took = Duration.ofNanos(System.nanoTime() - start)
      assert(e.getMessage.contains("timed out after PT0.1S"), e.getMessage)
      assert(took.compareTo(Duration.ofMillis(1500)) < 0, s"took $took")
    }
    // Real processes, so real time: longer than the last one's sleep.
    Thread.sleep(2500)
    assertEquals(dir.toFile.list().toList, Nil, "commands went on after the timeout")
  }

  test("credential_process: a background child holding the output open is not waited for") {
    // Many times: whether a read that waits for the end of the output returns here is a race.
    val start = System.nanoTime()
    for (_ <- 1 to 20)
      assertEquals(
        CredentialsProvider.credentialProcess(
          """sleep 5 & echo '{"Version":1,"AccessKeyId":"AK","SecretAccessKey":"SK"}'"""
        ),
        Credentials("AK", "SK")
      )
    val took = Duration.ofNanos(System.nanoTime() - start)
    assert(took.compareTo(Duration.ofSeconds(5)) < 0, s"took $took")
  }

  test("credential_process: output larger than a pipe holds, on both streams, is read whole") {
    val filler = "head -c 300000 /dev/zero | tr '\\0' x"
    val c      = CredentialsProvider.credentialProcess(
      s"""$filler >&2; printf '{"Version":1,"AccessKeyId":"AK","SecretAccessKey":"'; $filler; printf '"}'"""
    )
    assertEquals(c.secretAccessKey, "x" * 300000)
  }

  test("a malformed expiration is a CredentialsException that names its source") {
    val e = intercept[CredentialsException](
      CredentialsProvider.credentialProcess(
        """echo '{"Version":1,"AccessKeyId":"AK","SecretAccessKey":"SK","Expiration":"soon"}'"""
      )
    )
    assertEquals(
      e.getMessage,
      "profile [credential_process] credential_process: invalid expiration 'soon'"
    )
  }

  test("STS target: an empty variable counts as unset, so the next one is used") {
    withStub(_ => 200 -> stsResponse("AssumeRole", "ASIAROLE")) { sts =>
      val dir = tempDir()
      write(dir, ".aws/credentials", "[base]\naws_access_key_id = AK\naws_secret_access_key = SK\n")
      write(
        dir,
        ".aws/config",
        "[profile app]\nrole_arn = arn:aws:iam::1:role/app\nsource_profile = base\n"
      )
      val env = isolated(
        dir,
        "AWS_ENDPOINT_URL_STS" -> "",
        "AWS_ENDPOINT_URL"     -> sts.url,
        "AWS_REGION"           -> "",
        "AWS_DEFAULT_REGION"   -> "eu-west-1"
      )
      CredentialsProvider.profile(Some("app"), env = env, transport = transport).resolve(): Unit
      assert(sts.requests.head.headers("authorization").contains("/eu-west-1/sts/"))
    }
  }

  test("profile: the role's credentials are kept, so STS is called once for many calls") {
    withStub(_ => 200 -> stsResponse("AssumeRole", "ASIAROLE")) { sts =>
      val dir = tempDir()
      write(dir, ".aws/credentials", "[base]\naws_access_key_id = AK\naws_secret_access_key = SK\n")
      write(
        dir,
        ".aws/config",
        "[profile app]\nrole_arn = arn:aws:iam::1:role/app\nsource_profile = base\n"
      )
      val provider = CredentialsProvider.profile(
        Some("app"),
        env = isolated(dir, "AWS_ENDPOINT_URL_STS" -> sts.url),
        transport = transport
      )
      (1 to 5).foreach(_ => assertEquals(provider.resolve().accessKeyId, "ASIAROLE"))
      assertEquals(sts.requests.size, 1)
    }
  }

  test("profile: a changed file is read again, within a second") {
    val dir   = tempDir()
    val creds = file(
      dir,
      ".aws/credentials",
      "[default]\naws_access_key_id = AK1\naws_secret_access_key = SK\n"
    )
    val provider = CredentialsProvider.profile(env = isolated(dir))
    assertEquals(provider.resolve().accessKeyId, "AK1")

    Files.writeString(
      creds,
      "[default]\naws_access_key_id = AK2\naws_secret_access_key = SK\n"
    ): Unit
    Files.setLastModifiedTime(
      creds,
      java.nio.file.attribute.FileTime
        .from(Files.getLastModifiedTime(creds).toInstant.plusSeconds(10))
    ): Unit
    Thread.sleep(1100)
    assertEquals(provider.resolve().accessKeyId, "AK2")
  }

  test("profile: role_arn with source_profile signs AssumeRole with the source's keys; loops are refused") {
    withStub(_ => 200 -> stsResponse("AssumeRole", "ASIAROLE")) { sts =>
      val dir = tempDir()
      write(
        dir,
        ".aws/credentials",
        "[base]\naws_access_key_id = AKBASE\naws_secret_access_key = SKBASE\n"
      )
      write(
        dir,
        ".aws/config",
        """[profile app]
          |role_arn = arn:aws:iam::123456789012:role/app
          |source_profile = base
          |role_session_name = deploy
          |external_id = ext-1
          |region = eu-west-1
          |[profile a]
          |role_arn = arn:aws:iam::123456789012:role/a
          |source_profile = b
          |[profile b]
          |role_arn = arn:aws:iam::123456789012:role/b
          |source_profile = a
          |""".stripMargin
      )
      val env = isolated(dir, "AWS_ENDPOINT_URL_STS" -> sts.url)
      val c   = CredentialsProvider.profile(Some("app"), env = env, transport = transport).resolve()
      assertEquals(
        c,
        Credentials(
          "ASIAROLE",
          "secret-ASIAROLE",
          Some("token-ASIAROLE"),
          Some(Instant.parse("2030-01-01T00:00:00Z"))
        )
      )

      val req = sts.requests.head
      assertEquals(req.method, "POST")
      assertEquals(
        req.form,
        Map(
          "Action"          -> "AssumeRole",
          "Version"         -> "2011-06-15",
          "RoleArn"         -> "arn:aws:iam::123456789012:role/app",
          "RoleSessionName" -> "deploy",
          "ExternalId"      -> "ext-1"
        )
      )
      // Signed with the source profile's key, for STS in the profile's region.
      assert(
        req.headers("authorization").contains("Credential=AKBASE/"),
        req.headers("authorization")
      )
      assert(
        req.headers("authorization").contains("/eu-west-1/sts/aws4_request"),
        req.headers("authorization")
      )

      val loop = intercept[CredentialsException](
        CredentialsProvider.profile(Some("a"), env = env, transport = transport).resolve()
      )
      assert(loop.getMessage.contains("a -> b -> a"), loop.getMessage)
    }
  }

  test("profile: an STS error is reported with its code and message") {
    val error =
      """<ErrorResponse><Error><Type>Sender</Type><Code>AccessDenied</Code><Message>not authorized</Message></Error></ErrorResponse>"""
    withStub(_ => 403 -> error) { sts =>
      val dir = tempDir()
      write(
        dir,
        ".aws/config",
        "[profile app]\nrole_arn = arn:aws:iam::1:role/x\ncredential_source = Environment\n"
      )
      val env = isolated(
        dir,
        "AWS_ENDPOINT_URL_STS"  -> sts.url,
        "AWS_ACCESS_KEY_ID"     -> "AK",
        "AWS_SECRET_ACCESS_KEY" -> "SK"
      )
      val e = intercept[CredentialsException](
        CredentialsProvider.profile(Some("app"), env = env, transport = transport).resolve()
      )
      assertEquals(e.getMessage, "sts AssumeRole failed (403): AccessDenied: not authorized")
      assert(sts.requests.head.headers("authorization").contains("Credential=AK/"))
    }
  }

  test("profile: SSO reads the cached token and calls GetRoleCredentials; an expired token says to log in") {
    withStub { s =>
      200 -> """{"roleCredentials":{"accessKeyId":"ASIASSO","secretAccessKey":"SKSSO","sessionToken":"TSSO","expiration":1893456000000}}"""
    } { portal =>
      val dir = tempDir()
      write(
        dir,
        ".aws/config",
        """[profile sso]
          |sso_session = corp
          |sso_account_id = 123456789012
          |sso_role_name = Admin Role
          |[sso-session corp]
          |sso_region = eu-west-1
          |sso_start_url = https://corp.awsapps.com/start
          |""".stripMargin
      )
      val sha1 =
        HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest("corp".getBytes(UTF_8)))
      val cache = file(
        dir,
        s".aws/sso/cache/$sha1.json",
        """{"accessToken":"tok","expiresAt":"2030-01-01T00:00:00Z"}"""
      )
      val env = isolated(dir, "AWS_ENDPOINT_URL_SSO" -> portal.url)
      val c   = CredentialsProvider.profile(Some("sso"), env = env, transport = transport).resolve()
      assertEquals(
        c,
        Credentials("ASIASSO", "SKSSO", Some("TSSO"), Some(Instant.parse("2030-01-01T00:00:00Z")))
      )
      val req = portal.requests.head
      assertEquals(
        req.path,
        "/federation/credentials?account_id=123456789012&role_name=Admin%20Role"
      )
      assertEquals(req.headers("x-amz-sso_bearer_token"), "tok")

      Files.writeString(cache, """{"accessToken":"tok","expiresAt":"2020-01-01T00:00:00Z"}""")
      val e = intercept[CredentialsException](
        CredentialsProvider.profile(Some("sso"), env = env, transport = transport).resolve()
      )
      assert(e.getMessage.contains("aws sso login --profile sso"), e.getMessage)
    }
  }

  // ------------------------------------------------------------------------------------------- web identity

  test("web identity: unsigned AssumeRoleWithWebIdentity with the token read from the file on every call") {
    withStub(_ => 200 -> stsResponse("AssumeRoleWithWebIdentity", "ASIAWEB")) { sts =>
      val dir   = tempDir()
      val token = file(dir, "token", "jwt-1\n")
      val env   = isolated(
        dir,
        "AWS_WEB_IDENTITY_TOKEN_FILE" -> token.toString,
        "AWS_ROLE_ARN"                -> "arn:aws:iam::1:role/web",
        "AWS_ROLE_SESSION_NAME"       -> "pod",
        "AWS_ENDPOINT_URL_STS"        -> sts.url
      )
      val provider = CredentialsProvider.webIdentity(env, transport)
      assertEquals(provider.resolve().accessKeyId, "ASIAWEB")
      Files.writeString(token, "jwt-2") // rotated in place, as Kubernetes does
      provider.resolve(): Unit
      val reqs = sts.requests
      assertEquals(reqs.map(_.form("WebIdentityToken")), List("jwt-1", "jwt-2"))
      assertEquals(reqs.head.form("Action"), "AssumeRoleWithWebIdentity")
      assertEquals(reqs.head.form("RoleSessionName"), "pod")
      assert(
        !reqs.head.headers.contains("authorization"),
        "AssumeRoleWithWebIdentity is not signed"
      )
    }
    intercept[CredentialsUnavailable](CredentialsProvider.webIdentity(Map.empty).resolve()): Unit
  }

  // ------------------------------------------------------------------------------------------- container

  test("container: full URI with the token from a file; plain HTTP only to loopback or the agents' addresses") {
    val json =
      """{"AccessKeyId":"ASIAECS","SecretAccessKey":"SKECS","Token":"TECS","Expiration":"2030-01-01T00:00:00Z","RoleArn":"x"}"""
    withStub(_ => 200 -> json) { agent =>
      val dir = tempDir()
      val tok = file(dir, "token", "Bearer abc\n")
      val env = Map(
        "AWS_CONTAINER_CREDENTIALS_FULL_URI"     -> s"${agent.url}/v1/credentials",
        "AWS_CONTAINER_AUTHORIZATION_TOKEN_FILE" -> tok.toString,
        "AWS_CONTAINER_AUTHORIZATION_TOKEN"      -> "ignored: the file wins"
      )
      assertEquals(
        CredentialsProvider.container(env).resolve(),
        Credentials("ASIAECS", "SKECS", Some("TECS"), Some(Instant.parse("2030-01-01T00:00:00Z")))
      )
      assertEquals(agent.requests.head.path, "/v1/credentials")
      assertEquals(agent.requests.head.headers("authorization"), "Bearer abc")
    }
    val remote = intercept[CredentialsException](
      CredentialsProvider
        .container(Map("AWS_CONTAINER_CREDENTIALS_FULL_URI" -> "http://8.8.8.8/creds"))
        .resolve()
    )
    assert(remote.getMessage.contains("must use HTTPS"), remote.getMessage)
    intercept[CredentialsUnavailable](CredentialsProvider.container(Map.empty).resolve()): Unit
  }

  // ------------------------------------------------------------------------------------------- instance metadata

  test("instance metadata: IMDSv2 token, role name, then the role's credentials") {
    val creds =
      """{"Code":"Success","Type":"AWS-HMAC","AccessKeyId":"ASIAEC2","SecretAccessKey":"SKEC2","Token":"TEC2","Expiration":"2030-01-01T00:00:00Z"}"""
    withStub { s =>
      (s.method, s.path) match {
        case ("PUT", "/latest/api/token")                                   => 200 -> "imds-token"
        case ("GET", "/latest/meta-data/iam/security-credentials/")         => 200 -> "app-role\n"
        case ("GET", "/latest/meta-data/iam/security-credentials/app-role") => 200 -> creds
        case _                                                              => 404 -> ""
      }
    } { imds =>
      val c = CredentialsProvider
        .instanceMetadata(Map("AWS_EC2_METADATA_SERVICE_ENDPOINT" -> imds.url))
        .resolve()
      assertEquals(
        c,
        Credentials("ASIAEC2", "SKEC2", Some("TEC2"), Some(Instant.parse("2030-01-01T00:00:00Z")))
      )
      val reqs = imds.requests
      assertEquals(reqs.head.headers("x-aws-ec2-metadata-token-ttl-seconds"), "21600")
      assert(reqs.tail.forall(_.headers.get("x-aws-ec2-metadata-token").contains("imds-token")))
    }
  }

  test("instance metadata: disabled, unreachable, or no role: unavailable") {
    intercept[CredentialsUnavailable](
      CredentialsProvider.instanceMetadata(Map("AWS_EC2_METADATA_DISABLED" -> "true")).resolve()
    ): Unit
    // Port 1 on loopback refuses the connection at once.
    intercept[CredentialsUnavailable](
      CredentialsProvider
        .instanceMetadata(Map("AWS_EC2_METADATA_SERVICE_ENDPOINT" -> "http://127.0.0.1:1"))
        .resolve()
    ): Unit
    withStub(s => if (s.method == "PUT") 200 -> "t" else 404 -> "") { imds =>
      val e = intercept[CredentialsUnavailable](
        CredentialsProvider
          .instanceMetadata(Map("AWS_EC2_METADATA_SERVICE_ENDPOINT" -> imds.url))
          .resolve()
      )
      assert(e.getMessage.contains("no IAM role"), e.getMessage)
    }
  }

  // ------------------------------------------------------------------------------------------- the default chain

  test(
    "default chain: environment first, then the profile; nothing configured lists every source"
  ) {
    val dir = tempDir()
    write(
      dir,
      ".aws/credentials",
      "[default]\naws_access_key_id = AKPROFILE\naws_secret_access_key = SK\n"
    )
    val withEnv = isolated(dir, "AWS_ACCESS_KEY_ID" -> "AKENV", "AWS_SECRET_ACCESS_KEY" -> "SK")
    assertEquals(CredentialsProvider.defaultChain(withEnv).resolve().accessKeyId, "AKENV")
    assertEquals(CredentialsProvider.defaultChain(isolated(dir)).resolve().accessKeyId, "AKPROFILE")

    val e = intercept[CredentialsUnavailable](
      CredentialsProvider.defaultChain(isolated(tempDir())).resolve()
    )
    for (source <- List("environment", "web identity", "profile", "container", "instance metadata"))
      assert(e.getMessage.contains(s"$source:"), e.getMessage)
  }

  test("ClientConfig's default: the chain's STS calls go through the client's transport; an explicit provider is kept") {
    withStub(_ => 200 -> stsResponse("AssumeRole", "ASIACLIENT")) { sts =>
      val dir = tempDir()
      write(dir, ".aws/credentials", "[base]\naws_access_key_id = AK\naws_secret_access_key = SK\n")
      write(
        dir,
        ".aws/config",
        "[default]\nrole_arn = arn:aws:iam::1:role/app\nsource_profile = base\n"
      )
      val sent                           = new ConcurrentLinkedQueue[String]()
      val clientTransport: HttpTransport = r => { sent.add(r.uri.toString); transport.send(r) }

      val config = ClientConfig(transport = clientTransport)
      assert(config.credentials eq CredentialsProvider.Default)
      val provider =
        ClientPipeline.credentials(config, isolated(dir, "AWS_ENDPOINT_URL_STS" -> sts.url))
      assertEquals(provider.resolve().accessKeyId, "ASIACLIENT")
      assertEquals(sent.asScala.toList, List(s"${sts.url}/"))

      val explicit = CredentialsProvider.static(Credentials("AK", "SK"))
      assert(ClientPipeline.credentials(config.copy(credentials = explicit)) eq explicit)
    }
  }

}
