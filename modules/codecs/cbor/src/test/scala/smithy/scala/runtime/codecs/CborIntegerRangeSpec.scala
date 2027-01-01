package smithy.scala.runtime.codecs

import smithy.scala.testkit.IntegerRangeContract

class CborIntegerRangeSpec
    extends IntegerRangeContract(
      List(
        "CborCodec" -> new CborCodec
      )
    )
