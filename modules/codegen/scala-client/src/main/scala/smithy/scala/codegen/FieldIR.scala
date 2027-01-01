package smithy.scala.codegen

import software.amazon.smithy.model.shapes.ShapeId

/**
  * A structure member as a constructor parameter.
  */
private[codegen] final case class FieldIR(
    smithyName: String,
    target: ShapeId,
    name: String,
    elemType: String,
    mode: FieldMode
) {

  def fieldType: String = mode match {
    case FieldMode.Optional => s"scala.Option[$elemType]"
    case _                  => elemType
  }

}
