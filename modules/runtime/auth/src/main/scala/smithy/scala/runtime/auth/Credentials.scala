package smithy.scala.runtime
package auth

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.InetAddress
import java.net.URI
import java.net.URLEncoder
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.security.MessageDigest
import java.time.format.DateTimeParseException
import java.time.Duration
import java.time.Instant
import java.util.concurrent.TimeUnit
import java.util.HexFormat
import java.util.Locale

import scala.annotation.tailrec
import scala.util.control.NoStackTrace

import smithy.scala.runtime.http.*
import tools.jackson.core.JsonToken
import tools.jackson.databind.json.JsonMapper
import smithy.scala.runtime.codecs.XmlCodec
import smithy.scala.runtime.codecs.XmlNode

/**
  * `expiration` is set for temporary credentials; [[CredentialsProvider.cached]] refreshes them
  * before it.
  */
final case class Credentials(
    accessKeyId: String,
    secretAccessKey: String,
    sessionToken: Option[String] = None,
    expiration: Option[Instant] = None
) {

  override def toString: String =
    s"Credentials($accessKeyId, ****${expiration.fold("")(e => s", expires $e")})"

}

/**
  * The identity resolver: called once per attempt, so it can refresh.
  */
trait CredentialsProvider {
  def resolve(): Credentials
}

/**
  * A provider whose source isn't configured here: no variables, no profile, not on EC2. A
  * [[CredentialsProvider.chain]] moves on to its next provider.
  */
final class CredentialsUnavailable(message: String)
    extends RuntimeException(message)
    with NoStackTrace

/**
  * A provider whose source is configured but failed: an STS error, a bad token file, a process that
  * exited with an error. A chain stops here rather than quietly using a different identity.
  */
final class CredentialsException(message: String, cause: Throwable = null)
    extends RuntimeException(message, cause)

/**
  * The providers of the AWS SDKs' default chain, and the chain itself.
  *
  * Every provider reads its settings from `env` (by default the process environment), so tests can
  * pass a map. Calls to AWS (STS, IAM Identity Center) go through an [[HttpTransport]]; pass one
  * with your `SSLContext` to reach an endpoint with a private CA.
  */
object CredentialsProvider {

  def static(credentials: Credentials): CredentialsProvider = () => credentials

  /**
    * `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` and optional `AWS_SESSION_TOKEN`.
    */
  val environment: CredentialsProvider = fromEnvironment(sys.env)

  def fromEnvironment(env: Map[String, String]): CredentialsProvider = () =>
    (
      env.get("AWS_ACCESS_KEY_ID").filter(_.nonEmpty),
      env.get("AWS_SECRET_ACCESS_KEY").filter(_.nonEmpty)
    ) match {
      case (Some(id), Some(secret)) =>
        Credentials(id, secret, env.get("AWS_SESSION_TOKEN").filter(_.nonEmpty))
      case _ =>
        throw new CredentialsUnavailable(
          "environment: AWS_ACCESS_KEY_ID and AWS_SECRET_ACCESS_KEY are not set"
        )
    }

  /**
    * `ClientConfig`'s default. Each client replaces it with a [[defaultChain]] built on the
    * client's own `transport` and `clock`, so STS and IAM Identity Center calls use the same TLS
    * settings (an emulator's CA, a corporate proxy's) as the service calls. Resolved outside a
    * client, it is a `defaultChain()` with the default transport.
    */
  object Default extends CredentialsProvider {

    private lazy val standalone   = defaultChain()
    def resolve(): Credentials    = standalone.resolve()
    override def toString: String = "CredentialsProvider.Default"

  }

  /**
    * The default chain, in the AWS SDKs' order, cached:
    *   1. environment variables;
    *   2. web identity (`AWS_WEB_IDENTITY_TOKEN_FILE`, `AWS_ROLE_ARN`): EKS IRSA, GitHub Actions
    *      OIDC;
    *   3. the shared profile (`AWS_PROFILE`, else `default`) in `~/.aws/credentials` and
    *      `~/.aws/config`;
    *   4. container credentials (`AWS_CONTAINER_CREDENTIALS_*`): ECS tasks, EKS Pod Identity;
    *   5. EC2 instance metadata (IMDSv2).
    */
  def defaultChain(
      env: Map[String, String] = sys.env,
      transport: HttpTransport = JavaHttpTransport.default,
      clock: () => Instant = () => Instant.now()
  ): CredentialsProvider =
    cached(
      chain(
        fromEnvironment(env),
        webIdentity(env, transport, clock),
        profile(env = env, transport = transport, clock = clock),
        container(env),
        instanceMetadata(env)
      ),
      clock = clock
    )

