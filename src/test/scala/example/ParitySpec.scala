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

  test("DynamoDB: a recursive AttributeValue item") {
    import example.mirror.dynamodb as m
    import example.dynamodb as h
    val mirror = m.PutItemInput(
      m.TableArn("t"),
      Map(
        "pk"   -> m.AttributeValue.S(m.StringAttributeValue("a")),
        "tags" -> m.AttributeValue.L(
          List(
            m.AttributeValue.N(m.NumberAttributeValue("1")),
            m.AttributeValue.NULL(m.NullAttributeValue(true))
          )
        ),
        "meta" -> m.AttributeValue.M(
          Map(
            "ok" -> m.AttributeValue.BOOL(m.BooleanAttributeValue(true)),
            "b"  -> m.AttributeValue.B(m.BinaryAttributeValue(Blob.fromUtf8("hi")))
          )
        )
      )
    )
    val hearth = h.PutItemInput(
      h.TableArn("t"),
      Map(
        "pk"   -> h.AttributeValue.S(h.StringAttributeValue("a")),
        "tags" -> h.AttributeValue.L(
          List(
            h.AttributeValue.N(h.NumberAttributeValue("1")),
            h.AttributeValue.NULL(h.NullAttributeValue(true))
          )
        ),
        "meta" -> h.AttributeValue.M(
          Map(
            "ok" -> h.AttributeValue.BOOL(h.BooleanAttributeValue(true)),
            "b"  -> h.AttributeValue.B(h.BinaryAttributeValue(Blob.fromUtf8("hi")))
          )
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
    assertEquals(
      write(h.GetForecastInput(h.CityName("Oslo"))),
      write(m.GetForecastInput(m.CityName("Oslo")))
    )
    val output =
      """{"days":[{"date":1795687200,"copy":"c"},null],"type":{"sunny":{}},"next":null}"""
    assertEquals(write(read[h.GetForecastOutput](output)), write(read[m.GetForecastOutput](output)))
    assertEquals(read[h.GetForecastOutput]("{}").`type`, h.Kind.UnknownMember(""))
    assertEquals(h.Units.knownValues.map(_.value), m.Units.knownValues.map(_.value))
    assertEquals(read[h.GetForecastInput]("""{"city":"Oslo"}""").units, None)
    assertEquals(
      write(
        h.GetForecastInput(
          h.CityName("Oslo"),
          units = Some(h.Units.IMPERIAL),
          detail = Some(h.Detail.HIGH)
        )
      ),
      write(
        m.GetForecastInput(
          m.CityName("Oslo"),
          units = Some(m.Units.IMPERIAL),
          detail = Some(m.Detail.HIGH)
        )
      )
    )
  }

}
