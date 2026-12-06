// A resource server under FAPI 2.0: a payments API that accepts only DPoP-bound OAuth 2.1 tokens.
// Loaded by FapiSpec, and explained in docs/smithy/fapi.md.
$version: "2.1"

namespace example.payments

use aws.protocols#restJson1
use fapi#fapi2
use oauth#oauth2
use oauth#scopes

@restJson1
@oauth2(
    issuer: "https://auth.example.com"
    scopes: {
        "payments:read": "Read payments and their status"
        "payments:write": "Initiate payments"
    }
    grantTypes: ["authorization_code", "refresh_token"]
    senderConstraints: ["dpop"]
)
@fapi2(
    clientAuthentication: ["private_key_jwt"]
    messageSigning: { signedAuthorizationRequests: true }
)
@auth([oauth2])
service Payments {
    version: "2026-11-29"
    operations: [CreatePayment, GetPayment]
    errors: [InvalidToken, InsufficientScope]
}

@scopes(["payments:write"])
@http(method: "POST", uri: "/payments", code: 201)
operation CreatePayment {
    input := {
        @required
        @httpHeader("Idempotency-Key")
        idempotencyKey: String

        @required
        amount: Amount

        @required
        creditorIban: String
    }
    output := {
        @required
        paymentId: String

        @required
        status: PaymentStatus
    }
}

@readonly
@scopes(["payments:read"])
@http(method: "GET", uri: "/payments/{paymentId}")
operation GetPayment {
    input := {
        @required
        @httpLabel
        paymentId: String
    }
    output := {
        @required
        paymentId: String

        @required
        status: PaymentStatus
    }
}

structure Amount {
    /// Minor units: 1050 is 10.50.
    @required
    value: Long

    @required
    @pattern("^[A-Z]{3}$")
    currency: String
}

enum PaymentStatus {
    PENDING
    SETTLED
    REJECTED
}

/// The token is missing, expired, revoked, or its DPoP proof doesn't match (RFC 6750 §3.1, RFC 9449 §7.1).
/// The response also carries a `WWW-Authenticate` challenge, such as
/// `DPoP error="invalid_token", algs="ES256 PS256"`. The auth layer writes it: Smithy doesn't let a
/// member bind `WWW-Authenticate` (or `Authorization`).
@error("client")
@httpError(401)
structure InvalidToken {
    /// Set when the server wants a fresh DPoP nonce in the next proof (RFC 9449 §8).
    @httpHeader("DPoP-Nonce")
    dpopNonce: String

    message: String
}

/// The token is valid but lacks a scope the operation requires (RFC 6750 §3.1).
/// The auth layer adds `WWW-Authenticate: DPoP error="insufficient_scope", scope="payments:write"`.
@error("client")
@httpError(403)
structure InsufficientScope {
    message: String
}
