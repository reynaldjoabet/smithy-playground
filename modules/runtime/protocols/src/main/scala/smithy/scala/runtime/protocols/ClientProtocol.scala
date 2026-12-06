package smithy.scala.runtime
package protocols

import java.net.URI

import smithy.scala.runtime.codecs.JsonEngine
import smithy.scala.runtime.http.*

/**
  * A protocol turns an operation call into an HTTP request, and an HTTP response into the output or
  * an error. It owns method, path, headers and error envelopes, and calls a codec for the body.
  */
trait ClientProtocol {

  def id: String
  def createRequest[I, O](operation: Operation[I, O], input: I, endpoint: URI): HttpRequest
  def deserializeResponse[I, O](operation: Operation[I, O], response: HttpResponse): O

}

object ClientProtocol {

  /**
    * The protocol `service` declares; `json` is the engine its JSON protocols write and read bodies
    * with.
    */
  def forService(service: ServiceInfo, json: JsonEngine = JsonEngine.Jackson): ClientProtocol =
    service.protocol match {
      case ProtocolInfo.AwsJson1_0 => new AwsJsonProtocol(service, ProtocolInfo.AwsJson1_0, json)
      case ProtocolInfo.AwsJson1_1 => new AwsJsonProtocol(service, ProtocolInfo.AwsJson1_1, json)
      case ProtocolInfo.RpcV2Json  => new RpcV2JsonProtocol(service, json)
      case ProtocolInfo.RpcV2Cbor  => new RpcV2CborProtocol(service)
      case ProtocolInfo.RestJson1  => new RestJson1Protocol(json)
      case ProtocolInfo.AwsQuery   => new AwsQueryProtocol(service)
      case other                   =>
        throw new UnsupportedOperationException(
          s"${service.id}: the ${other.traitId} protocol isn't implemented in this runtime"
        )
    }

}