  /**
    * Tries each provider in turn. One that's [[CredentialsUnavailable]] is skipped; any other
    * failure ends the search, so a broken configuration is reported instead of falling through to
    * another identity.
    */
  def chain(providers: CredentialsProvider*): CredentialsProvider = () => {
    val skipped = List.newBuilder[String]
    providers.iterator
      .map { p =>
        try Some(p.resolve())
        catch { case e: CredentialsUnavailable => skipped += e.getMessage; None }
      }
      .collectFirst { case Some(c) => c }
      .getOrElse(
        throw new CredentialsUnavailable(
          s"No AWS credentials found. Tried: ${skipped.result().mkString("; ")}"
        )
      )
  }

  /**
    * Keeps the credentials, and fetches new ones before they expire, as the AWS SDK for Java's
    * `CachedSupplier` does:
    *   - Credentials without an expiration (long-term keys) are fetched once.
    *   - From `refreshBefore` their expiration, one call refreshes them while the others keep
    *     getting the current ones (the SDK's default `OneCallerBlocks`). If the refresh fails, the
    *     current credentials are kept and a later call tries again.
    *   - When there are none yet, or they have expired, calls wait for one fetch.
    *
    * @param background
    *   where the refresh in the window runs: on the calling thread by default, or
    *   [[CredentialsProvider.refreshThread]] so no call waits (the SDK's opt-in
    *   `asyncCredentialUpdateEnabled`)
    */
  def cached(
      provider: CredentialsProvider,
      refreshBefore: Duration = Duration.ofMinutes(5),
      clock: () => Instant = () => Instant.now(),
      background: Runnable => Unit = _.run()
  ): CredentialsProvider = new CredentialsProvider {
    @volatile private var current: Option[Credentials] = None
    private val refreshing                             = new java.util.concurrent.atomic.AtomicBoolean(false)

    private def fresh(c: Credentials): Boolean =
      c.expiration.forall(e => clock().isBefore(e.minus(refreshBefore)))
    private def valid(c: Credentials): Boolean = c.expiration.forall(e => clock().isBefore(e))

    def resolve(): Credentials = current match {
      case Some(c) if fresh(c) => c
      case Some(c) if valid(c) =>
        refresh()
        current.filter(valid).getOrElse(c)
      case _ => fetchNow()
    }

    /**
      * Starts a refresh unless one is running. A failure keeps the current credentials.
      */
    private def refresh(): Unit =
      if (refreshing.compareAndSet(false, true))
        try
          background { () =>
            try current = Some(provider.resolve())
            catch { case _: RuntimeException => () }
            finally refreshing.set(false)
          }
        catch { case e: Throwable => refreshing.set(false); throw e }

    private def fetchNow(): Credentials = synchronized {
      current match {
        case Some(c) if valid(c) => c // another thread fetched them while this one waited
        case _                   =>
          val c = provider.resolve()
          current = Some(c)
          c
      }
    }
  }

  /**
    * For [[cached]]: runs each refresh on its own daemon thread, which never keeps the JVM alive.
    */
  val refreshThread: Runnable => Unit = r => {
    val t = new Thread(r, "smithy-credentials-refresh")
    t.setDaemon(true)
    t.start()
  }

  // ---------------------------------------------------------------------------------------------
  // Web identity: STS AssumeRoleWithWebIdentity with a token from a file.
  // ---------------------------------------------------------------------------------------------

  /**
    * `AWS_WEB_IDENTITY_TOKEN_FILE`, `AWS_ROLE_ARN` and optional `AWS_ROLE_SESSION_NAME`.
    */
  def webIdentity(
      env: Map[String, String] = sys.env,
      transport: HttpTransport = JavaHttpTransport.default,
      clock: () => Instant = () => Instant.now()
  ): CredentialsProvider = () =>
    (
      env.get("AWS_WEB_IDENTITY_TOKEN_FILE").filter(_.nonEmpty),
      env.get("AWS_ROLE_ARN").filter(_.nonEmpty)
    ) match {
      case (Some(file), Some(role)) =>
        Sts.assumeRoleWithWebIdentity(
          Paths.get(file),
          role,
          env.get("AWS_ROLE_SESSION_NAME"),
          Sts.Target(env, None),
          transport,
          clock
        )
      case _ =>
        throw new CredentialsUnavailable(
          "web identity: AWS_WEB_IDENTITY_TOKEN_FILE and AWS_ROLE_ARN are not set"
        )
    }

  /**
    * STS AssumeRole, signed with `source`'s credentials.
    */
  def assumeRole(
      source: CredentialsProvider,
      roleArn: String,
      sessionName: Option[String] = None,
      externalId: Option[String] = None,
      env: Map[String, String] = sys.env,
      transport: HttpTransport = JavaHttpTransport.default,
      clock: () => Instant = () => Instant.now()
  ): CredentialsProvider = () =>
    Sts.assumeRole(
      source.resolve(),
      roleArn,
      sessionName,
      externalId,
      Sts.Target(env, None),
      transport,
      clock
    )

  // ---------------------------------------------------------------------------------------------
  // Container credentials: ECS task roles, EKS Pod Identity.
  // ---------------------------------------------------------------------------------------------

  private val ContainerHosts =
    Set("169.254.170.2", "169.254.170.23", "fd00:ec2::23", "[fd00:ec2::23]")

