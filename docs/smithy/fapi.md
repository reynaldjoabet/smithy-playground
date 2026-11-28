# OAuth 2.1 and FAPI 2.0 in Smithy

Smithy has no OAuth trait. `@httpBearerAuth` says "send a bearer token", and nothing about where the token comes from, which scopes an operation needs, or whether a stolen token still works ([HTTP and formats](http-and-formats.md#serialization-and-binding-traits)). This page adds those, as trait definitions, a protocol for the authorization server's endpoints, and validators that check the rules a model can show:
- **OAuth 2.1** ([draft-ietf-oauth-v2-1](https://datatracker.ietf.org/doc/draft-ietf-oauth-v2-1/), revision 17, October 2026; still an Internet-Draft): OAuth 2.0 with its security best practice folded in. No implicit or password grant, PKCE for every authorization code, exact redirect URIs, no tokens in the query string.
- **FAPI 2.0** (OpenID Foundation): a stricter profile of OAuth for banking, payments and health data. The [Security Profile](https://openid.net/specs/fapi-security-profile-2_0-final.html) has been Final since February 2025, and [Message Signing](https://openid.net/specs/fapi-message-signing-2_0-final.html) since September 2025.

Everything here is tested in [FapiSpec](../../modules/client-codegen/src/test/scala/smithy/scala/codegen/FapiSpec.scala) (19 tests).

## The files

| File | What it holds |
|---|---|
| [fapi/oauth.smithy](../../modules/client-codegen/src/main/resources/META-INF/smithy/fapi/oauth.smithy) | namespace `oauth`: the `@oauth2` auth scheme, `@scopes` for operations, and the `@oauthFormJson` protocol |
| [fapi/fapi.smithy](../../modules/client-codegen/src/main/resources/META-INF/smithy/fapi/fapi.smithy) | namespace `fapi`: the `@fapi2` profile trait, client authentication methods, and Message Signing options |
| [codegen/fapi/](../../modules/client-codegen/src/main/scala/smithy/scala/codegen/fapi) | `FapiTraits` and four validators, registered in `META-INF/services` like the [JSON-RPC ones](new-protocol-json-rpc.md) |
| [payments.smithy](../../modules/client-codegen/src/test/resources/fapi/payments.smithy) | an example resource server: a payments API under FAPI 2.0, with DPoP-bound tokens |
| [authorization-server.smithy](../../modules/client-codegen/src/test/resources/fapi/authorization-server.smithy) | the example authorization server behind it: metadata, PAR and token endpoints, in `@oauthFormJson` |

Both definition files are listed in `META-INF/smithy/manifest`, so `ModelLoader` finds them on the classpath, and a model uses them with `use oauth#oauth2` and `use fapi#fapi2` without importing a file. Like the JSON-RPC definition, the VS Code language server doesn't see them, because it only loads the jars in `smithy-build.json`.

## Three parties, two models

OAuth has three parties. Two of them serve HTTP APIs, and each gets its own Smithy model:

| Party | What it does | Its model |
|---|---|---|
| **Client** | gets a token, then calls the API with it | none: it's what a generator would produce from the other two |
| **Authorization server** | authenticates the client and the user, and issues tokens | [authorization-server.smithy](../../modules/client-codegen/src/test/resources/fapi/authorization-server.smithy), protocol `@oauthFormJson` |
| **Resource server** (the API) | accepts tokens and serves the data | [payments.smithy](../../modules/client-codegen/src/test/resources/fapi/payments.smithy), protocol `@restJson1`, auth `@oauth2`, profile `@fapi2` |

One FAPI 2.0 payment, from discovery to the API call:

```text
┌─ 1. Discover   client -> authorization server   GetMetadata (oauthFormJson) ─────────────────┐
│ GET /.well-known/oauth-authorization-server                                                  │
│ <- issuer, PAR, authorization and token endpoints, jwks_uri, DPoP algorithms                 │
│ the client knows only oauth2.issuer from the payments model; everything else comes from here │
└───────┬──────────────────────────────────────────────────────────────────────────────────────┘
        ▼
┌─ 2. Push the request   PushAuthorizationRequest (oauthFormJson) ─────────────────────────────┐
│ POST /par   client_id, response_type=code, redirect_uri, scope=payments:write,               │
│             code_challenge + code_challenge_method=S256 (PKCE), dpop_jkt,                    │
│             client_assertion (private_key_jwt), or a signed `request` (JAR)                  │
│ <- 201  request_uri, expires_in < 600                                                        │
└───────┬──────────────────────────────────────────────────────────────────────────────────────┘
        ▼
┌─ 3. The user consents   browser, not an API call: not in any model ──────────────────────────┐
│ GET /authorize?client_id=...&request_uri=...   (nothing else in the URL)                     │
│ <- redirect to redirect_uri?code=...&state=...&iss=https://auth.example.com                  │
│ the code lives at most 60 seconds; the client checks iss (RFC 9207)                          │
└───────┬──────────────────────────────────────────────────────────────────────────────────────┘
        ▼
┌─ 4. Get the token   Token (oauthFormJson) ───────────────────────────────────────────────────┐
│ POST /token   DPoP: <proof signed with the client's key>                                     │
│               grant_type=authorization_code, code, code_verifier, client_assertion           │
│ <- access_token, token_type=DPoP: the token is bound to that key (cnf.jkt)                   │
└───────┬──────────────────────────────────────────────────────────────────────────────────────┘
        ▼
┌─ 5. Call the API   CreatePayment (restJson1 + oauth2 + fapi2) ───────────────────────────────┐
│ POST /payments   Authorization: DPoP <access_token>                                          │
│                  DPoP: <a new proof: method, URL, hash of the token>                         │
│ the API checks the token, that the proof's key matches cnf.jkt, and @scopes(payments:write)  │
│ <- 201, or 401 InvalidToken (+ DPoP-Nonce), or 403 InsufficientScope                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

## Why `@oauth2` is an auth scheme and not a protocol

Smithy separates *how a call is encoded* from *how the caller proves who it is*:
- **A protocol** (`@protocolDefinition`) decides methods, paths, bodies and errors. The payments API keeps `@restJson1`; OAuth doesn't change its bodies.
- **An auth scheme** (`@authDefinition`) decides what credentials a request carries. `@httpBearerAuth` and `@aws.auth#sigv4` are auth schemes, and so is `@oauth#oauth2`. It goes in `@auth([...])`, so `ServiceIndex.getEffectiveAuthSchemes` and every generator that reads auth see it, and an operation can narrow it with its own `@auth`.

So a service has both, and they're independent:

```smithy
@restJson1                       // protocol: JSON bodies, @http bindings
@oauth2(                         // auth scheme: OAuth 2.1 access tokens
    issuer: "https://auth.example.com"
    scopes: {
        "payments:read": "Read payments and their status"
        "payments:write": "Initiate payments"
    }
    grantTypes: ["authorization_code", "refresh_token"]
    senderConstraints: ["dpop"]
)
@fapi2(                          // profile: the FAPI 2.0 rules on top
    clientAuthentication: ["private_key_jwt"]
    messageSigning: { signedAuthorizationRequests: true }
)
@auth([oauth2])
service Payments { ... }

@scopes(["payments:write"])
@http(method: "POST", uri: "/payments", code: 201)
operation CreatePayment { ... }
```

`@authDefinition(traits: [scopes])` on `oauth2` lists `@scopes` as a trait the scheme uses, the way `@protocolDefinition(traits: [...])` lists a protocol's traits ([traits to keep](scala-client.md#which-traits-the-generator-keeps)).

**The authorization server does need a protocol.** Its endpoints take an `application/x-www-form-urlencoded` body and answer in JSON, with errors as `{"error": "invalid_grant", "error_description": "..."}` (RFC 6749 §5.2). None of Smithy's protocols does that: `restJson1` sends JSON, and `awsQuery` sends a form but answers in XML. So `oauth.smithy` defines one, `@oauthFormJson`, named like Smithy's own protocols: a family prefix, then the wire (form in, JSON out). It has `noInlineDocumentSupport: true` because a form field can't hold a document. Its member names are the wire names (`client_id`, `code_verifier`), so it needs no renaming trait.

## The traits

| Trait | On | Holds | What its shape rejects by itself |
|---|---|---|---|
| `@oauth#oauth2` | service | `issuer`, `scopes` (name to description), `grantTypes`, `senderConstraints` | an `http://` issuer (`@pattern`), the `password` and `implicit` grants (not in the `GrantType` enum), a scope with a space or a quote (`ScopeToken`) |
| `@oauth#scopes` | operation | the scopes a token needs to call it: all of them | an empty list, a repeated scope |
| `@oauth#oauthFormJson` | service | nothing: it's a protocol | |
| `@fapi#fapi2` | service | `clientAuthentication`, and optional `messageSigning` | `client_secret_basic` and `client_secret_post` (not in the `ClientAuthMethod` enum), and any service without `@oauth2` (selector `service[trait|oauth#oauth2]`) |

The enums do a lot of the work. OAuth 2.1 removed the implicit and password grants, and FAPI 2.0 removed client secrets, so the enums have no values for them and a model that uses them doesn't load:

```text
[ERROR] example.payments#Payments: Error validating trait `oauth#oauth2`.grantTypes.0: String value
provided for `oauth#GrantType` must be one of the following values: `authorization_code`,
`client_credentials`, `refresh_token`
```

`messageSigning` covers the three messages FAPI 2.0 Message Signing signs:

| Member | What is signed | Spec |
|---|---|---|
| `signedAuthorizationRequests` | the authorization request, as a request object (JAR, RFC 9101) sent to the PAR endpoint | MS 5.3 |
| `signedAuthorizationResponses` | the authorization response, as a JWT (JARM, `response_mode=jwt`) | MS 5.4 |
| `signedIntrospectionResponses` | token introspection responses, as JWTs (RFC 9701) | MS 5.5 |

Message Signing doesn't sign the API's own requests and responses; RFC 9421 HTTP Message Signatures aren't part of it.

## The validators

The traits can't express rules that span shapes, such as "this operation's scopes are declared on its service". Four validators check those, in [codegen/fapi/](../../modules/client-codegen/src/main/scala/smithy/scala/codegen/fapi):

| Event id | Severity | Rule | Spec |
|---|---|---|---|
| `OAuthScopes` | ERROR | an operation's `@scopes` are all declared in its service's `oauth2.scopes` | |
| `OAuthScopes` | ERROR | `@scopes` only on operations of an `@oauth2` service | |
| `OAuthScopes` | WARNING | an operation that accepts `oauth2` tokens names at least one scope, or any token from the issuer can call it | FAPI 5.3.2.1 item 14 (least privilege) |
| `OAuthTokenPlacement` | ERROR | no input member is `@httpQuery("access_token")` | OAuth 2.1; FAPI 5.3.4 item 2 |
| `OAuthTokenPlacement` | ERROR | no input member is `@httpHeader("DPoP")`: the auth layer writes the proof | RFC 9449 |
| `Fapi2` | ERROR | `oauth2.senderConstraints` isn't empty: only DPoP- or mTLS-bound tokens | FAPI 5.3.2.1 items 4 and 5 |
| `Fapi2` | ERROR | every operation requires `oauth2` and nothing else: no `@optionalAuth`, no `@auth([])`, no `@httpBearerAuth` beside it | FAPI 5.3.4 items 1 and 5 |
| `Fapi2` | WARNING | `grantTypes` lists `client_credentials`, which the profile doesn't analyse | FAPI 5.3.2.1 note 2 |
| `OAuthFormJson` | ERROR | every operation of an `@oauthFormJson` service has `@http`, with `POST` or `GET` | RFC 6749 §3.2 |
| `OAuthFormJson` | ERROR | a `GET` has no body members; a `POST`'s body members are flat (a string, number, boolean, enum or timestamp) | form encoding |

One example, from adding `@httpBearerAuth` beside `oauth2`:

```text
[ERROR] example.payments#CreatePayment: Operations of FAPI 2.0 service `example.payments#Payments`
must accept only oauth#oauth2, but this one also accepts: smithy.api#httpBearerAuth | Fapi2
```

**Smithy already blocks two headers.** Its own `HttpHeaderTrait` validator rejects a member bound to `Authorization` or `WWW-Authenticate` (with `Host`, `Content-Length` and others), as a DANGER, so a model can't carry the token or the 401 challenge in a member. That's why `OAuthTokenPlacement` only adds `DPoP`, and why the example's `InvalidToken` error documents its `WWW-Authenticate: DPoP error="invalid_token"` challenge instead of binding it. `DPoP-Nonce` is an ordinary header, so `InvalidToken` does bind it.

## What a model can't check

Most of FAPI 2.0 is about the authorization server, which the resource server's model only points at through `oauth2.issuer`. These rules apply when you configure or build that server, and a conformance suite checks them, not Smithy:

| Rule | FAPI 2.0 |
|---|---|
| Authorization requests come only through PAR, authenticated | 5.3.2.2 items 2 to 4 |
| PKCE with `S256` | 5.3.2.2 item 5 |
| `response_type=code` only | 5.3.2.2 item 1 |
| `iss` in the authorization response (RFC 9207) | 5.3.2.2 item 7 |
| Authorization codes live at most 60 seconds, and are used once | 5.3.2.1 item 11, 5.3.2.2 item 9 |
| `request_uri` expires in less than 600 seconds | 5.3.2.2 item 12 |
| Confidential clients only | 5.3.2.1 item 3 |
| No refresh token rotation, except in extraordinary circumstances | 5.3.2.1 item 9 |
| Signatures with PS256, ES256 or Ed25519, never `none` | 5.4.1 |
| TLS 1.2 or later on every endpoint; no CORS on the authorization endpoint | 5.2 |

The example authorization server model does show where these meet the wire. Its metadata has `require_pushed_authorization_requests` and `authorization_response_iss_parameter_supported`, and its PAR input has `code_challenge_method` and `dpop_jkt`. The OpenID Foundation's [conformance tests](https://openid.net/fapi2-0-final-conformance-tests-available/) check a running server.

## What generating a client would take

This repo's generator can't produce clients for either model yet. It supports `awsJson1_0`, `awsJson1_1` and `rpcv2Json`, and fails on `restJson1` and `oauthFormJson` with its "no supported protocol" error ([Who chooses the format](scala-client.md#who-chooses-the-format)). A FAPI 2.0 client would need:
1. **The two protocols:** `restJson1` for the API, and `oauthFormJson` for the authorization server. `oauthFormJson` is the easier one: the `FormUrlCodec` placeholder in the runtime, plus a JSON reader the runtime already has.
2. **An auth scheme in the runtime for `oauth#oauth2`.** It would sit where `sigv4` sits in [the request lifecycle](request-lifecycle.md), and for each request it would:
   - add `Authorization: DPoP <token>`;
   - sign a fresh DPoP proof (a JWT with `htm`, `htu`, `iat`, `jti` and `ath`, the token's hash);
   - retry once when a 401 carries a `DPoP-Nonce`.
3. **A token provider:**
   - discover the endpoints from the issuer;
   - push the request (PAR);
   - generate the PKCE verifier and challenge;
   - authenticate with `private_key_jwt`;
   - exchange the code, and refresh.

   The browser step stays with the application.

The validators already give the generator a guarantee: in a `@fapi2` service every operation uses `oauth2`, and every scope it names is declared on the service.

## Sources

- [FAPI 2.0 Security Profile, Final](https://openid.net/specs/fapi-security-profile-2_0-final.html) (February 2025); section numbers on this page are from it.
- [FAPI 2.0 Message Signing, Final](https://openid.net/specs/fapi-message-signing-2_0-final.html) (September 2025); "MS" section numbers.
- [The OAuth 2.1 Authorization Framework](https://datatracker.ietf.org/doc/draft-ietf-oauth-v2-1/), draft 17.
- RFC 9126 (PAR), RFC 7636 (PKCE), RFC 9449 (DPoP), RFC 8705 (mTLS), RFC 9207 (`iss`), RFC 9101 (JAR), RFC 9701 (signed introspection), RFC 6750 (bearer tokens), RFC 8414 (metadata).
- [Smithy auth traits](https://smithy.io/2.0/spec/authentication-traits.html), for `@authDefinition` and `@auth`.
