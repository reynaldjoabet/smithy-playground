package smithy.scala.runtime
package codecs

import java.nio.charset.StandardCharsets.UTF_8
import java.time.Instant

class JsonCodecSpec extends munit.FunSuite {

  private val id = ShapeId("example", "Item")

  private val schema = Schema.aggregate(id, ShapeType.Structure)(
    MemberDef("Name", () => Prelude.String, Traits(Traits.JsonName -> "name")),
    MemberDef("At", () => Prelude.Timestamp, Traits(Traits.TimestampFormat -> "date-time")),
    MemberDef("Ratio", () => Prelude.Double),
    MemberDef("Data", () => Prelude.Blob)
  )

  private def write(codec: JsonCodec): String =
    new String(
      codec.serialize { w =>
        w.writeStruct(schema) { s =>
          s.writeString(schema.members(0), "a")
          s.writeTimestamp(schema.members(1), Instant.parse("2026-11-26T10:00:00.5Z"))
          s.writeDouble(schema.members(2), Double.NaN)
          s.writeBlob(schema.members(3), Blob.fromUtf8("hi"))
        }
      },
      UTF_8
    )

  test("awsJson settings: member names, @timestampFormat honoured") {
    assertEquals(
      write(new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = true))),
      """{"Name":"a","At":"2026-11-26T10:00:00.500Z","Ratio":"NaN","Data":"aGk="}"""
    )
  }

  test("restJson-style settings: @jsonName honoured; rpcv2Json: epoch seconds") {
    assertEquals(
      write(new JsonCodec(JsonSettings(useJsonName = true, useTimestampFormat = false))),
      """{"name":"a","At":1795687200.5,"Ratio":"NaN","Data":"aGk="}"""
    )
  }

  test("reading skips unknown fields and reports them") {
    val codec   = new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = true))
    var seen    = Map.empty[String, String]
    var unknown = List.empty[String]
    codec.deserialize("""{"Name":"x","Extra":1,"__type":"t","At":1.25}""".getBytes(UTF_8)) { r =>
      r.readStruct(schema, n => unknown = n :: unknown) { (m, mr) =>
        if (m.memberName == "Name") seen += "Name"       -> mr.readString(m)
        else seen                        += m.memberName -> mr.readTimestamp(m).toString
      }
    }
    assertEquals(seen, Map("Name" -> "x", "At" -> "1970-01-01T00:00:01.250Z"))
    assertEquals(unknown, List("Extra"))
  }

  // The reader streams: these pin down what it does with values the codec skips or doesn't expect.

  private val rpc = new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = false))

  private def readName(json: String): Option[String] =
    rpc.deserialize(json.getBytes(UTF_8)) { r =>
      var name = Option.empty[String]
      r.readStruct(schema) { (m, mr) =>
        if (m.memberName == "Name" && !mr.isNull) name = Some(mr.readString(m))
      }
      name
    }

  test("reading skips unknown objects and arrays at any depth, before and after known members") {
    assertEquals(
      readName("""{"Extra":{"a":[1,{"b":[2,3]}],"c":{}},"Name":"x","More":[[],{"d":null}]}"""),
      Some("x")
    )
  }

  test("reading skips a member the codec only checks for null, and members it doesn't read") {
    assertEquals(readName("""{"Name":null,"Ratio":1.5,"Data":"aGk="}"""), None)
  }

  test("an empty body reads as an empty object") {
    assertEquals(readName(""), None)
  }

  test("a value of the wrong type names the member and what it got") {
    val e = intercept[SerializationException](readName("""{"Name":12}"""))
    assertEquals(e.getMessage, "Expected a string for example#Item$Name, got NUMBER")
  }

  test("invalid JSON is a SerializationException, wherever it breaks") {
    val e = intercept[SerializationException](readName("""{"Extra":[1,2""""))
    assert(e.getMessage.startsWith("Invalid JSON body"), e.getMessage)
  }

  test("an integer too large for its type is an error, not a truncated value") {
    val count = Schema.aggregate(ShapeId("example", "Count"), ShapeType.Structure)(
      MemberDef("N", () => Prelude.Integer)
    )
    val e = intercept[SerializationException](
      rpc.deserialize("""{"N":2147483648}""".getBytes(UTF_8))(
        _.readStruct(count)((m, mr) => mr.readInteger(m): Unit)
      )
    )
    assert(
      e.getMessage.startsWith("Invalid JSON body") && e.getMessage.contains("out of range"),
      e.getMessage
    )
  }

  test("lists and maps read every element, including skipped nulls") {
    val list = Schema.aggregate(ShapeId("example", "Names"), ShapeType.List)(
      MemberDef("member", () => Prelude.String)
    )
    val out = rpc.deserialize("""[ "a", null, "b" ]""".getBytes(UTF_8)) { r =>
      val b = List.newBuilder[String]
      r.readList(list)(er => if (!er.isNull) b += er.readString(list.members(0)))
      b.result()
    }
    assertEquals(out, List("a", "b"))
  }

  test("documents read whole, nested") {
    val doc = rpc.deserialize("""{"a":[1,"x",true,null,{"b":2.5}]}""".getBytes(UTF_8))(
      _.readDocument(Prelude.Document)
    )
    assertEquals(
      doc,
      Document.DObject(
        Map(
          "a" -> Document.DArray(
            List(
              Document.DNumber(1),
              Document.DString("x"),
              Document.DBoolean(true),
              Document.DNull,
              Document.DObject(Map("b" -> Document.DNumber(2.5)))
            )
          )
        )
      )
    )
  }

  test(
    "timestamps: whole seconds are written as integers, and read back from integers or decimals"
  ) {
    val at    = schema.members(1)
    val whole = new String(
      rpc.serialize(
        _.writeStruct(schema)(_.writeTimestamp(at, Instant.ofEpochSecond(1795687200L)))
      ),
      UTF_8
    )
    assertEquals(whole, """{"At":1795687200}""")
    def read(json: String) = rpc.deserialize(json.getBytes(UTF_8)) { r =>
      var t = Instant.EPOCH; r.readStruct(schema)((m, mr) => t = mr.readTimestamp(m)); t
    }
    assertEquals(read("""{"At":1795687200}"""), Instant.ofEpochSecond(1795687200L))
    assertEquals(read("""{"At":1795687200.25}"""), Instant.ofEpochSecond(1795687200L, 250000000L))
  }

  test("blobs round-trip as padded base64, and bad base64 is a SerializationException") {
    val data = schema.members(3)
    val json = new String(
      rpc.serialize(_.writeStruct(schema)(_.writeBlob(data, Blob.fromUtf8("hello")))),
      UTF_8
    )
    assertEquals(json, """{"Data":"aGVsbG8="}""")
    def read(json: String) = rpc.deserialize(json.getBytes(UTF_8)) { r =>
      var b = Blob.empty; r.readStruct(schema)((m, mr) => b = mr.readBlob(m)); b
    }
    assertEquals(read(json).asUtf8String, "hello")
    assertEquals(
      intercept[SerializationException](read("""{"Data":"%%%"}""")).getMessage,
      "Invalid base64 for example#Item$Data"
    )
  }

}
