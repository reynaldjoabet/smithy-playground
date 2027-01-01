package smithy.scala.codegen.ir

import software.amazon.smithy.model.shapes.{Shape, ShapeId}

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
