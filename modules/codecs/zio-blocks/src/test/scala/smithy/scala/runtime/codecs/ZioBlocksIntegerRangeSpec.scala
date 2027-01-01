package smithy.scala.runtime.codecs

import smithy.scala.testkit.IntegerRangeContract

class ZioBlocksIntegerRangeSpec
    extends IntegerRangeContract(
      List(
        "ZioBlocksJsonCodec" -> new ZioBlocksJsonCodec,
        "MessagePackCodec"   -> new MessagePackCodec
      )
    )
