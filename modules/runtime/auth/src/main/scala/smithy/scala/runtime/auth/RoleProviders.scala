package smithy.scala.runtime
package auth

import java.nio.file.Paths
import java.time.Instant

import smithy.scala.runtime.http.*

private[auth] object RoleProviders {

  import CredentialSupport.*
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

}
