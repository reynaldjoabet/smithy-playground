package smithy.scala.traits.fapi

import scala.jdk.CollectionConverters.*
import scala.jdk.OptionConverters.*

import software.amazon.smithy.model.knowledge.ServiceIndex
import software.amazon.smithy.model.node.ObjectNode
import software.amazon.smithy.model.shapes.{OperationShape, ServiceShape, Shape, ShapeId}
import software.amazon.smithy.model.Model

/**
  * The OAuth 2.1 and FAPI 2.0 traits (resources/META-INF/smithy/fapi/), by shape id, and what the
  * validators in this package read from them. There are no trait classes: the validators only need
  * a few values from each trait's node.
  *
  * The validators are registered in
  * resources/META-INF/services/software.amazon.smithy.model.validation.Validator. Like the JSON-RPC
  * ones, they run wherever this module is on the classpath (sbt, smithy-build with the plugin), not
  * in the VS Code Smithy language server. See docs/smithy/fapi.md.
  */
object FapiTraits {

  val OAuth2: ShapeId        = ShapeId.from("oauth#oauth2")
  val Scopes: ShapeId        = ShapeId.from("oauth#scopes")
  val OAuthFormJson: ShapeId = ShapeId.from("oauth#oauthFormJson")
  val Fapi2: ShapeId         = ShapeId.from("fapi#fapi2")

  /**
    * Services that carry `trait`, sorted by id.
    */
  def servicesWith(model: Model, `trait`: ShapeId): List[ServiceShape] =
    model.getServiceShapes.asScala.filter(_.hasTrait(`trait`)).toList.sortBy(_.getId.toString)

  /**
    * A service's operations, including those bound through resources.
    */
  def operations(model: Model, service: ServiceShape): List[OperationShape] =
    service.getAllOperations.asScala.toList.sorted.map(id =>
      model.expectShape(id, classOf[OperationShape])
    )

  /**
    * The auth schemes an operation ends up with: its own `@auth`, else the service's.
    */
  def effectiveAuth(model: Model, service: ServiceShape, op: OperationShape): Set[ShapeId] =
    ServiceIndex.of(model).getEffectiveAuthSchemes(service, op).keySet.asScala.toSet

  /**
    * A trait's value as an object.
    */
  def node(shape: Shape, `trait`: ShapeId): ObjectNode =
    shape.findTrait(`trait`).get.toNode.expectObjectNode

  /**
    * The strings in a list member of a trait's object, or none.
    */
  def strings(obj: ObjectNode, member: String): List[String] =
    obj
      .getArrayMember(member)
      .toScala
      .toList
      .flatMap(_.getElements.asScala.map(_.expectStringNode.getValue))

  /**
    * An operation's `@oauth#scopes`, or none.
    */
  def scopes(op: Shape): List[String] =
    op.findTrait(Scopes)
      .toScala
      .toList
      .flatMap(_.toNode.expectArrayNode.getElements.asScala.map(_.expectStringNode.getValue))

}
