package smithy.scala.runtime
package protocols

import java.util.ServiceLoader

import scala.jdk.CollectionConverters.*

import smithy.scala.runtime.codecs.JsonEngine

/**
  * One service entry per protocol artifact. Override a factory explicitly with updated.
  */
trait ProtocolProvider {
  def factories(json: JsonEngine): Map[ProtocolInfo, ServiceInfo => ClientProtocol]
}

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

  val empty: ProtocolRegistry        = new ProtocolRegistry(Map.empty)
  lazy val default: ProtocolRegistry = defaults(JsonEngine.Jackson)

  def defaults(json: JsonEngine): ProtocolRegistry = {
    val providers = ServiceLoader.load(classOf[ProtocolProvider], getClass.getClassLoader)
    val factories = providers
      .iterator()
      .asScala
      .flatMap(_.factories(json))
      .foldLeft(
        Map.empty[ProtocolInfo, ServiceInfo => ClientProtocol]
      ) { case (acc, (protocol, factory)) =>
        require(!acc.contains(protocol), s"Duplicate protocol provider for ${protocol.traitId}")
        acc.updated(protocol, factory)
      }
    new ProtocolRegistry(factories)
  }

}
