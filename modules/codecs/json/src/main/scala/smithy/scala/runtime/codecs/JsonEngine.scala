package smithy.scala.runtime
package codecs

/**
  * The engine behind the JSON protocols: makes the codec a protocol uses from that protocol's
  * settings. Jackson's [[JsonCodec]] by default; `ForyJsonCodec.engine` (module
  * `modules/codecs/fory`) writes and reads the same JSON with Apache Fory's fory-json instead. Pass
  * one to [[smithy.scala.runtime.ClientProtocol.forService]].
  */
trait JsonEngine {
  def codec(settings: JsonSettings): TreeCodec
}

object JsonEngine {
  val Jackson: JsonEngine = settings => new JsonCodec(settings)
}
