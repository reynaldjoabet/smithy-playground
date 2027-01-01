package smithy.scala.codegen.ir

import software.amazon.smithy.model.shapes.ShapeId
import software.amazon.smithy.model.traits.{DocumentationTrait, Trait}

/**
  * What carries traits: a shape or one of its members.
  */
trait Annotated {

  def traits: Map[ShapeId, Trait]
  final def hasTrait(id: ShapeId): Boolean = traits.contains(id)

  final def documentation: Option[String] =
    traits.get(DocumentationTrait.ID).map(_.toNode.expectStringNode.getValue)

}
