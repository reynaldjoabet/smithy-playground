package smithy.scala.runtime
package http

/**
  * A network failure: nothing came back, so the request may be retried.
  */
final class TransportException(message: String, cause: Throwable)
    extends RuntimeException(message, cause)
