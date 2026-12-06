// The authorization server behind payments.smithy, in the oauth#oauthFormJson protocol: its metadata,
// pushed authorization request and token endpoints, as a FAPI 2.0 client calls them.
// Loaded by FapiSpec, and explained in docs/smithy/fapi.md.
$version: "2.1"

namespace example.auth

use oauth#oauthFormJson

@oauthFormJson
service AuthorizationServer {
    version: "2026-11-29"
    operations: [GetMetadata, PushAuthorizationRequest, Token]
    errors: [OAuthError]
}

/// Authorization server metadata (RFC 8414). Clients start here, from the issuer alone.
@readonly
@http(method: "GET", uri: "/.well-known/oauth-authorization-server")
operation GetMetadata {
    output := {
        @required
        issuer: String

        @required
        pushed_authorization_request_endpoint: String

        @required
        authorization_endpoint: String

        @required
        token_endpoint: String

        @required
        jwks_uri: String

        /// FAPI 2.0 clients must use PAR, and the server says so.
        require_pushed_authorization_requests: Boolean

        code_challenge_methods_supported: StringList

        token_endpoint_auth_methods_supported: StringList

        dpop_signing_alg_values_supported: StringList

        /// RFC 9207: the authorization response carries `iss`.
        authorization_response_iss_parameter_supported: Boolean
    }
}

/// Pushed authorization request (RFC 9126). The client sends the authorization parameters here,
/// authenticated, and gets a `request_uri` to put in the browser redirect instead.
@http(method: "POST", uri: "/par", code: 201)
operation PushAuthorizationRequest {
    input := {
        @required
        client_id: String

        /// `code`: the only response type FAPI 2.0 allows.
        @required
        response_type: String

        @required
        redirect_uri: String

        scope: String

        state: String

        /// PKCE (RFC 7636): BASE64URL(SHA-256(code_verifier)).
        @required
        code_challenge: String

        /// `S256`, the only method FAPI 2.0 allows.
        @required
        code_challenge_method: String

        /// With FAPI 2.0 Message Signing: all of the above in a signed request object (JAR, RFC 9101).
        request: String

        /// `urn:ietf:params:oauth:client-assertion-type:jwt-bearer` for private_key_jwt.
        client_assertion_type: String

        /// The client's signed JWT (private_key_jwt). Absent when the client uses mutual TLS.
        client_assertion: String

        /// The JWK thumbprint of the client's DPoP key: binds the authorization code to it (RFC 9449 §10).
        dpop_jkt: String
    }
    output := {
        @required
        request_uri: String

        /// Seconds; FAPI 2.0 requires less than 600.
        @required
        expires_in: Integer
    }
}

/// The token endpoint (RFC 6749 §3.2): exchanges a code or a refresh token for an access token.
@http(method: "POST", uri: "/token")
operation Token {
    input := {
        /// A DPoP proof (RFC 9449 §4): the issued token is bound to its key.
        @httpHeader("DPoP")
        dpop: String

        @required
        grant_type: String

        code: String

        redirect_uri: String

        /// PKCE: the secret whose hash was sent as `code_challenge`.
        code_verifier: String

        refresh_token: String

        client_assertion_type: String

        client_assertion: String
    }
    output := {
        @required
        access_token: String

        /// `DPoP` for a DPoP-bound token, `Bearer` otherwise.
        @required
        token_type: String

        expires_in: Integer

        refresh_token: String

        scope: String
    }
}

/// An error from the token or PAR endpoint (RFC 6749 §5.2).
@error("client")
@httpError(400)
structure OAuthError {
    /// `invalid_request`, `invalid_client`, `invalid_grant`, `unauthorized_client`,
    /// `unsupported_grant_type`, `invalid_scope`, or `invalid_dpop_proof` (RFC 9449).
    @required
    error: String

    error_description: String
}

list StringList {
    member: String
}
