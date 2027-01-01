package smithy.scala.codegen.ir

import software.amazon.smithy.model.node.Node
import software.amazon.smithy.model.shapes.ShapeId
import software.amazon.smithy.model.traits.Trait

final case class MemberDef(
    name: String,
    target: ShapeId,
    traits: Map[ShapeId, Trait],
    required: Boolean,
    clientOptional: Boolean,
    defaultValue: Option[Node]
) extends Annotated
