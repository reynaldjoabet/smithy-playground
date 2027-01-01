package smithy.scala.hearth

import java.nio.charset.StandardCharsets.UTF_8

import smithy.scala.runtime.*
import smithy.scala.runtime.codecs.*

/**
  * What the Hearth derivation promises beyond the generated clients: overrides, recursion, error
  * reports.
  */
class HearthDerivationSpec extends munit.FunSuite {

  import HearthDerivationSpec.*

  private val json = new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = false))

  private def write[A](value: A)(using c: SchemaCodec[A]): String =
    new String(json.serialize(w => c.write(w, c.schema, value)), UTF_8)

  private def read[A](text: String)(using c: SchemaCodec[A]): A =
    json.deserialize(text.getBytes(UTF_8))(r => c.read(r, c.schema))

  test("a codec the user provides for a field type is used instead of deriving one") {
    assertEquals(
      write(Reading("kitchen", Celsius(21.5))),
      """{"room":"kitchen","temperature":"21.5C"}"""
    )
    assertEquals(
      read[Reading]("""{"room":"hall","temperature":"18.0C"}"""),
      Reading("hall", Celsius(18.0))
    )
  }

  test("a codec the user provides for an Option type is used everywhere, in both directions") {
    val survey = Survey(
      answers = List(Some("a"), None, Some("b")),
      byName = Map("x" -> Some("1"), "y" -> None),
      comment = Some("fine")
    )
    assertEquals(
      write(survey)(using Survey.marked),
      """{"answers":["<a>","-","<b>"],"byName":{"x":"<1>","y":"-"},"comment":"<fine>"}"""
    )
    assertEquals(read[Survey](write(survey)(using Survey.marked))(using Survey.marked), survey)
    // This codec has no `absent` and calls nothing empty: an absent member is None, a null element is skipped.
    assertEquals(
      read[Survey]("""{"answers":[null,"<a>"],"byName":{"x":null}}""")(using Survey.marked),
      Survey(List(Some("a")), Map.empty, None)
    )
  }

  test("an Option codec with `isEmpty` and `absent` leaves members out and writes null elements") {
    val survey = Survey(List(Some("a"), None), Map("y" -> None), None)
    assertEquals(
      write(survey)(using Survey.sparse),
      """{"answers":["<a>",null],"byName":{"y":null}}"""
    )
    assertEquals(read[Survey](write(survey)(using Survey.sparse))(using Survey.sparse), survey)
  }

  test("a recursive case class derives with no tricks (a cached helper def calls itself)") {
    val tree = Tree("root", List(Tree("a", Nil), Tree("b", List(Tree("b1", Nil)))))
    assertEquals(read[Tree](write(tree)), tree)
    assertEquals(write(Tree("leaf", Nil)), """{"name":"leaf","children":[]}""")
  }

  test("value types are written as the value they wrap: an AnyVal class and an opaque type") {
    val booking =
      Booking(RoomName("hall"), Ids.Seats(12), Ids.Iban.from("GB33BUKB20201555555555").toOption.get)
    assertEquals(write(booking), """{"room":"hall","seats":12,"iban":"GB33BUKB20201555555555"}""")
    assertEquals(read[Booking](write(booking)), booking)
  }

  test("a value type's smart constructor validates while reading") {
    val e = intercept[SerializationException](
      read[Booking]("""{"room":"hall","seats":1,"iban":"12345678"}""")
    )
    assertEquals(
      e.getMessage,
      "Invalid value for test#Booking$iban: an IBAN starts with two letters"
    )
  }

  test("a Java boxed primitive is a value type that keeps its null") {
    assertEquals(write(Meter(java.lang.Integer.valueOf(7))), """{"reading":7}""")
    assertEquals(write(Meter(null)), """{"reading":null}""")
    assertEquals(read[Meter]("""{"reading":null}""").reading, null)
    assertEquals(read[Meter]("""{"reading":7}""").reading, java.lang.Integer.valueOf(7))
  }

  test("a Java enum from a class file is written and read as its constant's name") {
    val shift = Shift(java.time.DayOfWeek.MONDAY, java.lang.Thread.State.RUNNABLE)
    assertEquals(write(shift), """{"day":"MONDAY","state":"RUNNABLE"}""")
    assertEquals(
      read[Shift]("""{"day":"SUNDAY","state":"TERMINATED"}"""),
      Shift(java.time.DayOfWeek.SUNDAY, java.lang.Thread.State.TERMINATED)
    )
    val unknown =
      intercept[SerializationException](read[Shift]("""{"day":"FUNDAY","state":"NEW"}"""))
    assert(unknown.getMessage.contains("FUNDAY is not one of MONDAY, TUESDAY"), unknown.getMessage)
  }

  test("an ambiguous provided codec is reported, not silently replaced by a derived one") {
    val errors = compileErrors(
      """smithy.scala.hearth.HearthCodec.derived[smithy.scala.hearth.HearthDerivationSpec.Thermostat](smithy.scala.runtime.Prelude.Unit)"""
    )
    assert(errors.contains("more than one is provided, so none was used"), errors)
    assert(errors.contains("Kelvin"), errors)
  }

  test("every unsupported field is reported at once, with the reasons and how to see the derivation log") {
    val errors = compileErrors(
      """smithy.scala.hearth.HearthCodec.derived[smithy.scala.hearth.HearthDerivationSpec.Unsupported](smithy.scala.runtime.Prelude.Unit)"""
    )
    assert(
      errors.contains(
        "HearthCodec.derived failed for smithy.scala.hearth.HearthDerivationSpec.Unsupported"
      ),
      errors
    )
    assert(errors.contains("Smithy maps have String keys, but this one has scala.Int"), errors)
    assert(errors.contains("No rule could derive a codec for java.util.UUID"), errors)
    assert(errors.contains("import smithy.scala.hearth.debug.logDerivation"), errors)
    // Writing and reading are derived side by side and both fail on UUID; the report says it once.
    assertEquals(
      "No rule could derive a codec for java.util.UUID".r.findAllIn(errors).size,
      1,
      errors
    )
  }

  test("an opaque type with the runtime's codec is inlined; one with a codec of its own keeps it") {
    import Labels.*
    val value = Labelled(Tag("red"), Shout("hey"), Some(Tag("blue")))
    // Tag is written as the String it is; Shout's own codec upper-cases it.
    assertEquals(write(value), """{"tag":"red","shout":"HEY","extra":"blue"}""")
    assertEquals(read[Labelled](write(value)), value)
    // A missing required Tag reads as the String zero value, like a String member.
    assertEquals(read[Labelled]("""{"shout":"A"}"""), Labelled(Tag(""), Shout("a"), None))
  }

  test("an empty case class writes as {} and reads back") {
    assertEquals(write(Empty()), "{}")
    assertEquals(read[Empty]("{}"), Empty())
    assertEquals(read[Empty]("""{"ignored":1}"""), Empty())
  }

  test("Scala 3 named tuples (including single-field and computed NamedTuple.From) derive as structures") {
    val pair: EndpointTuple = (host = "localhost", port = 8080)
    assertEquals(write(pair)(using endpointTupleCodec), """{"host":"localhost","port":8080}""")
    assertEquals(
      read[EndpointTuple](write(pair)(using endpointTupleCodec))(using endpointTupleCodec),
      pair
    )

    val single: SingleNamedTuple = (only = "hi")
    assertEquals(write(single)(using singleNamedTupleCodec), """{"only":"hi"}""")
    assertEquals(
      read[SingleNamedTuple](write(single)(using singleNamedTupleCodec))(using
        singleNamedTupleCodec
      ),
      single
    )

    val computed: ComputedEndpoint = (host = "example.com", port = 443)
    assertEquals(
      write(computed)(using computedEndpointCodec),
      """{"host":"example.com","port":443}"""
    )
    assertEquals(
      read[ComputedEndpoint](write(computed)(using computedEndpointCodec))(using
        computedEndpointCodec
      ),
      computed
    )
  }

  test("a union without UnknownMember reads known cases and fails on empty/unknown input") {
    assertEquals(write[StrictChoice](StrictChoice.Num(42)), """{"num":42}""")
    assertEquals(read[StrictChoice]("""{"num":42}"""), StrictChoice.Num(42))
    assertEquals(write[StrictChoice](StrictChoice.Flag), """{"flag":{}}""")
    assertEquals(read[StrictChoice]("""{"flag":{}}"""), StrictChoice.Flag)
    intercept[SerializationException](read[StrictChoice]("""{"other":1}"""))
  }

}

