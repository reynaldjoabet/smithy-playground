package smithy.scala.runtime
package protocols

import java.net.URI

import smithy.scala.runtime.codecs.*
import smithy.scala.runtime.http.*
import tools.jackson.databind.JsonNode

/**
  * The Smithy RPC v2 protocols: `POST /service/<Service>/operation/<Operation>` with a
  * `Smithy-Protocol` header naming the format. An operation with `Unit` input sends no body and no
  * `Content-Type`. Errors name their shape in `__type`. The two differ only in the format:
  * `rpcv2Json` sends JSON, `rpcv2Cbor` CBOR.
  */
abstract class RpcV2Protocol(service: ServiceInfo, codec: TreeCodec, smithyProtocol: String)
    extends RpcProtocol(codec) {

  def createRequest[I, O](operation: Operation[I, O], input: I, endpoint: URI): HttpRequest = {
    val unitInput = operation.inputSchema.id == Prelude.Unit.id
    val base      = Headers("Smithy-Protocol" -> smithyProtocol, "Accept" -> codec.mediaType)
    HttpRequest(
      "POST",
      withPath(
        HostPrefix(operation, input, endpoint),
        s"/service/${service.id.name}/operation/${operation.name}"
      ),
      if (unitInput) base else base.set("Content-Type", codec.mediaType),
      if (unitInput) Array.emptyByteArray else body(operation, input)
    )
  }

  protected def errorCode(response: HttpResponse, body: JsonNode): Option[String] =
    text(body, "__type")

}
