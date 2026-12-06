package smithy.scala.traits.fapi

import java.util.List as JList

import scala.jdk.CollectionConverters.*

import software.amazon.smithy.model.shapes.ServiceShape
import software.amazon.smithy.model.validation.{AbstractValidator, ValidationEvent}
import software.amazon.smithy.model.Model

/**
  * Checks `@oauth#scopes` against the service:
  *   - an error for a scope the service's `@oauth#oauth2(scopes: ...)` doesn't declare;
  *   - an error for `@oauth#scopes` on an operation that no `@oauth#oauth2` service contains;
  *   - a warning for an operation that accepts `oauth#oauth2` tokens but names no scopes, so that
  *     any token from the issuer can call it.
  */
final class OAuthScopesValidator extends AbstractValidator {

  override def validate(model: Model): JList[ValidationEvent] = {
    val services  = FapiTraits.servicesWith(model, FapiTraits.OAuth2)
    val inService = services.flatMap(FapiTraits.operations(model, _)).map(_.getId).toSet
    val orphans   = model
      .getShapesWithTrait(FapiTraits.Scopes)
      .asScala
      .toList
      .sortBy(_.getId.toString)
      .filterNot(op => inService.contains(op.getId))
      .map(op =>
        error(op, "Operation has @oauth#scopes but isn't part of any service with @oauth#oauth2.")
      )
    (services.flatMap(validateService(model, _)) ++ orphans).asJava
  }

  private def validateService(model: Model, service: ServiceShape): List[ValidationEvent] = {
    val declared = FapiTraits
      .node(service, FapiTraits.OAuth2)
      .getObjectMember("scopes")
      .get
      .getMembers
      .keySet
      .asScala
      .map(_.getValue)
      .toSet
    FapiTraits.operations(model, service).flatMap { op =>
      val scopes     = FapiTraits.scopes(op)
      val undeclared = scopes.filterNot(declared).map { scope =>
        error(op, s"Scope `$scope` isn't declared in the @oauth#oauth2 scopes of service `${service.getId}`.")
      }
      val usesOAuth = FapiTraits.effectiveAuth(model, service, op).contains(FapiTraits.OAuth2)
      val unscoped  =
        if (usesOAuth && scopes.isEmpty)
          List(warning(op, s"Operation accepts oauth#oauth2 tokens from service `${service.getId}` but has no @oauth#scopes, so any token from the issuer can call it."))
        else Nil
      undeclared ++ unscoped
    }
  }

}
