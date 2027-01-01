package smithy.scala.runtime

import java.time.Duration
import java.util.concurrent.ThreadLocalRandom

import smithy.scala.runtime.http.*

/**
  * What can end an attempt: the service answered with an error, or nothing came back.
  */
type CallFailure = ServiceException | TransportException

/**
  * The standard retry strategy: retry throttling, transient and 5xx errors, and network failures
  * other than a refused certificate, with full-jitter backoff.
  */
final case class RetryStrategy(
    maxAttempts: Int = 3,
    baseDelay: Duration = Duration.ofMillis(50),
    maxDelay: Duration = Duration.ofSeconds(20)
) {

  import RetryStrategy.*

  /**
    * Exhaustive over the union: the compiler checks that both kinds of failure are handled.
    */
  def isRetryable(failure: CallFailure): Boolean = failure match {
    case e: TransportException => !e.isCertificateFailure
    case e: ServiceException   =>
      val status = e.smithyMetadata.map(_.statusCode).getOrElse(0)
      val code   = e.smithyMetadata.map(_.code).getOrElse(e.smithyShapeId.name)
      e.smithyRetryable || RetryableStatus.contains(status) || ThrottlingCodes.contains(code) ||
      TransientCodes.contains(code)
  }

  def delayBeforeAttempt(attempt: Int): Duration = {
    val ceiling =
      math.min(maxDelay.toMillis, baseDelay.toMillis * (1L << math.min(attempt - 1, 20)))
    Duration.ofMillis(ThreadLocalRandom.current().nextLong(ceiling + 1))
  }

}

object RetryStrategy {

  val RetryableStatus: Set[Int] = Set(429, 500, 502, 503, 504)

  val ThrottlingCodes: Set[String] = Set(
    "Throttling",
    "ThrottlingException",
    "ThrottledException",
    "RequestThrottledException",
    "TooManyRequestsException",
    "ProvisionedThroughputExceededException",
    "TransactionInProgressException",
    "RequestLimitExceeded",
    "BandwidthLimitExceeded",
    "LimitExceededException",
    "RequestThrottled",
    "SlowDown",
    "PriorRequestNotComplete",
    "EC2ThrottledException"
  )

  val TransientCodes: Set[String] =
    Set("RequestTimeout", "RequestTimeoutException", "InternalError")

}
