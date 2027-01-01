package smithy.scala.runtime
package auth

import java.io.IOException
import java.net.URI
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.util.HexFormat

import smithy.scala.runtime.http.*

private[auth] object ProfileProvider {

  import CredentialSupport.*
  import CredentialsProvider.{
    cached,
    container,
    credentialProcess,
    fromEnvironment,
    instanceMetadata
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
      val cached = CredentialJson.flat(Files.readAllBytes(cacheFile))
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
      val c = CredentialJson.flat(CredentialJson.field(response.body, "roleCredentials"))
      Credentials(
        c.getOrElse("accessKeyId", throw new CredentialsException("sso: no accessKeyId")),
        c.getOrElse("secretAccessKey", throw new CredentialsException("sso: no secretAccessKey")),
        c.get("sessionToken"),
        c.get("expiration").map(epochMillis(_, "sso"))
      )
    }

  }

}