object HearthDerivationSpec {

  final case class Celsius(degrees: Double)

  /**
    * Written as a string such as "21.5C", which derivation would never produce for a case class.
    */
  given ShapeCodec[Celsius] with {

    def write(writer: ShapeWriter, s: Schema, value: Celsius): Unit =
      writer.writeString(s, s"${value.degrees}C")

    def read(reader: ShapeReader, s: Schema): Celsius = Celsius(
      reader.readString(s).stripSuffix("C").toDouble
    )

  }

  /**
    * Writes `Some("a")` as `<a>` and `None` as `-`, which derivation would never produce.
    */
  class MarkedOption extends ShapeCodec[Option[String]] {

    def write(writer: ShapeWriter, s: Schema, value: Option[String]): Unit =
      writer.writeString(s, value.fold("-")(text => s"<$text>"))

    def read(reader: ShapeReader, s: Schema): Option[String] = reader.readString(s) match {
      case "-"  => None
      case text => Some(text.stripPrefix("<").stripSuffix(">"))
    }

  }

  final case class Survey(
      answers: List[Option[String]],
      byName: Map[String, Option[String]],
      comment: Option[String]
  )

  object Survey {

    private val answerList: Schema = Schema.aggregate(ShapeId("test", "Answers"), ShapeType.List)(
      MemberDef("member", () => Prelude.String)
    )

