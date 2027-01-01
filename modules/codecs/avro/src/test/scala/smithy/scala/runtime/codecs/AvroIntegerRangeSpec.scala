package smithy.scala.runtime.codecs

import smithy.scala.testkit.IntegerRangeContract

class AvroIntegerRangeSpec
    extends IntegerRangeContract(
      List(
        "AvroSchemaCodec" -> new AvroSchemaCodec
      )
    )
