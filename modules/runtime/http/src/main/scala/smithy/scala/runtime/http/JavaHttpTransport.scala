package smithy.scala.runtime
package http

import java.io.IOException
import java.net.http.HttpClient
import java.net.http.HttpRequest as JRequest
import java.net.http.HttpResponse as JResponse
import java.time.Duration
import java.util.Locale

import scala.jdk.CollectionConverters.*

import javax.net.ssl.SSLContext

/**
  * The JDK's `java.net.http` client.
  */
final class JavaHttpTransport(client: HttpClient, timeout: Duration) extends HttpTransport {

  // java.net.http sets these itself and refuses them from callers.
  private val restricted = Set("host", "content-length", "connection", "expect", "upgrade")

  /**
    * The headers java.net.http adds to every request with a body, in the order it sends them:
    * `Content-Length` and `Host`. Interceptors never see these; loggers can use this to show the
    * request as it goes on the wire.
    */
  def addedHeaders(request: HttpRequest): Headers = JavaHttpTransport.addedHeaders(request)

  def send(request: HttpRequest): HttpResponse = {
    val builder = JRequest
      .newBuilder(request.uri)
      .timeout(timeout)
      .method(request.method, JRequest.BodyPublishers.ofByteArray(request.body))
    for (h <- request.headers.entries if !restricted.contains(h.name.toLowerCase(Locale.ROOT)))
      builder.header(h.name, h.value): Unit
    val response =
      try client.send(builder.build(), JResponse.BodyHandlers.ofByteArray())
      catch {
        case e: IOException =>
          throw new TransportException(s"${request.method} ${request.uri} failed: $e", e)
      }
    val headers = for {
      (name, values) <- response.headers().map().asScala.toVector
      value          <- values.asScala
    } yield (name = name, value = value)
    val protocol = if (response.version() eq HttpClient.Version.HTTP_2) "HTTP/2" else "HTTP/1.1"
    HttpResponse(response.statusCode(), Headers(headers), response.body(), protocol)
  }

}

object JavaHttpTransport {

  def addedHeaders(request: HttpRequest): Headers = {
    val uri         = request.uri
    val port        = uri.getPort
    val defaultPort = if (uri.getScheme.equalsIgnoreCase("https")) 443 else 80
    val host        = if (port == -1 || port == defaultPort) uri.getHost else s"${uri.getHost}:$port"
    Headers("Content-Length" -> request.body.length.toString, "Host" -> host)
  }

  lazy val default: JavaHttpTransport = apply()

  def apply(
      sslContext: Option[SSLContext] = None,
      timeout: Duration = Duration.ofSeconds(30),
      connectTimeout: Duration = Duration.ofSeconds(10)
  ): JavaHttpTransport = {
    val b = HttpClient.newBuilder().connectTimeout(connectTimeout)
    sslContext.foreach(b.sslContext)
    new JavaHttpTransport(b.build(), timeout)
  }

}
