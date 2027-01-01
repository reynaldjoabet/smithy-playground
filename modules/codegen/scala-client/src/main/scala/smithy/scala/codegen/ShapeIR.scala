package smithy.scala.codegen

import software.amazon.smithy.model.shapes.ShapeId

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

    /**
      * `ownEquality`: the base type has no `CanEqual` that the opaque type could use, so its
      * companion needs one.
      */
    case Opaque(underlying: String, codec: String, ownEquality: Boolean)

    case Collection(underlying: String, schema: String)

  }

}

private[codegen] final case class ShapeIR(
    name: String,
    documentation: String,
    definition: ShapeIR.Definition
)
