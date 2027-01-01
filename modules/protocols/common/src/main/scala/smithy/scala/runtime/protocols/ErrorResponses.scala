package smithy.scala.runtime
package protocols

import smithy.scala.runtime.codecs.*
import smithy.scala.runtime.http.*
import tools.jackson.databind.JsonNode

/**
  * Turning an error response into an exception, which every protocol does the same way once it has
  * found the error code: look the code up, fall back to the one error bound to the status, read the
  * error, attach metadata.
  */
private[runtime] object ErrorResponses {

  /**
    * The bare shape name in a code. Codes may carry the namespace (`aws.protocoltests#FooError`),
    * and awsJson and restJson1 codes may carry extra data after `:`
    * (`FooError:http://internal.amazon.com/...`).
    */
  def sanitize(raw: String): String = {
    val noData = raw.takeWhile(_ != ':')
    noData.substring(noData.lastIndexOf('#') + 1).trim
  }

  def requestId(response: HttpResponse): Option[String] =
    response.headers.get("x-amzn-RequestId").orElse(response.headers.get("x-amz-request-id"))

  /**
    * @param code
    *   the sanitized error code, if the response carried one
    * @param message
    *   the `message` / `Message` field of the body, for errors the operation doesn't model
    * @param readError
    *   reads a modelled error from the response
    * @param lookup
    *   finds the error for a code; protocols with codes of their own (awsQuery's `@awsQueryError`)
    *   add them
    * @param requestId
    *   the request id, when the protocol carries it in the body rather than a header
    */
  def toError[I, O](
      operation: Operation[I, O],
      response: HttpResponse,
      code: Option[String],
      message: => String,
      lookup: Option[String => Option[ErrorType]] = None,
      requestId: Option[String] = None
  )(readError: ErrorType => ServiceException): ServiceException = {
    val find  = lookup.getOrElse((c: String) => operation.errors.find(c))
    val found = code
      .flatMap(find)
      .orElse(if (code.isEmpty) operation.errors.findByStatus(response.status) else None)
    val error = found match {
      case Some(t) => readError(t)
      case None    =>
        new UnknownServiceException(
          code.getOrElse(s"Http${response.status}"),
          message,
          response.status
        )
    }
    // The code as the service sent it, which retry rules match on; the shape's name when there was none.
    val reported = code.orElse(found.map(_.schema.id.name)).getOrElse(s"Http${response.status}")
    error.attach(
      ErrorMetadata(
        reported,
        response.status,
        requestId.orElse(ErrorResponses.requestId(response)),
        response.headers
      )
    )
    error
  }

  /**
    * The message an unmodelled error carries, from a tree body.
    */
  def message(tree: JsonNode): String =
    Seq("message", "Message").map(tree.path).find(_.isString).map(_.stringValue).getOrElse("")

  def text(node: JsonNode, field: String): Option[String] =
    Option(node.get(field)).filter(_.isString).map(_.stringValue)

  /**
    * Parses an error body for its code, or an empty tree when it isn't in the protocol's format: a
    * proxy or load balancer in front of the service can answer `502` with HTML. The error is still
    * reported (and retried) by its status, rather than failing the call with a
    * [[SerializationException]] that the retry loop doesn't see.
    */
  def tree(codec: TreeCodec, body: Array[Byte]): JsonNode =
    try codec.readTree(body)
    catch {
      case _: SerializationException =>
        tools.jackson.databind.node.JsonNodeFactory.instance.objectNode()
    }

}
