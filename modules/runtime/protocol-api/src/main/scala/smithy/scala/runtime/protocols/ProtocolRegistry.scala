package smithy.scala.runtime
package protocols

import java.util.ServiceLoader

import scala.jdk.CollectionConverters.*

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
        s"${service.id}: ${ProtocolRegistry.missingProvider(service.protocol)}"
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

  val empty: ProtocolRegistry        = new ProtocolRegistry(Map.empty)
  lazy val default: ProtocolRegistry = discover(_.factories)

  def discover(
      factoriesOf: ProtocolProvider => Map[ProtocolInfo, ServiceInfo => ClientProtocol]
  ): ProtocolRegistry = {
    val providers = ServiceLoader.load(classOf[ProtocolProvider], getClass.getClassLoader)
    val factories = providers
      .iterator()
      .asScala
      .flatMap(factoriesOf)
      .foldLeft(
        Map.empty[ProtocolInfo, ServiceInfo => ClientProtocol]
      ) { case (acc, (protocol, factory)) =>
        require(!acc.contains(protocol), s"Duplicate protocol provider for ${protocol.traitId}")
        acc.updated(protocol, factory)
      }
    new ProtocolRegistry(factories)
  }

  /**
    * Why there is no factory for `protocol`: its module is missing, or nobody has written it.
    */
  private def missingProvider(protocol: ProtocolInfo): String =
    artifactOf(protocol) match {
      case Some(artifact) =>
        s"no provider for the ${protocol.traitId} protocol is registered; add the $artifact dependency " +
          "(a single-JAR build must also merge the META-INF/services files)"
      case None => s"the ${protocol.traitId} protocol isn't implemented in this runtime"
    }

  /**
    * The artifact that implements `protocol`, as build.sbt names it. No `case _`, so a new protocol
    * can't be forgotten here.
    */
  private def artifactOf(protocol: ProtocolInfo): Option[String] = protocol match {
    case ProtocolInfo.AwsJson1_0 | ProtocolInfo.AwsJson1_1 => Some("smithy-scala-protocol-aws-json")
    case ProtocolInfo.AwsQuery                             => Some("smithy-scala-protocol-aws-query")
    case ProtocolInfo.RestJson1                            => Some("smithy-scala-protocol-rest-json")
    case ProtocolInfo.RpcV2Json | ProtocolInfo.RpcV2Cbor   => Some("smithy-scala-protocol-rpc-v2")
    case ProtocolInfo.RestXml | ProtocolInfo.Ec2Query | ProtocolInfo.JsonRpc |
        ProtocolInfo.OAuthFormJson =>
      None
  }

}