  /**
    * `AWS_CONTAINER_CREDENTIALS_RELATIVE_URI` (ECS: a path on `169.254.170.2`) or
    * `AWS_CONTAINER_CREDENTIALS_FULL_URI` (EKS Pod Identity, local tools), with the `Authorization`
    * value from `AWS_CONTAINER_AUTHORIZATION_TOKEN_FILE` (read on every call: it's rotated) or
    * `AWS_CONTAINER_AUTHORIZATION_TOKEN`. A full URI over plain HTTP must point at a loopback
    * address or one of the container agents' link-local addresses.
    */
  def container(
      env: Map[String, String] = sys.env,
      transport: HttpTransport =
        JavaHttpTransport(timeout = Duration.ofSeconds(5), connectTimeout = Duration.ofSeconds(2))
  ): CredentialsProvider = () => {
    val uri = env.get("AWS_CONTAINER_CREDENTIALS_RELATIVE_URI").filter(_.nonEmpty) match {
      case Some(path) => URI.create("http://169.254.170.2" + path)
      case None       =>
        env.get("AWS_CONTAINER_CREDENTIALS_FULL_URI").filter(_.nonEmpty) match {
          case Some(full) => checkContainerUri(URI.create(full))
          case None       =>
            throw new CredentialsUnavailable(
              "container: AWS_CONTAINER_CREDENTIALS_RELATIVE_URI and AWS_CONTAINER_CREDENTIALS_FULL_URI are not set"
            )
        }
    }
    val token = env.get("AWS_CONTAINER_AUTHORIZATION_TOKEN_FILE").filter(_.nonEmpty) match {
      case Some(file) => Some(readFile(Paths.get(file), "container authorization token").trim)
      case None       => env.get("AWS_CONTAINER_AUTHORIZATION_TOKEN").filter(_.nonEmpty)
    }
    if (token.exists(t => t.contains('\r') || t.contains('\n')))
      throw new CredentialsException("container: the authorization token contains a line break")
    val request = HttpRequest(
      "GET",
      uri,
      token.fold(Headers.empty)(t => Headers("Authorization" -> t)),
      Array.emptyByteArray
    )
    val response = sendOrFail(transport, request, "container")
    if (response.status != 200)
      throw new CredentialsException(
        s"container: $uri returned ${response.status}: ${new String(response.body, UTF_8)}"
      )
    fromJson(Json.flat(response.body), "container")
  }

  private def checkContainerUri(uri: URI): URI = {
    def loopback = InetAddress.getAllByName(uri.getHost).forall(_.isLoopbackAddress)
    uri.getScheme match {
      case "https"                                                    => uri
      case "http" if ContainerHosts.contains(uri.getHost) || loopback => uri
      case _                                                          =>
        throw new CredentialsException(
          s"container: $uri must use HTTPS, or point at a loopback address or a container agent's address"
        )
    }
  }

  // ---------------------------------------------------------------------------------------------
  // EC2 instance metadata, IMDSv2 only.
  // ---------------------------------------------------------------------------------------------

  /**
    * IMDSv2: a session token from `PUT /latest/api/token`, then the role name and its credentials.
    * Off EC2 the token request fails within the transport's short timeouts and the provider is
    * unavailable. Set `AWS_EC2_METADATA_DISABLED=true` to skip it;
    * `AWS_EC2_METADATA_SERVICE_ENDPOINT` overrides the address.
    */
  def instanceMetadata(
      env: Map[String, String] = sys.env,
      transport: HttpTransport =
        JavaHttpTransport(timeout = Duration.ofSeconds(1), connectTimeout = Duration.ofSeconds(1))
  ): CredentialsProvider = () => {
    if (env.get("AWS_EC2_METADATA_DISABLED").exists(_.equalsIgnoreCase("true")))
      throw new CredentialsUnavailable("instance metadata: AWS_EC2_METADATA_DISABLED is true")
    val base =
      env.getOrElse("AWS_EC2_METADATA_SERVICE_ENDPOINT", "http://169.254.169.254").stripSuffix("/")

    def send(method: String, path: String, headers: Headers): HttpResponse =
      try
        transport.send(HttpRequest(method, URI.create(base + path), headers, Array.emptyByteArray))
      catch {
        case e: TransportException =>
          throw new CredentialsUnavailable(
            s"instance metadata: $base is unreachable (${e.getCause})"
          )
      }

    val tokenResponse =
      send("PUT", "/latest/api/token", Headers("X-aws-ec2-metadata-token-ttl-seconds" -> "21600"))
    if (tokenResponse.status != 200)
      throw new CredentialsUnavailable(
        s"instance metadata: the token request returned ${tokenResponse.status}"
      )
    val auth = Headers("X-aws-ec2-metadata-token" -> new String(tokenResponse.body, UTF_8).trim)

    val roles = send("GET", "/latest/meta-data/iam/security-credentials/", auth)
    if (roles.status == 404)
      throw new CredentialsUnavailable("instance metadata: the instance has no IAM role")
    if (roles.status != 200)
      throw new CredentialsException(
        s"instance metadata: listing the role returned ${roles.status}"
      )
    val role = new String(roles.body, UTF_8).linesIterator
      .map(_.trim)
      .find(_.nonEmpty)
      .getOrElse(
        throw new CredentialsUnavailable("instance metadata: the instance has no IAM role")
      )

    val creds = send("GET", s"/latest/meta-data/iam/security-credentials/$role", auth)
    if (creds.status != 200)
      throw new CredentialsException(s"instance metadata: role $role returned ${creds.status}")
    val fields = Json.flat(creds.body)
    fields.get("Code").filter(_ != "Success").foreach { code =>
      throw new CredentialsException(
        s"instance metadata: role $role: $code ${fields.getOrElse("Message", "")}"
      )
    }
    fromJson(fields, "instance metadata")
  }

