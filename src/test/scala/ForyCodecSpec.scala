package example

import ForyCodec.*

enum Rail derives ForyCodec {
  case Card, Sepa, Papss
}

final case class PaymentMethod(rail: Rail, last4: Option[String], tags: List[String])
    derives ForyCodec

final case class Transfer(id: String, amountMinor: Long, methods: Map[String, PaymentMethod])
    derives ForyCodec

class ForyCodecSpec extends munit.FunSuite {

  val card = PaymentMethod(Rail.Card, Some("4242"), List("default"))
  val sepa = PaymentMethod(Rail.Sepa, None, Nil)

  given ForyCodec[List[PaymentMethod]] = ForyCodec.derived

  test("a case class that derives ForyCodec round-trips") {
    val json = card.asJson
    assertEquals(json, """{"rail":"Card","last4":"4242","tags":["default"]}""")
    assertEquals(json.decodeAs[PaymentMethod], card)
    assertEquals(card.asJsonBytes.decodeAs[PaymentMethod], card)
  }

  test("nested Scala types inside a derived codec: Map of case classes, Option, enum") {
    val transfer = Transfer("tr_1", 1050L, Map("from" -> card, "to" -> sepa))
    assertEquals(transfer.asJson.decodeAs[Transfer], transfer)
  }

  test("a generic root keeps its element type, where the ClassTag route loses it") {
    val methods = List(card, sepa)
    val json    = methods.asJson
    assertEquals(json.decodeAs[List[PaymentMethod]], methods)

    // ForyJsonSyntax.fromJson goes through a ClassTag, which only knows `List`, and fory-json-scala refuses it:
    val refused = intercept[org.apache.fory.json.resolver.UnsupportedJsonTypeException] {
      ForyJsonSyntax.fromJson(json)[List[PaymentMethod]](using ForyJsonSyntax.defaultForyJson)
    }
    assert(
      refused.getMessage.contains("List requires a complete parameterized TypeRef"),
      refused.getMessage
    )
  }

  test("derived uses a ForyJson given at the derivation site, else the default") {
    val transfer = Transfer("tr_1", 1050L, Map.empty)
    assert(transfer.asJson.contains(""""amountMinor":1050"""), transfer.asJson) // the derives-given: the default

    given custom: org.apache.fory.json.ForyJson =
      org.apache.fory.json.scala.ForyJsonScala.builder().writeLongAsString(true).build()
    val longsAsStrings: ForyCodec[Transfer] = ForyCodec.derived
    assert(
      longsAsStrings.write(transfer).contains(""""amountMinor":"1050""""),
      longsAsStrings.write(transfer)
    )
  }

  test("None is always written as null: the Scala module ignores writeNullFields") {
    assertEquals(sepa.asJson, """{"rail":"Sepa","last4":null,"tags":[]}""")
  }

}
