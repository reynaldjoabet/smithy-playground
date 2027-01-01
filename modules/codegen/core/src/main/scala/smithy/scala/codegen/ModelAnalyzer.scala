package smithy.scala.codegen

import scala.jdk.CollectionConverters.*
import scala.jdk.OptionConverters.*

import software.amazon.smithy.aws.traits.auth.SigV4Trait
import software.amazon.smithy.aws.traits.ServiceTrait
import software.amazon.smithy.model.knowledge.{
  OperationIndex,
  PaginatedIndex,
  ServiceIndex,
  TopDownIndex
}
import software.amazon.smithy.model.loader.Prelude
import software.amazon.smithy.model.neighbor.Walker
import software.amazon.smithy.model.shapes.*
import software.amazon.smithy.model.traits.*
import software.amazon.smithy.model.Model
import smithy.scala.codegen.ir.*

/**
  * Interpret Smithy semantics before applying any target language's type and naming rules.
  */
object ModelAnalyzer {

  private val synthetic = ShapeId.from("smithy.api#synthetic")

  def analyze(model: Model, root: ShapeId): ModelIR = {
    val reachable = new Walker(model).walkShapes(model.expectShape(root)).asScala.toList
    // Walker omits implicit operation inputs and outputs. Keep their Unit target resolvable.
    val unit      = ShapeId.from("smithy.api#Unit")
    val needsUnit = reachable.exists {
      case op: OperationShape => op.getInputShape.equals(unit) || op.getOutputShape.equals(unit)
      case _                  => false
    }
    val closure =
      if (needsUnit && !reachable.exists(_.getId.equals(unit))) model.expectShape(unit) :: reachable
      else reachable
    val definitions = closure.iterator
      .filterNot(_.isMemberShape)
      .map { shape =>
        val input   = shape.hasTrait(classOf[InputTrait])
        val members = SchemaAnalysis.members(shape).map { m =>
          val required = m.hasTrait(classOf[RequiredTrait])
          val optional = m.hasTrait(classOf[ClientOptionalTrait]) || (input && !required)
          MemberDef(
            m.getMemberName,
            m.getTarget,
            m.getAllTraits.asScala.toMap,
            required,
            optional,
            m.getTrait(classOf[DefaultTrait]).toScala.map(_.toNode)
          )
        }
        val values = shape match {
          case e: EnumShape    => e.getEnumValues.asScala.toList
          case e: IntEnumShape => e.getEnumValues.asScala.toList.map((k, v) => k -> v.toString)
          case _               => Nil
        }
        shape.getId -> ShapeDef(
          shape.getId,
          shape.getType,
          shape.getAllTraits.asScala.toMap,
          members,
          values,
          Prelude.isPreludeShape(shape.getId),
          (shape.isListShape || shape.isMapShape) && shape.hasTrait(synthetic)
        )
      }
      .toMap
    new ModelIR(root, definitions, closure)
  }

  def service(model: Model, id: ShapeId): ServiceDef = {
    val service        = model.expectShape(id, classOf[ServiceShape])
    val graph          = analyze(model, id)
    val services       = ServiceIndex.of(model)
    val operations     = OperationIndex.of(model)
    val paginated      = PaginatedIndex.of(model)
    val protocols      = services.getProtocols(service).keySet.asScala.toList
    val protocolTraits = protocols.sortBy(_.toString).flatMap { protocol =>
      model
        .getShape(protocol)
        .toScala
        .flatMap(_.getTrait(classOf[ProtocolDefinitionTrait]).toScala)
        .fold(List.empty[ShapeId])(_.getTraits.asScala.toList)
    }
    val ops = TopDownIndex
      .of(model)
      .getContainedOperations(service)
      .asScala
      .toList
      .sortBy(_.getId.getName)
      .map { op =>
        val input     = op.getInputShape
        val output    = op.getOutputShape
        val streaming = List(input, output).exists { io =>
          graph(io).members.exists { member =>
            val target = graph(member.target)
            target.shapeType == ShapeType.UNION && target.hasTrait(StreamingTrait.ID)
          }
        }
        val page = paginated
          .getPaginationInfo(service, op)
          .toScala
          .map(info =>
            Pagination(
              info.getInputTokenMember.getMemberName,
              info.getOutputTokenMemberPath.asScala.toList.map(_.getMemberName)
            )
          )
        OperationDef(
          op.getId,
          input,
          output,
          operations.getErrors(service, op).asScala.toList.map(_.getId),
          services.getEffectiveAuthSchemes(service, op).keySet.asScala.toList,
          page,
          streaming
        )
      }
    val names = graph.shapes.keysIterator
      .map(key => key -> service.getContextualName(model.expectShape(key)))
      .toMap
    val aws = service.getTrait(classOf[ServiceTrait]).toScala
    ServiceDef(
      graph,
      names,
      protocols,
      protocolTraits,
      ops,
      service.getVersion,
      aws.map(_.getSdkId).getOrElse(id.getName),
      aws.map(_.getEndpointPrefix),
      service.getTrait(classOf[SigV4Trait]).toScala.map(_.getName)
    )
  }

}