  // ---------------------------------------------------------------------------------------------
  // Shared config and credentials files.
  // ---------------------------------------------------------------------------------------------

  /**
    * A profile from `AWS_SHARED_CREDENTIALS_FILE` (else `~/.aws/credentials`) and `AWS_CONFIG_FILE`
    * (else `~/.aws/config`); the credentials file wins where both set a key. In the order the SDKs
    * use:
    *   - `role_arn` with `web_identity_token_file`: AssumeRoleWithWebIdentity;
    *   - `role_arn` with `source_profile` (resolved the same way, recursively) or
    *     `credential_source` (`Environment`, `EcsContainer`, `Ec2InstanceMetadata`): AssumeRole;
    *   - `sso_session` or `sso_start_url`: IAM Identity Center, with the token `aws sso login`
    *     cached;
    *   - `credential_process`: runs the command;
    *   - `aws_access_key_id` and `aws_secret_access_key`, optionally `aws_session_token`.
    *
    * A profile named explicitly (the argument or `AWS_PROFILE`) that doesn't exist is an error; a
    * missing `default` profile only makes the provider unavailable.
    */
  def profile(
      name: Option[String] = None,
      env: Map[String, String] = sys.env,
      transport: HttpTransport = JavaHttpTransport.default,
      clock: () => Instant = () => Instant.now()
  ): CredentialsProvider =
    new ReloadingProfile(
      ProfileFiles.paths(env),
      () => cached(readProfile(name, env, transport, clock), clock = clock)
    )

  /**
    * The profile's credentials, kept until they near expiry, as the AWS SDK for Java's
    * `ProfileCredentialsProvider` keeps them. The files are checked at most once every
    * `checkEvery`, and a change to either one (its modification time) starts again from the files.
    */
  private final class ReloadingProfile(
      paths: List[Path],
      load: () => CredentialsProvider,
      checkEvery: Duration = Duration.ofSeconds(1)
  ) extends CredentialsProvider {

    private final class Loaded(
        val stamps: List[Long],
        val provider: CredentialsProvider
    )

    @volatile private var loaded: Option[Loaded] = None
    @volatile private var checkedAt              = 0L

    private def stamps(): List[Long] =
      paths.map(p =>
        try Files.getLastModifiedTime(p).toMillis
        catch { case _: java.io.IOException => -1L } // missing
      )

    def resolve(): Credentials = {
      val now     = System.nanoTime()
      val current = loaded match {
        case Some(l) if now - checkedAt < checkEvery.toNanos => l
        case _                                               =>
          synchronized {
            val s = stamps()
            checkedAt = now
            loaded match {
              case Some(l) if l.stamps == s => l
              case _                        =>
                val l = new Loaded(s, load())
                loaded = Some(l)
                l
            }
          }
      }
      current.provider.resolve()
    }

  }

  private def readProfile(
      name: Option[String],
      env: Map[String, String],
      transport: HttpTransport,
      clock: () => Instant
  ): CredentialsProvider = () => {
    val explicit = name.orElse(env.get("AWS_PROFILE").filter(_.nonEmpty))
    val files    = ProfileFiles.load(env)
    val chosen   = explicit.getOrElse("default")
    if (!files.profiles.contains(chosen)) {
      val message = s"profile: no profile [$chosen] in ${files.sources.mkString(" or ")}"
      if (explicit.isDefined) throw new CredentialsException(message)
      else throw new CredentialsUnavailable(message)
    }
    new ProfileResolver(files, env, transport, clock).resolve(chosen, Nil)
  }

