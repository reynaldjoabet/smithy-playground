package smithy.scala.runtime
package protocols

import java.net.URI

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
  def forService(service: ServiceInfo): ClientProtocol = ProtocolRegistry.default.resolve(service)
}
