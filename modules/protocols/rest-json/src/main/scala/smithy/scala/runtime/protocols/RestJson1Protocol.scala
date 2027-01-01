package smithy.scala.runtime
package protocols

import smithy.scala.runtime.codecs.*
import smithy.scala.runtime.http.*
import tools.jackson.databind.JsonNode

/**
  * `aws.protocols#restJson1`: the HTTP binding protocol with JSON bodies. Each operation's `@http`
  * trait gives the method, the URI pattern and the success code; the input's members go where their
  * binding traits say (see [[HttpBindingProtocol]]), and the rest form a JSON object body.
  * `@jsonName` and `@timestampFormat` apply. Errors carry their code in the `X-Amzn-Errortype`
  * header, or in the body's `code` or `__type` field.
  */
final class RestJson1Protocol(json: JsonEngine = JsonEngine.Jackson)
    extends HttpBindingProtocol(
      json.codec(JsonSettings(useJsonName = true, useTimestampFormat = true))
    ) {

  val id: String = ProtocolInfo.RestJson1.traitId

  protected def errorCode(response: HttpResponse, body: JsonNode): Option[String] =
    response.headers
      .get("X-Amzn-Errortype")
      .orElse(ErrorResponses.text(body, "code"))
      .orElse(ErrorResponses.text(body, "__type"))

}
