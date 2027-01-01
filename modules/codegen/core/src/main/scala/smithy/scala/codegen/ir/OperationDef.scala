package smithy.scala.codegen.ir

import software.amazon.smithy.model.shapes.ShapeId

final case class OperationDef(
    id: ShapeId,
    input: ShapeId,
    output: ShapeId,
    errors: List[ShapeId],
    auth: List[ShapeId],
    pagination: Option[Pagination],
    eventStream: Boolean
)
