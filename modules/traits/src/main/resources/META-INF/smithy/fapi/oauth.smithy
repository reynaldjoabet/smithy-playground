// OAuth 2.1 in Smithy: an auth scheme for the APIs that accept access tokens (resource servers), a
// trait for the scopes each operation needs, and a protocol for the authorization server's own
// endpoints. Based on draft-ietf-oauth-v2-1-17 (October 2026), which is still an Internet-Draft.
// FAPI 2.0, which tightens all of this, is in fapi.smithy next to this file.
// Listed in ../manifest, so ModelLoader (discoverModels) finds it on the classpath. The validators in
// smithy.scala.codegen.fapi check what the traits can't express; see docs/smithy/fapi.md.
$version: "2.1"

namespace oauth

/// OAuth 2.1 access tokens, as the service's operations accept them: an auth scheme, listed in
/// `@auth` like `@httpBearerAuth`.
///
/// The client sends the token in the `Authorization` header, never in the query string:
/// - `Authorization: Bearer <token>` for a bearer token (RFC 6750 §2.1);
/// - `Authorization: DPoP <token>` plus a `DPoP` proof header for a DPoP-bound token (RFC 9449 §7.1);
/// - `Authorization: Bearer <token>` over a TLS connection with the client's certificate for a
///   certificate-bound token (RFC 8705).
@authDefinition(traits: [scopes])
@trait(selector: "service")
structure oauth2 {
    /// The authorization server's issuer identifier (RFC 8414). Clients read every endpoint from
    /// `<issuer>/.well-known/oauth-authorization-server`, so the model names no other URL.
    @required
    issuer: HttpsUrl

    /// Every scope the service's operations may require, with what it grants. `@scopes` on an
    /// operation may only name scopes listed here.
    @required
    @length(min: 1)
    scopes: ScopeDescriptions

    /// The grants a client may use to get a token for this service. OAuth 2.1 removed the implicit
    /// and password grants, so they can't be written here.
    @required
    @length(min: 1)
    grantTypes: GrantTypes

    /// How the service's tokens are bound to the client that got them. Empty or absent: plain
    /// bearer tokens, which anyone holding them can use.
    senderConstraints: SenderConstraints
}

/// The scopes a caller's access token must carry to call this operation: all of them.
@trait(selector: "operation")
@uniqueItems
@length(min: 1)
list scopes {
    member: ScopeToken
}

/// The HTTP protocol of an OAuth authorization server's own endpoints: pushed authorization requests
/// (RFC 9126), token (RFC 6749 §3.2), revocation (RFC 7009), introspection (RFC 7662) and metadata
/// (RFC 8414). None of Smithy's protocols fits them: they take a form and answer in JSON.
/// - Requests: the method and path from `@http`. A POST's input members are the fields of an
///   `application/x-www-form-urlencoded` body, under their member names (`client_id`, `grant_type`).
///   A GET has no body.
/// - Responses: an `application/json` body, one field per output member, under its member name.
/// - Errors: a JSON body `{"error": "<code>", "error_description": "..."}` (RFC 6749 §5.2), with the
///   status from `@httpError`.
/// - `@httpHeader` binds headers, such as the `DPoP` proof on a token request.
/// Member names are the wire names, so the protocol has no renaming trait.
@protocolDefinition(
    traits: [
        smithy.api#http
        smithy.api#httpError
        smithy.api#httpHeader
        smithy.api#httpResponseCode
        smithy.api#required
    ]
    noInlineDocumentSupport: true
)
@trait(selector: "service")
structure oauthFormJson {}

/// An `https` URL.
@pattern("^https://[^\\s]+$")
string HttpsUrl

/// A scope token (RFC 6749 §3.3): printable ASCII, no spaces, quotes or backslashes.
@pattern("^[\\x21\\x23-\\x5B\\x5D-\\x7E]+$")
string ScopeToken

map ScopeDescriptions {
    key: ScopeToken
    value: String
}

/// The grants OAuth 2.1 keeps.
enum GrantType {
    AUTHORIZATION_CODE = "authorization_code"
    REFRESH_TOKEN = "refresh_token"
    CLIENT_CREDENTIALS = "client_credentials"
}

@uniqueItems
list GrantTypes {
    member: GrantType
}

/// How an access token is bound to its client.
enum SenderConstraint {
    /// DPoP (RFC 9449): each request carries a proof signed with the client's key.
    DPOP = "dpop"

    /// Mutual TLS (RFC 8705): the token is bound to the client's TLS certificate.
    MTLS = "mtls"
}

@uniqueItems
list SenderConstraints {
    member: SenderConstraint
}
