package smithy.scala.runtime
package protocols

import smithy.scala.runtime.codecs.JsonEngine

final class RestJsonProvider extends JsonProtocolProvider {

  def factories(json: JsonEngine): Map[ProtocolInfo, ServiceInfo => ClientProtocol] = Map(
    ProtocolInfo.RestJson1 -> ((service: ServiceInfo) => new RestJson1Protocol(json))
  )

}
