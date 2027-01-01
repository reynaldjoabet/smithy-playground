package smithy.scala.runtime
package protocols

/**
  * One service entry per protocol artifact. Override a factory explicitly with updated.
  */
trait ProtocolProvider {
  def factories: Map[ProtocolInfo, ServiceInfo => ClientProtocol]
}
