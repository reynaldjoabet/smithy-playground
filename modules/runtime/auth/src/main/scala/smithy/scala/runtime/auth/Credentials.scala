package smithy.scala.runtime
package auth

import java.time.Instant

import scala.util.control.NoStackTrace

import smithy.scala.runtime.http.*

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

  export CredentialCache.{cached, refreshThread}
  export RoleProviders.{assumeRole, webIdentity}
  export MetadataProviders.{container, instanceMetadata}
  export ProfileProvider.profile
  export ProcessProvider.credentialProcess

}
