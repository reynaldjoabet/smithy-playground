package smithy.scala.runtime
package protocols

import java.net.URI

import smithy.scala.runtime.codecs.*
import smithy.scala.runtime.http.*
import tools.jackson.databind.JsonNode

/**
  * What the RPC protocols share: a body in one format (JSON or CBOR), and an error code to find
  * inside it.
  */
abstract class RpcProtocol(protected val codec: TreeCodec) extends ClientProtocol {

  protected def body[I, O](operation: Operation[I, O], input: I): Array[Byte] =
    codec.serialize(w => operation.writeInput(w, input))

  protected def withPath(endpoint: URI, path: String): URI = {
    val base = Option(endpoint.getRawPath).getOrElse("").stripSuffix("/")
    endpoint.resolve(base + path)
  }

  /**
    * Where this protocol puts the error code.
    */
  protected def errorCode(response: HttpResponse, body: JsonNode): Option[String]

  /**
    * A success streams straight into the output. An error is parsed twice: once as a tree, to find
    * its code, then into its shape.
    */
  def deserializeResponse[I, O](operation: Operation[I, O], response: HttpResponse): O =
    if (response.status >= 200 && response.status < 300)
      codec.deserialize(response.body)(operation.readOutput)
    else throw toError(operation, response)

  private def toError[I, O](
      operation: Operation[I, O],
      response: HttpResponse
  ): ServiceException = {
    val tree = ErrorResponses.tree(codec, response.body)
    val code = errorCode(response, tree).map(ErrorResponses.sanitize).filter(_.nonEmpty)
    ErrorResponses.toError(operation, response, code, ErrorResponses.message(tree))(t =>
      codec.deserialize(response.body)(t.read)
    )
  }

  protected def text(node: JsonNode, field: String): Option[String] =
    ErrorResponses.text(node, field)

}
