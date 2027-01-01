package smithy.scala.codegen.ir

import software.amazon.smithy.model.node.Node
import software.amazon.smithy.model.shapes.{Shape, ShapeId, ShapeType}
import software.amazon.smithy.model.traits.{DocumentationTrait, Trait}

/**
  * A root's reachable shapes. Edges use IDs so recursive graphs need no expansion. The original
  * closure is retained for Smithy's JSON Schema converter.
  */
final class ModelIR private[codegen] (
    val root: ShapeId,
    val shapes: Map[ShapeId, ShapeDef],
    private[codegen] val source: List[Shape]
) {
  def apply(id: ShapeId): ShapeDef = shapes(id)
}

sealed trait Annotated {

  def traits: Map[ShapeId, Trait]
  final def hasTrait(id: ShapeId): Boolean = traits.contains(id)

  final def documentation: Option[String] =
    traits.get(DocumentationTrait.ID).map(_.toNode.expectStringNode.getValue)

}

final case class ShapeDef(
    id: ShapeId,
    shapeType: ShapeType,
    traits: Map[ShapeId, Trait],
    members: List[MemberDef],
    enumValues: List[(String, String)],
    prelude: Boolean,
    inlineCollection: Boolean
) extends Annotated {
  def kind: String = shapeType.name()
}

final case class MemberDef(
    name: String,
    target: ShapeId,
    traits: Map[ShapeId, Trait],
    required: Boolean,
    clientOptional: Boolean,
    defaultValue: Option[Node]
) extends Annotated

final case class Pagination(inputToken: String, outputPath: List[String])

final case class OperationDef(
    id: ShapeId,
    input: ShapeId,
    output: ShapeId,
    errors: List[ShapeId],
    auth: List[ShapeId],
    pagination: Option[Pagination],
    eventStream: Boolean
)

final case class ServiceDef(
    model: ModelIR,
    names: Map[ShapeId, String],
    protocols: List[ShapeId],
    protocolTraits: List[ShapeId],
    operations: List[OperationDef],
    version: String,
    sdkId: String,
    endpointPrefix: Option[String],
    signingName: Option[String]
)
