package smithy.scala.runtime.codecs

import smithy.scala.testkit.IntegerRangeContract

class JsonIntegerRangeSpec
    extends IntegerRangeContract(
      List(
        "JsonCodec" -> new JsonCodec(
          JsonSettings(useJsonName = false, useTimestampFormat = false)
        )
      )
    )
