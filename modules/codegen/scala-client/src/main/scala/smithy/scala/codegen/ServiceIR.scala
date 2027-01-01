package smithy.scala.codegen

import software.amazon.smithy.model.shapes.ShapeId

/**
  * Resolved Scala client surface. Rendering needs no model traversal or Smithy indexes.
  */
private[codegen] final case class ServiceIR(
    id: ShapeId,
    clientName: String,
    sdkId: String,
    documentation: String,
    endpoint: Option[String],
    signing: Option[String],
    protocolExpr: String,
    version: Option[String],
    operations: List[OperationIR]
)