  private final class ProfileResolver(
      files: ProfileFiles,
      env: Map[String, String],
      transport: HttpTransport,
      clock: () => Instant
  ) {

    def resolve(name: String, visited: List[String]): Credentials = {
      if (visited.contains(name))
        throw new CredentialsException(
          s"profile: source_profile loop: ${(name :: visited).reverse.mkString(" -> ")}"
        )
      val p = files.profiles.getOrElse(
        name,
        throw new CredentialsException(s"profile: no profile [$name]")
      )
      def target = Sts.Target(env, p.get("region"))

      (p.get("role_arn"), p.get("web_identity_token_file")) match {
        case (Some(role), Some(file)) =>
          Sts.assumeRoleWithWebIdentity(
            Paths.get(file),
            role,
            p.get("role_session_name"),
            target,
            transport,
            clock
          )
        case (Some(role), None) =>
          val source = (p.get("source_profile"), p.get("credential_source")) match {
            // A profile that is its own source uses its static keys (the AWS CLI's rule).
            case (Some(src), None) if src == name => static(p, name)
            case (Some(src), None)                => resolve(src, name :: visited)
            case (None, Some(cs))                 => credentialSource(cs)
            case _                                =>
              throw new CredentialsException(
                s"profile [$name]: role_arn needs exactly one of source_profile and credential_source"
              )
          }
          Sts.assumeRole(
            source,
            role,
            p.get("role_session_name"),
            p.get("external_id"),
            target,
            transport,
            clock
          )
        case _ if p.contains("sso_session") || p.contains("sso_start_url") => sso(name, p)
        case _ if p.contains("credential_process")                         =>
          credentialProcess(p("credential_process"), name)
        case _ => static(p, name)
      }
    }

    private def static(p: Map[String, String], name: String): Credentials =
      (p.get("aws_access_key_id"), p.get("aws_secret_access_key")) match {
        case (Some(id), Some(secret)) => Credentials(id, secret, p.get("aws_session_token"))
        case _                        =>
          throw new CredentialsException(
            s"profile [$name] has no credentials: no keys, role, SSO or credential_process"
          )
      }

    private def credentialSource(source: String): Credentials = source match {
      case "Environment"         => fromEnvironment(env).resolve()
      case "EcsContainer"        => container(env).resolve()
      case "Ec2InstanceMetadata" => instanceMetadata(env).resolve()
      case other                 => throw new CredentialsException(s"profile: unknown credential_source $other")
    }

    /**
      * IAM Identity Center: `GetRoleCredentials` with the access token `aws sso login` cached in
      * `~/.aws/sso/cache/<sha1 of the session name or start URL>.json`. An expired token isn't
      * refreshed here: run `aws sso login` again.
      */
    private def sso(name: String, p: Map[String, String]): Credentials = {
      val (cacheKey, region) = p.get("sso_session") match {
        case Some(session) =>
          val s = files.ssoSessions.getOrElse(
            session,
            throw new CredentialsException(s"profile [$name]: no [sso-session $session]")
          )
          session -> s.getOrElse(
            "sso_region",
            throw new CredentialsException(s"[sso-session $session] has no sso_region")
          )
        case None =>
          p("sso_start_url") -> p.getOrElse(
            "sso_region",
            throw new CredentialsException(s"profile [$name] has no sso_region")
          )
      }
      def need(key: String) =
        p.getOrElse(key, throw new CredentialsException(s"profile [$name] has no $key"))
      val account = need("sso_account_id")
      val role    = need("sso_role_name")

      val sha1 = HexFormat
        .of()
        .formatHex(MessageDigest.getInstance("SHA-1").digest(cacheKey.getBytes(UTF_8)))
      val cacheFile =
        ProfileFiles.home(env).resolve(".aws").resolve("sso").resolve("cache").resolve(s"$sha1.json")
      if (!Files.exists(cacheFile))
        throw new CredentialsException(
          s"profile [$name]: no SSO token; run `aws sso login --profile $name`"
        )
      val cached = Json.flat(Files.readAllBytes(cacheFile))
      val token  = cached.getOrElse(
        "accessToken",
        throw new CredentialsException(s"$cacheFile has no accessToken")
      )
      if (cached.get("expiresAt").exists(e => !clock().isBefore(instant(e, cacheFile.toString))))
        throw new CredentialsException(
          s"profile [$name]: the SSO token has expired; run `aws sso login --profile $name`"
        )

      val endpoint = env
        .get("AWS_ENDPOINT_URL_SSO")
        .filter(_.nonEmpty)
        .getOrElse(s"https://portal.sso.$region.amazonaws.com")
      val uri =
        URI.create(s"${endpoint.stripSuffix("/")}/federation/credentials?account_id=${enc(account)}&role_name=${enc(role)}")
      val response = sendOrFail(
        transport,
        HttpRequest("GET", uri, Headers("x-amz-sso_bearer_token" -> token), Array.emptyByteArray),
        "sso"
      )
      if (response.status != 200)
        throw new CredentialsException(
          s"sso: GetRoleCredentials returned ${response.status}: ${new String(response.body, UTF_8)}"
        )
      val c = Json.flat(Json.field(response.body, "roleCredentials"))
      Credentials(
        c.getOrElse("accessKeyId", throw new CredentialsException("sso: no accessKeyId")),
        c.getOrElse("secretAccessKey", throw new CredentialsException("sso: no secretAccessKey")),
        c.get("sessionToken"),
        c.get("expiration").map(epochMillis(_, "sso"))
      )
    }

  }

