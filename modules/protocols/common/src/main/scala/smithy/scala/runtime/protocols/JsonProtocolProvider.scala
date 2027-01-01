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
