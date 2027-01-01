package example

import java.nio.charset.StandardCharsets.UTF_8

import smithy.scala.runtime.*
import smithy.scala.runtime.codecs.*

/**
  * The two derivations side by side on the same generated types: `example.*` uses Hearth (the
  * generator's default), `example.mirror.*` was generated with `--derivation=mirror`. Both must
  * write the same JSON and read each other's.
  */
class ParitySpec extends munit.FunSuite {

  private val json = new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = false))

  private def write[A](value: A)(using c: SchemaCodec[A]): String =
    new String(json.serialize(w => c.write(w, c.schema, value)), UTF_8)

  private def read[A](text: String)(using c: SchemaCodec[A]): A =
    json.deserialize(text.getBytes(UTF_8))(r => c.read(r, c.schema))

  List[Codec](json, new CborCodec, new AvroSchemaCodec).foreach { format =>
    test(s"${format.mediaType} exchanges sparse structures and union cases across derivations") {
      import example.mirror.weather as m
      import example.weather as h

      def exchange[A: SchemaCodec, B: SchemaCodec](value: A): B = {
        val writer = summon[SchemaCodec[A]]
        val reader = summon[SchemaCodec[B]]
        val bytes  = format.serialize(w => writer.write(w, writer.schema, value))
        format.deserialize(bytes)(r => reader.read(r, reader.schema))
      }

      val date   = Some(java.time.Instant.ofEpochSecond(1795687200))
      val hearth =
        h.GetForecastOutput(Some(List(Some(h.Day(date, Some("été"))), None)), None, h.Kind.Rain(3))
      val mirror =
        m.GetForecastOutput(Some(List(Some(m.Day(date, Some("été"))), None)), None, m.Kind.Rain(3))
      assertEquals(exchange[h.GetForecastOutput, m.GetForecastOutput](hearth), mirror)
      assertEquals(exchange[m.GetForecastOutput, h.GetForecastOutput](mirror), hearth)
    }
  }

  test("DynamoDB: a recursive AttributeValue item") {
    import example.mirror.dynamodb as m
    import example.dynamodb as h
    val mirror = m.PutItemInput(
      "t",
      Map(
        "pk"   -> m.AttributeValue.S("a"),
        "tags" -> m.AttributeValue.L(List(m.AttributeValue.N("1"), m.AttributeValue.NULL(true))),
        "meta" -> m.AttributeValue.M(
          Map("ok" -> m.AttributeValue.BOOL(true), "b" -> m.AttributeValue.B(Blob.fromUtf8("hi")))
        )
      )
    )
    val hearth = h.PutItemInput(
      "t",
      Map(
        "pk"   -> h.AttributeValue.S("a"),
        "tags" -> h.AttributeValue.L(List(h.AttributeValue.N("1"), h.AttributeValue.NULL(true))),
        "meta" -> h.AttributeValue.M(
          Map("ok" -> h.AttributeValue.BOOL(true), "b" -> h.AttributeValue.B(Blob.fromUtf8("hi")))
        )
      )
    )
    assertEquals(write(hearth), write(mirror))
    assertEquals(read[h.PutItemInput](write(mirror)), hearth)
    assertEquals(read[m.PutItemInput](write(hearth)), mirror)
  }

  test("DynamoDB: unknown union members and missing required members") {
    import example.mirror.dynamodb as m
    import example.dynamodb as h
    val input = """{"Item":{"x":{"NEW":1}}}"""
    assertEquals(
      read[h.GetItemOutput](input).item.flatMap(_.get("x")),
      Some(h.AttributeValue.UnknownMember("NEW"))
    )
    assertEquals(
      read[m.GetItemOutput](input).item.flatMap(_.get("x")),
      Some(m.AttributeValue.UnknownMember("NEW"))
    )
    val missing = """{"IndexName":"i","KeySchema":[]}"""
    val hErr    = intercept[SerializationException](read[h.GlobalSecondaryIndex](missing)).getMessage
    val mErr    = intercept[SerializationException](read[m.GlobalSecondaryIndex](missing)).getMessage
    assertEquals(hErr, mErr)
  }

  test("Weather: defaults, sparse lists, Unit union members, timestamps") {
    import example.mirror.weather as m
    import example.weather as h
    assertEquals(write(h.GetForecastInput("Oslo")), write(m.GetForecastInput("Oslo")))
    val output =
      """{"days":[{"date":1795687200,"copy":"c"},null],"type":{"sunny":{}},"next":null}"""
    assertEquals(write(read[h.GetForecastOutput](output)), write(read[m.GetForecastOutput](output)))
    assertEquals(read[h.GetForecastOutput]("{}").`type`, h.Kind.UnknownMember(""))
    assertEquals(h.Units.knownValues.map(_.value), m.Units.knownValues.map(_.value))
    assertEquals(read[h.GetForecastInput]("""{"city":"Oslo"}""").units, None)
    assertEquals(
      write(
        h.GetForecastInput("Oslo", units = Some(h.Units.IMPERIAL), detail = Some(h.Detail.HIGH))
      ),
      write(
        m.GetForecastInput("Oslo", units = Some(m.Units.IMPERIAL), detail = Some(m.Detail.HIGH))
      )
    )
  }

}
