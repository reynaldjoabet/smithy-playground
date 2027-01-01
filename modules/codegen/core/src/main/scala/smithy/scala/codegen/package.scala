package smithy.scala.codegen

import software.amazon.smithy.model.shapes.ShapeType

/**
  * Java enums have no `CanEqual`, and the build uses `-language:strictEquality`.
  */
private[codegen] given CanEqual[ShapeType, ShapeType] = CanEqual.derived
