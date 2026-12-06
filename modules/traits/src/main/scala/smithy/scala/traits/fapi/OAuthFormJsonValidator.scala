package smithy.scala.traits.fapi

import java.util.List as JList

import scala.jdk.CollectionConverters.*
import scala.jdk.OptionConverters.*

import software.amazon.smithy.model.shapes.{OperationShape, ServiceShape, ShapeType}
import software.amazon.smithy.model.traits.{HttpHeaderTrait, HttpTrait}
import software.amazon.smithy.model.validation.{AbstractValidator, ValidationEvent}
import software.amazon.smithy.model.Model

/**
  * Checks the operations of an `@oauth#oauthFormJson` service against what the protocol can send:
  *   - every operation has `@http`, with `POST` or `GET`;
  *   - a `GET` has no input members, since it has no body and the protocol binds nothing else;
  *   - a `POST`'s body members are flat: a form field holds one value, so structures, unions,
  *     lists, maps, documents and blobs can't be form fields.
  */
final class OAuthFormJsonValidator extends AbstractValidator {

  private val flat = Set(
    ShapeType.STRING,
    ShapeType.ENUM,
    ShapeType.BOOLEAN,
    ShapeType.BYTE,
    ShapeType.SHORT,
    ShapeType.INTEGER,
    ShapeType.INT_ENUM,
    ShapeType.LONG,
    ShapeType.BIG_INTEGER,
    ShapeType.BIG_DECIMAL,
    ShapeType.TIMESTAMP
  ).map(_.toString)

  override def validate(model: Model): JList[ValidationEvent] =
    FapiTraits
      .servicesWith(model, FapiTraits.OAuthFormJson)
      .flatMap(validateService(model, _))
      .asJava

  private def validateService(model: Model, service: ServiceShape): List[ValidationEvent] =
    FapiTraits.operations(model, service).flatMap(validateOperation(model, service, _))

  private def validateOperation(
      model: Model,
      service: ServiceShape,
      op: OperationShape
  ): List[ValidationEvent] =
    op.getTrait(classOf[HttpTrait]).toScala match {
      case None =>
        List(error(op, s"Operation is part of `${service.getId}`, which uses @oauth#oauthFormJson, but has no @http."))
      case Some(http) =>
        val body = model
          .expectShape(op.getInputShape)
          .members
          .asScala
          .toList
          .filterNot(_.hasTrait(classOf[HttpHeaderTrait]))
        http.getMethod match {
          case "GET" =>
            body.map(m =>
              error(
                m,
                "A GET in @oauth#oauthFormJson has no body, so its input can't have members other than headers."
              )
            )
          case "POST" =>
            body.flatMap { m =>
              val target = model.expectShape(m.getTarget)
              Option.when(!flat(target.getType.toString))(
                error(m, s"A form field holds one value, but this member targets the ${target.getType} `${target.getId}`.")
              )
            }
          case other =>
            List(error(op, s"@oauth#oauthFormJson operations use POST or GET, not $other."))
        }
    }

}