  // ---------------------------------------------------------------------------------------------
  // credential_process
  // ---------------------------------------------------------------------------------------------

  /**
    * How often a running command's output is taken. Its exit is noticed at once.
    */
  private val PollInterval = Duration.ofMillis(10)

  /**
    * Runs `command` through the shell and reads the JSON it prints: `Version` 1, `AccessKeyId`,
    * `SecretAccessKey`, and optional `SessionToken` and `Expiration`. The command, and anything it
    * started, is killed when it hasn't finished within `timeout`. A background process it leaves
    * behind when it exits is neither waited for nor killed.
    */
  def credentialProcess(
      command: String,
      profileName: String = "credential_process",
      timeout: Duration = Duration.ofMinutes(1)
  ): Credentials = {
    val shell =
      if (sys.props("os.name").toLowerCase(Locale.ROOT).contains("win"))
        List("cmd.exe", "/C", command)
      else List("sh", "-c", command)
    val proc     = new ProcessBuilder(shell*).redirectInput(ProcessBuilder.Redirect.INHERIT).start()
    val deadline = System.nanoTime() + timeout.toNanos

    val stdout = new ByteArrayOutputStream()
    val stderr = new ByteArrayOutputStream()

    // Takes what is there and never waits for more. A read that waits for the end of the output would also wait for
    // a background process the command left behind, which holds the same pipe.
    def take(from: InputStream, to: ByteArrayOutputStream): Unit =
      to.write(from.readNBytes(from.available()))

    // Taking the output while waiting keeps a chatty process from filling a pipe and blocking.
    @tailrec
    def finish(): Unit = {
      val left   = math.max(0L, deadline - System.nanoTime())
      val exited = proc.waitFor(math.min(left, PollInterval.toNanos), TimeUnit.NANOSECONDS)
      take(proc.getInputStream, stdout)
      take(proc.getErrorStream, stderr)
      if (!exited) {
        if (left == 0L)
          throw new CredentialsException(
            s"profile [$profileName]: credential_process timed out after $timeout"
          )
        finish()
      }
    }

    try finish()
    catch {
      case e: IOException =>
        throw new CredentialsException(
          s"profile [$profileName]: cannot read credential_process's output: $e",
          e
        )
    } finally if (proc.isAlive) killTree(proc.toHandle)
    if (proc.exitValue() != 0)
      throw new CredentialsException(
        s"profile [$profileName]: credential_process exited with ${proc.exitValue()}: ${stderr.toString(UTF_8).trim}"
      )
    val fields = Json.flat(stdout.toByteArray)
    if (!fields.get("Version").contains("1"))
      throw new CredentialsException(
        s"profile [$profileName]: credential_process printed Version ${fields.getOrElse("Version", "(none)")}, not 1"
      )
    fromJson(fields, s"profile [$profileName] credential_process", token = "SessionToken")
  }

  /**
    * Kills a process, then what it started. In the other order a shell sees its command end, and
    * goes on with the next one before it is killed itself.
    */
  private def killTree(process: ProcessHandle): Unit = {
    // Listed first: once their parent is gone, nothing says whose children they were.
    val children = process.children().toList
    process.destroyForcibly(): Unit
    children.forEach(killTree(_))
  }

  // ---------------------------------------------------------------------------------------------
  // Helpers
  // ---------------------------------------------------------------------------------------------

  /**
    * The `AccessKeyId`, `SecretAccessKey`, token and `Expiration` fields container, IMDS and
    * processes return.
    */
  private def fromJson(
      f: Map[String, String],
      source: String,
      token: String = "Token"
  ): Credentials =
    Credentials(
      f.getOrElse(
        "AccessKeyId",
        throw new CredentialsException(s"$source: the response has no AccessKeyId")
      ),
      f.getOrElse(
        "SecretAccessKey",
        throw new CredentialsException(s"$source: the response has no SecretAccessKey")
      ),
      f.get(token),
      f.get("Expiration").map(instant(_, source))
    )

  /**
    * An ISO-8601 time from a credential document.
    */
  private def instant(text: String, source: String): Instant =
    try Instant.parse(text)
    catch {
      case e: DateTimeParseException =>
        throw new CredentialsException(s"$source: invalid expiration '$text'", e)
    }

  /**
    * A time in milliseconds since the epoch, as IAM Identity Center sends it.
    */
  private def epochMillis(text: String, source: String): Instant =
    try Instant.ofEpochMilli(text.toLong)
    catch {
      case e: NumberFormatException =>
        throw new CredentialsException(s"$source: invalid expiration '$text'", e)
    }

  private def sendOrFail(
      transport: HttpTransport,
      request: HttpRequest,
      source: String
  ): HttpResponse =
    try transport.send(request)
    catch {
      case e: TransportException => throw new CredentialsException(s"$source: ${e.getMessage}", e)
    }

