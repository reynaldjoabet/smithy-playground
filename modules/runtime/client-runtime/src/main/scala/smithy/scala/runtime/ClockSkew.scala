package smithy.scala.runtime

import java.time.format.DateTimeFormatter
import java.time.DateTimeException
import java.time.Duration
import java.time.Instant

import smithy.scala.runtime.http.TransportException

/**
  * Finds out from a refused request how far this machine's clock is off. SigV4 puts the time in the
  * signature, and AWS refuses a request signed with a time too far from its own.
  *
  * The error codes and the threshold are aws-sdk-java-v2's (`AwsErrorCode`, `ClockSkew`).
  */
private[runtime] object ClockSkew {

  /**
    * The codes a wrong clock can cause. The last three have other causes too, such as a wrong
    * secret key, so the code alone is never enough.
    */
  private val PossibleCodes: Set[String] = Set(
    "RequestTimeTooSkewed",
    "RequestExpired",
    "RequestInTheFuture",
    "InvalidSignatureException",
    "SignatureDoesNotMatch",
    "AuthFailure"
  )

  private val Threshold: Duration = Duration.ofMinutes(4)

  /**
    * What to add to `clientTime` to get the service's time, when `failure` can come from a wrong
    * clock and the response's `Date` header is at least 4 minutes away from `clientTime`.
    */
  def correction(failure: CallFailure, clientTime: Instant): Option[Duration] =
    failure match {
      case _: TransportException       => None
      case exception: ServiceException =>
        for {
          metadata    <- exception.smithyMetadata if PossibleCodes.contains(metadata.code)
          dateHeader  <- metadata.headers.get("Date")
          serviceTime <- parse(dateHeader)
          difference   = Duration.between(clientTime, serviceTime)
          if difference.abs.compareTo(Threshold) >= 0
        } yield difference
    }

  private def parse(dateHeader: String): Option[Instant] =
    try Some(Instant.from(DateTimeFormatter.RFC_1123_DATE_TIME.parse(dateHeader)))
    catch { case _: DateTimeException => None }

}
