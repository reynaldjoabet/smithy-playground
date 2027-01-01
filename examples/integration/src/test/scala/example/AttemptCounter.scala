package example

import java.util.concurrent.atomic.AtomicInteger

import smithy.scala.runtime.http.HttpRequest
import smithy.scala.runtime.Interceptor

/**
  * Counts the attempts of a client, including those that got no answer.
  */
final class AttemptCounter extends Interceptor {

  private val attempts = new AtomicInteger

  def count: Int = attempts.get

  override def modifyBeforeSigning(request: HttpRequest): HttpRequest = {
    attempts.incrementAndGet(): Unit
    request
  }

}
