package smithy.scala.runtime
package fory

import java.nio.charset.StandardCharsets.UTF_8
import java.time.Instant

import smithy.scala.runtime.codecs.*

/**
  * The two engines on one shape that uses every Smithy type: both must write the same bytes, and
  * each must read the other's output (and a reformatted copy) back into the same values.
  */
class ForyVsJacksonSpec extends munit.FunSuite {

  private def sid(name: String) = ShapeId("example", name)

  private val point = Schema.aggregate(sid("Point"), ShapeType.Structure)(
    MemberDef("x", () => Prelude.Integer),
    MemberDef("label", () => Prelude.String)
  )

  private val points =
    Schema.aggregate(sid("Points"), ShapeType.List)(MemberDef("member", () => point))

  private val sparse = Schema.aggregate(sid("Sparse"), ShapeType.List, Traits(Traits.Sparse -> ""))(
    MemberDef("member", () => Prelude.String)
  )

  private val index = Schema.aggregate(sid("Index"), ShapeType.Map)(
    MemberDef("key", () => Prelude.String),
    MemberDef("value", () => points)
  )

  private val all = Schema.aggregate(sid("All"), ShapeType.Structure)(
    MemberDef("bool", () => Prelude.Boolean),
    MemberDef("byte", () => Prelude.Byte),
    MemberDef("short", () => Prelude.Short),
    MemberDef("int", () => Prelude.Integer),
    MemberDef("long", () => Prelude.Long),
    MemberDef("float", () => Prelude.Float),
    MemberDef("double", () => Prelude.Double),
    MemberDef("bigInt", () => Prelude.BigInteger),
    MemberDef("bigDec", () => Prelude.BigDecimal),
    MemberDef("text", () => Prelude.String, Traits(Traits.JsonName -> "Text")),
    MemberDef("blob", () => Prelude.Blob),
    MemberDef("epoch", () => Prelude.Timestamp),
    MemberDef("iso", () => Prelude.Timestamp, Traits(Traits.TimestampFormat -> "date-time")),
    MemberDef("http", () => Prelude.Timestamp, Traits(Traits.TimestampFormat -> "http-date")),
    MemberDef("doc", () => Prelude.Document),
    MemberDef("point", () => point),
    MemberDef("points", () => points),
    MemberDef("sparse", () => sparse),
    MemberDef("index", () => index),
    MemberDef("empty", () => points),
    MemberDef("nothing", () => Prelude.String)
  )

  private val doc = Document.DObject(
    Map(
      "n" -> Document.DNumber(BigDecimal("12.50")),
      "a" -> Document.DArray(
        List(
          Document.DString("x"),
          Document.DNull,
          Document.DBoolean(false),
          Document.DObject(Map.empty)
        )
      )
    )
  )

  private def m(name: String): Schema = all.members.find(_.memberName == name).get

  private def writePoint(writer: ShapeWriter, schema: Schema, x: Int, label: String): Unit =
    writer.writeStruct(schema) { s =>
      s.writeInteger(point.members(0), x); s.writeString(point.members(1), label)
    }

  /**
    * Every value of `All`, with the awkward ones: escapes, non-ASCII, extremes, sub-second time.
    */
  private def writeAll(writer: ShapeWriter): Unit =
    writer.writeStruct(all) { s =>
      s.writeBoolean(m("bool"), true)
      s.writeByte(m("byte"), -128)
      s.writeShort(m("short"), 32767)
      s.writeInteger(m("int"), Int.MinValue)
      s.writeLong(m("long"), Long.MaxValue)
      s.writeFloat(m("float"), 1.1f)
      s.writeDouble(m("double"), 1e-7)
      s.writeBigInteger(m("bigInt"), BigInt("123456789012345678901234567890"))
      s.writeBigDecimal(m("bigDec"), BigDecimal("1E+3"))
      s.writeString(m("text"), "quote \" slash \\ / tab \t nl \n ctl \u0001 é 日本 😀")
      s.writeBlob(m("blob"), Blob.wrap(Array[Byte](0, -1, 2, 3, 4)))
      s.writeTimestamp(m("epoch"), Instant.ofEpochSecond(1795687200L, 123000000L))
      s.writeTimestamp(m("iso"), Instant.parse("2026-11-26T10:00:00Z"))
      s.writeTimestamp(m("http"), Instant.parse("2026-11-06T10:00:00Z"))
      s.writeDocument(m("doc"), doc)
      writePoint(s, m("point"), 1, "p")
      s.writeList(m("points"), 2) { e =>
        writePoint(e, point, 2, "a"); writePoint(e, point, 3, "b")
      }
      s.writeList(m("sparse"), 3) { e =>
        e.writeString(sparse.members(0), "x"); e.writeNull(sparse.members(0));
        e.writeString(sparse.members(0), "y")
      }
      s.writeMap(m("index"), 2) { mw =>
        mw.writeEntry("first")(v =>
          v.writeList(index.members(1), 1)(e => writePoint(e, point, 4, "c"))
        )
        mw.writeEntry("second")(v => v.writeList(index.members(1), 0)(_ => ()))
      }
      s.writeList(m("empty"), 0)(_ => ())
    }

