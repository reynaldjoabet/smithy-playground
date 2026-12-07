package smithy.scala.runtime
package http

import java.net.URI

final case class HttpRequest(method: String, uri: URI, headers: Headers, body: Array[Byte]) {

  def withHeader(name: String, value: String): HttpRequest =
    copy(headers = headers.set(name, value))

}
