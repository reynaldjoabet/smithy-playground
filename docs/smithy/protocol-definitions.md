# Smithy's protocol definitions

Every Smithy protocol is a trait. This page shows the definitions Smithy 1.75.1 ships, copied from the jars: what makes a trait a protocol, the AWS protocols, Smithy's own RPC v2 protocols, and the MQTT binding. For what a protocol has to define and why, see [What a Smithy protocol must define](wire-protocols.md#what-a-smithy-protocol-must-define); for how each one is implemented, see [Protocols and serialization](protocols-and-serde.md).

| Protocol trait | Package | Format | HTTP bindings | Status in 1.75.1 |
|---|---|---|---|---|
| `aws.protocols#awsJson1_0` | `smithy-aws-traits` | JSON | no: `POST /` and `X-Amz-Target` | current |
| `aws.protocols#awsJson1_1` | `smithy-aws-traits` | JSON | no | current |
| `aws.protocols#restJson1` | `smithy-aws-traits` | JSON | yes | current |
| `aws.protocols#restXml` | `smithy-aws-traits` | XML | yes | `@deprecated` |
| `aws.protocols#awsQuery` | `smithy-aws-traits` | form-encoded requests, XML responses | no | `@deprecated` |
| `aws.protocols#ec2Query` | `smithy-aws-traits` | form-encoded requests, XML responses | no | `@deprecated` |
| `smithy.protocols#rpcv2Cbor` | `smithy-protocol-traits` | CBOR | no: `/service/{S}/operation/{O}` | current |
| `smithy.protocols#rpcv2Json` | `smithy-protocol-traits` | JSON | no: `/service/{S}/operation/{O}` | current |
| `smithy.mqtt#mqttJson` | `smithy-mqtt-traits` | JSON | not HTTP: MQTT topics | current, "still evolving" |

`@deprecated` on `restXml`, `awsQuery` and `ec2Query` means new services shouldn't choose them; existing services such as S3, IAM, STS and EC2 still use them, so SDKs keep implementing them.

## What makes a trait a protocol: `@protocolDefinition`

From the prelude (`smithy-model`, `prelude.smithy`). A protocol trait is a structure that is itself a trait, applies to services, and carries `@protocolDefinition`:

```smithy
/// Marks a trait as a protocol defining trait.
///
/// The targeted trait must only be applied to service shapes, must be a
/// structure, and must have the `trait` trait.
@trait(
    selector: "structure[trait|trait]"
    breakingChanges: [
        {
            change: "presence"
        }
    ]
)
structure protocolDefinition {
    /// The list of traits that protocol implementations must understand in
    /// order to successfully use the protocol.
    traits: TraitShapeIdList

    /// Set to true if inline documents are not supported by this protocol.
    @deprecated(message: "Use the `@traitValidators` trait instead")
    noInlineDocumentSupport: Boolean
}

@private
list TraitShapeIdList {
    member: TraitShapeId
}

@private
@idRef(failWhenMissing: true, selector: "[trait|trait]")
string TraitShapeId
```

`traits` lists the traits an implementation must understand to use the protocol. That list is how a protocol says which other traits it honours: `restJson1` lists the HTTP binding traits, and `awsJson1_0` doesn't, so `@httpHeader` on an `awsJson1_0` service is ignored.

## The AWS protocols: `aws.protocols`

From `smithy-aws-traits` (`META-INF/smithy/aws.protocols.smithy`). The file defines 10 traits; these are the six protocols, the mixin most of them share, and the list it uses, in the file's own words:

```smithy
$version: "2.0"

namespace aws.protocols

/// An RPC-based protocol that sends JSON payloads. This protocol does not use
/// HTTP binding traits.
@protocolDefinition(
    traits: [timestampFormat, cors, endpoint, hostLabel]
)
@trait(selector: "service")
structure awsJson1_0 with [HttpConfiguration] {}

/// An RPC-based protocol that sends JSON payloads. This protocol does not use
/// HTTP binding traits.
@protocolDefinition(
    traits: [timestampFormat, cors, endpoint, hostLabel]
)
@trait(selector: "service")
structure awsJson1_1 with [HttpConfiguration] {}

/// Contains HTTP protocol configuration for HTTP-based protocols.
@private
@mixin(
    localTraits: [private]
)
structure HttpConfiguration {
    /// The priority ordered list of supported HTTP protocol versions.
    http: StringList

    /// The priority ordered list of supported HTTP protocol versions that
    /// are required when using event streams with the service. If not set,
    /// this value defaults to the value of the `http` member. Any entry in
    /// `eventStreamHttp` MUST also appear in `http`.
    eventStreamHttp: StringList
}

/// A RESTful protocol that sends JSON in structured payloads.
@protocolDefinition(
    traits: [
        timestampFormat
        cors
        endpoint
        hostLabel
        http
        httpError
        httpHeader
        httpLabel
        httpPayload
        httpPrefixHeaders
        httpQuery
        httpQueryParams
        httpResponseCode
        httpChecksum
        httpChecksumRequired
        jsonName
    ]
)
@trait(selector: "service")
structure restJson1 with [HttpConfiguration] {}

/// A RESTful protocol that sends XML in structured payloads.
@deprecated
@protocolDefinition(
    traits: [
        timestampFormat
        cors
        endpoint
        hostLabel
        http
        httpError
        httpHeader
        httpLabel
        httpPayload
        httpPrefixHeaders
        httpQuery
        httpQueryParams
        httpResponseCode
        httpChecksum
        httpChecksumRequired
        xmlAttribute
        xmlFlattened
        xmlName
        xmlNamespace
    ]
)
@traitValidators(
    UnsupportedProtocolDocument: {
        selector: "~> member :test(> document)"
        message: "Document types are not supported with restXml"
    }
)
@trait(selector: "service")
structure restXml with [HttpConfiguration] {
    /// Disables the serialization wrapping of error properties in an 'Error'
    /// XML element.
    @deprecated
    noErrorWrapping: Boolean
}

/// An RPC-based protocol that sends 'POST' requests in the body as
/// `x-www-form-urlencoded` strings and responses in XML documents. This
/// protocol does not use HTTP binding traits.
@deprecated
@protocolDefinition(
    traits: [
        timestampFormat
        cors
        endpoint
        hostLabel
        awsQueryError
        xmlAttribute
        xmlFlattened
        xmlName
        xmlNamespace
    ]
)
@trait(selector: "service [trait|xmlNamespace]")
@traitValidators(
    UnsupportedProtocolDocument: {
        selector: "~> member :test(> document)"
        message: "Document types are not supported with awsQuery"
    }
)
structure awsQuery {}

/// An RPC-based protocol that sends 'POST' requests in the body as Amazon EC2
/// formatted `x-www-form-urlencoded` strings and responses in XML documents.
/// This protocol does not use HTTP binding traits.
@deprecated
@protocolDefinition(
    traits: [
        timestampFormat
        cors
        endpoint
        hostLabel
        ec2QueryName
        xmlAttribute
        xmlFlattened
        xmlName
        xmlNamespace
    ]
)
@trait(selector: "service [trait|xmlNamespace]")
@traitValidators(
    UnsupportedProtocolDocument: {
        selector: "~> member :test(> document)"
        message: "Document types are not supported with ec2Query"
    }
)
structure ec2Query {}

@private
list StringList {
    member: String
}
```

The file's four other traits aren't protocols, but support them:

| Trait | What it does |
|---|---|
| `awsQueryError` | On an error shape: its `Code` and HTTP status under `awsQuery` |
| `awsQueryCompatible` | On an `awsJson1_0`, `rpcv2Cbor` or `rpcv2Json` service that used to be `awsQuery`: keeps its old error codes working for existing clients |
| `ec2QueryName` | On a member: its serialized name in `ec2Query` input |
| `httpChecksum` | On an operation: request and response checksums (CRC32, SHA256 and others) |

