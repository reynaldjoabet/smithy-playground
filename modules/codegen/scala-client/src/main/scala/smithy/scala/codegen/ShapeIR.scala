package smithy.scala.codegen

/**
  * Scala names, types and defaults resolved before rendering.
  */
private[codegen] final case class ShapeIR(
    name: String,
    documentation: String,
    definition: DefinitionIR
)
