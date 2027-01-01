package smithy.scala.runtime
package protocols

import smithy.scala.runtime.codecs.JsonEngine

final class AwsJsonProvider extends JsonProtocolProvider {

  def factories(json: JsonEngine): Map[ProtocolInfo, ServiceInfo => ClientProtocol] = Map(
    ProtocolInfo.AwsJson1_0 -> ((service: ServiceInfo) =>
      new AwsJsonProtocol(service, ProtocolInfo.AwsJson1_0, json)
    ),
    ProtocolInfo.AwsJson1_1 -> ((service: ServiceInfo) =>
      new AwsJsonProtocol(service, ProtocolInfo.AwsJson1_1, json)
    )
  )

}