    private val answerMap: Schema = Schema.aggregate(ShapeId("test", "ByName"), ShapeType.Map)(
      MemberDef("key", () => Prelude.String),
      MemberDef("value", () => Prelude.String)
    )

    val schema: Schema = Schema.aggregate(ShapeId("test", "Survey"), ShapeType.Structure)(
      MemberDef("answers", () => answerList),
      MemberDef("byName", () => answerMap),
      MemberDef("comment", () => Prelude.String)
    )

    val marked: SchemaCodec[Survey] = {
      given ShapeCodec[Option[String]] = new MarkedOption
      HearthCodec.derived[Survey](schema)
    }

    val sparse: SchemaCodec[Survey] = {
      given ShapeCodec[Option[String]] = new MarkedOption {
        override def absent: Option[Option[String]]          = Some(None)
        override def isEmpty(value: Option[String]): Boolean = value.isEmpty
      }
      HearthCodec.derived[Survey](schema)
    }

  }

  final case class Reading(room: String, temperature: Celsius)
  object Reading {

    lazy val schema: Schema = Schema.aggregate(ShapeId("test", "Reading"), ShapeType.Structure)(
      MemberDef("room", () => Prelude.String),
      MemberDef("temperature", () => Prelude.String)
    )

    given codec: SchemaCodec[Reading] = HearthCodec.derived[Reading](schema)

  }

  final case class Tree(name: String, children: List[Tree])
  object Tree {

    lazy val schema: Schema = Schema.aggregate(ShapeId("test", "Tree"), ShapeType.Structure)(
      MemberDef("name", () => Prelude.String),
      MemberDef("children", () => Trees)
    )

    lazy val Trees: Schema =
      Schema.aggregate(ShapeId("test", "Trees"), ShapeType.List)(MemberDef("member", () => schema))

    given codec: SchemaCodec[Tree] = HearthCodec.derived[Tree](schema)

  }

  final case class Unsupported(byNumber: Map[Int, String], id: java.util.UUID)

  /**
    * Two JDK enums, which the derivation only sees as class files.
    */
  final case class Shift(day: java.time.DayOfWeek, state: java.lang.Thread.State)
  object Shift {

    lazy val schema: Schema = Schema.aggregate(ShapeId("test", "Shift"), ShapeType.Structure)(
      MemberDef("day", () => Prelude.String),
      MemberDef("state", () => Prelude.String)
    )

    given codec: SchemaCodec[Shift] = HearthCodec.derived[Shift](schema)

  }

  /**
    * Two codecs provided for one type: the derivation must not pick neither and derive its own.
    */
  final case class Kelvin(degrees: Double)
  object Kelvin {

    given asText: ShapeCodec[Kelvin] with {

      def write(writer: ShapeWriter, s: Schema, value: Kelvin): Unit =
        writer.writeString(s, s"${value.degrees}K")

      def read(reader: ShapeReader, s: Schema): Kelvin = Kelvin(
        reader.readString(s).stripSuffix("K").toDouble
      )

    }

    given asNumber: ShapeCodec[Kelvin] with {

      def write(writer: ShapeWriter, s: Schema, value: Kelvin): Unit =
        writer.writeDouble(s, value.degrees)

      def read(reader: ShapeReader, s: Schema): Kelvin = Kelvin(reader.readDouble(s))

    }

  }
  final case class Thermostat(target: Kelvin)

  final case class Meter(reading: java.lang.Integer)
  object Meter {

