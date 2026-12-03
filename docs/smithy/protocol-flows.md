# One call through each protocol

This page follows one real operation through this repo's generator and runtime, once for each Smithy protocol AWS uses, and once for JSON-RPC 2.0. Every diagram has the same steps, so you can see exactly which pieces are shared and which ones a protocol needs of its own.

| Step | Piece | Where it lives |
|---|---|---|
| 1-4 | Load the model, walk the service closure, keep the runtime traits, write one file per shape | [client-codegen](../../modules/client-codegen) (`ModelLoader.load`, `ScalaClientGenerator`) |
| 5 | Write the client file, which names the protocol | `ScalaClientGenerator.protocolExpr` |
| 6 | The call pipeline: endpoint, retries, order of steps | [Pipeline.scala](../../modules/client-runtime/src/main/scala/smithy/scala/runtime/Pipeline.scala) |
| 7 | The protocol: method, path, headers, where each member goes | [Protocols.scala](../../modules/client-runtime/src/main/scala/smithy/scala/runtime/Protocols.scala) |
| 8, 13 | The shape codec: walks the Scala value, or builds it | Generated code, derived by [Hearth](../../modules/hearth) |
| 9, 12 | The format codec: bytes in one format | [codecs/](../../modules/client-runtime/src/main/scala/smithy/scala/runtime/codecs) |
| 10-11 | Auth (SigV4) and transport (JDK `HttpClient`) | [Auth.scala](../../modules/client-runtime/src/main/scala/smithy/scala/runtime/Auth.scala), [Http.scala](../../modules/client-runtime/src/main/scala/smithy/scala/runtime/Http.scala) |
| 14 | Errors: from the response to a typed exception | The protocol, plus the operation's `TypeRegistry` |

`✓` means the step works for that protocol today, and `✗` means it's missing.

## Summary

