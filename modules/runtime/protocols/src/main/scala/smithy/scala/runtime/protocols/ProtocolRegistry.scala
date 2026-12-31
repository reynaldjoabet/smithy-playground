package smithy.scala.runtime
package protocols

import smithy.scala.runtime.codecs.JsonEngine

/**
  * Immutable factories scoped to a client configuration. Each pipeline resolves its service once.
  */
final class ProtocolRegistry private (factories: Map[ProtocolInfo, ServiceInfo => ClientProtocol]) {

  def updated(protocol: ProtocolInfo)(factory: ServiceInfo => ClientProtocol): ProtocolRegistry =
    new ProtocolRegistry(factories.updated(protocol, factory))

  def resolve(service: ServiceInfo): ClientProtocol = {
    val factory = factories.getOrElse(
      service.protocol,
      throw new UnsupportedOperationException(
        s"${service.id}: the ${service.protocol.traitId} protocol isn't implemented in this runtime"
      )
    )
    val result = factory(service)
    require(
      result.id == service.protocol.traitId,
      s"${service.id}: expected ${service.protocol.traitId}, got ${result.id}"
    )
    result
  }

}

object ProtocolRegistry {

  val empty: ProtocolRegistry   = new ProtocolRegistry(Map.empty)
  val default: ProtocolRegistry = defaults(JsonEngine.Jackson)

  def defaults(json: JsonEngine): ProtocolRegistry =
    empty
      .updated(ProtocolInfo.AwsJson1_0)(new AwsJsonProtocol(_, ProtocolInfo.AwsJson1_0, json))
      .updated(ProtocolInfo.AwsJson1_1)(new AwsJsonProtocol(_, ProtocolInfo.AwsJson1_1, json))
      .updated(ProtocolInfo.RpcV2Json)(new RpcV2JsonProtocol(_, json))
      .updated(ProtocolInfo.RpcV2Cbor)(new RpcV2CborProtocol(_))
      .updated(ProtocolInfo.RestJson1)(_ => new RestJson1Protocol(json))
      .updated(ProtocolInfo.AwsQuery)(new AwsQueryProtocol(_))

}
