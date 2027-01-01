package smithy.scala.runtime
package protocols

import smithy.scala.runtime.codecs.JsonEngine

/**
  * One service entry per protocol artifact. Override a factory explicitly with updated.
  */
trait ProtocolProvider {
  def factories(json: JsonEngine): Map[ProtocolInfo, ServiceInfo => ClientProtocol]
}
