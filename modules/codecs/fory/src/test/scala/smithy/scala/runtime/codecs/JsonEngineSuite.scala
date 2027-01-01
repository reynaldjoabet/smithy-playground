package smithy.scala.runtime
package codecs

import java.nio.charset.StandardCharsets.UTF_8
import java.time.Instant

/**
  * The JSON codec's behaviour, written once and run against each engine: [[JacksonEngineSpec]] and
  * [[ForyEngineSpec]] must pass the same assertions, so a difference between Jackson and fory-json
  * fails a test. The cases are `JsonCodecSpec`'s, plus the ones fory-json's reader needs pinned
  * down (it has no current token, so skipping, nulls, empty containers and whitespace all go
  * through code JsonCodec doesn't have).
  */
abstract class JsonEngineSuite(engine: JsonEngine) extends munit.FunSuite {

  private val id = ShapeId("example", "Item")

  private val schema = Schema.aggregate(id, ShapeType.Structure)(
    MemberDef("Name", () => Prelude.String, Traits(Traits.JsonName -> "name")),
    MemberDef("At", () => Prelude.Timestamp, Traits(Traits.TimestampFormat -> "date-time")),
    MemberDef("Ratio", () => Prelude.Double),
    MemberDef("Data", () => Prelude.Blob)
  )

  private def codec(useJsonName: Boolean, useTimestampFormat: Boolean): TreeCodec =
    engine.codec(JsonSettings(useJsonName, useTimestampFormat))

  private def write(c: Codec): String =
    new String(
      c.serialize { w =>
        w.writeStruct(schema) { s =>
          s.writeString(schema.members(0), "a")
          s.writeTimestamp(schema.members(1), Instant.parse("2026-11-26T10:00:00.5Z"))
          s.writeDouble(schema.members(2), Double.NaN)
          s.writeBlob(schema.members(3), Blob.fromUtf8("hi"))
        }
      },
      UTF_8
    )

  test("a number outside a byte's or a short's range is refused, not cut off") {
    val c = codec(useJsonName = false, useTimestampFormat = false)
    assertEquals(c.deserialize("-128".getBytes(UTF_8))(_.readByte(Prelude.Byte)), (-128).toByte)
    assertEquals(c.deserialize("32767".getBytes(UTF_8))(_.readShort(Prelude.Short)), 32767.toShort)
    intercept[SerializationException](
      c.deserialize("300".getBytes(UTF_8))(_.readByte(Prelude.Byte))
    ): Unit
    intercept[SerializationException](
      c.deserialize("70000".getBytes(UTF_8))(_.readShort(Prelude.Short))
    )
  }

  test("awsJson settings: member names, @timestampFormat honoured") {
    assertEquals(
      write(codec(useJsonName = false, useTimestampFormat = true)),
      """{"Name":"a","At":"2026-11-26T10:00:00.500Z","Ratio":"NaN","Data":"aGk="}"""
    )
  }

  test("restJson-style settings: @jsonName honoured; rpcv2Json: epoch seconds") {
    assertEquals(
      write(codec(useJsonName = true, useTimestampFormat = false)),
      """{"name":"a","At":1795687200.5,"Ratio":"NaN","Data":"aGk="}"""
    )
  }

  test("reading skips unknown fields and reports them, and ignores __type") {
    val c       = codec(useJsonName = false, useTimestampFormat = true)
    var seen    = Map.empty[String, String]
    var unknown = List.empty[String]
    c.deserialize("""{"Name":"x","Extra":1,"__type":"t","At":1.25}""".getBytes(UTF_8)) { r =>
      r.readStruct(schema, n => unknown = n :: unknown) { (m, mr) =>
        if (m.memberName == "Name") seen += "Name"       -> mr.readString(m)
        else seen                        += m.memberName -> mr.readTimestamp(m).toString
      }
    }
    assertEquals(seen, Map("Name" -> "x", "At" -> "1970-01-01T00:00:01.250Z"))
    assertEquals(unknown, List("Extra"))
  }

  private val rpc = codec(useJsonName = false, useTimestampFormat = false)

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