  /**
    * Reads `All` back into plain values, so two readings compare with `==`.
    */
  private def readAll(reader: ShapeReader): Map[String, Any] = {
    def readPoint(pr: ShapeReader): (Int, String) = {
      var x = 0; var label = ""
      pr.readStruct(point)((pm, v) =>
        if (pm.memberName == "x") x = v.readInteger(pm) else label = v.readString(pm)
      )
      x -> label
    }
    def readPoints(pr: ShapeReader): List[(Int, String)] = {
      val b = List.newBuilder[(Int, String)]; pr.readList(points)(e => b += readPoint(e));
      b.result()
    }
    val out = Map.newBuilder[String, Any]
    reader.readStruct(all) { (mem, v) =>
      out += mem.memberName -> (mem.memberName match {
        case "bool"                   => v.readBoolean(mem)
        case "byte"                   => v.readByte(mem)
        case "short"                  => v.readShort(mem)
        case "int"                    => v.readInteger(mem)
        case "long"                   => v.readLong(mem)
        case "float"                  => v.readFloat(mem)
        case "double"                 => v.readDouble(mem)
        case "bigInt"                 => v.readBigInteger(mem)
        case "bigDec"                 => v.readBigDecimal(mem)
        case "text"                   => v.readString(mem)
        case "blob"                   => v.readBlob(mem).unsafeBytes.toList
        case "epoch" | "iso" | "http" => v.readTimestamp(mem)
        case "doc"                    => v.readDocument(mem)
        case "point"                  => readPoint(v)
        case "points" | "empty"       => readPoints(v)
        case "sparse"                 =>
          val b = List.newBuilder[Option[String]];
          v.readList(sparse)(e =>
            b += (if (e.isNull) None else Some(e.readString(sparse.members(0))))
          );
          b.result()
        case "index" =>
          val b = Map.newBuilder[String, List[(Int, String)]];
          v.readMap(index)((k, e) => b += k -> readPoints(e)); b.result()
        case other => fail(s"unexpected member $other")
      })
    }
    out.result()
  }

  for (
    settings <- List(
                  JsonSettings(useJsonName = true, useTimestampFormat = true),
                  JsonSettings(useJsonName = false, useTimestampFormat = false)
                )
  ) {
    val jackson = new JsonCodec(settings)
    val fory    = new ForyJsonCodec(settings)
    val label   = s"jsonName=${settings.useJsonName} timestampFormat=${settings.useTimestampFormat}"

    test(s"$label: both engines write the same bytes") {
      assertEquals(
        new String(fory.serialize(writeAll), UTF_8),
        new String(jackson.serialize(writeAll), UTF_8)
      )
    }

    test(s"$label: each engine reads the other's output into the same values") {
      val fromJackson = jackson.serialize(writeAll)
      val fromFory    = fory.serialize(writeAll)
      val expected    = jackson.deserialize(fromJackson)(readAll)
      assertEquals(fory.deserialize(fromJackson)(readAll), expected)
      assertEquals(jackson.deserialize(fromFory)(readAll), expected)
      assertEquals(fory.deserialize(fromFory)(readAll), expected)
      assertEquals(expected.size, all.members.size - 1) // every member but "nothing", which wasn't written
    }

    test(s"$label: a pretty-printed copy reads the same") {
      val pretty = tools.jackson.databind.json.JsonMapper
        .builder()
        .build()
        .writerWithDefaultPrettyPrinter()
        .writeValueAsBytes(jackson.readTree(jackson.serialize(writeAll)))
      assertEquals(fory.deserialize(pretty)(readAll), jackson.deserialize(pretty)(readAll))
    }
  }

}
