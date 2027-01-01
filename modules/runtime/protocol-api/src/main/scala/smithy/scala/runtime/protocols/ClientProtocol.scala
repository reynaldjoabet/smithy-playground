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
    ProtocolRegistry.defaults(json).resolve(service)

}
