package smithy.scala.runtime
package protocols

final class AwsQueryProvider extends ProtocolProvider {

  def factories: Map[ProtocolInfo, ServiceInfo => ClientProtocol] = Map(
    ProtocolInfo.AwsQuery -> ((service: ServiceInfo) => new AwsQueryProtocol(service))
  )

}
