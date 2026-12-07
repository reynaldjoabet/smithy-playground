package smithy.scala.runtime

import java.net.URI

import scala.annotation.tailrec

import smithy.scala.runtime.auth.*
import smithy.scala.runtime.http.*
import smithy.scala.runtime.protocols.ClientProtocol

/**
  * Runs one call in the order of the Smithy reference architecture: serialize once, then for each
  * attempt resolve identity, sign, transmit and deserialize, inside the retry loop.
  */
final class ClientPipeline(val service: ServiceInfo, val config: ClientConfig) {

  private val protocol = ClientProtocol.forService(service)

  private val credentials: CredentialsProvider = ClientPipeline.credentials(config)

  def invoke[I, O](operation: Operation[I, O], input: I): O = {
    val endpoint = resolveEndpoint()
    val request  =
      protocol.createRequest(operation, input, endpoint).withHeader("User-Agent", config.userAgent)
    attempt(operation, request, 1)
  }

  /**
    * No endpoint rules engine here: an explicit endpoint wins, otherwise the classic AWS pattern
    * `https://<endpointPrefix>.<region>.amazonaws.com`.
    */
  private def resolveEndpoint(): URI = config.endpoint.getOrElse {
    service.endpointPrefix match {
      case Some(prefix) => URI.create(s"https://$prefix.${config.region}.amazonaws.com")
      case None         =>
        throw new IllegalStateException(
          s"${service.sdkId} has no endpoint prefix; set ClientConfig.endpoint"
        )
    }
  }

  @tailrec
  private def attempt[I, O](operation: Operation[I, O], request: HttpRequest, n: Int): O = {
    val outcome: Either[CallFailure, O] =
      try {
        val beforeSigning =
          config.interceptors.foldLeft(request)((r, i) => i.modifyBeforeSigning(r))
        val signed   = sign(operation, beforeSigning)
        val toSend   = config.interceptors.foldLeft(signed)((r, i) => i.modifyBeforeTransmit(r))
        val response =
          try config.transport.send(toSend)
          catch {
            case e: TransportException =>
              config.interceptors.foreach(_.afterAttempt(toSend, Left(e)))
              throw e
          }
        config.interceptors.foreach(_.afterAttempt(toSend, Right(response)))
        Right(protocol.deserializeResponse(operation, response))
      } catch {
        case e: (ServiceException | TransportException) => Left(e)
      }

    outcome match {
      case Right(output)                                                                  => output
      case Left(error) if n < config.retry.maxAttempts && config.retry.isRetryable(error) =>
        config.sleep(config.retry.delayBeforeAttempt(n))
        attempt(operation, request, n + 1)
      case Left(error) => throw error
    }
  }

  private def sign[I, O](operation: Operation[I, O], request: HttpRequest): HttpRequest =
    if (operation.authSchemes.contains("aws.auth#sigv4")) {
      val signingName = service.signingName.getOrElse(
        throw new IllegalStateException(s"${service.sdkId} uses SigV4 but has no signing name")
      )
      SigV4.sign(request, credentials.resolve(), config.region, signingName, config.clock())
    } else request

}

object ClientPipeline {

  /**
    * [[CredentialsProvider.Default]] becomes the default chain on the client's transport and clock.
    * Any other provider is used as given: like the AWS SDKs, the client asks it on every call, and
    * the provider decides what to keep.
    */
  private[runtime] def credentials(
      config: ClientConfig,
      env: Map[String, String] = sys.env
  ): CredentialsProvider =
    if (config.credentials eq CredentialsProvider.Default)
      CredentialsProvider.defaultChain(env, config.transport, config.clock)
    else config.credentials

}
