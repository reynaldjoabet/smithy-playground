package smithy.scala.runtime
package http

/**
  * `protocol` is the HTTP version the transport actually used, such as `HTTP/1.1` or `HTTP/2`.
  */
final case class HttpResponse(
    status: Int,
    headers: Headers,
    body: Array[Byte],
    protocol: String = "HTTP/1.1"
)
