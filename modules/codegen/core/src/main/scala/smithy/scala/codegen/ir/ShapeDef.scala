package smithy.scala.codegen.ir

import software.amazon.smithy.model.shapes.{ShapeId, ShapeType}
import software.amazon.smithy.model.traits.Trait

final case class ShapeDef(
    id: ShapeId,
    shapeType: ShapeType,
    traits: Map[ShapeId, Trait],
    members: List[MemberDef],
    enumValues: List[(String, String)],
    prelude: Boolean,
    inlineCollection: Boolean
) extends Annotated
