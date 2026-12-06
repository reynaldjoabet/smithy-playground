package smithy.scala.traits

import java.nio.file.{Files, Path}

import scala.jdk.CollectionConverters.*

import software.amazon.smithy.model.shapes.ShapeId
import software.amazon.smithy.model.traits.{AuthDefinitionTrait, ProtocolDefinitionTrait}
import software.amazon.smithy.model.validation.Severity
import software.amazon.smithy.model.Model

/**
  * The OAuth 2.1 and FAPI 2.0 definitions (resources/META-INF/smithy/fapi/) and their validators
  * (smithy.scala.traits.fapi), on the two example models in test resources fapi/: a payments API
  * and the authorization server behind it. Each failing case breaks one rule in an otherwise valid
  * model.
  */
class FapiSpec extends munit.FunSuite {

  private def resource(name: String): String =
    new String(getClass.getResourceAsStream(s"/fapi/$name").readAllBytes(), "UTF-8")

  private val payments   = resource("payments.smithy")
  private val authServer = resource("authorization-server.smithy")

  private def file(text: String): Path =
    Files.writeString(Files.createTempFile("fapi", ".smithy"), text)

  /**
    * Every event, without failing on errors.
    */
  private def events(text: String) =
    Model
      .assembler(getClass.getClassLoader)
      .discoverModels(getClass.getClassLoader)
      .addImport(file(text))
      .assemble()
      .getValidationEvents
      .asScala
      .toList

  /**
    * Loads strictly, failing on any ERROR or DANGER event, the way the generator's ModelLoader
    * does.
    */
  private def load(path: Path): Model =
    Model
      .assembler(getClass.getClassLoader)
      .discoverModels(getClass.getClassLoader)
      .addImport(path)
      .assemble()
      .unwrap()

  private def errors(text: String): String = intercept[Exception](load(file(text))).getMessage

  private def edit(text: String, from: String, to: String): String = {
    assert(text.contains(from), s"the example doesn't contain: $from")
    text.replace(from, to)
  }

  test("the payments API loads strictly, with no events from the validators") {
    val m = load(file(payments))
    assert(m.expectShape(ShapeId.from("oauth#oauth2")).hasTrait(classOf[AuthDefinitionTrait]))
    val ours =
      events(payments).filter(e => e.getId.startsWith("OAuth") || e.getId.startsWith("Fapi2"))
    assertEquals(ours, Nil)
  }

  test("the authorization server loads strictly, with oauthFormJson as its protocol") {
    val m = load(file(authServer))
    assert(
      m.expectShape(ShapeId.from("oauth#oauthFormJson")).hasTrait(classOf[ProtocolDefinitionTrait])
    )
    assertEquals(events(authServer).filter(_.getId.startsWith("OAuth")), Nil)
  }

  // What the trait shapes alone reject, before any validator runs.

  test("traits: OAuth 2.1 has no password or implicit grant") {
    val e = errors(
      edit(
        payments,
        "grantTypes: [\"authorization_code\", \"refresh_token\"]",
        "grantTypes: [\"password\"]"
      )
    )
    assert(e.contains("oauth#GrantType` must be one of") && !e.contains("`password`,"), e)
  }

  test("traits: the issuer must be https") {
    val e = errors(edit(payments, "\"https://auth.example.com\"", "\"http://auth.example.com\""))
    assert(e.contains("`oauth#oauth2`.issuer") && e.contains("must match regular expression"), e)
  }

  test("traits: FAPI 2.0 has no client secrets") {
    val e = errors(
      edit(
        payments,
        "clientAuthentication: [\"private_key_jwt\"]",
        "clientAuthentication: [\"client_secret_basic\"]"
      )
    )
    assert(e.contains("`fapi#fapi2`.clientAuthentication.0") && e.contains("must be one of"), e)
  }

  test("traits: @fapi2 needs @oauth2 on the same service") {
    val e =
      errors("$version: \"2.1\"\nnamespace t\n\n@fapi#fapi2(clientAuthentication: [\"private_key_jwt\"])\nservice S {}\n")
    assert(e.contains("fapi#fapi2") && e.contains("cannot be applied"), e)
  }

  // OAuthScopesValidator

  test("scopes: an operation may only name declared scopes (OAuthScopes)") {
    val e = errors(edit(payments, "@scopes([\"payments:read\"])", "@scopes([\"payments:refund\"])"))
    assert(e.contains("OAuthScopes") && e.contains("Scope `payments:refund` isn't declared"), e)
  }

