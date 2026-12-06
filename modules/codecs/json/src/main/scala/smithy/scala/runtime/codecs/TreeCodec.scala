package smithy.scala.runtime
package codecs

/**
  * A codec whose bodies can also be parsed into a tree, so a protocol can look inside an error body
  * for its code before it knows which error shape to read. JSON and CBOR both parse into Jackson's
  * `JsonNode`.
  */
trait TreeCodec extends Codec {
  def readTree(bytes: Array[Byte]): tools.jackson.databind.JsonNode
}
