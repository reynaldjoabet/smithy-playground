package smithy.scala.runtime
package protocols

import smithy.scala.runtime.codecs.*

/**
  * `smithy.protocols#rpcv2Json`: RPC v2 with JSON bodies. `@jsonName` and `@timestampFormat` are
  * ignored.
  */
final class RpcV2JsonProtocol(service: ServiceInfo, json: JsonEngine = JsonEngine.Jackson)
    extends RpcV2Protocol(
      service,
      json.codec(JsonSettings(useJsonName = false, useTimestampFormat = false)),
      "rpc-v2-json"
    ) {
  val id: String = ProtocolInfo.RpcV2Json.traitId
}
