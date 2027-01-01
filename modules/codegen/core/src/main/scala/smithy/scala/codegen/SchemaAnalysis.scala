package smithy.scala.codegen

import scala.jdk.CollectionConverters.*
import scala.jdk.OptionConverters.*

import software.amazon.smithy.model.node.Node
import software.amazon.smithy.model.shapes.*
import software.amazon.smithy.model.traits.{RetryableTrait, Trait}

/**
  * Shared by generated Scala schemas and model-based schema exporters.
  */
private[codegen] object SchemaAnalysis {

  /**
    * Constructor, schema and positional codecs must agree on this order.
    */
  def members(shape: Shape): List[MemberShape] = shape match {
    case map: MapShape   => List(map.getKey, map.getValue)
    case list: ListShape => List(list.getMember)
    case _               => shape.members().asScala.toList
  }

  def traits(shape: Shape, retained: List[ShapeId]): List[(String, String)] =
    retained.flatMap(id => shape.findTrait(id).toScala.map(t => id.toString -> traitValue(t)))

  /**
    * A trait's value as the runtime's `Traits` stores it: a string, `""` for annotation traits.
    */
  private def traitValue(t: Trait): String = t match {
    case r: RetryableTrait => if (r.getThrottling) "throttling" else ""
    case _                 =>
      val node = t.toNode
      if (node.isStringNode) node.expectStringNode.getValue
      else if (node.isNumberNode) node.expectNumberNode.getValue.toString
      else if (node.isBooleanNode) node.expectBooleanNode.getValue.toString
      else if (node.isObjectNode && node.expectObjectNode.isEmpty) ""
      else Node.printJson(node)
  }

}