  test("whitespace anywhere between tokens, and empty objects with space inside") {
    assertEquals(
      readName(" {\n  \"Extra\" : { } ,\r\n\t\"Name\"\t:\t\"x\" , \"More\" : [ ] \n} "),
      Some("x")
    )
    assertEquals(readName("{ }"), None)
  }

  test("a body the caller doesn't read is skipped whole, and isn't trailing content") {
    assertEquals(
      rpc.deserialize("""{"a":[1,{"b":2}]} """.getBytes(UTF_8))(_ => "ignored"),
      "ignored"
    )
    assertEquals(rpc.deserialize("""{"a":1}""".getBytes(UTF_8))(_.isNull), false)
  }

  test("an empty body reads as an empty object") {
    assertEquals(readName(""), None)
  }

  test("a value of the wrong type names the member and what it got") {
    val e = intercept[SerializationException](readName("""{"Name":12}"""))
    assertEquals(e.getMessage, "Expected a string for example#Item$Name, got NUMBER")
  }

  test("invalid JSON is a SerializationException, wherever it breaks") {
    for (
      bad <- List(
               """{"Extra":[1,2""",
               """{"Name" "x"}""",
               """{"Name":"x"} trailing""",
               """{"Name":"x",}"""
             )
    )
      try { val got = readName(bad); fail(s"accepted $bad as $got") }
      catch {
        case e: SerializationException => assert(e.getMessage.startsWith("Invalid JSON body"), bad)
      }
  }

  test(
    "an integer too large for its type, or with a fraction, is an error, not a truncated value"
  ) {
    val count = Schema.aggregate(ShapeId("example", "Count"), ShapeType.Structure)(
      MemberDef("N", () => Prelude.Integer)
    )
    def readN(json: String) =
      rpc.deserialize(json.getBytes(UTF_8))(_.readStruct(count)((m, mr) => mr.readInteger(m): Unit))
    for (bad <- List("""{"N":2147483648}""", """{"N":1.5}"""))
      assert(intercept[SerializationException](readN(bad)).getMessage.nonEmpty, bad)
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
    val map = Schema.aggregate(ShapeId("example", "Counts"), ShapeType.Map)(
      MemberDef("key", () => Prelude.String),
      MemberDef("value", () => Prelude.Integer)
    )
    val counts =
      rpc.deserialize("""{"a":1,"skip":null,"b":{"nested":[1]},"c":3}""".getBytes(UTF_8)) { r =>
        val b = Map.newBuilder[String, Int]
        r.readMap(map)((k, vr) =>
          if (!vr.isNull && k != "b") b += k -> vr.readInteger(map.members(1))
        )
        b.result()
      }
    assertEquals(counts, Map("a" -> 1, "c" -> 3))
  }

  test("documents read whole, nested") {
    val doc = rpc.deserialize(
      """{"a":[1,"x",true,null,{"b":2.5}],"e":{},"f":[]}""".getBytes(UTF_8)
    )(_.readDocument(Prelude.Document))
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
          ),
          "e" -> Document.DObject(Map.empty),
          "f" -> Document.DArray(Nil)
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

  test("non-finite doubles are written as strings and read back") {
    val ratio                                  = schema.members(2)
    def roundTrip(d: Double): (String, Double) = {
      val json = new String(rpc.serialize(_.writeStruct(schema)(_.writeDouble(ratio, d))), UTF_8)
      json -> rpc.deserialize(json.getBytes(UTF_8)) { r =>
        var v = 0.0; r.readStruct(schema)((m, mr) => v = mr.readDouble(m)); v
      }
    }
    assertEquals(
      roundTrip(Double.PositiveInfinity),
      ("""{"Ratio":"Infinity"}""", Double.PositiveInfinity)
    )
    assertEquals(
      roundTrip(Double.NegativeInfinity),
      ("""{"Ratio":"-Infinity"}""", Double.NegativeInfinity)
    )
    assert(roundTrip(Double.NaN)._2.isNaN)
  }

}

class JacksonEngineSpec extends JsonEngineSuite(JsonEngine.Jackson)

class ForyEngineSpec extends JsonEngineSuite(ForyJsonCodec.engine)
