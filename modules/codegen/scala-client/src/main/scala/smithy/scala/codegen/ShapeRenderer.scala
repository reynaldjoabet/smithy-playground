package smithy.scala.codegen

import software.amazon.smithy.model.shapes.ShapeId
import ClientRenderer.shapeIdExpr

/**
  * Scala names, types and defaults resolved before rendering.
  */
private[codegen] object ShapeIR {

  enum Mode derives CanEqual {

    case Required
    case Optional
    case Default(expr: String)

  }

  final case class Field(
      smithyName: String,
      target: ShapeId,
      name: String,
      elemType: String,
      mode: Mode
  ) {

    def fieldType: String = mode match {
      case Mode.Optional => s"scala.Option[$elemType]"
      case _             => elemType
    }

  }

  enum Definition {

    case Structure(fields: List[Field], extendsClause: String, retry: String, schema: String)
    case Union(alternatives: List[(String, Option[String])], schema: String)

    case Enumeration(
        id: ShapeId,
        cases: List[(String, String)],
        valueType: String,
        shapeType: String
    )

    case Opaque(underlying: String, codec: String)
    case Collection(underlying: String, schema: String)

  }

}

private[codegen] final case class ShapeIR(
    name: String,
    documentation: String,
    definition: ShapeIR.Definition
)

private[codegen] object ShapeRenderer {

  import ShapeIR.*
  private val List_ = "scala.collection.immutable.List"

  def schemaVal(id: ShapeId, shapeType: String, traits: String, members: List[String]): String = {
    if (members.isEmpty)
      s"  lazy val schema: rt.Schema = rt.Schema.aggregate(${shapeIdExpr(id)}, rt.ShapeType.$shapeType, $traits)()\n"
    else
      s"  lazy val schema: rt.Schema = rt.Schema.aggregate(${shapeIdExpr(id)}, rt.ShapeType.$shapeType, $traits)(\n" +
        members.map(m => s"    $m").mkString(",\n") + "\n  )\n"
  }

  def render(shape: ShapeIR, derivation: Derivation): String = {
    val ShapeIR(name, documentation, definition) = shape
    definition match {
      case Definition.Structure(fs, extendsClause, retry, schema) =>
        val params = fs.map { f =>
          val default = f.mode match {
            case Mode.Optional      => " = scala.None"
            case Mode.Default(expr) => s" = $expr"
            case Mode.Required      => ""
          }
          // `copy_: T` would lex as one identifier, `copy_:`.
          val colon = if (f.name.endsWith("_")) " :" else ":"
          s"    ${f.name}$colon ${f.fieldType}$default"
        }
        val header =
          if (params.isEmpty) s"final case class $name()$extendsClause$retry\n"
          else s"final case class $name(\n${params.mkString(",\n")}\n)$extendsClause$retry\n"

        documentation + header + s"\nobject $name {\n" + schema + "\n" +
          s"  given codec: rt.SchemaCodec[$name] = ${derivation.struct}[$name](schema)\n}\n"

      case Definition.Union(alternatives, schema) =>
        val cases =
          alternatives.map((c, tpe) => tpe.fold(s"  case $c")(t => s"  case $c(value: $t)"))
        documentation +
          s"enum $name derives CanEqual {\n${cases.mkString("\n")}\n\n  /** A member this client doesn't know (added to the model later). */\n" +
          s"  case UnknownMember(name: java.lang.String)\n}\n\nobject $name {\n" + schema + "\n" +
          s"  given codec: rt.SchemaCodec[$name] = ${derivation.union}[$name](schema)\n}\n"

      case Definition.Enumeration(id, cases, valueType, shapeType) =>
        val codecFactory = if (shapeType == "IntEnum") "intEnum" else "stringEnum"
        documentation +
          s"enum $name(val value: $valueType) derives CanEqual {\n" +
          cases.map((n, v) => s"  case $n extends $name($v)").mkString("\n") +
          s"\n\n  /** A value this client doesn't know (added to the model later). */\n  case UnknownValue(raw: $valueType) extends $name(raw)\n}\n\n" +
          s"object $name {\n  lazy val schema: rt.Schema = rt.Schema.simple(${shapeIdExpr(id)}, rt.ShapeType.$shapeType)\n\n" +
          s"  /** The known values, found from the enum's Mirror at compile time. */\n" +
          s"  lazy val knownValues: $List_[$name] = ${derivation.enumValues}[$name]\n\n" +
          s"  def fromValue(value: $valueType): $name = knownValues.find(_.value == value).getOrElse(UnknownValue(value))\n\n" +
          s"  given codec: rt.ShapeCodec[$name] = rt.ShapeCodec.$codecFactory(fromValue, _.value)\n}\n"

      case Definition.Opaque(underlying, codec) =>
        documentation +
          s"opaque type $name <: $underlying = $underlying\n\nobject $name {\n\n" +
          s"  def apply(value: $underlying): $name = value\n\n" +
          s"  extension (self: $name) def value: $underlying = self\n\n" +
          s"  given codec: rt.SimpleCodec[$name] = rt.ShapeCodec.$codec\n\n" +
          s"  given scala.CanEqual[$name, $name] = scala.CanEqual.derived\n}\n"

      case Definition.Collection(underlying, schema) =>
        documentation + s"type $name = $underlying\n\nobject $name {\n" + schema + "}\n"
    }
  }

}
