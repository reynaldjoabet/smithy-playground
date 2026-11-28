// FAPI 2.0 in Smithy: a trait that puts a service under the FAPI 2.0 Security Profile (OpenID
// Foundation, Final, February 2025) and, optionally, FAPI 2.0 Message Signing (Final, September 2025).
// It sits on top of oauth#oauth2 (oauth.smithy, next to this file), which it requires.
// Section numbers below are the Security Profile's unless marked "MS" (Message Signing).
// Listed in ../manifest. The validators in smithy.scala.codegen.fapi check the rules a model can
// show; the rest are the authorization server's job; see docs/smithy/fapi.md.
$version: "2.1"

namespace fapi

/// The service follows the FAPI 2.0 Security Profile. On top of `@oauth#oauth2`, that means (checked
/// by the validators):
/// - every operation requires `oauth#oauth2`, and only it: no anonymous calls, and no plain bearer,
///   basic or API-key schemes (5.3.2.1 item 4, 5.3.4);
/// - `oauth2.senderConstraints` is not empty: tokens are DPoP- or mTLS-bound (5.3.2.1 item 5);
/// - `oauth2.grantTypes` doesn't list `client_credentials`, which the profile doesn't cover (a warning).
/// And, for the authorization server named by `oauth2.issuer` (not visible in this model): PAR
/// (RFC 9126), PKCE with S256, `iss` in the authorization response (RFC 9207), confidential clients
/// only, codes valid for at most 60 seconds, and PS256, ES256 or Ed25519 signatures.
@trait(selector: "service[trait|oauth#oauth2]")
structure fapi2 {
    /// How clients authenticate to the authorization server (5.3.2.1 item 6). Client secrets are not
    /// allowed, so they can't be written here.
    @required
    @length(min: 1)
    clientAuthentication: ClientAuthMethods

    /// Which messages are signed, per FAPI 2.0 Message Signing. Absent: none.
    messageSigning: MessageSigning
}

/// A client authentication method, by its registered name (RFC 8705, OpenID Connect Core §9).
enum ClientAuthMethod {
    /// A JWT signed with the client's private key, sent as `client_assertion`.
    PRIVATE_KEY_JWT = "private_key_jwt"

    /// Mutual TLS with a certificate from a CA (RFC 8705 §2.1).
    TLS_CLIENT_AUTH = "tls_client_auth"

    /// Mutual TLS with a self-signed certificate the client registered (RFC 8705 §2.2).
    SELF_SIGNED_TLS_CLIENT_AUTH = "self_signed_tls_client_auth"
}

@uniqueItems
list ClientAuthMethods {
    member: ClientAuthMethod
}

/// FAPI 2.0 Message Signing: which messages carry a signature that can be kept as evidence.
structure MessageSigning {
    /// Authorization requests are signed request objects (JAR, RFC 9101), sent to the PAR endpoint (MS 5.3).
    signedAuthorizationRequests: Boolean = false

    /// Authorization responses are signed JWTs (JARM, `response_mode=jwt`) (MS 5.4).
    signedAuthorizationResponses: Boolean = false

    /// Token introspection responses are signed JWTs (RFC 9701) (MS 5.5).
    signedIntrospectionResponses: Boolean = false
}
