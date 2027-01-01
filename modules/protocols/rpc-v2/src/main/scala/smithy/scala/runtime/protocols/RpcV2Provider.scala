package smithy.scala.runtime
package protocols

import smithy.scala.runtime.codecs.JsonEngine

final class RpcV2Provider extends JsonProtocolProvider {

  def factories(json: JsonEngine): Map[ProtocolInfo, ServiceInfo => ClientProtocol] = Map(
    ProtocolInfo.RpcV2Json -> ((service: ServiceInfo) => new RpcV2JsonProtocol(service, json)),
    ProtocolInfo.RpcV2Cbor -> ((service: ServiceInfo) => new RpcV2CborProtocol(service))
  )

}