  private def readFile(path: Path, what: String): String =
    try Files.readString(path)
    catch {
      case e: java.io.IOException =>
        throw new CredentialsException(s"cannot read the $what file $path: $e", e)
    }

  private def enc(s: String): String = URLEncoder.encode(s, UTF_8).replace("+", "%20")

  // ---------------------------------------------------------------------------------------------
  // STS, over the Query protocol: two operations don't justify a generated client.
  // ---------------------------------------------------------------------------------------------

  private object Sts {

    /**
      * Where STS is: `AWS_ENDPOINT_URL_STS`, `AWS_ENDPOINT_URL`, else the regional endpoint.
      */
    final case class Target(region: String, endpoint: URI)

    object Target {

      def apply(env: Map[String, String], profileRegion: Option[String]): Target = {
        val region = env
          .get("AWS_REGION")
          .filter(_.nonEmpty)
          .orElse(env.get("AWS_DEFAULT_REGION").filter(_.nonEmpty))
          .orElse(profileRegion)
          .getOrElse("us-east-1")
        val endpoint = env
          .get("AWS_ENDPOINT_URL_STS")
          .filter(_.nonEmpty)
          .orElse(env.get("AWS_ENDPOINT_URL").filter(_.nonEmpty))
          .getOrElse(s"https://sts.$region.amazonaws.com")
        Target(region, URI.create(endpoint.stripSuffix("/") + "/"))
      }

    }

    def assumeRoleWithWebIdentity(
        tokenFile: Path,
        roleArn: String,
        sessionName: Option[String],
        target: Target,
        transport: HttpTransport,
        clock: () => Instant
    ): Credentials = {
      // Read on every call: Kubernetes rotates the projected token in place.
      val token = readFile(tokenFile, "web identity token").trim
      call(
        "AssumeRoleWithWebIdentity",
        Seq(
          "RoleArn"          -> roleArn,
          "RoleSessionName"  -> sessionName.getOrElse(defaultSessionName(clock)),
          "WebIdentityToken" -> token
        ),
        None,
        target,
        transport,
        clock
      )
    }

    def assumeRole(
        source: Credentials,
        roleArn: String,
        sessionName: Option[String],
        externalId: Option[String],
        target: Target,
        transport: HttpTransport,
        clock: () => Instant
    ): Credentials =
      call(
        "AssumeRole",
        Seq(
          "RoleArn"         -> roleArn,
          "RoleSessionName" -> sessionName.getOrElse(defaultSessionName(clock))
        ) ++
          externalId.map("ExternalId" -> _),
        Some(source),
        target,
        transport,
        clock
      )

    private def defaultSessionName(clock: () => Instant): String =
      s"smithy-scala-${clock().toEpochMilli}"

    private def call(
        action: String,
        params: Seq[(String, String)],
        signWith: Option[Credentials],
        target: Target,
        transport: HttpTransport,
        clock: () => Instant
    ): Credentials = {
      val form = (Seq("Action" -> action, "Version" -> "2011-06-15") ++ params)
        .map((k, v) => s"$k=${enc(v)}")
        .mkString("&")
      val request = HttpRequest(
        "POST",
        target.endpoint,
        Headers("Content-Type" -> "application/x-www-form-urlencoded; charset=utf-8"),
        form.getBytes(UTF_8)
      )
      val signed =
        signWith.fold(request)(c => SigV4.sign(request, c, target.region, "sts", clock()))
      val response = sendOrFail(transport, signed, s"sts $action")
      val root     =
        try XmlCodec.parse(response.body)
        catch {
          case e: SerializationException =>
            throw new CredentialsException(
              s"sts $action returned ${response.status}: ${e.getMessage}",
              e
            )
        }
      if (response.status != 200) {
        val error           = root.child("Error")
        def part(n: String) = error.flatMap(_.child(n)).map(_.text).getOrElse("")
        throw new CredentialsException(
          s"sts $action failed (${response.status}): ${part("Code")}: ${part("Message")}"
        )
      }
      def path(node: XmlNode, names: String*): Option[XmlNode] =
        names.foldLeft(Option(node))((n, name) => n.flatMap(_.child(name)))
      val c = path(root, s"${action}Result", "Credentials")
        .getOrElse(throw new CredentialsException(s"sts $action: no Credentials in the response"))
      def text(n: String) = c
        .child(n)
        .map(_.text.trim)
        .getOrElse(throw new CredentialsException(s"sts $action: no $n in the response"))
      Credentials(
        text("AccessKeyId"),
        text("SecretAccessKey"),
        Some(text("SessionToken")),
        Some(instant(text("Expiration"), s"sts $action"))
      )
    }

  }

  // ---------------------------------------------------------------------------------------------
  // JSON: the credential documents are flat objects (SSO nests one level), so a token loop is enough.
  // ---------------------------------------------------------------------------------------------

  private object Json {

    private val mapper                           = JsonMapper.builder().build()
    private given CanEqual[JsonToken, JsonToken] = CanEqual.derived