    lazy val schema: Schema =
      Schema.aggregate(ShapeId("test", "Meter"), ShapeType.Structure)(
        MemberDef("reading", () => Prelude.Integer)
      )

    given codec: SchemaCodec[Meter] = HearthCodec.derived[Meter](schema)

  }

  final case class RoomName(value: String) extends AnyVal

  /**
    * Opaque types are only opaque outside the object that defines them.
    */
  object Ids {

    opaque type Seats = Int
    object Seats {
      def apply(n: Int): Seats = n
    }

    opaque type Iban = String
    object Iban {

      /**
        * A smart constructor: the only way to make an Iban.
        */
      def from(text: String): Either[String, Iban] =
        if (text.length >= 2 && text.take(2).forall(_.isLetter)) Right(text)
        else Left("an IBAN starts with two letters")

    }

  }

  final case class Booking(room: RoomName, seats: Ids.Seats, iban: Ids.Iban)
  object Booking {

    lazy val schema: Schema = Schema.aggregate(ShapeId("test", "Booking"), ShapeType.Structure)(
      MemberDef("room", () => Prelude.String),
      MemberDef("seats", () => Prelude.Integer),
      MemberDef("iban", () => Prelude.String)
    )

    given codec: SchemaCodec[Booking] = HearthCodec.derived[Booking](schema)

  }

  object Labels {

    /**
      * Like a generated opaque type: its codec is the runtime's own `SimpleCodec`, so derivation
      * writes and reads it inline as a String.
      */
    opaque type Tag <: String = String

    object Tag {

      def apply(value: String): Tag = value
      given codec: SimpleCodec[Tag] = ShapeCodec.string

    }

    /**
      * An opaque type with a codec of its own (upper case on the wire), which derivation must call.
      */
    opaque type Shout <: String = String

    object Shout {

      def apply(value: String): Shout = value

      given codec: ShapeCodec[Shout] with {

        def write(writer: ShapeWriter, s: Schema, value: Shout): Unit =
          writer.writeString(s, value.toUpperCase)

        def read(reader: ShapeReader, s: Schema): Shout = reader.readString(s).toLowerCase
        override def absent: Option[Shout]              = None

      }

    }

  }

  final case class Labelled(tag: Labels.Tag, shout: Labels.Shout, extra: Option[Labels.Tag])

  object Labelled {

    lazy val schema: Schema = Schema.aggregate(ShapeId("test", "Labelled"), ShapeType.Structure)(
      MemberDef("tag", () => Prelude.String),
      MemberDef("shout", () => Prelude.String),
      MemberDef("extra", () => Prelude.String)
    )

    given codec: SchemaCodec[Labelled] = HearthCodec.derived[Labelled](schema)

  }

  final case class Empty()
  object Empty {

    lazy val schema: Schema         = Schema.aggregate(ShapeId("test", "Empty"), ShapeType.Structure)()
    given codec: SchemaCodec[Empty] = HearthCodec.derived[Empty](schema)

  }

  final case class Endpoint(host: String, port: Int)

  type EndpointTuple    = (host: String, port: Int)
  type SingleNamedTuple = (only: String)
  type ComputedEndpoint = NamedTuple.From[Endpoint]

  private lazy val endpointSchema: Schema =
    Schema.aggregate(ShapeId("test", "Endpoint"), ShapeType.Structure)(
      MemberDef("host", () => Prelude.String),
      MemberDef("port", () => Prelude.Integer)
    )

  val endpointTupleCodec: SchemaCodec[EndpointTuple] =
    HearthCodec.derived[EndpointTuple](endpointSchema)

  val singleNamedTupleCodec: SchemaCodec[SingleNamedTuple] =
    HearthCodec.derived[SingleNamedTuple](
      Schema.aggregate(ShapeId("test", "SingleNamedTuple"), ShapeType.Structure)(
        MemberDef("only", () => Prelude.String)
      )
    )

  val computedEndpointCodec: SchemaCodec[ComputedEndpoint] =
    HearthCodec.derived[ComputedEndpoint](endpointSchema)

  enum StrictChoice derives CanEqual {

    case Num(value: Int)
    case Flag

  }

  object StrictChoice {

    lazy val schema: Schema = Schema.aggregate(ShapeId("test", "StrictChoice"), ShapeType.Union)(
      MemberDef("num", () => Prelude.Integer),
      MemberDef("flag", () => Prelude.Unit)
    )

    given codec: SchemaCodec[StrictChoice] = HearthCodec.derived[StrictChoice](schema)

  }

}
