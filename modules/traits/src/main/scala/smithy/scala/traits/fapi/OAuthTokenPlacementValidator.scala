package smithy.scala.traits.fapi

import java.util.List as JList

import scala.jdk.CollectionConverters.*
import scala.jdk.OptionConverters.*

import software.amazon.smithy.model.shapes.{MemberShape, ServiceShape}
import software.amazon.smithy.model.traits.{HttpHeaderTrait, HttpQueryTrait}
import software.amazon.smithy.model.validation.{AbstractValidator, ValidationEvent}
import software.amazon.smithy.model.Model

/**
  * In a service with `@oauth#oauth2`, the auth scheme owns the token: no input member may carry it.
  *   - `@httpQuery("access_token")` is an error: OAuth 2.1 and FAPI 2.0 (5.3.4 item 2) forbid
  *     tokens in the query string, where logs and `Referer` headers keep them.
  *   - `@httpHeader("DPoP")` is an error: the client's auth layer writes the DPoP proof, and a
  *     member bound to it would compete with it. Smithy itself already rejects `Authorization` and
  *     `WWW-Authenticate` bindings (HttpHeaderTrait, a DANGER), so this only adds `DPoP`.
  */
final class OAuthTokenPlacementValidator extends AbstractValidator {

  private val authHeaders = Set("dpop")

  override def validate(model: Model): JList[ValidationEvent] =
    FapiTraits.servicesWith(model, FapiTraits.OAuth2).flatMap(validateService(model, _)).asJava

  private def validateService(model: Model, service: ServiceShape): List[ValidationEvent] =
    FapiTraits.operations(model, service).flatMap { op =>
      model.expectShape(op.getInputShape).members.asScala.toList.flatMap(check(service, _))
    }

  private def check(service: ServiceShape, member: MemberShape): Option[ValidationEvent] = {
    val query =
      member.getTrait(classOf[HttpQueryTrait]).toScala.map(_.getValue).filter(_ == "access_token")
    val header = member
      .getTrait(classOf[HttpHeaderTrait])
      .toScala
      .map(_.getValue)
      .filter(h => authHeaders(h.toLowerCase))
    query
      .map(_ =>
        error(member, s"Service `${service.getId}` uses @oauth#oauth2: access tokens must not be sent in the query string (`access_token`).")
      )
      .orElse(
        header.map(h =>
          error(member, s"Service `${service.getId}` uses @oauth#oauth2: the `$h` header belongs to the auth scheme and can't be bound to a member.")
        )
      )
  }

}