  test("scopes: an operation without scopes is a warning (OAuthScopes)") {
    val ev = events(edit(payments, "@scopes([\"payments:read\"])\n", ""))
      .filter(_.getId == "OAuthScopes")
    assertEquals(ev.map(_.getSeverity), List(Severity.WARNING))
    assert(ev.head.getMessage.contains("any token from the issuer can call it"), ev.toString)
  }

  // OAuthTokenPlacementValidator

  test("placement: no access token in the query string (OAuthTokenPlacement)") {
    val e = errors(
      edit(
        payments,
        "        @httpLabel\n        paymentId: String\n",
        "        @httpLabel\n        paymentId: String\n\n        @httpQuery(\"access_token\")\n        token: String\n"
      )
    )
    assert(
      e.contains("OAuthTokenPlacement") && e.contains("must not be sent in the query string"),
      e
    )
  }

  test("placement: the DPoP header belongs to the auth scheme (OAuthTokenPlacement)") {
    val e = errors(edit(payments, "@httpHeader(\"Idempotency-Key\")", "@httpHeader(\"DPoP\")"))
    assert(
      e.contains("OAuthTokenPlacement") && e.contains(
        "the `DPoP` header belongs to the auth scheme"
      ),
      e
    )
  }

  test(
    "placement: Smithy itself rejects an Authorization or WWW-Authenticate member (HttpHeaderTrait)"
  ) {
    val e =
      errors(edit(payments, "@httpHeader(\"Idempotency-Key\")", "@httpHeader(\"Authorization\")"))
    assert(
      e.contains("HttpHeaderTrait") && e.contains(
        "`Authorization` is not an allowed HTTP header binding"
      ),
      e
    )
  }

  // Fapi2Validator

  test("fapi2: tokens must be sender-constrained (Fapi2)") {
    val e = errors(edit(payments, "    senderConstraints: [\"dpop\"]\n", ""))
    assert(e.contains("Fapi2") && e.contains("only sender-constrained tokens"), e)
  }

  test("fapi2: no anonymous operations (Fapi2)") {
    val e = errors(edit(payments, "@readonly\n@scopes", "@readonly\n@optionalAuth\n@scopes"))
    assert(e.contains("Fapi2") && e.contains("can't be called anonymously"), e)
  }

  test("fapi2: no plain bearer tokens beside oauth2 (Fapi2)") {
    val e =
      errors(edit(payments, "@auth([oauth2])", "@httpBearerAuth\n@auth([oauth2, httpBearerAuth])"))
    assert(e.contains("Fapi2") && e.contains("also accepts: smithy.api#httpBearerAuth"), e)
  }

  test("fapi2: an operation that drops oauth2 (Fapi2)") {
    val e =
      errors(edit(payments, "@readonly\n@scopes([\"payments:read\"])\n", "@readonly\n@auth([])\n"))
    assert(
      e.contains("Fapi2") && e.contains(
        "must require oauth#oauth2, but this one requires: nothing"
      ),
      e
    )
  }

  test("fapi2: client_credentials is a warning (Fapi2)") {
    val ev = events(
      edit(payments, "\"refresh_token\"]", "\"refresh_token\", \"client_credentials\"]")
    ).filter(_.getId == "Fapi2")
    assertEquals(ev.map(_.getSeverity), List(Severity.WARNING))
  }

  // OAuthFormJsonValidator

  test("form: a form field holds one value (OAuthFormJson)") {
    val e = errors(
      edit(
        authServer,
        "        scope: String\n\n        state: String",
        "        scope: StringList\n\n        state: String"
      )
    )
    assert(
      e.contains("OAuthFormJson") && e.contains("targets the list `example.auth#StringList`"),
      e
    )
  }

  test("form: POST or GET only (OAuthFormJson)") {
    val e = errors(
      edit(
        authServer,
        "@http(method: \"POST\", uri: \"/token\")",
        "@http(method: \"PUT\", uri: \"/token\")"
      )
    )
    assert(e.contains("OAuthFormJson") && e.contains("use POST or GET, not PUT"), e)
  }

  test("form: every operation needs @http (OAuthFormJson)") {
    val e = errors(edit(authServer, "@http(method: \"POST\", uri: \"/token\")\n", ""))
    assert(e.contains("OAuthFormJson") && e.contains("has no @http"), e)
  }

}