| Protocol | Example | Client generated? | Protocol class | Format codec | Status |
|---|---|---|---|---|---|
| `awsJson1_0` / `awsJson1_1` | SQS `SendMessage` | ✓ | ✓ `AwsJsonProtocol` | ✓ `JsonCodec` | **Works** (65 of 67 awsJson1_0 and 116 of 118 awsJson1_1 client compliance tests; run against the emulator) |
| `rpcv2Json` | Weather `GetForecast` | ✓ | ✓ `RpcV2JsonProtocol` | ✓ `JsonCodec` | **Works** (tested against a local server) |
| `rpcv2Cbor` | `SimpleScalarProperties` (Smithy's test service) | ✓ | ✓ `RpcV2CborProtocol` | ✓ `CborCodec` | **Works** (all 72 client compliance tests) |
| `restJson1` | `HttpPayloadTraits` (AWS's test service) | ✓ | ✓ `RestJson1Protocol` (HTTP bindings) | ✓ `JsonCodec` | **Works** (240 of 244 client compliance tests; 4 skipped, [below](#restjson1-httppayloadtraits)) |
| `restXml` | S3 `GetObject` | ✗ | ✗ HTTP bindings | ✗ `XmlCodec` placeholder | Missing, plus S3 customizations |
| `awsQuery` | IAM `CreateUser`, ELBv2 `DescribeLoadBalancers` | ✓ | ✓ `AwsQueryProtocol` | ✓ `FormUrlCodec`, `XmlCodec` (reading) | **Works** (74 of 77 client compliance tests; recorded emulator exchanges) |
| `ec2Query` | EC2 `CreateVpc` | ✗ | ✗ | ✗ `FormUrlCodec` (ec2 names), `XmlCodec` | Missing |
| JSON-RPC 2.0 (your own `@jsonRpc2` trait) | Weather `GetForecast` | ✗ | ✗ (small: an envelope and `id` matching) | ✓ `JsonCodec` | Missing; smallest runtime change |

In every diagram, steps 1-4, 6, 8, 11 and 13 are the same. Model loading, schemas, the Hearth shape codecs, the pipeline and the transport don't depend on the protocol. What changes is the protocol (steps 5, 7 and 14) and the format codec (steps 9 and 12), plus SigV4 for S3.

The implemented protocols are checked against Smithy's own protocol compliance tests: `@httpRequestTests` and `@httpResponseTests` from the `smithy-protocol-tests` and `smithy-aws-protocol-tests` jars, run by [ProtocolComplianceSpec](../../modules/protocol-tests/src/test/scala/protocoltests/ProtocolComplianceSpec.scala) against clients generated for the test services. Each request test builds the input from the test's `params`, serializes it, and checks the method, host, path, query, headers and body; each response test reads the test's response and compares it with the output or error built from `params`. A test for a feature the runtime doesn't have is listed with its reason and reported as ignored, not left out. For awsJson that is `@requestCompression` (2 tests per version). The awsJson suites also caught a code generator bug: a member that is both `@required` and `@default` got no Scala default, so when a response left it out, error correction filled in the type's zero value (`""`, `false`, `0`) instead of the model's default.

## `awsJson1_0` and `awsJson1_1`: SQS `SendMessage`

Every step exists. This is the path the [generated SQS and DynamoDB clients](scala-client.md) take, and what [GeneratedClientSpec](../../modules/client-example/src/test/scala/example/GeneratedClientSpec.scala) and the emulator demo exercise. `awsJson1_1` differs only in its `Content-Type` (`application/x-amz-json-1.1`); the generated KMS, Secrets Manager and Cognito Identity Provider clients use it, and `EmulatorDemo` runs the last two against the emulator.

```text
BUILD TIME
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 1-4 Load, closure, shapes  sqs.json → AmazonSQS (23 operations)                            │
│       ModelAssembler → Walker + TopDownIndex → one file per shape (protocol-independent)     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 3   Kept traits            core traits + the protocol's @protocolDefinition list:          │
│       timestampFormat, cors, endpoint, hostLabel                                             │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 5   Client file                                                                            │
│       protocolExpr → rt.ProtocolInfo.AwsJson1_0                                              │
│       SQSClient.scala with Operations.SendMessage                                            │
└──────────────────────────────────────────────────────────────────────────────────────────────┘

RUN TIME: sqs.sendMessage(SendMessageRequest(queueUrl, "hello"))
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 6   Pipeline             pipeline.invoke(Operations.SendMessage, input)                    │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 7   Protocol             AwsJsonProtocol: POST /                                           │
│       Content-Type: application/x-amz-json-1.0, X-Amz-Target: AmazonSQS.SendMessage          │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 8   Shape codec (Hearth) writeStruct(SendMessageRequest) { writeString(QueueUrl) … }       │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 9   Format codec         JsonCodec: member names, @timestampFormat honoured, no @jsonName  │
│       {"QueueUrl":"https://sqs.…/orders","MessageBody":"hello"}                              │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 10-11 Auth + transport   SigV4 (signing name sqs), JDK HttpClient → 200 + JSON             │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 12  Format codec         JsonCodec reads {"MessageId":"…","MD5OfMessageBody":"…"}          │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 13  Shape codec (Hearth) → SendMessageResult(messageId = Some("…"), …)                     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 14  Errors               X-Amzn-Errortype header, or __type / code in the body             │
│       → QueueDoesNotExist through the operation's TypeRegistry                               │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

## `rpcv2Json`: Weather `GetForecast`

Every step exists. The operation's name is in the URL path rather than a header, and timestamps are always epoch seconds, because `rpcv2Json`'s `@protocolDefinition` doesn't list `timestampFormat`. [RpcV2JsonClientSpec](../../modules/client-example/src/test/scala/example/RpcV2JsonClientSpec.scala) runs it.

```text
BUILD TIME
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 1-4 Load, closure, shapes  weather.smithy → Weather (GetForecast, Ping)                    │
│       ModelAssembler → Walker + TopDownIndex → one file per shape (protocol-independent)     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 3   Kept traits            core traits + the protocol's @protocolDefinition list:          │
│       cors, endpoint, hostLabel, httpError, requestCompression                               │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 5   Client file                                                                            │
│       protocolExpr → rt.ProtocolInfo.RpcV2Json                                               │
│       WeatherClient.scala with Operations.GetForecast                                        │
└──────────────────────────────────────────────────────────────────────────────────────────────┘

RUN TIME: weather.getForecast(GetForecastInput("Oslo"))
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 6   Pipeline             pipeline.invoke(Operations.GetForecast, input)                    │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 7   Protocol             RpcV2JsonProtocol: POST /service/Weather/operation/GetForecast    │
│       Smithy-Protocol: rpc-v2-json, Content-Type and Accept: application/json                │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 8   Shape codec (Hearth) writeStruct(GetForecastInput) { writeString(city) … }             │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 9   Format codec         JsonCodec: member names, timestamps always epoch seconds          │
│       {"city":"Oslo","units":"METRIC","detail":1}                                            │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 10-11 Auth + transport   no auth trait in this model, so unsigned; JDK HttpClient          │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 12  Format codec         JsonCodec reads {"days":[…],"type":{"rain":3}}                    │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 13  Shape codec (Hearth) → GetForecastOutput(days = Some(…), `type` = Kind.Rain(3))        │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 14  Errors               __type in the JSON body names the shape → Busy (retryable)        │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

## `rpcv2Cbor`: `SimpleScalarProperties`, in CBOR

Every step exists. It routes exactly like `rpcv2Json`: both are an `RpcV2Protocol` and differ only in the format codec and the `Smithy-Protocol` header. The work was the CBOR codec ([RFC 8949](https://www.rfc-editor.org/rfc/rfc8949)), built on Jackson's CBOR generator and parser the way `JsonCodec` is built on its JSON ones. The example is the operation of the same name from Smithy's protocol compliance test service, whose generated client [ProtocolComplianceSpec](../../modules/protocol-tests/src/test/scala/protocoltests/ProtocolComplianceSpec.scala) runs all 72 client test cases against, and [OverHttpSpec](../../modules/protocol-tests/src/test/scala/protocoltests/OverHttpSpec.scala) calls over HTTP.

```text
BUILD TIME
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 1-4 Load, closure, shapes  smithy-protocol-tests → RpcV2Protocol (14 operations)           │
│       ModelAssembler → Walker + TopDownIndex → one file per shape (protocol-independent)     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 3   Kept traits            core traits + the protocol's @protocolDefinition list:          │
│       cors, endpoint, hostLabel, httpError, requestCompression                               │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 5   Client file                                                                            │
│       protocolExpr → rt.ProtocolInfo.RpcV2Cbor                                               │
│       RpcV2ProtocolClient.scala with Operations.SimpleScalarProperties                       │
└──────────────────────────────────────────────────────────────────────────────────────────────┘

RUN TIME: client.simpleScalarProperties(SimpleScalarStructure(longValue = Some(9876543210L), ...))
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 6   Pipeline             unchanged                                                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 7   Protocol             RpcV2CborProtocol: POST /service/RpcV2Protocol/operation/...      │
│       Smithy-Protocol: rpc-v2-cbor, Content-Type and Accept: application/cbor                │
│       (RpcV2Protocol, shared with rpcv2Json: only the codec and the header differ)           │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 8   Shape codec (Hearth) unchanged: the same writeStruct / writeLong calls                 │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 9   Format codec         CborCodec on Jackson's CBOR generator: indefinite-length maps for │
│       structures, byte strings for blobs, tag 1 + double for timestamps, float32 for float   │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 10-11 Auth + transport   unchanged                                                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 12  Format codec         CborCodec reading: any int or float width, half floats included   │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 13  Shape codec (Hearth) unchanged                                                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 14  Errors               __type inside the CBOR body (CborCodec.readTree), then the error  │
│       shape read from the same body; one error per @httpError status if there's no code      │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

## `restJson1`: `HttpPayloadTraits`

Every step exists. The JSON codec needed nothing new; the work was the HTTP binding protocol ([HttpBindings.scala](../../modules/client-runtime/src/main/scala/smithy/scala/runtime/HttpBindings.scala)): each member goes wherever its binding trait says, to the path, the query, a header, the payload or the JSON body. See [HTTP and REST](http-and-formats.md#http-and-rest) for the bindings. The shape codecs don't know any of it: they write the structure as always, to a writer that routes each member, and read it from a reader that offers each member from where it was bound. The example is from Smithy's restJson1 compliance test service, whose 244 client test cases (every one but the event-stream tests) [ProtocolComplianceSpec](../../modules/protocol-tests/src/test/scala/protocoltests/ProtocolComplianceSpec.scala) runs.

```text
BUILD TIME
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 1-4 Load, closure, shapes  smithy-aws-protocol-tests → RestJson (106 operations)           │
│       ModelAssembler → Walker + TopDownIndex → one file per shape (protocol-independent)     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 3   Kept traits            core traits + the protocol's @protocolDefinition list:          │
│       http*, httpError, httpChecksum*, jsonName, timestampFormat, endpoint, hostLabel, …     │
│       and on operations: @http and @endpoint, passed to rt.Operation.of as its traits        │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 5   Client file                                                                            │
│       protocolExpr → rt.ProtocolInfo.RestJson1                                               │
│       RestJsonProtocolClient.scala with Operations.HttpPayloadTraits                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘

RUN TIME: client.httpPayloadTraits(HttpPayloadTraitsInputOutput(Some("Foo"), Some(blob)))
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 6   Pipeline             unchanged                                                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 7   Protocol             RestJson1Protocol (HttpBindingProtocol), from @http:              │
│       POST /HttpPayloadTraits; the shape codec writes to a router that sends each member     │
│       where its trait says: foo → @httpHeader("X-Foo"), blob → @httpPayload (the body)       │
│       @httpLabel → path (percent-encoded), @httpQuery(Params) → query, the rest → JSON       │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 8   Shape codec (Hearth) unchanged: it writes the structure as for any protocol            │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 9   Format codec         JsonCodec with useJsonName = true, for the body members only;     │
│       a blob or string payload is the body as is (Content-Type from @mediaType)              │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 10-11 Auth + transport   SigV4, JDK HttpClient                                             │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 12  Response             headers, @httpPrefixHeaders and @httpResponseCode offered to the  │
│       shape codec as members; the payload or the JSON body for the rest                      │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 13  Shape codec (Hearth) → HttpPayloadTraitsInputOutput(foo = Some("Bar"), blob = ...)     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 14  Errors               X-Amzn-ErrorType header, or code / __type in the body, else the   │
│       one error with that @httpError status; header-bound error members are read too         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

Skipped in the compliance run, each with its reason: `@httpChecksumRequired` (`Content-MD5`, 1 test) and `@requestCompression` (2 tests) aren't implemented, and `RestJsonQueryIdempotencyTokenAutoFill` expects the fixed token an SDK's test token provider gives, where the runtime puts a random UUID (a separate test checks that it does). `@streaming` blobs work, but are read and written whole rather than streamed.

## `restXml`: S3 `GetObject`

`restJson1`'s binding protocol (`HttpBindingProtocol`) with an XML codec for operations with XML bodies, and restXml's error envelope. S3 also needs things outside the protocol: a signed payload hash, and virtual-hosted bucket addressing. Its errors aren't wrapped (`restXml(noErrorWrapping: true)`).

```text
BUILD TIME
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 1-4 Load, closure, shapes  s3.json → S3, restXml(noErrorWrapping: true)                    │
│       ModelAssembler → Walker + TopDownIndex → one file per shape (protocol-independent)     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 3   Kept traits            core traits + the protocol's @protocolDefinition list:          │
│       http*, httpError, httpChecksum*, xml*, timestampFormat, …                              │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 5   Client file                                                                            │
│       protocolExpr has no RestXmlTrait case → UnsupportedOperationException                  │
│       ProtocolInfo.RestXml exists, but ClientProtocol.forService throws                      │
└──────────────────────────────────────────────────────────────────────────────────────────────┘

RUN TIME: what s3.getObject(GetObjectRequest("my-bucket", "photos/cat.jpg")) needs
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 6   Pipeline             unchanged                                                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 7   Protocol             RestXmlProtocol: HttpBindingProtocol (as restJson1) + XmlCodec    │
│       @http GET /{Bucket}/{Key+}?x-id=GetObject, greedy {Key+}, Range → header               │
│       → GET /my-bucket/photos/cat.jpg?x-id=GetObject                                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 8   Shape codec (Hearth) unchanged                                                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 9   Format codec         XmlCodec is a placeholder (needed by ops with XML bodies;         │
│       GetObject sends none)                                                                  │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 10  Auth                 S3 needs x-amz-content-sha256 signed; this SigV4 doesn't add it   │
│       (plus S3 customizations: virtual-hosted bucket addressing)                             │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 11  Transport            JDK HttpClient                                                    │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 12  Response             Body is the @httpPayload blob (raw bytes, no codec);              │
│       ETag, Content-Type, Last-Modified from headers (protocol)                              │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 13  Shape codec (Hearth) → GetObjectOutput(body = Some(Blob(…)), eTag = Some(…), …)        │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 14  Errors               <Error><Code>NoSuchKey</Code>… (no <ErrorResponse> wrapper)       │
│       + @httpError(404) → NoSuchKey                                                          │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

## `awsQuery`: IAM `CreateUser`

Every step exists. Requests are forms ([FormUrlCodec](../../modules/client-runtime/src/main/scala/smithy/scala/runtime/codecs/FormUrlCodec.scala)), responses XML ([XmlCodec](../../modules/client-runtime/src/main/scala/smithy/scala/runtime/codecs/XmlCodec.scala)), and [AwsQueryProtocol](../../modules/client-runtime/src/main/scala/smithy/scala/runtime/AwsQuery.scala) adds `Action` and `Version`, unwraps `<…Result>`, and maps `<ErrorResponse>` codes through `@awsQueryError`. The wire format is taken apart, with real captures, in [`awsQuery`: STS, IAM and Elastic Load Balancing v2](http-and-formats.md#a-third-style-awsquery-sts-iam-and-elastic-load-balancing-v2). The generated IAM and Elastic Load Balancing v2 clients are tested in [AwsQueryClientSpec](../../modules/client-example/src/test/scala/example/AwsQueryClientSpec.scala), including the exchanges recorded from the AWS Emulator in [iam.md](../aws-emulator/iam.md) and [elastic-load-balancing-v2.md](../aws-emulator/elastic-load-balancing-v2.md), and the protocol passes 74 of AWS's 77 awsQuery client compliance tests (the other 3: request compression, and a fixed idempotency token).

```text
BUILD TIME
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 1-4 Load, closure, shapes  iam.json → IAM (180 operations, 473 files)                      │
│       ModelAssembler → Walker + TopDownIndex → one file per shape (protocol-independent)     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 3   Kept traits            core traits + the protocol's @protocolDefinition list:          │
│       xmlName, xmlFlattened, xmlNamespace, awsQueryError, …                                  │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 5   Client file                                                                            │
│       protocolExpr → rt.ProtocolInfo.AwsQuery, and ServiceInfo(version = "2010-05-08")       │
│       IAMClient.scala with Operations.CreateUser                                             │
└──────────────────────────────────────────────────────────────────────────────────────────────┘

RUN TIME: iam.createUser(CreateUserRequest("docs-demo-user", tags = …))
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 6   Pipeline             unchanged                                                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 7   Protocol             AwsQueryProtocol: POST /, application/x-www-form-urlencoded,      │
│       body starts Action=CreateUser&Version=2010-05-08                                       │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 8   Shape codec (Hearth) writeStruct(CreateUserRequest) { writeString(UserName)            │
│                              writeList(Tags) { writeStruct(Tag) { Key, Value } } }           │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 9   Format codec         FormUrlCodec:                                                     │
│       UserName=docs-demo-user&Tags.member.1.Key=team&Tags.member.1.Value=docs                │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 10-11 Auth + transport   SigV4 (signing name iam), JDK HttpClient → 200 + XML              │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 12  Format codec         XmlCodec reads <CreateUserResponse> > <CreateUserResult>:         │
│       the result's children are the output's members; lists are <member> elements            │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 13  Shape codec (Hearth) → CreateUserResponse(user = Some(User(…)))                        │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 14  Errors               <ErrorResponse><Error><Code>DeleteConflict</Code>, 409            │
│       → DeleteConflictException through @awsQueryError(code: "DeleteConflict")               │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

IAM is a global service: its endpoint is `https://iam.amazonaws.com`, signed for `us-east-1`. The runtime has no endpoint rules engine, and its fallback, `https://<prefix>.<region>.amazonaws.com`, is wrong for IAM, so set it: `ClientConfig(region = "us-east-1", endpoint = Some(URI.create("https://iam.amazonaws.com")))`. Elastic Load Balancing v2 is regional, and the fallback is right.

## `ec2Query`: EC2 `CreateVpc`

Like `awsQuery`, but with EC2's naming (`@ec2QueryName`, flat lists, `<item>` elements) and a different envelope. The EC2 model has no error shapes at all, so every error would surface as an `UnknownServiceException` carrying the code. These details come from the captures in [ec2.md](../aws-emulator/ec2.md).

```text
BUILD TIME
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 1-4 Load, closure, shapes  ec2.json → EC2 (no modelled error shapes)                       │
│       ModelAssembler → Walker + TopDownIndex → one file per shape (protocol-independent)     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 3   Kept traits            core traits + the protocol's @protocolDefinition list:          │
│       ec2QueryName, xmlName, xmlFlattened, xmlNamespace, …                                   │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 5   Client file                                                                            │
│       protocolExpr has no Ec2QueryTrait case → UnsupportedOperationException                 │
│       ProtocolInfo.Ec2Query exists, but ClientProtocol.forService throws                     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘

RUN TIME: what ec2.createVpc(CreateVpcRequest(cidrBlock = Some("10.20.0.0/16"), …)) needs
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 6   Pipeline             unchanged                                                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 7   Protocol             Ec2QueryProtocol: POST /, form body,                              │
│       Action=CreateVpc&Version=2016-11-15                                                    │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 8   Shape codec (Hearth) unchanged                                                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 9   Format codec         FormUrlCodec with ec2 naming (placeholder): lists always flat,    │
│       names from @ec2QueryName / @xmlName → TagSpecification.1.Tag.1.Key=Name                │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 10-11 Auth + transport   SigV4 (signing name ec2), JDK HttpClient → 200 + XML              │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 12  Format codec         XmlCodec (placeholder): <CreateVpcResponse> > <vpc>, no Result    │
│       wrapper, lists as <item>, lower-case element names                                     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 13  Shape codec (Hearth) → CreateVpcResult(vpc = Some(Vpc(…)))                             │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 14  Errors               <Response><Errors><Error><Code>DependencyViolation</Code>, 400    │
│       no error shapes in the model → UnknownServiceException("DependencyViolation")          │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

## JSON-RPC 2.0: Weather `GetForecast`

JSON-RPC 2.0 isn't a Smithy or AWS protocol, so the model needs a protocol trait you define yourself. This diagram uses the design in [Adding a protocol: JSON-RPC 2.0](json-rpc.md):
- **The protocol trait:** `example.protocols#jsonRpc2`, with `@protocolDefinition(traits: [httpError, jsonRpcErrorCode, smithy.api#jsonName])`.
- **The error trait:** `@jsonRpcErrorCode`, which maps an error shape to a JSON-RPC error number.

Because the generator reads `@protocolDefinition`, `@jsonRpcErrorCode` would reach the schemas with no further generator change.

It's the smallest runtime change of any missing protocol:
- **The format codec exists:** `JsonCodec` writes `params` and reads `result` as it is.
- **The protocol is mostly an envelope:** wrap and unwrap the JSON-RPC message, and match responses by `id`.

The rest is the protocol and error traits in the model, the error mapping by number, and the generator branch.

```text
BUILD TIME
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 1-4 Load, closure, shapes  weather.smithy with example.protocols#jsonRpc2 (your own trait) │
│       ModelAssembler → Walker + TopDownIndex → one file per shape (protocol-independent)     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 3   Kept traits            core traits + the protocol's @protocolDefinition list:          │
│       httpError, jsonRpcErrorCode, jsonName                                                  │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 5   Client file                                                                            │
│       protocolExpr has no jsonrpc#jsonRpc case → UnsupportedOperationException               │
│       ProtocolInfo.JsonRpc (jsonrpc#jsonRpc) exists, but forService throws                   │
└──────────────────────────────────────────────────────────────────────────────────────────────┘

RUN TIME: what weather.getForecast(GetForecastInput("Oslo")) needs
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 6   Pipeline             unchanged                                                         │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 7   Protocol             JsonRpcProtocol: POST /rpc, Content-Type: application/json,       │
│       envelope {"jsonrpc":"2.0","id":1,"method":"GetForecast","params":…}, match by id       │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 8   Shape codec (Hearth) unchanged: writeStruct(GetForecastInput) { writeString(city) … }  │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 9   Format codec         JsonCodec writes params as it is: {"city":"Oslo",…}               │
│       (jsonName is in the trait's list, so useJsonName = true)                               │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 10-11 Auth + transport   whatever auth the model declares; JDK HttpClient → 200 + JSON     │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 12  Format codec         JsonCodec reads the "result" node (readTree + reader(node))       │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✓ 13  Shape codec (Hearth) → GetForecastOutput(…)                                            │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
                                                │
                                                ▼
┌──────────────────────────────────────────────────────────────────────────────────────────────┐
│ ✗ 14  Errors               HTTP 200 with "error":{"code":-32001,"message":…}: map the number │
│       through @jsonRpcErrorCode(-32001) → Busy; unmatched codes → UnknownServiceException    │
└──────────────────────────────────────────────────────────────────────────────────────────────┘
```

Two JSON-RPC features have no Smithy equivalent and would need a decision:
- **Notifications:** requests without an `id`, which get no response. They could map to operations whose output is `Unit`.
- **Batches:** an array of requests in one message. Smithy's operation model has nothing like it.

There is no official JSON-RPC 3.0. A community draft adds streaming over WebSockets. In Smithy terms that would be event streams, and it would need a WebSocket transport. This generator currently skips event-stream operations, and the runtime has no WebSocket transport.

## What it would take

`rpcv2Cbor`, `restJson1` and `awsQuery` are done. What's left, ordered by effort:

1. **`ec2Query`:** `FormUrlCodec` with EC2's naming (`FormUrlSettings(ec2Names = true)`: `@ec2QueryName`, capitalized names, lists always flattened, empty lists left out), `XmlCodec` reading as is, and EC2's envelope (`<Response><Errors><Error>`, no `<…Result>` wrapper).
2. **JSON-RPC 2.0:** your own protocol and error traits in the model, plus a small envelope protocol. No new format codec.
3. **`restXml`:** `HttpBindingProtocol` already does the bindings and `XmlCodec` already reads; it needs XML writing and restXml's error envelope. For S3, also payload signing and bucket addressing.

Each needs one more branch in the generator's `protocolExpr` and a protocol class in `ClientProtocol.forService`. The `ProtocolInfo` cases already exist, one per protocol trait (with `JsonRpc` and `OAuthFormJson` for this repo's own definitions); `forService` throws for the ones that aren't implemented. The generator already keeps the right traits for all of them, because it reads [the protocol's `@protocolDefinition`](scala-client.md#which-traits-the-generator-keeps). The compliance tests for restXml and ec2Query are in the same jars, so each can be checked the same way: generate the test service's client and add it to `ProtocolComplianceSpec`.

Back to [the overview](README.md).