Things to notice:
- **`HttpConfiguration`** gives `awsJson1_0`, `awsJson1_1`, `restJson1` and `restXml` the same two members: the HTTP versions the service supports (`http`), and those it requires for event streams (`eventStreamHttp`). `awsQuery` and `ec2Query` don't have them.
- **The `traits` lists** show the RPC/REST split: the JSON RPC protocols list four traits, `restJson1` sixteen.
- **`@traitValidators`** replace the deprecated `noInlineDocumentSupport`: `awsQuery`, `ec2Query` and `restXml` reject `document` types, which XML and form encoding can't represent.

## Smithy's RPC v2 protocols: `smithy.protocols`

From `smithy-protocol-traits` (`META-INF/smithy/smithy.protocols.rpcv2.smithy`), the whole file:

```smithy
$version: "2.0"

namespace smithy.protocols

use smithy.api#cors
use smithy.api#endpoint
use smithy.api#hostLabel
use smithy.api#httpError
use smithy.api#requestCompression

/// An RPC-based protocol that serializes CBOR payloads.
@trait(selector: "service")
@protocolDefinition(
    traits: [cors, endpoint, hostLabel, httpError, requestCompression]
)
@traitValidators(
    "rpcv2Cbor.NoDocuments": {
        selector: "service ~> member :test(> document)"
        message: "This protocol does not support document types in most possible scenarios."
        severity: "DANGER"
    }
)
structure rpcv2Cbor {
    /// Priority ordered list of supported HTTP protocol versions.
    http: StringList

    /// Priority ordered list of supported HTTP protocol versions
    /// that are required when using event streams.
    eventStreamHttp: StringList
}

/// An RPC-based protocol that serializes JSON payloads.
@trait(selector: "service")
@protocolDefinition(
    traits: [cors, endpoint, hostLabel, httpError, requestCompression]
)
structure rpcv2Json {
    /// Priority ordered list of supported HTTP protocol versions.
    http: StringList

    /// Priority ordered list of supported HTTP protocol versions
    /// that are required when using event streams.
    eventStreamHttp: StringList
}

/// A list of String shapes.
@private
list StringList {
    member: String
}
```

Both are RPC protocols with the same short `traits` list. They differ only in the codec, CBOR or JSON. Only `rpcv2Cbor` has a validator: it flags any `document` member as `DANGER`, because the protocol "does not support document types in most possible scenarios".

The same jar has one more file, the whole of which is below. It isn't a protocol: `@idx` gives members stable numbers, which a binary format such as Protobuf needs ([Field numbers already exist: `@idx`](protobuf.md#field-numbers-already-exist-idx)), and `@indexed` requires them on every structure and union of a service.

```smithy
$version: "2.0"

namespace smithy.protocols

/// Defines a stable wire index for a structure or union member.
@trait(
    selector: ":is(structure, union) :not([trait|mixin]) > member"
    breakingChanges: [
        {
            change: "update"
        }
    ]
)
@range(min: 1, max: 65535)
integer idx

/// Requires every structure and union in a service closure to be indexed.
@trait(selector: "service")
structure indexed {}
```

## The MQTT binding: `smithy.mqtt`

From `smithy-mqtt-traits` (`META-INF/smithy/smithy.api.mqtt.smithy`): the `mqttJson` protocol trait and the `@publish`, `@subscribe` and `@topicLabel` binding traits. The whole file, a service using it and what it means are in [A Smithy protocol without HTTP: MQTT](wire-protocols.md#a-smithy-protocol-without-http-mqtt).

## This repo's own protocol definitions

Protocols outside Smithy are defined the same way. This repo defines two, with their own traits and validators:
- `jsonrpc#jsonRpc`, JSON-RPC 2.0: [A real definition, from neandertech](json-rpc.md#a-real-definition-from-neandertech);
- `oauth#oauthFormJson`, an OAuth authorization server's form endpoints: [OAuth 2.1 and FAPI 2.0 in Smithy](fapi.md).

Back to [the overview](README.md).
