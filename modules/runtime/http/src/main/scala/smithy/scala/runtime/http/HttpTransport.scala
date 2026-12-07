package smithy.scala.runtime
package http

/**
  * The transport sends bytes and returns bytes. It knows nothing about Smithy.
  */
trait HttpTransport {
  def send(request: HttpRequest): HttpResponse
}
