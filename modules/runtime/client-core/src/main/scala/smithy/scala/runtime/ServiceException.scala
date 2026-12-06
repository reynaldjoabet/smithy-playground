package smithy.scala.runtime

import smithy.scala.runtime.http.Headers

/**
  * Details of a modelled error a response turned into, filled in by the protocol.
  */
final case class ErrorMetadata(
    code: String,
    statusCode: Int,
    requestId: Option[String],
    headers: Headers
)

/**
  * The base class of every generated error. Accessors are prefixed `smithy` so they can't clash
  * with an error's own members (AWS errors often have `Code` or `ErrorCode` members).
  */
abstract class ServiceException(
    val smithyShapeId: ShapeId,
    message: String,
    val smithyFault: String
) extends RuntimeException(if (message eq null) smithyShapeId.name else message) {

  @volatile private var metadata: Option[ErrorMetadata] = None
  def smithyMetadata: Option[ErrorMetadata]             = metadata
  private[runtime] def attach(m: ErrorMetadata): Unit   = metadata = Some(m)

  /**
    * True when the model marks the error `@retryable`.
    */
  def smithyRetryable: Boolean  = false
  def smithyThrottling: Boolean = false

}

/**
  * An error code the operation doesn't model.
  */
final class UnknownServiceException(val code: String, message: String, statusCode: Int)
    extends ServiceException(
      ShapeId("", code),
      s"$code (HTTP $statusCode): $message",
      if (statusCode >= 500) "server" else "client"
    )
