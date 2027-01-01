package example

import smithy.scala.runtime.*
import smithy.scala.runtime.codecs.*

/**
  * A number that doesn't fit the Smithy type it is read as is an error in every format. It used to
  * keep its lowest bits, so 300 was read as the byte 44.
  */
class IntegerRangeSpec extends munit.FunSuite {

  private val jsonSettings = JsonSettings(useJsonName = false, useTimestampFormat = false)

  private val codecs: List[(String, Codec)] = List(
    "JsonCodec"          -> new JsonCodec(jsonSettings),
    "CborCodec"          -> new CborCodec,
    "AvroSchemaCodec"    -> new AvroSchemaCodec,
    "ZioBlocksJsonCodec" -> new ZioBlocksJsonCodec,
    "MessagePackCodec"   -> new MessagePackCodec
  )

  private def holderOf(target: Schema): Schema =
    Schema.aggregate(ShapeId("test", "Holder"), ShapeType.Structure)(MemberDef("n", () => target))

  private val longHolder    = holderOf(Prelude.Long)
  private val integerHolder = holderOf(Prelude.Integer)

  private def integerBody(codec: Codec, value: Int): Array[Byte] =
    codec.serialize(
      _.writeStruct(integerHolder)(_.writeInteger(integerHolder.members(0), value))
    )

  private def readMember[A](codec: Codec, body: Array[Byte], target: Schema)(
      read: (ShapeReader, Schema) => A
  ): Option[A] =
    codec.deserialize(body) { reader =>
      var found = Option.empty[A]
      reader.readStruct(holderOf(target))((member, memberReader) =>
        found = Some(read(memberReader, member))
      )
      found
    }

  codecs.foreach { (name, codec) =>
    test(s"$name: a byte is read from -128 to 127 and refused outside") {
      List(-128, 127).foreach(value =>
        assertEquals(
          readMember(codec, integerBody(codec, value), Prelude.Byte)(_.readByte(_)),
          Some(value.toByte)
        )
      )
      List(-129, 128, 300).foreach { value =>
        val error = intercept[SerializationException](
          readMember(codec, integerBody(codec, value), Prelude.Byte)(_.readByte(_))
        )
        assertEquals(error.getMessage, s"Expected a byte for test#Holder$$n, got $value")
      }
    }

    test(s"$name: a short is read from -32768 to 32767 and refused outside") {
      List(-32768, 32767).foreach(value =>
        assertEquals(
          readMember(codec, integerBody(codec, value), Prelude.Short)(_.readShort(_)),
          Some(value.toShort)
        )
      )
      List(-32769, 32768, 70000).foreach { value =>
        val error = intercept[SerializationException](
          readMember(codec, integerBody(codec, value), Prelude.Short)(_.readShort(_))
        )
        assertEquals(error.getMessage, s"Expected a short for test#Holder$$n, got $value")
      }
    }
  }

  codecs.foreach { (name, codec) =>
    test(s"$name: a long that doesn't fit an integer is refused") {
      val body = codec.serialize(
        _.writeStruct(longHolder)(_.writeLong(longHolder.members(0), Int.MaxValue + 1L))
      )
      intercept[SerializationException](
        readMember(codec, body, Prelude.Integer)(_.readInteger(_))
      )
    }
  }

}
