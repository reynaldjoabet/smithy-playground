package smithy.scala.runtime
package protocols

import java.net.URI

import smithy.scala.runtime.codecs.*
import smithy.scala.runtime.http.*
import tools.jackson.databind.JsonNode

/**
  * `aws.protocols#awsJson1_0` / `awsJson1_1`: `POST /`, the operation in `X-Amz-Target`, the input
  * as the JSON body. `@jsonName` is ignored, `@timestampFormat` is honoured.
  */
final class AwsJsonProtocol(
    service: ServiceInfo,
    protocol: ProtocolInfo.AwsJson1_0.type | ProtocolInfo.AwsJson1_1.type,
    json: JsonEngine = JsonEngine.Jackson
) extends RpcProtocol(
      json.codec(JsonSettings(useJsonName = false, useTimestampFormat = true))
    ) {

  val id: String = protocol.traitId

  /**
    * The version in `Content-Type: application/x-amz-json-<version>`.
    */
  private val version: String = if (protocol == ProtocolInfo.AwsJson1_0) "1.0" else "1.1"

  def createRequest[I, O](operation: Operation[I, O], input: I, endpoint: URI): HttpRequest =
    HttpRequest(
      "POST",
      withPath(HostPrefix(operation, input, endpoint), "/"),
      Headers(
        "Content-Type" -> s"application/x-amz-json-$version",
        "X-Amz-Target" -> s"${service.id.name}.${operation.name}"
      ),
      body(operation, input)
    )

  protected def errorCode(response: HttpResponse, body: JsonNode): Option[String] =
    response.headers.get("X-Amzn-Errortype").orElse(text(body, "__type")).orElse(text(body, "code"))

}
