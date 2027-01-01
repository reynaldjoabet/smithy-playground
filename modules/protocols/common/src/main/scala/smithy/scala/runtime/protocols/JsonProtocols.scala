package smithy.scala.runtime
package protocols

import smithy.scala.runtime.codecs.JsonEngine

/**
  * The installed protocols, with the given JSON engine in those that use JSON.
  */
object JsonProtocols {

  def registry(json: JsonEngine): ProtocolRegistry =
    ProtocolRegistry.discover {
      case provider: JsonProtocolProvider => provider.factories(json)
      case provider                       => provider.factories
    }

}
