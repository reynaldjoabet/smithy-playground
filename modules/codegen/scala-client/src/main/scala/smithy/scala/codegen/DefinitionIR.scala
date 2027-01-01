package smithy.scala.codegen

import software.amazon.smithy.model.shapes.ShapeId

/**
  * The Scala definition a shape is generated as, and what each kind needs to be rendered.
  */
private[codegen] enum DefinitionIR {

  case Structure(fields: List[FieldIR], extendsClause: String, retry: String, schema: String)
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
