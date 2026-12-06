package smithy.scala.traits.fapi

import java.util.List as JList

import scala.jdk.CollectionConverters.*

import software.amazon.smithy.model.shapes.ServiceShape
import software.amazon.smithy.model.traits.OptionalAuthTrait
import software.amazon.smithy.model.validation.{AbstractValidator, ValidationEvent}
import software.amazon.smithy.model.Model

/**
  * Checks a `@fapi#fapi2` service against the parts of the FAPI 2.0 Security Profile a model shows:
  *   - `@oauth#oauth2(senderConstraints: ...)` is not empty: the profile allows only
  *     sender-constrained tokens (5.3.2.1 items 4 and 5);
  *   - every operation requires `oauth#oauth2` and no other scheme: no `@optionalAuth`, no
  *     `@auth([])`, and no plain bearer, basic, digest or API-key scheme, which would accept
  *     unconstrained credentials;
  *   - a warning when `oauth2.grantTypes` lists `client_credentials`: the profile analyses the
  *     authorization code flow (and CIBA) only (5.3.2.1 note 2).
  */
final class Fapi2Validator extends AbstractValidator {

  override def validate(model: Model): JList[ValidationEvent] =
    FapiTraits.servicesWith(model, FapiTraits.Fapi2).flatMap(validateService(model, _)).asJava

  private def validateService(model: Model, service: ServiceShape): List[ValidationEvent] = {
    val oauth2 = FapiTraits.node(service, FapiTraits.OAuth2)

    val unconstrained = Option.when(FapiTraits.strings(oauth2, "senderConstraints").isEmpty)(
      error(
        service,
        "FAPI 2.0 allows only sender-constrained tokens: @oauth#oauth2 needs `senderConstraints` with `dpop`, `mtls` or both."
      )
    )
    val clientCredentials =
      Option.when(FapiTraits.strings(oauth2, "grantTypes").contains("client_credentials"))(
        warning(
          service,
          "The FAPI 2.0 Security Profile covers the authorization code flow; `client_credentials` isn't part of what it analyses."
        )
      )
    val operations = FapiTraits.operations(model, service).flatMap { op =>
      val schemes = FapiTraits.effectiveAuth(model, service, op)
      if (op.hasTrait(classOf[OptionalAuthTrait]))
        List(error(op, s"Operations of FAPI 2.0 service `${service.getId}` can't be called anonymously: remove @optionalAuth."))
      else if (!schemes.contains(FapiTraits.OAuth2))
        List(error(op, s"Operations of FAPI 2.0 service `${service.getId}` must require oauth#oauth2, but this one requires: ${show(schemes)}."))
      else if (schemes.size > 1)
        List(
          error(
            op,
            s"Operations of FAPI 2.0 service `${service.getId}` must accept only oauth#oauth2, but this one also accepts: ${show(schemes - FapiTraits.OAuth2)}."
          )
        )
      else Nil
    }
    unconstrained.toList ++ clientCredentials ++ operations
  }

  private def show(schemes: Set[software.amazon.smithy.model.shapes.ShapeId]): String =
    if (schemes.isEmpty) "nothing" else schemes.map(_.toString).toList.sorted.mkString(", ")

}
