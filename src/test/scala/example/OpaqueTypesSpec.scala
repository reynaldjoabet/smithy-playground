package example

import java.nio.charset.StandardCharsets.UTF_8

import scala.compiletime.testing.typeChecks

import smithy.scala.runtime.*
import smithy.scala.runtime.codecs.*

/**
  * Named simple shapes are opaque types by default: `example.weather` (Hearth) and
  * `example.mirror.weather` (Mirror). `example.plain.weather` was generated with
  * `--no-opaque-types`. The opaque types must keep the plain client's wire format and stop a
  * `String` from going where a `CityName` belongs.
  */
class OpaqueTypesSpec extends munit.FunSuite {

  private val json = new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = false))

  private def write[A](value: A)(using c: SchemaCodec[A]): String =
    new String(json.serialize(w => c.write(w, c.schema, value)), UTF_8)

  private def read[A](text: String)(using c: SchemaCodec[A]): A =
    json.deserialize(text.getBytes(UTF_8))(r => c.read(r, c.schema))

  test("the opaque types are checked at compile time") {
    assert(typeChecks("""example.weather.GetForecastInput(example.weather.CityName("Oslo"))"""))
    assert(!typeChecks("""example.weather.GetForecastInput("Oslo")"""))
    assert(
      !typeChecks(
        """example.weather.GetForecastInput(example.weather.CityName("Oslo"),
             token = Some(example.weather.CityName("x")))"""
      )
    )
    // The copy generated with --no-opaque-types takes a String.
    assert(typeChecks("""example.plain.weather.GetForecastInput("Oslo")"""))
  }

  test("the same JSON as the plain client, with both derivations") {
    import example.mirror.weather as m
    import example.plain.weather as p
    import example.weather as h
    val plain  = p.GetForecastInput("Oslo", size = Some(3), token = Some("t-1"))
    val hearth = h.GetForecastInput(
      h.CityName("Oslo"),
      size = Some(h.PageSize(3)),
      token = Some(h.PageToken("t-1"))
    )
    val mirror = m.GetForecastInput(
      m.CityName("Oslo"),
      size = Some(m.PageSize(3)),
      token = Some(m.PageToken("t-1"))
    )
    assertEquals(write(hearth), write(plain))
    assertEquals(write(mirror), write(plain))
    assertEquals(read[h.GetForecastInput](write(plain)), hearth)
    assertEquals(read[m.GetForecastInput](write(plain)), mirror)
  }

  test("the value inside, and equality") {
    import example.weather.*
    val city = CityName("Oslo")
    assertEquals(city.value, "Oslo")
    assert(city == CityName("Oslo"))
    assertEquals(
      read[GetForecastOutput]("""{"next":"t-2","type":{"sunny":{}}}""").next,
      Some(PageToken("t-2"))
    )
  }

  test("an error's message comes from its opaque message member") {
    import example.weather.*
    assertEquals(Busy(Some(ErrorMessage("slow down"))).getMessage, "slow down")
    // No message: the same fallback as the plain client's.
    assertEquals(Busy().getMessage, example.plain.weather.Busy().getMessage)
  }

  test("a missing required member reads as the base type's zero value") {
    assertEquals(read[example.weather.GetForecastInput]("{}").city.value, "")
    assertEquals(read[example.mirror.weather.GetForecastInput]("{}").city.value, "")
  }

}
