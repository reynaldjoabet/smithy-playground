package smithy.scala.codegen.ir

import software.amazon.smithy.model.shapes.ShapeId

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
