package smithy.scala.hearth

import java.nio.charset.StandardCharsets.UTF_8

import cats.data.NonEmptyList

import io.github.iltotore.iron.*
import io.github.iltotore.iron.constraint.all.*
import smithy.scala.runtime.*
import smithy.scala.runtime.codecs.*

/**
  * Kindlings' integrations are Hearth macro extensions. With one on the classpath,
  * `HearthCodec.derived` handles its types with no change to the derivation: Iron's refined types
  * through `IsValueType`, cats' collections through `IsCollection`.
  */
class KindlingsIntegrationSpec extends munit.FunSuite {

  import KindlingsIntegrationSpec.*

  private val json = new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = false))

  private def write[A](value: A)(using c: SchemaCodec[A]): String =
    new String(json.serialize(w => c.write(w, c.schema, value)), UTF_8)

  private def read[A](text: String)(using c: SchemaCodec[A]): A =
    json.deserialize(text.getBytes(UTF_8))(r => c.read(r, c.schema))

  test(
    "an Iron refined type is written as the value it refines, and its constraint is checked on read"
  ) {
    val account = Account("alice".refineUnsafe, NonEmptyList.of("admin", "ops"))
    assertEquals(write(account), """{"name":"alice","tags":["admin","ops"]}""")
    assertEquals(read[Account](write(account)), account)
    val e = intercept[SerializationException](read[Account]("""{"name":"al","tags":["x"]}"""))
    assert(e.getMessage.startsWith("Invalid value for test#Account$name"), e.getMessage)
  }

  test("a cats NonEmptyList is built through its validating constructor: empty is invalid, absent is missing") {
    val empty = intercept[SerializationException](read[Account]("""{"name":"alice","tags":[]}"""))
    assert(empty.getMessage.startsWith("Invalid value for test#Account$tags"), empty.getMessage)
    val absent = intercept[SerializationException](read[Account]("""{"name":"alice"}"""))
    assertEquals(absent.getMessage, "Missing required member test#Account$tags")
  }

}

object KindlingsIntegrationSpec {

  type Username = String :| MinLength[3]

  final case class Account(name: Username, tags: NonEmptyList[String])
  object Account {

    lazy val schema: Schema = Schema.aggregate(ShapeId("test", "Account"), ShapeType.Structure)(
      MemberDef("name", () => Prelude.String),
      MemberDef("tags", () => Tags)
    )

    lazy val Tags: Schema =
      Schema.aggregate(ShapeId("test", "Tags"), ShapeType.List)(
        MemberDef("member", () => Prelude.String)
      )

    given codec: SchemaCodec[Account] = HearthCodec.derived[Account](schema)

  }

}
