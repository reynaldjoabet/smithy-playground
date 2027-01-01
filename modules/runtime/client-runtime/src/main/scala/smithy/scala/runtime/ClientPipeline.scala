package smithy.scala.runtime

import scala.annotation.tailrec

import smithy.scala.runtime.auth.*
import smithy.scala.runtime.http.*

/**
  * Runs one call in the order of the Smithy reference architecture: serialize once, then for each
  * attempt resolve identity, sign, transmit and deserialize, inside the retry loop.
  */
final class ClientPipeline(val service: ServiceInfo, val config: ClientConfig) {

  private val protocol = config.protocols.resolve(service)

  private val credentials: CredentialsProvider = ClientPipeline.credentials(config)

  def invoke[I, O](operation: Operation[I, O], input: I): O = {
    val endpoint =
      config.endpoint.getOrElse(config.endpointResolver.resolve(service, config.region))
    val request =
      protocol.createRequest(operation, input, endpoint).withHeader("User-Agent", config.userAgent)
    attempt(operation, request, 1)
  }

  @tailrec
  private def attempt[I, O](operation: Operation[I, O], request: HttpRequest, n: Int): O = {
    val outcome: Either[CallFailure, O] =
      try {
        val beforeSigning =
          config.interceptors.foldLeft(request)((r, i) => i.modifyBeforeSigning(r))
        val signed = config.authPolicy.sign(
          service,
          operation,
          beforeSigning,
          credentials,
          config.region,
          config.clock
        )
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
