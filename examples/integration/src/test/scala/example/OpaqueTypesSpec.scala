package example

import java.nio.charset.StandardCharsets.UTF_8

import scala.compiletime.testing.typeChecks

import smithy.scala.runtime.*
import smithy.scala.runtime.codecs.*

/**
  * Weather generated with `--opaque-types`: `example.opaque.weather` (Hearth) and
  * `example.opaque.mirror.weather` (Mirror). Named simple shapes become opaque types, which must
  * keep the wire format of the plain client (`example.weather`) and stop a `String` from going
  * where a `CityName` belongs.
  */
class OpaqueTypesSpec extends munit.FunSuite {

  private val json = new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = false))

  private def write[A](value: A)(using c: SchemaCodec[A]): String =
    new String(json.serialize(w => c.write(w, c.schema, value)), UTF_8)

  private def read[A](text: String)(using c: SchemaCodec[A]): A =
    json.deserialize(text.getBytes(UTF_8))(r => c.read(r, c.schema))

  test("the opaque types are checked at compile time") {
    assert(
      typeChecks(
        """example.opaque.weather.GetForecastInput(example.opaque.weather.CityName("Oslo"))"""
      )
    )
    assert(!typeChecks("""example.opaque.weather.GetForecastInput("Oslo")"""))
    assert(
      !typeChecks(
        """example.opaque.weather.GetForecastInput(example.opaque.weather.CityName("Oslo"),
             token = Some(example.opaque.weather.CityName("x")))"""
      )
    )
    // The plain client takes a String.
    assert(typeChecks("""example.weather.GetForecastInput("Oslo")"""))
  }

  test("the same JSON as the plain client, with both derivations") {
    import example.opaque.mirror.weather as m
    import example.opaque.weather as o
    import example.weather as p
    val plain  = p.GetForecastInput("Oslo", size = Some(3), token = Some("t-1"))
    val hearth = o.GetForecastInput(
      o.CityName("Oslo"),
      size = Some(o.PageSize(3)),
      token = Some(o.PageToken("t-1"))
    )
    val mirror = m.GetForecastInput(
      m.CityName("Oslo"),
      size = Some(m.PageSize(3)),
      token = Some(m.PageToken("t-1"))
    )
    assertEquals(write(hearth), write(plain))
    assertEquals(write(mirror), write(plain))
    assertEquals(read[o.GetForecastInput](write(plain)), hearth)
    assertEquals(read[m.GetForecastInput](write(plain)), mirror)
  }

  test("the value inside, and equality") {
    import example.opaque.weather.*
    val city = CityName("Oslo")
    // A CityName is a String, so it needs no conversion to be read.
    val text: String = city
    assertEquals(text, "Oslo")
    assert(city == CityName("Oslo"))
    assertEquals(
      read[GetForecastOutput]("""{"next":"t-2","type":{"sunny":{}}}""").next,
      Some(PageToken("t-2"))
    )
  }

  test("an error's message comes from its opaque message member") {
    import example.opaque.weather.*
    assertEquals(Busy(Some(ErrorMessage("slow down"))).getMessage, "slow down")
    // No message: the same fallback as the plain client's.
    assertEquals(Busy().getMessage, example.weather.Busy().getMessage)
  }

  test("a missing required member reads as the base type's zero value") {
    assertEquals(read[example.opaque.weather.GetForecastInput]("{}").city, "")
    assertEquals(read[example.opaque.mirror.weather.GetForecastInput]("{}").city, "")
  }

}
