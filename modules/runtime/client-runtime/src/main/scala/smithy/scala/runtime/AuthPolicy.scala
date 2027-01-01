package smithy.scala.runtime

import java.time.Instant

import smithy.scala.runtime.auth.*
import smithy.scala.runtime.http.HttpRequest

/**
  * Runs after request modification on every attempt, including retries.
  */
trait AuthPolicy {

  def sign(
      service: ServiceInfo,
      operation: Operation[?, ?],
      request: HttpRequest,
      credentials: CredentialsProvider,
      region: String,
      clock: () => Instant
  ): HttpRequest

}

object AuthPolicy {

  val aws: AuthPolicy = (service, operation, request, credentials, region, clock) =>
    if (operation.authSchemes.contains("aws.auth#sigv4")) {
      val signingName = service.signingName.getOrElse(
        throw new IllegalStateException(s"${service.sdkId} uses SigV4 but has no signing name")
      )
      SigV4.sign(request, credentials.resolve(), region, signingName, clock())
    } else request

}