    /**
      * The top-level scalar fields of an object, as text; nested values are skipped.
      */
    def flat(bytes: Array[Byte]): Map[String, String] = {
      val p = mapper.createParser(bytes)
      try {
        if (p.nextToken() != JsonToken.START_OBJECT)
          throw new CredentialsException("expected a JSON object")
        val out = Map.newBuilder[String, String]
        while (p.nextToken() == JsonToken.PROPERTY_NAME) {
          val name = p.currentName()
          p.nextToken() match {
            case JsonToken.START_OBJECT | JsonToken.START_ARRAY => p.skipChildren(): Unit
            case JsonToken.VALUE_NULL                           => ()
            case _                                              => out += name -> p.getString
          }
        }
        out.result()
      } catch {
        case e: tools.jackson.core.JacksonException =>
          throw new CredentialsException(s"invalid credentials JSON: ${e.getOriginalMessage}", e)
      } finally p.close()
    }

    /**
      * One nested object, re-serialized, for [[flat]].
      */
    def field(bytes: Array[Byte], name: String): Array[Byte] = {
      val tree =
        try mapper.readTree(bytes)
        catch {
          case e: tools.jackson.core.JacksonException =>
            throw new CredentialsException(s"invalid JSON: ${e.getOriginalMessage}", e)
        }
      Option(tree.get(name))
        .filter(_.isObject)
        .map(mapper.writeValueAsBytes)
        .getOrElse(
          throw new CredentialsException(s"the response has no $name object")
        )
    }

  }

}

/**
  * The parsed `~/.aws/credentials` and `~/.aws/config`: profiles, and `[sso-session …]` sections.
  */
private[runtime] final case class ProfileFiles(
    profiles: Map[String, Map[String, String]],
    ssoSessions: Map[String, Map[String, String]],
    sources: List[Path]
)

private[runtime] object ProfileFiles {

  def home(env: Map[String, String]): Path =
    Paths.get(env.get("HOME").filter(_.nonEmpty).getOrElse(sys.props("user.home")))

  private def path(env: Map[String, String], variable: String, default: String): Path =
    env.get(variable).filter(_.nonEmpty) match {
      case Some(p) if p.startsWith("~/") => home(env).resolve(p.drop(2))
      case Some(p)                       => Paths.get(p)
      case None                          => home(env).resolve(".aws").resolve(default)
    }

  /**
    * The credentials file, then the config file.
    */
  def paths(env: Map[String, String]): List[Path] =
    List(
      path(env, "AWS_SHARED_CREDENTIALS_FILE", "credentials"),
      path(env, "AWS_CONFIG_FILE", "config")
    )

  def load(env: Map[String, String]): ProfileFiles = {
    val config      = path(env, "AWS_CONFIG_FILE", "config")
    val credentials = path(env, "AWS_SHARED_CREDENTIALS_FILE", "credentials")
    val fromConfig  = parse(config)
    // In the config file a profile is [profile name], except [default]; [sso-session name] is separate.
    val configProfiles = fromConfig.collect {
      case ("default", kv)                     => "default"                      -> kv
      case (s, kv) if s.startsWith("profile ") => s.stripPrefix("profile ").trim -> kv
    }
    val ssoSessions = fromConfig.collect {
      case (s, kv) if s.startsWith("sso-session ") => s.stripPrefix("sso-session ").trim -> kv
    }
    val credProfiles = parse(credentials)
    val names        = configProfiles.keySet ++ credProfiles.keySet
    ProfileFiles(
      names.iterator
        .map(n =>
          n -> (configProfiles.getOrElse(n, Map.empty) ++ credProfiles.getOrElse(n, Map.empty))
        )
        .toMap,
      ssoSessions,
      List(credentials, config)
    )
  }

  /**
    * INI as the AWS CLI reads it: `[section]`, `key = value`, `#` and `;` comments. An indented
    * line after a key with no value is a sub-property (`s3 =` then `  signature_version = s3v4`);
    * those are skipped.
    */
  def parse(file: Path): Map[String, Map[String, String]] =
    if (!Files.isRegularFile(file)) Map.empty
    else {
      val sections = scala.collection.mutable.LinkedHashMap.empty[String, Map[String, String]]
      var current  = Option.empty[String]
      Files.readAllLines(file, UTF_8).forEach { raw =>
        val line    = raw.stripTrailing()
        val trimmed = line.trim
        if (
          trimmed.isEmpty || trimmed.startsWith("#") || trimmed.startsWith(";") || raw.headOption
            .exists(_.isWhitespace)
        ) ()
        else if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
          val name = trimmed.drop(1).dropRight(1).trim
          current = Some(name)
          sections.getOrElseUpdate(name, Map.empty): Unit
        } else
          for {
            section <- current
            eq       = trimmed.indexOf('=') if eq > 0
          } {
            val key   = trimmed.take(eq).trim
            val value = trimmed.drop(eq + 1).trim
            sections(section) = sections(section) + (key -> value)
          }
      }
      sections.toMap
    }

}
