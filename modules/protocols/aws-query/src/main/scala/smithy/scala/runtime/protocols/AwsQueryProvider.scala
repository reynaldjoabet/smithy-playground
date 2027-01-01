package smithy.scala.runtime
package protocols

import smithy.scala.runtime.codecs.JsonEngine

final class AwsQueryProvider extends ProtocolProvider {

  def factories(json: JsonEngine): Map[ProtocolInfo, ServiceInfo => ClientProtocol] = Map(
    ProtocolInfo.AwsQuery -> ((service: ServiceInfo) => new AwsQueryProtocol(service))
  )

}
