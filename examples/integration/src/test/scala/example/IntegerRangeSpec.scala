package example

import smithy.scala.runtime.codecs.*
import smithy.scala.testkit.IntegerRangeContract

/**
  * A number that doesn't fit the Smithy type it is read as is an error in every format. It used to
  * keep its lowest bits, so 300 was read as the byte 44.
  */
class IntegerRangeSpec extends IntegerRangeContract(IntegerRangeSpec.codecs)

object IntegerRangeSpec {

  private val jsonSettings = JsonSettings(useJsonName = false, useTimestampFormat = false)

  private val codecs: List[(String, Codec)] = List(
    "JsonCodec"          -> new JsonCodec(jsonSettings),
    "CborCodec"          -> new CborCodec,
    "AvroSchemaCodec"    -> new AvroSchemaCodec,
    "ZioBlocksJsonCodec" -> new ZioBlocksJsonCodec,
    "MessagePackCodec"   -> new MessagePackCodec
  )

}
