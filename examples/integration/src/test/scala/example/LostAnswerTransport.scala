package example

import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

import smithy.scala.runtime.http.*

/**
  * Sends every request, but loses the answer to the first one: the service has done the work and
  * the client doesn't know it.
  */
final class LostAnswerTransport(transport: HttpTransport) extends HttpTransport {

  private val sentRequests = new AtomicInteger

  def requestCount: Int = sentRequests.get

  def send(request: HttpRequest): HttpResponse = {
    val response = transport.send(request)
    if (sentRequests.incrementAndGet() == 1)
      throw new TransportException("the answer was lost", new IOException("connection reset"))
    response
  }

}
