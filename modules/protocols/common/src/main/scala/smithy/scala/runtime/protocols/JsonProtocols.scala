package smithy.scala.runtime
package protocols

import smithy.scala.runtime.codecs.JsonEngine

/**
  * Only providers that encode JSON need to select an engine.
  */
trait JsonProtocolProvider extends ProtocolProvider {

  final def factories: Map[ProtocolInfo, ServiceInfo => ClientProtocol] = factories(
    JsonEngine.Jackson
  )

  def factories(json: JsonEngine): Map[ProtocolInfo, ServiceInfo => ClientProtocol]

}

object JsonProtocols {

  def registry(json: JsonEngine): ProtocolRegistry =
    ProtocolRegistry.discover {
      case provider: JsonProtocolProvider => provider.factories(json)
      case provider                       => provider.factories
    }

}

// Source compatibility for clients importing smithy.scala.runtime.protocols.*.
extension (registry: ProtocolRegistry.type) def defaults(json: JsonEngine): ProtocolRegistry =
  JsonProtocols.registry(json)

extension (protocol: ClientProtocol.type) def forService(
    service: ServiceInfo,
    json: JsonEngine
): ClientProtocol =
  JsonProtocols.registry(json).resolve(service)
