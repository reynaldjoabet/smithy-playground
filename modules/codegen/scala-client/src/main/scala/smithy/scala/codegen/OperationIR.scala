package smithy.scala.codegen

import software.amazon.smithy.model.shapes.ShapeId
import Naming.*

/**
  * One operation of the client, with its Scala names and types resolved.
  */
private[codegen] final case class OperationIR(
    id: ShapeId,
    in: String,
    out: String,
    unitInput: Boolean,
    documentation: String,
    errors: List[String],
    auth: List[String],
    traits: List[(String, String)],
    pagination: Option[PaginationIR]
) {

  def method: String = escape(lowerCamel(id.getName))

  def signature: String =
    if (unitInput) s"def $method(): $out" else s"def $method(input: $in): $out"

}
