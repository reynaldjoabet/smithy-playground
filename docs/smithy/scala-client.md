# A Scala client generator

This playground includes a small Smithy client generator for Scala 3, built the way the earlier pages describe: generated code holds only shapes and schemas, and a hand-written runtime holds the codec, the protocols, auth, the transport and the retry pipeline. It's a teaching implementation, not a production SDK; [what it leaves out](#what-it-leaves-out) is listed at the end.

## Proposed Scala architecture

![Smithy model analysis feeds schema export and Scala client and server generation. Both runtimes share protocols and codecs built on Schema and ShapeCodec.](images/scala-architecture.svg)

ModelAnalyzer builds a shared intermediate representation of reachable Smithy shapes. The Scala client generator applies Scala naming and type rules to that graph. Avro export uses the same graph, and JSON Schema export passes the retained Smithy shapes to Smithy’s converter. Server generation and the server runtime are planned.

## The modules

The root aggregates all sbt projects. To compile a single client, run `sbt "exampleWeather/compile"`. Run the shared integration tests with `sbt "integration/testFull"`.

Use `client` for all built-in protocols, or depend on `clientRuntime` plus the protocol projects your service needs. Each protocol artifact registers a `ProtocolProvider` using Java's `ServiceLoader`. When assembling a single JAR, merge the `META-INF/services` entries so all providers remain visible. If a service's protocol has no provider, building the client fails with the name of the artifact to add. The runtime still uses JSON for protocol metadata and XML for AWS credential responses.

Set `ClientConfig.endpointResolver` to customize endpoint lookup. An explicit `endpoint` takes precedence. The pipeline resolves the endpoint once per invocation and calls `authPolicy` before each transmission, including retries. The defaults retain regional AWS endpoints and SigV4 signing.

**Runtime**: what generated clients run on.

| sbt project | Directory | Package | What it holds | Depends on |
|---|---|---|---|---|
| `runtimeCore` | [modules/runtime/core](../../modules/runtime/core) | `smithy.scala.runtime` | Schemas, `ShapeWriter` / `ShapeReader`, shape codecs and the Mirror derivation, the `Codec` interface, and `TextFormat` (timestamps, decimals and percent-encoding as Smithy writes them) | nothing |
| `runtimeHttp` | [modules/runtime/http](../../modules/runtime/http) | `smithy.scala.runtime.http` | `HttpRequest`, `HttpResponse`, `Headers`, `HttpTransport` and `JavaHttpTransport` | nothing |
| `clientCore` | [modules/runtime/client-core](../../modules/runtime/client-core) | `smithy.scala.runtime` | `Operation`, `ServiceInfo`, `ProtocolInfo`, `ServiceException` and `TypeRegistry`: how a generated client describes itself | core, http |
| `protocolApi` | [protocol-api](../../modules/runtime/protocol-api) | `smithy.scala.runtime.protocols` | Protocol interface and provider discovery | clientCore |
| `protocolCommon` | [common](../../modules/protocols/common) | `smithy.scala.runtime.protocols` | JSON engine selection and shared RPC, error and host helpers | protocolApi, codecJson |
| `protocols` | [protocols](../../modules/protocols) | `smithy.scala.runtime.protocols` | All built-in providers | awsJson, awsQuery, rpcV2, restJson |
| `runtimeAuth` | [modules/runtime/auth](../../modules/runtime/auth) | `smithy.scala.runtime.auth` | SigV4 and the [default credential chain](#credentials) | http, codecXml (STS answers in XML) |
| `clientRuntime` | [client-runtime](../../modules/runtime/client-runtime) | `smithy.scala.runtime` | Pipeline, policies, retries and pagination | protocolApi, runtimeAuth |
| `client` | [client](../../modules/runtime/client) | `smithy.scala.runtime` | Default distribution | clientRuntime, protocols |

**Format codecs**: all in package `smithy.scala.runtime.codecs`.

| sbt project | Directory | What it holds | Depends on |
|---|---|---|---|
| `codecJson` | [modules/codecs/json](../../modules/codecs/json) | `JsonCodec` and `TreeCodec`, on Jackson 3 (`tools.jackson.core`) | core |
| `codecCbor` | [modules/codecs/cbor](../../modules/codecs/cbor) | `CborCodec`, on Jackson's CBOR module | codecJson (`TreeCodec`) |
| `codecXml` | [modules/codecs/xml](../../modules/codecs/xml) | `XmlCodec` | core |
| `codecFormUrl` | [modules/codecs/form-url](../../modules/codecs/form-url) | `FormUrlCodec`, for awsQuery requests | core |
| `codecAvro` | [modules/codecs/avro](../../modules/codecs/avro) | `AvroSchemaCodec` and `AvroSchemas`, on Apache Avro | codecJson (documents are JSON text) |
| `codecZioBlocks` | [modules/codecs/zio-blocks](../../modules/codecs/zio-blocks) | The [extra formats](#other-formats-through-zio-blocks) through a ZIO Blocks `DynamicValue` | core |
| `codecFory` | [modules/codecs/fory](../../modules/codecs/fory) | `ForyJsonCodec`: Smithy JSON on Apache Fory's engine | codecJson |
| `codecProtobuf` | `modules/codecs/protobuf` (no sources yet) | Reserved for `ProtobufCodec`, the gRPC design in [protobuf.md](protobuf.md); brings in `protobuf-java` | core |

**Derivation, traits and the generator**

| sbt project | Directory | What it is |
|---|---|---|
| `hearth` | [modules/derivation/hearth](../../modules/derivation/hearth) | The [Hearth derivation](#the-hearth-derivation-the-default) that generated code uses by default. Depends on core only. |
| `traits` | [modules/traits](../../modules/traits) | This repo's own trait definitions ([JSON-RPC](json-rpc.md), [OAuth 2.1 and FAPI 2.0](fapi.md)) and their validators, in package `smithy.scala.traits`. On the classpath, a model can use the traits and the validators run. Depends on `smithy-model` only. |
| `codegenCore` | [core](../../modules/codegen/core) | Smithy model loading, schema analysis and member ordering. |
| `scalaClientGen` | [scala-client](../../modules/codegen/scala-client) | Analyzes Scala types and renders shape and service definitions. |
| `smithyPlugin` | [smithy-plugin](../../modules/codegen/smithy-plugin) | Registers the Scala client generator and a placeholder server plugin. |
| `codegen` | [cli](../../modules/codegen/cli) | Command-line entry point for client generation. |
| `schemaExport` | [schema-export](../../modules/schema-export) | `EventSchemas`: writes a JSON Schema and an Avro schema for a Smithy shape, from the command line or from code. |

**Examples, tests and benchmarks**: not published. Each example has its own compile target. The integration project holds the cross-service tests.

| sbt project | Directory | What it is |
|---|---|---|
| `integration` | [examples](../../examples) and [model](../../model) | Generated SQS and DynamoDB (`awsJson1_0`), KMS, Secrets Manager and Cognito Identity Provider (`awsJson1_1`), IAM and Elastic Load Balancing v2 (`awsQuery`), Weather (`rpcv2Json`), and Notes (`rpcv2Json`, written in Smithy IDL 2.1) clients, with codecs derived by Hearth (the default), and tests that run them against a local HTTP server. `EmulatorDemo` runs SQS, DynamoDB, Secrets Manager and Cognito against the AWS emulator (`emulator/runMain example.EmulatorDemo secretsmanager cognito`). Its tests also hold Mirror-derived copies of the DynamoDB and Weather clients (`example.mirror.*`). |
| `protocolTests` | [modules/protocol-tests](../../modules/protocol-tests) | Clients generated for Smithy's protocol compliance test services (restJson1, rpcv2Cbor, awsQuery, awsJson1_0, awsJson1_1), and the specs that run every client test case against them ([below](#protocol-compliance-tests)). `protocolTestsGen` runs the generator with the test models on its classpath. |
| `bench` | [modules/bench](../../modules/bench) | JMH benchmarks (sbt-jmh): Jackson's `JsonCodec` against the ZIO Blocks codecs ([results](#speed-jackson-against-zio-blocks)). |

The [testkit](../../modules/testkit) contains the integer range contract shared by JSON, CBOR, Avro and the ZIO Blocks formats. Each codec module runs it on its own codecs.

To measure Scala compilation with Hearth derivation, run `sbt "compileBench/run weather 3"`. Substitute `dynamodb`, `iam` or `cognitoidp` for a larger service. The benchmark invokes the compiler directly for one warmup and three measured compilations, each in a fresh output directory. It includes parsing, type checking, macro expansion and bytecode generation. Compare runs using the same JDK, service and machine.

Generated code refers only to package `smithy.scala.runtime` (`rt.Schema`, `rt.Operation`, `rt.ClientPipeline` and so on). Three modules share that package (core, clientCore and clientRuntime), so the generated code doesn't change with the module split. The internal helpers are `private[runtime]`, which every subpackage can still reach.

Like aws-sdk-go-v2, the generated code is written into the source tree rather than generated during the build, so it can be read and reviewed. Regenerate it with:

```sh
scripts/generate-scala-clients.sh
```

The script runs `sbt --client "codegen/runMain smithy.scala.codegen.Main <model> <service id> <package> <output dir>"` once per service. The CLI stages new sources and replaces each file atomically. It removes stale files only when their first line identifies the same service and generator. A conflicting handwritten file stops generation before any replacements. Leave generated headers intact and keep handwritten code in separate files.

Run `sbt "scalafmtAll"` after generation.

## Each layer, and where it lives

| Layer | File | What it does here |
|---|---|---|
| Schemas | [Schema.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/Schema.scala) | `Schema` carries a shape's id, type, members and runtime traits. A member is a schema too; its target is a thunk, so recursive shapes such as DynamoDB's `AttributeValue` work. |
| Writer and reader interfaces | [ShapeWriter.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeWriter.scala), [ShapeReader.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeReader.scala) | `ShapeWriter` and `ShapeReader`: format-neutral calls such as `writeString(memberSchema, value)`. Nothing above the codec sees a format. |
| Shape codecs | [ShapeCodec.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala), [Defaults.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/Defaults.scala) | `ShapeCodec[A]` walks one Scala type with those calls. Primitives, `Option`, `List` and `Map` are givens; structures, unions and enum values are derived at compile time (see [below](#scala-3-features-in-use)). |
| Codec | [codecs/](../../modules/codecs) | [JsonCodec.scala](../../modules/codecs/json/src/main/scala/smithy/scala/runtime/codecs/JsonCodec.scala) and [CborCodec.scala](../../modules/codecs/cbor/src/main/scala/smithy/scala/runtime/codecs/CborCodec.scala) are the implemented ones, both streaming on Jackson 3. `JsonSettings` says whether to honour `@jsonName` and `@timestampFormat`, because protocols differ on that. [FormUrlCodec.scala](../../modules/codecs/form-url/src/main/scala/smithy/scala/runtime/codecs/FormUrlCodec.scala) writes awsQuery's forms and [XmlCodec.scala](../../modules/codecs/xml/src/main/scala/smithy/scala/runtime/codecs/XmlCodec.scala) reads its XML (writing XML, which restXml needs, isn't done). Unimplemented parts (XML writing, ec2Query names) fail with `CodecNotImplemented`. ZIO Blocks' own JSON, MessagePack, Avro, YAML and Thrift go through ZIO Blocks ([below](#other-formats-through-zio-blocks)). |
| Protocols | [ClientProtocol.scala](../../modules/runtime/protocol-api/src/main/scala/smithy/scala/runtime/protocols/ClientProtocol.scala), one file per protocol ([AwsJsonProtocol.scala](../../modules/protocols/aws-json/src/main/scala/smithy/scala/runtime/protocols/AwsJsonProtocol.scala), [RpcV2JsonProtocol.scala](../../modules/protocols/rpc-v2/src/main/scala/smithy/scala/runtime/protocols/RpcV2JsonProtocol.scala), [RpcV2CborProtocol.scala](../../modules/protocols/rpc-v2/src/main/scala/smithy/scala/runtime/protocols/RpcV2CborProtocol.scala), [RestJson1Protocol.scala](../../modules/protocols/rest-json/src/main/scala/smithy/scala/runtime/protocols/RestJson1Protocol.scala), [AwsQueryProtocol.scala](../../modules/protocols/aws-query/src/main/scala/smithy/scala/runtime/protocols/AwsQueryProtocol.scala)), their bases ([RpcProtocol.scala](../../modules/protocols/common/src/main/scala/smithy/scala/runtime/protocols/RpcProtocol.scala), [RpcV2Protocol.scala](../../modules/protocols/rpc-v2/src/main/scala/smithy/scala/runtime/protocols/RpcV2Protocol.scala), [HttpBindingProtocol.scala](../../modules/protocols/rest-json/src/main/scala/smithy/scala/runtime/protocols/HttpBindingProtocol.scala)), and the shared [ErrorResponses.scala](../../modules/protocols/common/src/main/scala/smithy/scala/runtime/protocols/ErrorResponses.scala), [HostPrefix.scala](../../modules/protocols/common/src/main/scala/smithy/scala/runtime/protocols/HostPrefix.scala) and [HttpText.scala](../../modules/protocols/rest-json/src/main/scala/smithy/scala/runtime/protocols/HttpText.scala) | `AwsJsonProtocol` (`X-Amz-Target`, `application/x-amz-json-1.0`); `RpcV2JsonProtocol` and `RpcV2CborProtocol` (`/service/<S>/operation/<O>`, `Smithy-Protocol: rpc-v2-json` or `rpc-v2-cbor`); `RestJson1Protocol`, which puts each member where its HTTP binding trait says ([below](#restjson1-http-bindings)); and `AwsQueryProtocol`: forms out, XML back, errors by `@awsQueryError` code. All share the error handling: find the code, look it up in the `TypeRegistry` (or by `@httpError` status), let the codec fill the error. `@endpoint` host prefixes apply in all of them. Checked against Smithy's protocol compliance tests ([below](#protocol-compliance-tests)). |
| Errors and operations | [ServiceException.scala](../../modules/runtime/client-core/src/main/scala/smithy/scala/runtime/ServiceException.scala), [Operation.scala](../../modules/runtime/client-core/src/main/scala/smithy/scala/runtime/Operation.scala), [TypeRegistry.scala](../../modules/runtime/client-core/src/main/scala/smithy/scala/runtime/TypeRegistry.scala) | `ServiceException` (generated errors extend it), `UnknownServiceException`, `TypeRegistry.of[E1 *: E2 *: EmptyTuple]`, and `Operation.of[I, O]`, which bundles one operation's codecs, errors and auth schemes. |
| Auth | [Credentials.scala](../../modules/runtime/auth/src/main/scala/smithy/scala/runtime/auth/Credentials.scala), [SigV4.scala](../../modules/runtime/auth/src/main/scala/smithy/scala/runtime/auth/SigV4.scala), [SigningKeyCache.scala](../../modules/runtime/auth/src/main/scala/smithy/scala/runtime/auth/SigningKeyCache.scala) | `CredentialsProvider` (the identity resolver) with the AWS default chain ([below](#credentials)), and `SigV4`, checked against cases from the AWS SigV4 test suite, with its signing keys kept for the day. |
| Transport | [HttpTransport.scala](../../modules/runtime/http/src/main/scala/smithy/scala/runtime/http/HttpTransport.scala), [JavaHttpTransport.scala](../../modules/runtime/http/src/main/scala/smithy/scala/runtime/http/JavaHttpTransport.scala), [HttpRequest.scala](../../modules/runtime/http/src/main/scala/smithy/scala/runtime/http/HttpRequest.scala), [HttpResponse.scala](../../modules/runtime/http/src/main/scala/smithy/scala/runtime/http/HttpResponse.scala), [Headers.scala](../../modules/runtime/http/src/main/scala/smithy/scala/runtime/http/Headers.scala), [TransportException.scala](../../modules/runtime/http/src/main/scala/smithy/scala/runtime/http/TransportException.scala) | `HttpTransport`, with `JavaHttpTransport` on `java.net.http`. It can take an `SSLContext`, for example one that trusts the AWS Emulator's certificate. It reads whole bodies into memory: java.net.http could stream them, but `HttpRequest` and `HttpResponse` hold `Array[Byte]`. |
| Pipeline | [ClientPipeline.scala](../../modules/runtime/client-runtime/src/main/scala/smithy/scala/runtime/ClientPipeline.scala) | `ClientPipeline.invoke`: resolve the endpoint and serialize once, then per attempt run interceptors, sign, send and deserialize, inside the retry loop. What it retries, and how it corrects a wrong clock, is [below](#retries-and-a-wrong-clock). Also `RetryStrategy` ([RetryStrategy.scala](../../modules/runtime/client-runtime/src/main/scala/smithy/scala/runtime/RetryStrategy.scala)), `Interceptor` ([Interceptor.scala](../../modules/runtime/client-runtime/src/main/scala/smithy/scala/runtime/Interceptor.scala)), `ClientConfig` ([ClientConfig.scala](../../modules/runtime/client-runtime/src/main/scala/smithy/scala/runtime/ClientConfig.scala)) and `Paginator` ([Paginator.scala](../../modules/runtime/client-runtime/src/main/scala/smithy/scala/runtime/Paginator.scala)). |

The protocol is chosen from the service's protocol trait when the client is generated, and the same generated shapes work with any protocol. `restJson1` is a class that reads the HTTP binding traits ([below](#restjson1-http-bindings)); the generator only copies those traits into the schemas, as restJson1's `@protocolDefinition` lists them.

## Schema, shape codec and format codec

"Shape" is a Smithy model term. Every type you declare in a `.smithy` file is a shape:

```smithy
structure Day {          // a structure shape
    date: Timestamp      // a member, which targets the Timestamp shape
    copy: String         // a member, which targets the String shape
}
```

A shape is only a description in the model. The generator turns each shape into a Scala type, and a value of that type is what the codecs below write and read:

| Smithy shape | Generated Scala |
|---|---|
| `structure` | a `case class` |
| `union` | an `enum` with one case per member, plus `UnknownMember` |
| `enum` / `intEnum` | an `enum` with a `value`, plus `UnknownValue(raw)` |
| `string`, `integer`, `timestamp`, `blob`… | `String`, `Int`, `Instant`, `Blob`… |
| `list` / `map` | `List` / `Map[String, _]` |

So `Day` the shape is the model's definition, `case class Day` is its Scala form, and `Day(Some(...), Some("cold"))` is one value of it. [What the generator writes](#what-the-generator-writes) has the full mapping.

The schema doesn't convert anything. In this design the schema only describes; the codec does the conversion, using the schema as its guide. Three parts work together:

| Part | Role | In this repo |
|---|---|---|
| **Schema** | Data about a shape: its id, type, members (name and position) and the traits that matter at runtime. It contains no conversion logic. | `Schema`, `MemberDef`, `Traits` in [Schema.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/Schema.scala) |
| **Shape codec** (derived or generated) | Walks a Scala value and says *what* to write: "member `QueueName` is the string `orders`". It calls a format-neutral writer and knows no format. | `ShapeCodec[A]` / `SchemaCodec[A]`, from the `Mirror` derivation or Hearth's `HearthCodec.derived` |
| **Format codec** | Decides *how* that becomes bytes: quotes, field names, number and timestamp encoding, base64 for blobs. | `JsonCodec` (`JsonShapeWriter`, `JsonShapeReader`) in [JsonCodec.scala](../../modules/codecs/json/src/main/scala/smithy/scala/runtime/codecs/JsonCodec.scala) |

One write, step by step:

```scala
// the shape codec, for SendMessageRequest:
w.writeStruct(schema) { s =>
  s.writeString(schema.members(0), value.queueUrl)   // "member 0 is this string"
  ...
}
// the JSON codec, inside writeString:
gen.writeName(fieldName(member))                      // member name, or @jsonName if the protocol allows it
gen.writeString(value)                                // JSON string syntax
```

The schema supplies the facts the format codec reads:
- the member's name (`QueueUrl`);
- its `@jsonName`;
- its `@timestampFormat`.

The protocol decides which of those apply, through `JsonSettings`. `restJson1` honours `@jsonName`; `awsJson1_0` and `rpcv2Json` ignore it.

The payoff is that one schema serves several formats. An XML codec reading the same `Schema` would look for `@xmlName` and `@xmlFlattened` and write `<QueueUrl>…</QueueUrl>`. A Protobuf codec would read `@idx` and write field numbers. Neither the schema nor the generated types change.

So the schema is the map, the shape codec walks the value along it, and the format codec writes the bytes. [The protocol stack](protocol-stack.md#what-each-part-does) has the full table of who does what, including the protocol (where things go in HTTP) and the transport.

The same parts, for the Weather model's `Day`. The schema feeds both directions; the codec makes one typed call per member; the writer or reader is the only part that knows the format:

```text
┌─ Generated code: one companion per Smithy shape ───────────────────────────────────────────────┐
│ case class Day(date: Option[Instant], copy_: Option[String])   the shape: a Scala value        │
│ object Day {                                                                                   │
│   lazy val schema: rt.Schema = ...         names, types, traits (@timestampFormat, ...)        │
│   given codec: rt.SchemaCodec[Day] = ...  how to walk a Day: one write, one read }             │
└────────────────────────────────────────────────────────────────────────────────────────────────┘

  WRITE (serialize)                                        READ (deserialize)
┌───────────────────────────────────────┐                ┌───────────────────────────────────────┐
│ Day(Some(2026-11-28T00:00Z),          │                │ Day(Some(2026-11-28T00:00Z),          │
│     Some("cold"))                     │                │     Some("cold"))                     │
└───────────────────┬───────────────────┘                └───────────────────────────────────────┘
                    ▼                                                        ▲
┌───────────────────────────────────────┐ ┌────────────┐ ┌───────────────────┴───────────────────┐
│ ShapeCodec[Day].write(w, schema, v)   │ │ Schema     │ │ ShapeCodec[Day].read(r, schema)       │
│ walks the value, member by member     │◄│            │►│ builds the value from what it reads   │
└───────────────────┬───────────────────┘ │ member     │ └───────────────────────────────────────┘
                    ▼                     │ names,     │                     ▲
┌───────────────────────────────────────┐ │ types,     │ ┌───────────────────┴───────────────────┐
│ calls on a ShapeWriter:               │ │ traits:    │ │ calls on a ShapeReader:               │
│ w.writeStruct(schema) { w =>          │ │ @required  │ │ r.readStruct(schema) { (m, r) =>      │
│   w.writeTimestamp(dateMember, …)     │◄│ @jsonName  │►│   r.readTimestamp(dateMember)         │
│   w.writeString(copyMember, "cold")}  │ │ @timestamp │ │   r.readString(copyMember) }          │
└───────────────────┬───────────────────┘ └────────────┘ └───────────────────────────────────────┘
                    ▼                                                        ▲
┌───────────────────────────────────────┐                ┌───────────────────┴───────────────────┐
│ the ShapeWriter is the format:        │                │ the ShapeReader is the format:        │
│ JsonCodec (Jackson), AvroShapeWriter, │                │ JsonCodec (Jackson), AvroShapeReader, │
│ DynamicValueWriter (ZIO Blocks)       │                │ DynamicValueReader (ZIO Blocks)       │
└───────────────────┬───────────────────┘                └───────────────────────────────────────┘
                    ▼                                                        ▲
┌───────────────────────────────────────┐                ┌───────────────────┴───────────────────┐
│ {"date":1795824000,"copy":"cold"}     │  bytes on      │ {"date":1795824000,"copy":"cold"}     │
└───────────────────────────────────────┘  the wire      └───────────────────────────────────────┘
```

How to read it:
- **The shape is the value:** a plain case class, which knows nothing about formats.
- **The schema is data about the shape:** member names, types and traits. Everyone consults it, and it decides details such as "this timestamp is epoch seconds" or "this member is required".
- **The `ShapeCodec` is the walk:** it visits each member of a `Day` and makes one typed call per member (`writeTimestamp`, `writeString`), passing that member's schema. It doesn't know the format.
- **The `ShapeWriter` / `ShapeReader` is the format:** JSON, Avro or ZIO Blocks each implement the same interface. That's why one generated codec works with every format: change the writer and you get different bytes from the same walk.

### Where each shape's schema comes from

Every generated type gets a `schema` value from [ScalaClientGenerator.scala](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala). Derivation (Mirror or Hearth) only receives that schema, `…derived[CreateUserInput](schema)`, and builds the walk around it. So the order is: the generator writes the schema, then derivation builds the codec from it.

Every shape ends up with a `Schema`, but in different ways:

| Shape | Its schema |
|---|---|
| structure, union | `lazy val schema = rt.Schema.aggregate(id, Structure, traits)(MemberDef…)` in the companion |
| enum, intEnum | `lazy val schema = rt.Schema.simple(id, Enum)` in the companion |
| named list, map | `type X = List[…]` plus `object X { lazy val schema = rt.Schema.aggregate(id, List)(member) }` |
| inline list, map | an `rt.Schema.aggregate(…)` expression written straight into the member |
| members | `rt.MemberDef(name, () => targetSchema, memberTraits)` inside the parent's `aggregate`; at run time it becomes a `MemberSchema` |
| prelude simple types: string, integer, timestamp, blob, document… | nothing generated; `rt.Prelude.String` etc. live in core |
| named simple shapes (`string NameType`) | none of their own: members use `rt.Prelude.String` etc. with the shape's traits; with `--opaque-types`, the [opaque type](#opaque-types-for-named-simple-shapes)'s companion holds only the codec |
| `Unit` | `rt.Prelude.Unit`, an empty structure |

**A generated structure, and who writes what.** From [DeleteResourcePolicyResponse.scala](../../examples/aws/secretsmanager/src/main/scala/example/secretsmanager/DeleteResourcePolicyResponse.scala), shortened:

```scala
final case class DeleteResourcePolicyResponse(              // written by the generator
    arn: Option[String] = None, name: Option[String] = None, policyName: Option[String] = None) derives CanEqual

object DeleteResourcePolicyResponse {
  lazy val schema: rt.Schema = rt.Schema.aggregate(         // written by the generator, as text,
    rt.ShapeId("com.amazonaws.secretsmanager", "DeleteResourcePolicyResponse"),   // copied from
    rt.ShapeType.Structure, rt.Traits.empty)(                                     // the model
    rt.MemberDef("ARN", () => rt.Prelude.String, rt.Traits.empty),
    rt.MemberDef("Name", () => rt.Prelude.String, rt.Traits.empty),
    rt.MemberDef("PolicyName", () => rt.Prelude.String, rt.Traits.empty))

  given codec: rt.SchemaCodec[DeleteResourcePolicyResponse] =
    smithy.scala.hearth.HearthCodec.derived[DeleteResourcePolicyResponse](schema)
    //                              ▲ Hearth expands this        takes it ▲
}
```

The generator writes the whole file as text, from the model. Hearth runs later, inside the Scala compiler, and only expands the `derived` call into the walk. It takes the schema as an argument and never writes one: wire names (`ARN` vs the field `arn`), the shape ID and the traits come from the model, which a macro can't see.

**So a structure gets both a `Schema` and a `SchemaCodec`.** The companion has two values, and the codec holds the same schema object:

```scala
object DeleteResourcePolicyResponse {
  lazy val schema: rt.Schema = …                               // 1. the data
  given codec: rt.SchemaCodec[DeleteResourcePolicyResponse] =  // 2. the walk, holding 1
    HearthCodec.derived[DeleteResourcePolicyResponse](schema)
}

DeleteResourcePolicyResponse.codec.schema eq DeleteResourcePolicyResponse.schema   // true: one object
```

They aren't two copies. `schema` exists once, and the codec keeps a reference to it; that reference is what makes it a `SchemaCodec` rather than a plain `ShapeCodec`.

### `ShapeCodec` and `Codec`: which knows what

The two kinds of codec split the work along different axes. Each one knows one thing and nothing about the other:

| | Knows | Doesn't know | Example call |
|---|---|---|---|
| `ShapeCodec[A]` | One Scala type: its fields, their schemas, `Option`, defaults | The format | `w.writeString(memberSchema, value)` |
| `Codec` | One format: JSON, CBOR, XML, form-url, Avro… | The Scala types | Turns `writeString(...)` into `"name":"value"` |

They meet at `ShapeWriter` and `ShapeReader` ([ShapeWriter.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeWriter.scala), [ShapeReader.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeReader.scala)). A shape codec calls the writer, and a format codec supplies the writer. The protocol joins the two in one line ([RpcProtocol.scala:17](../../modules/protocols/common/src/main/scala/smithy/scala/runtime/protocols/RpcProtocol.scala#L17)):

```scala
codec.serialize(w => operation.writeInput(w, input))
//  JsonCodec gives a JsonShapeWriter w; the input's ShapeCodec walks the value into it
```

Step by step, for an awsJson1_0 call whose input is `CreateUserInput("alice", 30)`. The two names to keep apart: `input` is the value being sent, and `inputCodec` is the codec for its type, which the `Operation` holds.

```
protocol   1    codec.serialize(w => operation.writeInput(w, input))   // input: I, the value
                │
JsonCodec  2    ├─ creates the generator, and the writer: w = JsonShapeWriter
                ├─ calls writeShape (the function it was given) with w
                │    │
Operation  3    │    └─ writeInput(writer = w, value = input)
                │         │  = inputCodec.write(writer, inputCodec.schema, value)
                │         │    └── inputCodec: SchemaCodec[I], the input type's ShapeCodec plus
                │         │        its schema, given to the Operation when it's generated
                │         │
ShapeCodec 4    │         └─ write(outer = writer, schema, v = value)    ← the snippet below
                │              outer.writeStruct(schema) { inner =>
                │                inner.writeString(nameMember, "alice")  → gen writes "name":"alice"
                │                inner.writeInteger(ageMember, 30)       → gen writes "age":30
                │              }
JsonCodec  5    └─ closes the generator, returns {"name":"alice","age":30} as bytes
```

How each step connects to the next:

1. **The protocol owns the codec.** `AwsJsonProtocol` built a `JsonCodec` in its constructor, because the service's `@awsJson1_0` trait made the default protocol registry pick that protocol (see [Which codec a call uses](#which-codec-a-call-uses)) ([ClientProtocol.scala:21](../../modules/runtime/protocol-api/src/main/scala/smithy/scala/runtime/protocols/ClientProtocol.scala#L21)). Its `body` method makes the call above ([RpcProtocol.scala:17](../../modules/protocols/common/src/main/scala/smithy/scala/runtime/protocols/RpcProtocol.scala#L17)). The lambda `w => …` is the `writeShape` parameter: the protocol says what to write, but not how.
2. **The format codec supplies the writer.** `JsonCodec.serialize` opens a Jackson generator over a byte buffer, wraps it in `JsonShapeWriter.root`, and passes that writer to `writeShape` ([JsonCodec.scala:32](../../modules/codecs/json/src/main/scala/smithy/scala/runtime/codecs/JsonCodec.scala#L32)). This is the only step that knows the format.
3. **The operation supplies the type's codec.** `writeInput` forwards to `inputCodec` ([Operation.scala:19](../../modules/runtime/client-core/src/main/scala/smithy/scala/runtime/Operation.scala#L19)). The generated client builds each operation with `rt.Operation.of[CreateUserInput, CreateUserOutput](…)`, and `Operation.of` takes both codecs as context bounds ([Operation.scala:41](../../modules/runtime/client-core/src/main/scala/smithy/scala/runtime/Operation.scala#L41)). So `inputCodec` is the `given SchemaCodec[CreateUserInput]` from `CreateUserInput`'s companion. Being a `SchemaCodec`, it also carries the structure's `schema` (see [Is a type's codec always a `SchemaCodec`?](#is-a-types-codec-always-a-schemacodec)).
4. **The shape codec walks the value.** `write` ([ShapeCodec.scala:22](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala#L22)) only calls `ShapeWriter` methods. `outer` is the `w` from step 2. `inner` is the member writer that `JsonShapeWriter.writeStruct` creates after writing `{` ([JsonCodec.scala:117](../../modules/codecs/json/src/main/scala/smithy/scala/runtime/codecs/JsonCodec.scala#L117)), as explained in [Why two writers](#why-two-writers-outer-and-inner).
5. **Back in the format codec.** When `writeShape` returns, `serialize` closes the generator and returns the buffer's bytes ([JsonCodec.scala:36](../../modules/codecs/json/src/main/scala/smithy/scala/runtime/codecs/JsonCodec.scala#L36)). The protocol puts them in the request body.

Reading a response runs the same path in reverse: `codec.deserialize(response.body)(operation.readOutput)` gives a `JsonShapeReader` to `readOutput`, which calls `outputCodec.read`.

`JsonCodec` is just one `Codec`. Its `JsonShapeWriter` turns each `writeX` call into Jackson generator calls, and its `JsonSettings` decide whether `@jsonName` and `@timestampFormat` apply. `CborCodec`, `XmlCodec`, `FormUrlCodec`, `AvroSchemaCodec` and `ForyJsonCodec` are the others.

So with N types and M formats, you write N + M pieces instead of N × M. smithy-java, smithy-go and smithy-kotlin use the same split: a `ShapeSerializer` plus a codec.

#### What drives writing and reading

Each generated type's `given codec` is built one of two ways, depending on the generator's `Derivation` setting ([Derivation.scala:10](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/Derivation.scala#L10)):

```scala
// Derivation.Mirror: needs only runtimeCore
given codec: rt.SchemaCodec[CreateUserInput] = rt.ShapeCodec.struct[CreateUserInput](schema)

// Derivation.Hearth (the default): needs the hearth module, plus Hearth and its compiler plugin
given codec: rt.SchemaCodec[CreateUserInput] = smithy.scala.hearth.HearthCodec.derived[CreateUserInput](schema)
```

That codec and the format's writer or reader do the actual work, and each decides something different. A third input, the `Schema`, is data they both consult:

| Piece | Decides | For `CreateUserInput("alice", 30)` |
|---|---|---|
| `given codec` (the walk, Mirror or Hearth) | *what* to write, in which order, from which field | "struct; member `name` = `"alice"`; member `age` = `30`" |
| `ShapeWriter` / `ShapeReader` (from the format codec) | *how* it looks as bytes | `{"name":"alice","age":30}`, or CBOR, or `name=alice&age=30` |
| `Schema` (plain data) | names and traits both of them read | `name` has `@httpHeader("X-Name")`; `@jsonName`, `@timestampFormat`… |

Two outer layers only wire them together:
- **`Codec.serialize` / `deserialize`** (e.g. `JsonCodec`) creates the writer or reader around a Jackson generator or parser and returns the bytes.
- **The protocol** chooses which `Codec` to use and which part of the input goes in the body.

Mirror and Hearth differ only in how the walk's code is produced: generic code that loops over the fields at run time, or field-by-field calls a macro writes out at compile time. The writer receives the same calls either way, so the bytes are identical. See [Mirror derivation for structures](#mirror-derivation-for-structures) and [The Hearth derivation](#the-hearth-derivation-the-default).

**Which modules depend on `hearth`.** The format codecs (`JsonCodec`, `CborCodec`, `XmlCodec`…) never depend on `hearth`, whichever derivation you pick. Only the generated code does: the case classes with their `given codec` lines. With Hearth, the dependencies are:

```
generated client (e.g. CreateUserInput.scala)
  ├── hearth ─────────────────────────────── runtimeCore
  └── client → protocols → codecJson, ... ── runtimeCore
```

- `hearth` depends on `runtimeCore`, and so do the codecs, but neither depends on the other. They're siblings.
- `HearthCodec.derived` returns a `SchemaCodec`, a core type ([HearthCodec.scala:84](../../modules/derivation/hearth/src/main/scala/smithy/scala/hearth/HearthCodec.scala#L84): `DerivedCodec extends SchemaCodec`). The protocol and `JsonCodec` only see a `SchemaCodec`, and its walk calls `ShapeWriter` methods, as with Mirror.

| Derivation | Generated code depends on | Format codecs depend on |
|---|---|---|
| `Mirror` | `runtimeCore` | `runtimeCore` (unchanged) |
| `Hearth` | `runtimeCore` + `hearth` (+ the Hearth library) | `runtimeCore` (unchanged) |

That's why the example projects and `protocolTests` list `hearth` in their `dependsOn`, and the codec modules don't ([build.sbt](../../build.sbt)).

**Where the generated code calls Hearth:**

| Shape | Hearth call |
|---|---|
| structure, union | `HearthCodec.derived`: the codec |
| enum, intEnum | `HearthCodec.enumValues`: only the `knownValues` list; the codec comes from the runtime |
| everything else (`Unit`, simple types, lists, maps) | none |

#### Which codec a call uses

The model decides it. The service's protocol trait picks the protocol, and each protocol has its format codec built in. Nothing chooses a codec while a call runs.

The chain, from the model to `codec.serialize`:

1. **Model.** The service carries a protocol trait, such as `@awsJson1_0`, `@restJson1`, `@rpcv2Cbor` or `@awsQuery`.
2. **Codegen.** [ScalaClientGenerator.scala:219-225](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala#L219-L225) reads that trait and writes it into the generated `ServiceInfo`, for example `protocol = rt.ProtocolInfo.AwsJson1_0`.
3. **Client start-up.** `ClientPipeline` calls `config.protocols.resolve(service)` once.
4. **Protocol selection.** The [registry](../../modules/runtime/protocol-api/src/main/scala/smithy/scala/runtime/protocols/ProtocolRegistry.scala) looks up a factory by `service.protocol` and checks its result against the requested trait ID. Use `ProtocolRegistry.default.updated(protocol)(factory)` to override one factory or start from `ProtocolRegistry.empty` to opt into individual protocols. The registry is immutable and scoped to the client configuration.
5. **The protocol class.** Each protocol constructs its codec with the appropriate settings.

   | Protocol | Codec it builds | Where |
   |---|---|---|
   | `AwsJsonProtocol` (awsJson1_0/1_1) | `JsonCodec`, with `useJsonName = false` | [AwsJsonProtocol.scala:14](../../modules/protocols/aws-json/src/main/scala/smithy/scala/runtime/protocols/AwsJsonProtocol.scala#L14) |
   | `RpcV2JsonProtocol` | `JsonCodec`, with both settings off | [RpcV2JsonProtocol.scala:10](../../modules/protocols/rpc-v2/src/main/scala/smithy/scala/runtime/protocols/RpcV2JsonProtocol.scala#L10) |
   | `RpcV2CborProtocol` | `new CborCodec` | [RpcV2CborProtocol.scala:9](../../modules/protocols/rpc-v2/src/main/scala/smithy/scala/runtime/protocols/RpcV2CborProtocol.scala#L9) |
   | `RestJson1Protocol` | `JsonCodec`, with `useJsonName = true` | [RestJson1Protocol.scala:15](../../modules/protocols/rest-json/src/main/scala/smithy/scala/runtime/protocols/RestJson1Protocol.scala#L15) |
   | `AwsQueryProtocol` | `FormUrlCodec` for the request, `XmlCodec` for the response | [AwsQueryProtocol.scala:27](../../modules/protocols/aws-query/src/main/scala/smithy/scala/runtime/protocols/AwsQueryProtocol.scala#L27) |

6. **Each call.** `invoke` ([ClientPipeline.scala:26](../../modules/runtime/client-runtime/src/main/scala/smithy/scala/runtime/ClientPipeline.scala#L26)) calls `protocol.createRequest(operation, input, endpoint)`. That method calls `body(operation, input)`, which runs `codec.serialize(w => operation.writeInput(w, input))` ([RpcProtocol.scala:17](../../modules/protocols/common/src/main/scala/smithy/scala/runtime/protocols/RpcProtocol.scala#L17)).
   - **RPC protocols:** the whole input goes into that one call.
   - **restJson1:** it calls `codec.serialize` only for the members that belong in the body ([HttpBindingProtocol.scala:234](../../modules/protocols/rest-json/src/main/scala/smithy/scala/runtime/protocols/HttpBindingProtocol.scala#L234)). Header, query and label members go through `HttpTextWriter` instead.
   - **Responses:** the same codec reads them back with `codec.deserialize(response.body)(operation.readOutput)`.

So `codec` inside `RpcProtocol` is just a constructor field: it's a `JsonCodec` because `AwsJsonProtocol` passed one to its parent class.

#### Is a type's codec always a `SchemaCodec`?

No. Every type has a `ShapeCodec`. Only some types have a `SchemaCodec`, which is a `ShapeCodec` that also carries a `schema` ([ShapeCodec.scala:20-43](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala#L20-L43)). The difference is in how each one gets its `Schema`:

```
trait ShapeCodec[A] {
  def write(writer: ShapeWriter, schema: Schema, value: A): Unit
                                 ▲
                                 └── a parameter: the caller passes a Schema in on every call
  def read(reader: ShapeReader, schema: Schema): A
                                ▲
                                └── the same for reading
}

trait SchemaCodec[A] extends ShapeCodec[A] {
  def schema: Schema
      ▲
      └── a member: the codec holds its own Schema, always the same one
}
```

- **`ShapeCodec[A]`** knows how to walk the value, but it needs a `Schema` to say which member it's writing, for example "this is `name`, which carries `@jsonName`". It gets that schema as an argument to `write` and `read`. The codec doesn't know it until it's called, and each call can bring a different one. That's how one `ShapeCodec[String]` writes `name`, `QueueName` and `TableName`.
- **`SchemaCodec[A]`** is the same code, plus a field holding its own `Schema`, fixed when the codec is created: `CreateUserInput.codec.schema` is always `CreateUserInput.schema`. It still has `write` and `read` with the schema parameter (it extends `ShapeCodec`). The field just means a caller with no schema of its own can get one from the codec: `inputCodec.write(writer, inputCodec.schema, value)`.

| Type | Its codec | Where it comes from |
|---|---|---|
| Structures, e.g. `ParameterizedStatement` | `SchemaCodec` | generated: `ShapeCodec.struct(schema)` |
| Unions | `SchemaCodec` | generated: `ShapeCodec.union(schema)` |
| `Unit` | `SchemaCodec` | runtime: `unitCodec` ([L75](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala#L75)) |
| Enums, intEnums | `ShapeCodec` | generated: `ShapeCodec.stringEnum` / `intEnum` ([L158](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala#L158)) |
| `String`, `Int`, `Instant`, `Blob`… | `ShapeCodec` | runtime givens ([L58-70](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala#L58-L70)) |
| `Option[A]`, `List[A]`, `Map[String, V]` | `ShapeCodec` | runtime givens, built from `A`'s codec ([L88-129](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala#L88-L129)) |

**The rule.** A shape gets a `SchemaCodec` when its codec is built from the shape's own schema: structures, unions, and `Unit`, which is an empty structure. Those codecs need the member list to work, so they hold the schema and expose it as `.schema`. Everything else has a plain `ShapeCodec`.

**Where a `SchemaCodec` is required.** The runtime asks for one in only two places. Both are spots where a value is a whole body, with no parent to pass a schema:
- `Operation.of[I: SchemaCodec, O: SchemaCodec]` for input and output ([Operation.scala:41](../../modules/runtime/client-core/src/main/scala/smithy/scala/runtime/Operation.scala#L41)). These are always structures or `Unit`.
- `TypeRegistry.of[Errors]` for errors ([TypeRegistry.scala:57](../../modules/runtime/client-core/src/main/scala/smithy/scala/runtime/TypeRegistry.scala#L57)). These are always structures.

**Unions get a `SchemaCodec` for a different reason.** A union's codec is built from its schema: `UnionCodec` reads `schema.members` to learn its cases and their order ([ShapeCodec.scala:280](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala#L280)). Structures work the same way, since `StructCodec` reads members, `@idempotencyToken` flags and defaults from it ([ShapeCodec.scala:237](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala#L237)). Because the codec already holds the schema, exposing it costs nothing, and it lets you encode a union value on its own.

In short:
- **Structures and `Unit`:** have a `SchemaCodec` because they can be a whole body, and it's built from their schema anyway.
- **Unions:** have one only because it's built from their schema. They're never a whole operation body.

`write(writer, schema, value)` always needs a schema. The difference is who supplies it:
- **A field,** such as a `String` member: the parent structure passes in the member's `Schema` value, not a codec. That value is `ParameterizedStatement$Statement`, with traits like `@jsonName`. This is `StructCodec.write` ([ShapeCodec.scala:250](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala#L250)):

  ```scala
  writer.writeStruct(s) { sw =>
    for (i <- members.indices)
      codecs(i).write(sw, members(i), v)
  //  │                   │
  //  │                   └─ members(i): the member's Schema, e.g. ParameterizedStatement$Statement
  //  └─ codecs(i): the field's codec, e.g. the plain ShapeCodec[String]
  }
  ```

  One `ShapeCodec[String]` instance writes every string field in every structure, each time with a different member `Schema`. So it couldn't own a single one.
- **An operation's input or output:** nothing passes a schema in, because the value is the whole body. Its codec has to bring its own. That's why `Operation.of` asks for a `SchemaCodec[I]`, and why `writeInput` can call `inputCodec.write(writer, inputCodec.schema, value)`.

Inputs and outputs are always structures (or `Unit`), so an operation's `inputCodec` is always a `SchemaCodec`.

##### Why a `String` codec can't own a schema, but `CreateUserInput`'s can

One `ShapeCodec[String]` instance writes every string field: `name` here, `QueueUrl` in SQS, `TableName` in DynamoDB. Each one has a different member schema:

| Member schema | Field name it writes | Member traits |
|---|---|---|
| `example#CreateUserInput$name` | `name` | `@httpHeader("X-Name")` |
| `com.amazonaws.sqs#SendMessageRequest$QueueUrl` | `QueueUrl` | `@required` |
| `com.amazonaws.dynamodb#GetItemInput$TableName` | `TableName` | `@required`, `@contextParam` |

There's no single schema it could hold. If `ShapeCodec[String]` kept `QueueUrl`'s, every string in every request would be written as `"QueueUrl": …`. So the parent structure passes the right one on each call. The same is true for every codec without its own schema:
- `Int`, `Instant`, `Blob` and the other simple types;
- `Option[A]`, `List[A]` and `Map[String, V]`;
- enums: one `ShapeCodec[ReturnValue]` serves every member that targets that enum.

`CreateUserInput`'s codec only ever writes `CreateUserInput` values, and they always have the same members: `name` and `age`. So it can hold that schema. That's what lets an `Operation` write the input with nothing else: `inputCodec.write(writer, inputCodec.schema, value)`.

**A structure codec still takes the schema parameter.** Owning a schema doesn't stop a structure from being a field. Suppose `CreateUserInput` were a member `user` of some other structure: its parent would pass the member schema `…$user`, as for any field. The structure codec then uses two schemas, one for each question it has to answer ([ShapeCodec.scala:250](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala#L250)):

```scala
def write(writer: ShapeWriter, s: Schema, value: A): Unit =   // s: where the value sits
  writer.writeStruct(s) { sw =>                                // field name and member traits
    for (i <- members.indices)                                 // members = schema.members:
      codecs(i).write(sw, members(i), …)                       // what it contains, from its own schema
  }
```

| Question | Where the answer comes from |
|---|---|
| Where does it sit: under which field name, with which member traits? | `s`, the parameter: the parent's member schema, or at the top its own schema |
| What does it contain: which members, in which order? | `schema`, the field: always its own |

At the top of a request there's no parent, so `writeInput` passes the codec's own schema as `s`, and the one schema answers both questions. As a field, a member schema also carries its target's traits: `MemberSchema.traits` is the target's traits plus the member's own ([Schema.scala:148](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/Schema.scala#L148)).

A `String` codec only has the first question: a string contains nothing. That's why `s` is all it needs.

### One walk, many writers

Take this structure from a restJson1 model:

```smithy
structure CreateUserInput {
    @httpHeader("X-Name")
    name: String

    age: Integer
}
```

The generator writes one walk for it: the shape codec. The walk doesn't say what the bytes look like, only "here is a string for member `name`, here is an int for member `age`":

```scala
// ShapeCodec[CreateUserInput], roughly
def write(outer: ShapeWriter, schema: Schema, v: CreateUserInput) =
  outer.writeStruct(schema) { inner =>
    inner.writeString(nameMember, v.name)   // "member name is the string alice"
    inner.writeInteger(ageMember, v.age)    // "member age is the int 30"
  }
```

What those calls produce depends on which writer is passed in:

| Writer passed in | `writeString(nameMember, "alice")` produces |
|---|---|
| `JsonShapeWriter` | `"name":"alice"` |
| `CborShapeWriter` | CBOR bytes for the key and the text `alice` |
| `FormWriter` (awsQuery) | `name=alice` |
| `HttpTextWriter` (an HTTP header) | `alice`, with no quotes |

The same walk is reused for every format, and also for things that aren't body formats at all. In the model above, `name` doesn't go in the body: `@httpHeader("X-Name")` sends it as a header. To get its text, restJson1 runs the same shape codec into `HttpTextWriter` ([HttpText.scala](../../modules/protocols/rest-json/src/main/scala/smithy/scala/runtime/protocols/HttpText.scala)), which turns each value into plain text. So the header comes out as `X-Name: alice`. A codec that could only write JSON would send `X-Name: "alice"`, with the quotes. Query parameters, URI labels and the `@endpoint` host prefix reuse the walk the same way ([restJson1: HTTP bindings](#restjson1-http-bindings)).

#### Why two writers: `outer` and `inner`

They're two different writers:
- **`outer`** is the writer for wherever the structure itself goes: the top of the body, a list element, or another structure's member.
- **`inner`** is the writer `writeStruct` hands back for the members inside the structure.

The shape codec doesn't create `inner`. The format codec passes it in, because writing inside a structure works differently from writing outside one. This is `JsonCodec`'s `writeStruct` ([JsonCodec.scala:117](../../modules/codecs/json/src/main/scala/smithy/scala/runtime/codecs/JsonCodec.scala#L117)):

```scala
def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit = {
  name(schema)               // field name, if this struct is itself a member
  gen.writeStartObject()     // {
  members(structWriter)      // run the shape codec's block with the "inside a struct" writer
  gen.writeEndObject()       // }
}
```

And the only difference between the two JSON writers ([JsonCodec.scala:91](../../modules/codecs/json/src/main/scala/smithy/scala/runtime/codecs/JsonCodec.scala#L91)):

```scala
private def name(schema: Schema): Unit =
  if (inStruct) gen.writeName(codec.fieldName(schema))   // write "name": first
```

So `inner.writeString(nameMember, "alice")` writes `"name":"alice"`. The same call on a writer outside a structure, such as a list element, writes just `"alice"`. The member schema provides the field name; `@jsonName` applies when the settings allow it.

#### Why a block instead of begin and end calls

`writeStruct` takes the members as a block (`members: ShapeWriter => Unit`) rather than offering separate begin and end calls. That has two benefits:
- **The format writes the opening and closing around the members:** `{` and `}` for JSON, a map header for CBOR, nothing at all for form-url. And the end can't be forgotten.
- **Each format picks the writer the members get:** `FormWriter` hands back one that prefixes `Parent.Member=`, and `HttpTextWriter` (for HTTP headers) hands back none, because it refuses structures.

`writeList` and `writeMap` work the same way. Lists hand back the plain value writer (no field names), and maps hand back a `MapWriter` whose `writeEntry(key)` writes the key first.

### Who calls whom

The shape codec is the only part that holds both the value and the schema. It drives the reader or writer:

```text
ShapeCodec[Day]          knows Day's fields; holds Day's schema
   │  calls, one per member, passing that member's schema:
   │    w.writeTimestamp(dateMember, v.date)
   ▼
ShapeWriter (JSON)       knows the format; looks at only the schema it was handed
```

**Writes.** Every method in [ShapeWriter.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeWriter.scala) and [ShapeReader.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeReader.scala) receives a schema with its value, as in `writeTimestamp(schema, value)`. The writer looks only at that schema, to decide *how* to write:
- the field name, or its `@jsonName`;
- epoch seconds or ISO 8601, from `@timestampFormat` and the protocol settings;
- base64 for a blob.

What to write, and in what order, comes from the codec.

**Reads.** The reader's job is a little larger, because the bytes decide the order. `readStruct` in the JSON reader ([JsonCodec.scala](../../modules/codecs/json/src/main/scala/smithy/scala/runtime/codecs/JsonCodec.scala)) uses the structure's schema to map each wire field name to its member:

```scala
val byName = codec.membersByFieldName(schema)       // "date" -> dateMember, ...
node.properties().asScala.foreach { entry =>
  val key = entry.getKey
  byName.get(key) match {
    case Some(member) => onMember(member, new JsonShapeReader(entry.getValue, codec))
    case None         => if (key != "__type") onUnknown(key)
  }
}
```

It hands each `(member, reader)` pair back to the codec. The codec then:
- calls `readTimestamp(member)` or `readString(member)` for that member;
- stores the result in that field's variable;
- builds `Day(date, copy_)` at the end, and reports a missing `@required` member.

**The codec's dependencies.** The signature in [ShapeCodec.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala) shows them:

```scala
trait ShapeCodec[A] {
  def write(writer: ShapeWriter, schema: Schema, value: A): Unit
  def read(reader: ShapeReader, schema: Schema): A
}
```

The codec depends on the `ShapeWriter` and `ShapeReader` interfaces, never on JSON, Avro or ZIO Blocks. It doesn't choose or store a format. Each format's `Codec` ([Codec.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/codecs/Codec.scala)) creates its own writer and runs the walk against it:

```scala
trait Codec {
  def mediaType: String
  def serialize(writeShape: ShapeWriter => Unit): Array[Byte]   // creates a writer, runs `writeShape`, returns the bytes
}

jsonCodec.serialize(w => Day.codec.write(w, Day.schema, day))   // a JsonShapeWriter: JSON bytes
avroCodec.serialize(w => Day.codec.write(w, Day.schema, day))   // an AvroShapeWriter: Avro bytes, same Day.codec
```

The tests call it this way ([ParitySpec](../../examples/integration/src/test/scala/example/ParitySpec.scala), [AvroSchemaCodecSpec](../../modules/codecs/avro/src/test/scala/smithy/scala/runtime/codecs/AvroSchemaCodecSpec.scala), [FormatBridgeSpec](../../modules/codecs/zio-blocks/src/test/scala/smithy/scala/runtime/codecs/FormatBridgeSpec.scala)). In the client, the walk is `Operation.writeInput(w, value)`, which is `input.write(w, input.schema, value)`.

So the schema is the shared vocabulary, the codec decides *what*, and the reader or writer decides *how*. The formats never see `Day`, which is why a new format means one new reader and writer pair, with no regeneration.

### Who chooses the format

You don't choose at call time. The Smithy model chooses, through the service's protocol trait, and the format codec follows from the protocol. For SQS:

```text
sqs.json model:        service AmazonSQS  @awsJson1_0
                            │  the generator reads the trait   (ScalaClientGenerator.scala)
                            ▼
SQSClient.scala:       ServiceInfo(..., protocol = rt.ProtocolInfo.AwsJson1_0)
                            │  at client start-up              (config.protocols.resolve)
                            ▼
AwsJsonProvider.scala: new AwsJsonProtocol(service, ProtocolInfo.AwsJson1_0, json)
                            │  the protocol owns its codec
                            ▼
                       json.codec(JsonSettings(useJsonName = false, useTimestampFormat = true))
                            │  on every call
                            ▼
                       codec.serialize(w => operation.writeInput(w, input))
```

In [ClientProtocol.scala](../../modules/runtime/protocol-api/src/main/scala/smithy/scala/runtime/protocols/ClientProtocol.scala) and [RpcProtocol.scala](../../modules/protocols/common/src/main/scala/smithy/scala/runtime/protocols/RpcProtocol.scala):

```scala
def forService(service: ServiceInfo): ClientProtocol =
  ProtocolRegistry.default.resolve(service)

/** awsJson and the rpcv2 protocols: a body in one format, and an error code to find inside it. */
abstract class RpcProtocol(protected val codec: TreeCodec) extends ClientProtocol { ... }
```

Each `ProtocolInfo` case carries its trait's shape id, declared once in [ProtocolInfo.scala](../../modules/runtime/client-core/src/main/scala/smithy/scala/runtime/ProtocolInfo.scala):

```scala
enum ProtocolInfo(val traitId: String) derives CanEqual {
  case AwsJson1_0    extends ProtocolInfo("aws.protocols#awsJson1_0")
  case AwsJson1_1    extends ProtocolInfo("aws.protocols#awsJson1_1")
  case RpcV2Json     extends ProtocolInfo("smithy.protocols#rpcv2Json")
  case RestJson1     extends ProtocolInfo("aws.protocols#restJson1")
  ...                // one case per protocol trait, implemented or not
}
```

The implemented protocol classes report it as their `id` (`AwsJsonProtocol` takes the case itself, typed as `AwsJson1_0.type | AwsJson1_1.type`, so it can't be handed any other protocol), and the fallback names it in its error. There's one case per trait rather than `AwsJson(version: String)`, so a version that doesn't exist, such as `"1.2"`, can't be written.

So the protocol decides two things:
- **Which format codec.** It's JSON for awsJson, rpcv2Json and restJson1, and CBOR for `rpcv2Cbor`. It would be XML for `restXml`.
- **That codec's settings.** awsJson honours `@timestampFormat` and ignores `@jsonName`; rpcv2Json ignores both; restJson1 honours both.

That's how SQS (`awsJson1_0`) and Weather (`rpcv2Json`) both use `JsonCodec` and still write timestamps differently.

**Two protocols, one codec class.** "Uses JSON" only means "uses the `JsonCodec` class". The protocols never share a codec *instance*, and they're told apart in three places.

1. **At generation time, the trait becomes a different `ProtocolInfo` case.** `@awsJson1_0` gives `rt.ProtocolInfo.AwsJson1_0` in `SQSClient.scala`. `@rpcv2Json` gives `rt.ProtocolInfo.RpcV2Json` in `WeatherClient.scala`.
2. **At start-up, each case becomes a different protocol class, which builds its codec with its own settings.** `JsonCodec` reads those settings while it writes:

   ```scala
   final class AwsJsonProtocol(...)
       extends RpcProtocol(new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = true)))
   final class RpcV2JsonProtocol(...)
       extends RpcV2Protocol(service, new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = false)), "rpc-v2-json")
   final class RestJson1Protocol
       extends HttpBindingProtocol(new JsonCodec(JsonSettings(useJsonName = true, useTimestampFormat = true)))

   // in JsonCodec: the field name, and the timestamp format
   if (settings.useJsonName) member.traitValue(Traits.JsonName).getOrElse(member.memberName)
   if (settings.useTimestampFormat) schema.traitValue(Traits.TimestampFormat).getOrElse("epoch-seconds")
   ```

   So one member, `@timestampFormat("date-time") created: Timestamp`, gives different bytes:

   | awsJson's codec (`useTimestampFormat = true`) | rpcv2Json's codec (`useTimestampFormat = false`) |
   |---|---|
   | `{"created":"2026-11-29T00:00:00Z"}` | `{"created":1795910400}` |

3. **On every call, the protocol class does everything except the body.** The codec writes only the body:

   | | `AwsJsonProtocol` | `RpcV2JsonProtocol` |
   |---|---|---|
   | Path | `POST /` | `POST /service/<Service>/operation/<Op>` |
   | Which operation | the `X-Amz-Target: AmazonSQS.SendMessage` header | the path |
   | Headers | `Content-Type: application/x-amz-json-1.0` | `Smithy-Protocol: rpc-v2-json`, `Content-Type: application/json` |
   | An input with no members | still sends `{}` | no body and no `Content-Type` |
   | Where the error code is | the `X-Amzn-Errortype` header, else `__type`, else `code` | `__type` only |

```text
@awsJson1_0 ─► AwsJson1_0 ─► AwsJsonProtocol   ─┬─► JsonCodec (timestamps per trait)
                                                └─► POST /, X-Amz-Target, x-amz-json-1.0

@rpcv2Json  ─► RpcV2Json  ─► RpcV2JsonProtocol ─┬─► JsonCodec (epoch timestamps)
                                                └─► POST /service/<S>/operation/<Op>

@rpcv2Cbor  ─► RpcV2Cbor  ─► RpcV2CborProtocol ─┬─► CborCodec (tag 1 timestamps)
                                                └─► POST /service/<S>/operation/<Op>

@restJson1  ─► RestJson1  ─► RestJson1Protocol ─┬─► JsonCodec (@jsonName, per trait)
                                                └─► @http method and URI, bindings
```

Each protocol trait becomes a `ProtocolInfo` case, then a protocol class with its own codec. The schema and the shape codec are the same in all of them; only the protocol class around the codec, and the settings it passes in, differ. `rpcv2Cbor` keeps `rpcv2Json`'s paths and headers (both are an `RpcV2Protocol`) and swaps in `CborCodec`.

**A service with several protocols.** A Smithy service may carry more than one protocol trait. Some AWS services list both `awsJson1_0` and `rpcv2Cbor`, and a client picks the first one it supports. The generator ([ScalaClientGenerator.scala](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala)) tries `awsJson1_0`, then `awsJson1_1`, `rpcv2Json`, `rpcv2Cbor` and `restJson1`. If none of them is present, it fails and lists the protocols it found. The choice is made once, at generation time, and written into the client.

**Does every service need one?** Only a service you want to generate a client or server for. Smithy itself doesn't require one:

| | Needs a protocol trait? |
|---|---|
| A valid Smithy model | No. A `service` without one validates fine. The protocol is an extra fact, not part of the service's definition. |
| Generating a client or server | Yes. Without one, the generator doesn't know how to build requests. Ours stops with `no supported protocol (supported: awsJson1_0, awsJson1_1, rpcv2Json; the service has: …)`, followed by an empty list. |
| Shapes used without a service | No. The Avro and JSON Schemas, the `ShapeCodec`s and events work on structures directly, and the format is chosen in code. |

Two more facts about where it goes:
- **On the service, never on an operation.** Every operation of a service uses that service's protocol. To expose the same operations over two protocols, list both traits on the service. Each client picks one, so one generated client still uses one protocol.
- **AWS services always declare one**, because the SDKs are generated from these models. SQS has `@awsJson1_0`, S3 has `@restXml` and DynamoDB has `@awsJson1_0`.

**Converting to OpenAPI.** The OpenAPI converter needs a protocol more than anything else does, and it accepts only one, `restJson1`. Checked in smithy-openapi 1.58.0: its only protocol provider is `AwsRestJson1Protocol`.

OpenAPI describes HTTP: paths, methods, query strings, headers, status codes and the body's media type. A Smithy operation alone has none of those. They come from the protocol, together with its binding traits (`@http`, `@httpQuery`, `@httpHeader`, `@httpLabel`). So the converter must know which protocol's rules to apply. Its error messages, from `OpenApiConverter`:

| Model | What happens |
|---|---|
| No protocol trait on the service | ``No Smithy protocol was configured and `X` does not define any protocols.`` |
| Several protocol traits, no `protocol` setting | ``No Smithy protocol was configured and `X` defines multiple protocols: …``. Pick one with `"protocol": "aws.protocols#restJson1"` in the `openapi` plugin settings. |
| A protocol without an OpenAPI provider, such as `awsJson1_0` or `rpcv2Json` | ``Unable to find an OpenAPI service provider for the `…` protocol`` |
| An operation the protocol can't express | ``The `…` operation is not supported by the `…` protocol …, and was omitted`` |

So SQS and DynamoDB (every call is `POST /` with an `X-Amz-Target` header) and Weather (`rpcv2Json`) can't be converted. A model meant for OpenAPI or API Gateway is written as `restJson1` with `@http` traits, like the [fintech payments service](fintech.md#7-one-model-several-protocols).

What *doesn't* need a protocol is the JSON Schema converter (`smithy-jsonschema`), which [EventSchemas](json-schema.md) uses. It converts shapes, not services, which is why our event schemas work for the Weather model.

**Formats no protocol uses.** Avro and the ZIO Blocks formats (MessagePack, YAML, Thrift…) aren't chosen by any protocol here. You pick them in your own code, for events, storage or interop:

```scala
new AvroSchemaCodec().serialize(w => OrderPlaced.codec.write(w, OrderPlaced.schema, event))
```

The shape codec is the same in every case; only the code that calls `serialize` differs. There's no Protobuf codec; the design is in [protobuf.md](protobuf.md). `ForyJsonCodec`, JSON on Apache Fory's engine, lives in its own module: see [A second JSON engine: Fory](#a-second-json-engine-fory).

### restJson1: HTTP bindings

awsJson and the rpcv2 protocols put the whole input in the body. restJson1 spreads it over the request, by the binding traits on the input's members, and the operation's `@http(method: "PUT", uri: "/things/{id}")` gives the method and the URI. The generator passes `@http` (and `@endpoint`) to `rt.Operation.of` as the operation's traits; the member traits are in the schemas already, because restJson1's `@protocolDefinition` lists them.

| Member trait | In the request | In the response |
|---|---|---|
| `@httpLabel` | its `{label}` in the path, percent-encoded; a greedy `{label+}` keeps its `/` | (body) |
| `@httpQuery("q")`, `@httpQueryParams` | `?q=…`; a list repeats the key; the params map never overrides a named `@httpQuery` | (body) |
| `@httpHeader("X-Foo")` | the header; a list joined by `, `, strings quoted when they hold `,` or `"` | the same, split back |
| `@httpPrefixHeaders("X-Meta-")` | one header per map entry; never overrides a named header | every header with the prefix |
| `@httpPayload` | the whole body: a blob or string as is, a structure, union or document as JSON | the same |
| `@httpResponseCode` | (body) | the status code |
| none | a member of the JSON body object | the same |

Timestamps follow `@timestampFormat`, defaulting to `http-date` in headers and `date-time` in labels and the query. The body is sent only when it has something to say: an object of the body members when the input has any (`{}` if none is set), the payload when there is one, and no body at all when the input has neither.

The shape codecs know none of this. `RestJson1Protocol` (an `HttpBindingProtocol`, which restXml would share) hands `operation.writeInput` a writer that routes each member's write call by its binding: a header member's `writeString` becomes a header, a body member's call is kept and replayed into `JsonCodec` once all of them are known. Reading is the reverse: the output's `readStruct` is offered each member from where it was bound. So the same generated codec serves every protocol.

### Protocol compliance tests

Smithy publishes compliance tests for each protocol, as `@httpRequestTests` and `@httpResponseTests` traits on the operations and errors of test services (`smithy-protocol-tests`, `smithy-aws-protocol-tests`). [ProtocolComplianceSpec](../../modules/protocol-tests/src/test/scala/protocoltests/ProtocolComplianceSpec.scala) loads those models, finds each client test case for restJson1, rpcv2Cbor, awsQuery, awsJson1_0 and awsJson1_1, and runs it against the generated client for the test service:
- **A request test** builds the input from the test's `params` (through the generated codec, with [NodeShapeReader](../../modules/protocol-tests/src/test/scala/protocoltests/NodeShapeReader.scala)), serializes it with the protocol, and checks the method, host, path, query, headers and body. JSON and CBOR bodies are compared as data, not bytes.
- **A response test** deserializes the test's response with the protocol and compares it with the output, or error, built from `params`.

| Protocol | Client test cases | Pass | Skipped, with the reason |
|---|---|---|---|
| `restJson1` | 244 (the 86 event-stream tests are a separate kind) | 240 | `@httpChecksumRequired`, `@requestCompression` (2), and a test that expects a fixed idempotency token |
| `rpcv2Cbor` | 72 | 72 | none |
| `awsQuery` | 77 | 74 | `@requestCompression` (2), and a test that expects a fixed idempotency token |
| `awsJson1_0` | 67 | 65 | `@requestCompression` (2) |
| `awsJson1_1` | 118 | 116 | `@requestCompression` (2) |

An operation the generated client lacks fails the run, so a test case can't be dropped silently. [OverHttpSpec](../../modules/protocol-tests/src/test/scala/protocoltests/OverHttpSpec.scala) then makes one call per protocol through the whole client (pipeline, SigV4, `java.net.http`) against a local server.

Running them showed things that weren't in this page or the generator before, now fixed:
- An `@input` structure's members are client-optional in Smithy, so a member with a `@default` is `Option` in the generated input, and an unset one isn't sent: the service applies its own default. Elsewhere, defaults are still Scala default values. Required members stay required.
- `@default` values for timestamps, non-empty blobs and documents are generated.
- A member that is both `@required` and `@default` gets the Scala default too. It used to be a plain required parameter, so when a response left it out, error correction filled in `""`, `false` or `0` instead of the model's default (found by the awsJson1_0 test `AwsJson10ClientErrorCorrectsWithDefaultValuesWhenServerFailsToSerializeRequiredValues`).
- `http-date` timestamps are written with two-digit days (`Mon, 02 Dec 2019 ...`); `RFC_1123_DATE_TIME`, used before, writes `2 Dec`.
- An error body that isn't in the protocol's format (a proxy's HTML `502`) is an error with the status code, which the retry loop sees, not a `SerializationException`.

### Why reads exist

A read usually doesn't turn your own value back into itself. It builds a value from bytes that someone else wrote. A client does both directions, on different shapes:

```text
your code ── SendMessageRequest(...) ──write──► bytes ──► SQS
your code ◄── SendMessageResult(...) ◄──read─── bytes ◄── SQS
```

The response arrives as bytes such as `{"MessageId":"5fea…","MD5OfMessageBody":"…"}`. Without a read step you would have:
- a JSON tree or a `Map[String, Any]`, where you look fields up by string and cast them;
- typos (`"MessageID"`) that compile and then fail at run time;
- your own decoding of epoch seconds into `Instant`, base64 into `Blob`, and `@jsonName` back to the member name;
- no check that a `@required` member is actually there.

The read does all of that once, using the schema, and gives you `result.messageId: Option[String]`. From there the compiler checks every use.

The same applies outside clients:
- **A server** reads each request into its input case class.
- **An event consumer** reads Kafka or Avro bytes into the event type.
- **A cache or database** reads stored bytes back. This is the one case where you get back a value you wrote yourself.

### One value, end to end

Our runtime `Schema` is the source description, Hearth writes the code that connects it to the Scala classes, and an Avro schema or JSON Schema is a format-specific description derived from it. Here's one value going through all of them:

```scala
GetForecastOutput(next = Some("t"), `type` = Kind.Rain(3))
```

**1. Our `Schema`: the shape as plain data.** The generator copies the part of the Smithy model the runtime needs into each type's companion:

```scala
object GetForecastOutput {
  lazy val schema: rt.Schema = rt.Schema.aggregate(rt.ShapeId("example.weather", "GetForecastOutput"), rt.ShapeType.Structure, ...)(
    rt.MemberDef("days", () => Days.schema),
    rt.MemberDef("next", () => rt.Prelude.String),
    rt.MemberDef("type", () => Kind.schema, rt.Traits("smithy.api#required" -> ""))
  )
  given codec: rt.SchemaCodec[GetForecastOutput] = smithy.scala.hearth.HearthCodec.derived[GetForecastOutput](schema)
}
// Kind.schema: a Union with members sunny (0, Unit) and rain (1, Integer)
```

It says the shape has members `days`, `next` and `type`, in that order, with their types and a few traits. It contains no code: it can't read `value.next` or build a `GetForecastOutput`. It's the Smithy model, carried into the runtime.

**2. Hearth: the code that connects the schema to the Scala class.** `HearthCodec.derived` is a macro. At compile time it looks at the case class, pairs each field with its member schema, and writes code that does roughly this:

```scala
w.writeStruct(schema) { s =>
  value.days.foreach(d => writeDays(s, schema.members(0), d))   // None: nothing written
  value.next.foreach(n => s.writeString(schema.members(1), n))  // "member next is the string t"
  value.`type` match {                                          // Scala case → Smithy union member
    case Kind.Rain(x) => s.writeStruct(schema.members(2)) { u => u.writeInteger(Kind.schema.members(1), x) }
    ...
  }
}
```

So Hearth knows the Scala side: field getters, the constructor, `Option`, defaults, which enum case is which union member. It knows no format. Its output is a series of calls like "write this member with this value", each carrying the member's schema. Reading is the same in reverse: the reader says "here's member `next`", and the generated code puts it in the constructor.

**3. The format codec: uses the schema to decide the bytes.** The format codec receives those calls and reads the member schema to decide how each value looks.

JSON (`JsonCodec`) uses the member's *name* (or `@jsonName`):

```json
{"next":"t","type":{"rain":3}}
```

Avro (`AvroSchemaCodec`) ignores names and uses each member's *position* and the union's branch index:

```text
00        days: null branch (absent)
02        next: present
02 74     "t" (length 1, then the byte 't')
02        type: present
02        union branch 1 = rain
06        3
```

Seven bytes, because the reader already knows the layout: days, then next, then type.

**4. Avro schema and JSON Schema: descriptions for other tools.** The Avro reader can only decode those 7 bytes if it has the layout. That's what an Avro schema is, and `AvroSchemas.of` builds one from our `Schema` (shortened):

```json
{ "type": "record", "name": "GetForecastOutput", "namespace": "example.weather",
  "fields": [
    { "name": "days", "type": ["null", {"type": "array", ...}], "default": null },
    { "name": "next", "type": ["null", "string"], "default": null },
    { "name": "type", "type": ["null", { "type": "record", "name": "Kind",
        "fields": [{ "name": "member", "type": [ {"name": "Kind_sunny", ...}, {"name": "Kind_rain", "fields": [{"name": "value", "type": "int"}]} ] }] }],
      "default": null } ] }
```

Our codec doesn't need this file to write or read, because it reads our `Schema` directly. It exists for other Avro tools, such as a schema registry, Kafka consumers or Spark, so they can read the same bytes.

A JSON Schema would play the same role for the JSON output: a description others use to validate or document `{"next":"t","type":{"rain":3}}`. This repo doesn't generate one. It could be derived the same way:
- from the runtime `Schema`, like `AvroSchemas.of`;
- or straight from the Smithy model with Smithy's own JSON Schema and OpenAPI converters.

Who knows what:

| Piece | Knows | Doesn't know | When |
|---|---|---|---|
| Smithy model | Everything: shapes, traits, operations | Scala, bytes | Build time |
| Our `Schema` | Member names, order, types, a few traits | How to get or build Scala values; any format | Runtime data |
| Hearth codec | The Scala class: getters, constructor, `Option`, enum cases | Any format | Generated at compile time, runs at runtime |
| Format codec (`JsonCodec`, `AvroSchemaCodec`) | One format's rules | The Scala class | Runtime |
| Avro schema, JSON Schema | One format's layout, for other tools | Scala | Derived from our `Schema` or from the model |

### Three AWS examples

The same four parts, on real SQS and DynamoDB shapes. The JSON is what the awsJson1_0 codec writes, as SQS and DynamoDB expect, and the Avro bytes come from `AvroSchemaCodec`.

Keep one picture in mind for each:
- the **model** says what exists;
- the **schema** is the runtime copy of that;
- **Hearth** links the schema to the Scala class;
- the **format codec** turns it into bytes.

#### SQS `SendMessage`: names, required vs optional, nested structures

**Model** ([sqs.json](../../aws-models/sqs/sqs.json), documentation removed):

```json
"com.amazonaws.sqs#SendMessage": {
  "type": "operation",
  "input":  { "target": "com.amazonaws.sqs#SendMessageRequest" },
  "output": { "target": "com.amazonaws.sqs#SendMessageResult" },
  "errors": [ InvalidAddress, InvalidMessageContents, InvalidSecurity, KmsAccessDenied, KmsDisabled,
              KmsInvalidKeyUsage, KmsInvalidState, KmsNotFound, KmsOptInRequired, KmsThrottled,
              QueueDoesNotExist, RequestThrottled, UnsupportedOperation ]
},
"com.amazonaws.sqs#SendMessageRequest": {
  "type": "structure",
  "members": {
    "QueueUrl":                { "target": "com.amazonaws.sqs#String", "traits": { "smithy.api#required": {} } },
    "MessageBody":             { "target": "com.amazonaws.sqs#String", "traits": { "smithy.api#required": {} } },
    "DelaySeconds":            { "target": "com.amazonaws.sqs#NullableInteger" },
    "MessageAttributes":       { "target": "com.amazonaws.sqs#MessageBodyAttributeMap",
                                 "traits": { "smithy.api#xmlFlattened": {}, "smithy.api#xmlName": "MessageAttribute" } },
    "MessageSystemAttributes": { "target": "com.amazonaws.sqs#MessageBodySystemAttributeMap",
                                 "traits": { "smithy.api#xmlFlattened": {}, "smithy.api#xmlName": "MessageSystemAttribute" } },
    "MessageDeduplicationId":  { "target": "com.amazonaws.sqs#String" },
    "MessageGroupId":          { "target": "com.amazonaws.sqs#String" }
  },
  "traits": { "smithy.api#input": {} }
},
"com.amazonaws.sqs#MessageBodyAttributeMap": {
  "type": "map",
  "key":   { "target": "com.amazonaws.sqs#String",                "traits": { "smithy.api#xmlName": "Name" } },
  "value": { "target": "com.amazonaws.sqs#MessageAttributeValue", "traits": { "smithy.api#xmlName": "Value" } }
},
"com.amazonaws.sqs#MessageAttributeValue": {
  "type": "structure",
  "members": {
    "StringValue":      { "target": "com.amazonaws.sqs#String" },
    "BinaryValue":      { "target": "com.amazonaws.sqs#Binary" },
    "StringListValues": { "target": "com.amazonaws.sqs#StringList", "traits": { "smithy.api#xmlFlattened": {}, "smithy.api#xmlName": "StringListValue" } },
    "BinaryListValues": { "target": "com.amazonaws.sqs#BinaryList", "traits": { "smithy.api#xmlFlattened": {}, "smithy.api#xmlName": "BinaryListValue" } },
    "DataType":         { "target": "com.amazonaws.sqs#String", "traits": { "smithy.api#required": {} } }
  }
}
```

`members` is an object keyed by member name, not an array, because member names are unique within a shape. Smithy's loader keeps the keys in file order, and the generator lays out fields and `MemberDef`s in that order. JSON doesn't care about that order, but `AvroSchemaCodec`, which writes by position, does.

**What the generator writes**: one file per shape. The `rt` prefix is `import smithy.scala.{runtime as rt}`.

[SendMessageRequest.scala](../../examples/aws/sqs/src/main/scala/example/sqs/SendMessageRequest.scala): a structure, so it gets a case class, a schema and a Hearth codec.

```scala
// Generated by smithy.scala.codegen from com.amazonaws.sqs#AmazonSQS. Do not edit.
package example.sqs

import smithy.scala.{runtime as rt}

final case class SendMessageRequest(
    queueUrl: java.lang.String,
    messageBody: java.lang.String,
    delaySeconds: scala.Option[scala.Int] = scala.None,
    messageAttributes: scala.Option[MessageBodyAttributeMap] = scala.None,
    messageSystemAttributes: scala.Option[MessageBodySystemAttributeMap] = scala.None,
    messageDeduplicationId: scala.Option[java.lang.String] = scala.None,
    messageGroupId: scala.Option[java.lang.String] = scala.None
) derives CanEqual

object SendMessageRequest {
  lazy val schema: rt.Schema = rt.Schema.aggregate(rt.ShapeId("com.amazonaws.sqs", "SendMessageRequest"), rt.ShapeType.Structure, rt.Traits.empty)(
    rt.MemberDef("QueueUrl", () => rt.Prelude.String, rt.Traits("smithy.api#required" -> "")),
    rt.MemberDef("MessageBody", () => rt.Prelude.String, rt.Traits("smithy.api#required" -> "")),
    rt.MemberDef("DelaySeconds", () => rt.Prelude.Integer, rt.Traits.empty),
    rt.MemberDef("MessageAttributes", () => MessageBodyAttributeMap.schema, rt.Traits.empty),
    rt.MemberDef("MessageSystemAttributes", () => MessageBodySystemAttributeMap.schema, rt.Traits.empty),
    rt.MemberDef("MessageDeduplicationId", () => rt.Prelude.String, rt.Traits.empty),
    rt.MemberDef("MessageGroupId", () => rt.Prelude.String, rt.Traits.empty)
  )

  given codec: rt.SchemaCodec[SendMessageRequest] = smithy.scala.hearth.HearthCodec.derived[SendMessageRequest](schema)
}
```

[MessageBodyAttributeMap.scala](../../examples/aws/sqs/src/main/scala/example/sqs/MessageBodyAttributeMap.scala): a map, so it gets a type alias and a schema with `key` and `value` members. It has no codec of its own: the runtime's generic `Map` codec reads the value schema from the member.

```scala
type MessageBodyAttributeMap = scala.collection.immutable.Map[java.lang.String, MessageAttributeValue]

object MessageBodyAttributeMap {
  lazy val schema: rt.Schema = rt.Schema.aggregate(rt.ShapeId("com.amazonaws.sqs", "MessageBodyAttributeMap"), rt.ShapeType.Map, rt.Traits.empty)(
    rt.MemberDef("key", () => rt.Prelude.String, rt.Traits.empty),
    rt.MemberDef("value", () => MessageAttributeValue.schema, rt.Traits.empty)
  )
}
```

[MessageAttributeValue.scala](../../examples/aws/sqs/src/main/scala/example/sqs/MessageAttributeValue.scala): a structure again. Its one required member, `dataType`, comes last in the model, so it's the last constructor parameter.

```scala
/** The user-specified message attribute value. */
final case class MessageAttributeValue(
    stringValue: scala.Option[java.lang.String] = scala.None,
    binaryValue: scala.Option[rt.Blob] = scala.None,
    stringListValues: scala.Option[StringList] = scala.None,
    binaryListValues: scala.Option[BinaryList] = scala.None,
    dataType: java.lang.String
) derives CanEqual

object MessageAttributeValue {
  lazy val schema: rt.Schema = rt.Schema.aggregate(rt.ShapeId("com.amazonaws.sqs", "MessageAttributeValue"), rt.ShapeType.Structure, rt.Traits.empty)(
    rt.MemberDef("StringValue", () => rt.Prelude.String, rt.Traits.empty),
    rt.MemberDef("BinaryValue", () => rt.Prelude.Blob, rt.Traits.empty),
    rt.MemberDef("StringListValues", () => StringList.schema, rt.Traits.empty),
    rt.MemberDef("BinaryListValues", () => BinaryList.schema, rt.Traits.empty),
    rt.MemberDef("DataType", () => rt.Prelude.String, rt.Traits("smithy.api#required" -> ""))
  )

  given codec: rt.SchemaCodec[MessageAttributeValue] = smithy.scala.hearth.HearthCodec.derived[MessageAttributeValue](schema)
}
```

[StringList.scala](../../examples/aws/sqs/src/main/scala/example/sqs/StringList.scala) and [BinaryList.scala](../../examples/aws/sqs/src/main/scala/example/sqs/BinaryList.scala): lists, so each gets a type alias and a schema with one `member`.

```scala
type StringList = scala.collection.immutable.List[java.lang.String]
object StringList {
  lazy val schema: rt.Schema = rt.Schema.aggregate(rt.ShapeId("com.amazonaws.sqs", "StringList"), rt.ShapeType.List, rt.Traits.empty)(
    rt.MemberDef("member", () => rt.Prelude.String, rt.Traits.empty)
  )
}

type BinaryList = scala.collection.immutable.List[rt.Blob]
object BinaryList {
  lazy val schema: rt.Schema = rt.Schema.aggregate(rt.ShapeId("com.amazonaws.sqs", "BinaryList"), rt.ShapeType.List, rt.Traits.empty)(
    rt.MemberDef("member", () => rt.Prelude.Blob, rt.Traits.empty)
  )
}
```

[MessageBodySystemAttributeMap.scala](../../examples/aws/sqs/src/main/scala/example/sqs/MessageBodySystemAttributeMap.scala): a map whose key is an **enum**.

```scala
type MessageBodySystemAttributeMap = scala.collection.immutable.Map[java.lang.String, MessageSystemAttributeValue]

object MessageBodySystemAttributeMap {
  lazy val schema: rt.Schema = rt.Schema.aggregate(rt.ShapeId("com.amazonaws.sqs", "MessageBodySystemAttributeMap"), rt.ShapeType.Map, rt.Traits.empty)(
    rt.MemberDef("key", () => MessageSystemAttributeNameForSends.schema, rt.Traits.empty),
    rt.MemberDef("value", () => MessageSystemAttributeValue.schema, rt.Traits.empty)
  )
}
```

[MessageSystemAttributeNameForSends.scala](../../examples/aws/sqs/src/main/scala/example/sqs/MessageSystemAttributeNameForSends.scala): an enum, which is open. It gets a simple schema, a codec that maps strings in and out, and `UnknownValue` for values added later.

```scala
enum MessageSystemAttributeNameForSends(val value: java.lang.String) derives CanEqual {
  case AWSTraceHeader extends MessageSystemAttributeNameForSends("AWSTraceHeader")

  /** A value this client doesn't know (added to the model later). */
  case UnknownValue(raw: java.lang.String) extends MessageSystemAttributeNameForSends(raw)
}

object MessageSystemAttributeNameForSends {
  lazy val schema: rt.Schema = rt.Schema.simple(rt.ShapeId("com.amazonaws.sqs", "MessageSystemAttributeNameForSends"), rt.ShapeType.Enum)

  /** The known values, found from the enum's Mirror at compile time. */
  lazy val knownValues: scala.collection.immutable.List[MessageSystemAttributeNameForSends] = smithy.scala.hearth.HearthCodec.enumValues[MessageSystemAttributeNameForSends]

  def fromValue(value: java.lang.String): MessageSystemAttributeNameForSends = knownValues.find(_.value == value).getOrElse(UnknownValue(value))

  given codec: rt.ShapeCodec[MessageSystemAttributeNameForSends] = rt.ShapeCodec.stringEnum(fromValue, _.value)
}
```

[MessageSystemAttributeValue.scala](../../examples/aws/sqs/src/main/scala/example/sqs/MessageSystemAttributeValue.scala) has the same five members as `MessageAttributeValue`, under its own name and shape id.

**How the client uses them** ([SQSClient.scala](../../examples/aws/sqs/src/main/scala/example/sqs/SQSClient.scala)):

```scala
trait SQSClient {
  def sendMessage(input: SendMessageRequest): SendMessageResult
  ...
}

object Operations {
  lazy val SendMessage: rt.Operation[SendMessageRequest, SendMessageResult] =
    rt.Operation.of[SendMessageRequest, SendMessageResult](
      rt.ShapeId("com.amazonaws.sqs", "SendMessage"),
      rt.TypeRegistry.of[InvalidAddress *: InvalidMessageContents *: InvalidSecurity *: KmsAccessDenied *: KmsDisabled *:
                         KmsInvalidKeyUsage *: KmsInvalidState *: KmsNotFound *: KmsOptInRequired *: KmsThrottled *:
                         QueueDoesNotExist *: RequestThrottled *: UnsupportedOperation *: EmptyTuple],
      List("aws.auth#sigv4"))
}

def sendMessage(input: SendMessageRequest): SendMessageResult = pipeline.invoke(Operations.SendMessage, input)
```

`Operation.of` finds the `given codec` for `SendMessageRequest` and `SendMessageResult`. When you call `sendMessage`:
1. The awsJson protocol calls `SendMessageRequest.codec.write`, which is the Hearth code.
2. That code walks the case class and calls `JsonCodec` once per member, passing its schema.
3. `JsonCodec` writes `"QueueUrl":…`, and so on, recursing into the map and `MessageAttributeValue`.
4. The request is signed with SigV4 and sent.
5. The response comes back the same way in reverse. An error is matched against the `TypeRegistry`.

**Where each model detail ends up:**

| In the model | In the generated code |
|---|---|
| Member names (`QueueUrl`) | The schema (`MemberDef("QueueUrl", …)`); the Scala field is `queueUrl` |
| `@required` | A plain field (not `Option`), and a `"smithy.api#required"` trait in the schema |
| No `@required` | `Option[…] = None` |
| `@xmlFlattened`, `@xmlName` | Dropped. Only the XML protocols read them (see [Which traits the generator keeps](#which-traits-the-generator-keeps)). |
| `@input` on `SendMessageRequest` | Ignored. Smithy's `CLIENT` nullability mode would make every member optional here; this generator keeps `@required` members required (see [Optional members, and `NullableIndex`](#optional-members-and-nullableindex)). |
| `NullableInteger`, `Binary` | `Prelude.Integer` / `Int`, `Prelude.Blob` / `rt.Blob` |
| Map and list shapes | A type alias plus a schema; the runtime's generic codecs handle them |
| Enum shapes | A Scala `enum` with `UnknownValue`, and a string codec |
| The operation's errors | A `TypeRegistry` built at compile time |

The class and the schema carry different names. The Scala field is `queueUrl`, the member is `QueueUrl`. The schema holds the name that goes on the wire.

The generator also dropped traits the runtime never reads. `@xmlFlattened` and `@xmlName` are only used by the XML protocols, so they aren't in the schema.

**Hearth** pairs field 0 (`queueUrl`) with member 0 (`QueueUrl`), field 1 with member 1, and so on. It writes code that calls `writeString(member 0, value.queueUrl)`, skips `delaySeconds` when it's `None`, and calls the nested `MessageAttributeValue` codec for each map entry.

**JSON codec**: takes the name from each member schema:

```json
{"QueueUrl":"http://localhost:4566/000000000000/orders","MessageBody":"hello","DelaySeconds":5,
 "MessageAttributes":{"trace":{"StringValue":"abc","DataType":"String"}}}
```

**Avro codec**: the same calls, but it uses each member's position instead of its name. The result is 80 bytes with no field names in them; 41 of those bytes are the queue URL.

#### DynamoDB `PutItem`: a union, and recursion

**Model**: `AttributeValue` is a **union**. Exactly one member is set: `S`, `N`, `B`, `SS`, `NS`, `BS`, `M`, `L`, `NULL` or `BOOL`. `M` and `L` contain `AttributeValue`s again, so the type is recursive.

**What the generator writes**: a Scala `enum`, one case per member, plus a case for members added later:

```scala
enum AttributeValue {
  case S(value: String)
  case N(value: String)
  ...
  case M(value: Map[String, AttributeValue])   // recursive
  case L(value: List[AttributeValue])          // recursive
  ...
  case UnknownMember(name: String)
}
```

**Hearth** generates a `match`. `AttributeValue.L(xs)` becomes "write the union, member 7 (`L`), as a list", and each element goes back into the same codec, which is how recursion works.

**JSON codec**: a union is an object with exactly one key, the member's name:

```json
{"TableName":"orders","Item":{"id":{"S":"o-1"},"qty":{"N":"2"},"tags":{"L":[{"S":"new"}]}}}
```

**Avro codec**: 48 bytes. A union is written as its member's **index** (`S` = 0, `N` = 1, `L` = 7) followed by the value:

```text
02 0c "orders"            TableName: present, then the 6-byte string
02 06                     Item: present, a map of 3 entries
04 "id"  00 06 "o-1"      key "id"; branch 0 (S); the string "o-1"
06 "qty" 02 02 "2"        key "qty"; branch 1 (N); the string "2"
08 "tags" 0e 02 00 06 "new" 00
                          key "tags"; branch 7 (L); a list of 1: branch 0 (S), "new"; end of list
00                        end of map
00 × 9                    the 9 optional members of PutItemInput that weren't set: null
```

The JSON and Avro outputs come from the same Hearth calls. Only the format codec differs: JSON writes `"S"` where Avro writes `00`.

#### DynamoDB `DescribeTable`: reading a response

The response from DynamoDB, including a field this client doesn't know about:

```json
{"Table":{"TableName":"orders","TableStatus":"ACTIVE","CreationDateTime":1795771800.25,"ItemCount":42,"BrandNewField":true}}
```

**JSON codec (reader)** walks the object. For each key it looks the member up in the schema:
- `TableName`: a string member, so it's passed on as a string.
- `CreationDateTime`: the schema says `Timestamp`, so the number is read as epoch seconds and becomes an `Instant`. That decision belongs to the format codec: awsJson uses epoch seconds.
- `BrandNewField`: no such member in the schema, so it's skipped. Old clients keep working when AWS adds fields.

**Hearth (reading side)** collects the values it's handed into local variables, fills the missing members with `None` or their defaults, and calls the constructor:

```scala
DescribeTableOutput(Some(TableDescription(tableName = Some("orders"), tableStatus = Some(ACTIVE),
  creationDateTime = Some(2026-11-27T09:30:00.250Z), itemCount = Some(42), /* rest */ None ...)))
```

If AWS later sends a status this client has never seen:

```json
{"Table":{"TableName":"orders","TableStatus":"SOME_NEW_STATUS"}}
```

you get `tableStatus = Some(TableStatus.UnknownValue("SOME_NEW_STATUS"))` instead of an error. Smithy enums are open, and the generated enum and its codec are built for that.

#### What each example shows

| | Schema provides | Hearth provides | Format codec provides |
|---|---|---|---|
| SQS `SendMessage` | Wire names (`QueueUrl`), member order, `@required` | Field ↔ member pairing, `Option` handling | `"QueueUrl":` in JSON, a position in Avro |
| DynamoDB `PutItem` | `shapeType = Union`, member index of `L` | `match` from enum case to member, recursion | `{"L":[…]}` in JSON, `0e` in Avro |
| DynamoDB `DescribeTable` | `Timestamp`, which keys are members | Constructor call, `None` for missing, `UnknownValue` | Epoch seconds → `Instant`, skipping unknown keys |

**In one sentence:**
- the **schema** says what the AWS shape looks like;
- **Hearth** knows how to take apart and build *your Scala class* for that shape;
- the **format codec** decides how it looks in *one format*.

Swapping JSON for Avro changes only the last part. Changing the model regenerates the first two.

### Other formats through ZIO Blocks

[ZIO Blocks](https://github.com/zio/zio-blocks) has a codec for many formats. Its codecs work from a ZIO Blocks `Schema[A]`, which our generated types don't have. They also have a codec for its `DynamicValue`, a generic tree of records, variants, sequences, maps and primitives. The bridge in [codecs/](../../modules/codecs) uses that codec:

```scala
// the generated shape codec, unchanged, writes into a DynamicValueWriter:
val value: DynamicValue = codec.toDynamicValue(w => c.write(w, c.schema, table))
// Record(TableName -> "orders", CreationDateTime -> "2026-11-27T09:30:00.250Z", ...)
// then the ZIO Blocks format writes the bytes:
ZSchema[DynamicValue].derive(MessagePackFormat).encode(value)
```

Reading runs the other way: the format decodes a `DynamicValue`, and a `DynamicValueReader` feeds it to the generated codec as `ShapeReader` calls. Nothing in the generator or the derivations changes. A new format is about ten lines in [ZioBlocksCodecs.scala](../../modules/codecs/zio-blocks/src/main/scala/smithy/scala/runtime/codecs/ZioBlocksCodecs.scala).

| Codec | Media type | Module | State on ZIO Blocks 0.0.56 |
|---|---|---|---|
| `ZioBlocksJsonCodec` | `application/json` | `zio-blocks-schema` (JSON is built in) | Round-trips. Plain JSON from ZIO Blocks' writer: no `@jsonName`, no `@timestampFormat`, no `"NaN"` strings. |
| `MessagePackCodec` | `application/msgpack` | `zio-blocks-schema-messagepack` | Round-trips. |
| `AvroCodec` | `application/avro` | `zio-blocks-schema-avro` | Round-trips. The bytes follow ZIO Blocks' fixed Avro schema for `DynamicValue`, not a schema made from the Smithy shape: see [`AvroSchemaCodec`](#avro-for-the-shape-avroschemacodec) for that. |
| `YamlCodec` | `application/yaml` | `zio-blocks-schema-yaml` | Round-trips. Its reader ignores quotes and re-types every scalar, so the string `"007"` is written quoted but comes back as `"7"`. |
| `ThriftCodec` | `application/thrift` | `zio-blocks-schema-thrift` | Writes only. ZIO Blocks can't decode a `DynamicValue` from Thrift without a schema. |

These are left out:

- **XML:** ZIO Blocks' XML codec writes a `DynamicValue` but can't read one. Its element names wouldn't follow `@xmlName`, `@xmlFlattened` or `@xmlAttribute` anyway. Smithy's `restXml` needs the `XmlCodec` placeholder, implemented against those traits.
- **BSON:** its `DynamicValue` codec is "not yet implemented" in 0.0.56.
- **CSV:** it doesn't support `DynamicValue` at all.
- **Protobuf:** ZIO Blocks has no Protobuf module, and this repo has no Protobuf codec.

The mapping is in [DynamicValueBridge.scala](../../modules/codecs/zio-blocks/src/main/scala/smithy/scala/runtime/codecs/DynamicValueBridge.scala):
- Structures become `Record`s keyed by member name.
- Unions become `Variant`s.
- Maps become `Map`s with string keys.
- Blobs become base64 strings, because `DynamicValue` has no bytes.
- Timestamps become ISO-8601 strings. `PrimitiveValue.Instant` comes back from YAML as the text `Instant(...)`.

The reader is lenient because formats don't keep everything:
- MessagePack writes a variant as `{_case, _value}` and reads every integer back as `Long`.
- YAML reads a variant back as a one-entry record.

None of these codecs is used by a Smithy protocol. `ZioBlocksJsonCodec` writes JSON too, but the protocols stay on `JsonCodec`, because Smithy's JSON rules (`@jsonName`, `@timestampFormat`, `"NaN"` as a string) aren't ZIO Blocks' rules.

### Avro for the shape: `AvroSchemaCodec`

Avro bytes don't describe themselves, even less than Protobuf. Fields have no names and no numbers; they are written one after another in schema order, and a reader always needs the writer's schema. `AvroCodec` round-trips only because ZIO Blocks always uses the same schema, the one for its generic `DynamicValue` tree, so every message spells out its field names and node kinds. Other Avro tools (a schema registry, Kafka consumers, Spark, Avro files) see that generic tree, not a `TableDescription`.

[AvroSchemaCodec.scala](../../modules/codecs/avro/src/main/scala/smithy/scala/runtime/codecs/AvroSchemaCodec.scala) writes Avro for the shape itself, with Apache Avro 1.12's `BinaryEncoder` and `BinaryDecoder` and no bridge. `AvroSchemas.of(schema)` derives the Avro schema from our runtime `Schema`, so the generator doesn't change:

| Smithy | Avro |
|---|---|
| structure | `record` named after the shape; every field `["null", T]` with default `null` |
| union | `record` with one field `member`: a union of `<Union>_<member>` records with one field `value` |
| list, map | `array`, `map` (`["null", T]` items when `@sparse`) |
| byte, short, integer, intEnum | `int` |
| long, float, double, boolean | the same names |
| string, enum | `string`. Smithy enums are open, and an Avro `enum` would reject a new value. |
| bigInteger, bigDecimal | `string`. Avro's `decimal` needs a fixed scale, and Smithy has none. |
| blob | `bytes` |
| timestamp | `long`, logical type `timestamp-micros` |
| document | `string` holding JSON |

Three of those choices need explaining:
- **Every member is nullable,** even `@required` ones. The writer never has to invent a value, and a schema with an added member can still read old data.
- **Unions are wrapped in a record** because Avro unions have no name. A recursive union like DynamoDB's `AttributeValue` (`M` holds a map of `AttributeValue`) needs a name to refer back to.
- **Writing streams, with no intermediate tree.** Avro has no tags, so the writer fills in a `null` branch for every member the shape codec skips. That only works because both derivations write members in member order; the writer fails if they don't. Reading is the same in reverse: the shape codec must read every member it's handed.

Writer and reader must use the same schema, which means the same model version. Reading data written with an older schema would need Avro's schema resolution (`ResolvingDecoder` with the writer's schema), and this codec doesn't do that. To hand the schema to other tools, print it: `AvroSchemas.of(TableDescription.schema).toString(true)` gives the `.avsc` JSON.

Encoded sizes in bytes, from `bench/runMain smithy.scala.bench.Sizes`:

| Format | Small (`GetForecastOutput`) | Large (`Put`, 50 attributes) |
|---|---|---|
| **Avro, shape schema (`AvroSchemaCodec`)** | **68** | **1203** |
| Avro, ZIO Blocks `DynamicValue` (`AvroCodec`) | 174 | 1938 |
| Jackson JSON | 152 | 2259 |
| ZIO Blocks JSON | 188 | 2259 |
| MessagePack | 161 | 2994 |
| Thrift | 156 | 2221 |
| YAML | 184 | 2741 |

ZIO Blocks JSON is 36 bytes larger than Jackson on the small payload. Its three timestamps are ISO strings (`"2026-11-28T00:00:00Z"`), where Jackson writes epoch seconds (`1795737600`). On `Put`, which has no timestamps, the two are the same size.

### A second JSON engine: Fory

[`ForyJsonCodec`](../../modules/codecs/fory/src/main/scala/smithy/scala/runtime/codecs/ForyJsonCodec.scala) writes and reads Smithy JSON with Apache Fory's JSON library (`org.apache.fory:fory-json`) instead of Jackson: the same format and rules as `JsonCodec`, with a different engine. It's in its own module, `modules/codecs/fory`, so the runtime doesn't depend on Fory. [Smithy and Apache Fory](fory.md) sets this beside the other ways Fory could be used here, including a protocol with Fory's binary on the wire.

fory-json converts between JVM objects and JSON, and the JSON is itself the bytes. It works at three levels:

| Level | API | What you give it | What it does |
|---|---|---|---|
| **Data binding**, like Jackson's `ObjectMapper` | `toJson(obj)`, `toJsonBytes(obj)`, `fromJson(bytes, classOf[T])` | an object and its class | finds or generates a codec for the class, walks its fields, and writes or reads the JSON. `fory-json-scala` adds codecs for case classes, `Option`, Scala collections and so on. |
| **Streaming** | `writeUtf8(Utf8JsonWriter => …)`, `readUtf8(bytes, …, Utf8JsonReader => …)` | your own calls: `writeObjectStart`, `writeFieldName("city")`, `writeString("Oslo")`… | turns each call into bytes, or the bytes into tokens you read one at a time. It knows JSON syntax but nothing about your types. |
| **Streams of documents** | `newNdjsonStreamDecoder`, `newArrayStreamDecoder` | a large JSON array or newline-delimited JSON | decodes the elements one by one instead of loading everything at once |

`ForyJsonCodec` uses the streaming level. Shape codecs already know the types, from the Smithy schemas, so they need a JSON engine that only does the syntax: escaping strings, formatting numbers, base64, finding tokens. That's exactly what `JsonCodec` uses Jackson's generator and parser for:

```text
GetForecastOutput(city = "Oslo", high = 4)
   │  shape codec (from the Smithy schema): which members, in what order, with which JSON rules
   ▼
writeStruct, writeString("city", "Oslo"), writeInteger("high", 4)      ← ShapeWriter calls
   │  format codec: JsonCodec on Jackson, or ForyJsonCodec on fory-json
   ▼
{"city":"Oslo","high":4}                                               ← UTF-8 bytes
```

#### Using it, and how it's tested

The JSON protocols take their engine as a parameter, a `JsonEngine` (protocol settings to codec), with Jackson as the default:

```scala
import smithy.scala.runtime.codecs.ForyJsonCodec

import smithy.scala.runtime.ClientConfig
import smithy.scala.runtime.protocols.JsonProtocols

val config = ClientConfig(protocols = JsonProtocols.registry(ForyJsonCodec.engine))
val client = WeatherClient(config)
```

Custom providers implement the parameterless `ProtocolProvider.factories`. JSON providers extend `JsonProtocolProvider` and implement `factories(json)`. Recompile existing providers after migrating.

Two things differ from `JsonCodec` inside:
- **No current token.** Jackson's parser always sits on a token; fory-json's reader sits *before* the next value. So `isNull` and the type checks peek at the next character, and a value a callback didn't read (an unknown member, or a null only checked with `isNull`) is skipped with `skipValue` afterwards.
- **Commas are explicit.** fory-json writes a comma only on `writeComma(index)`, so the writers keep a count per open object or array.

`readTree`, which protocols use to find an error's code before they know its shape, stays on Jackson: it returns Jackson's `JsonNode`.

The tests, in [modules/codecs/fory](../../modules/codecs/fory/src/test/scala/smithy/scala/runtime/codecs):
- **One suite, both engines:** `JsonEngineSuite` runs the same 16 cases against Jackson and fory-json (skipping, whitespace, empty containers, wrong types, overflow, invalid JSON, documents, timestamps, blobs, non-finite numbers), so any difference fails.
- **Byte for byte:** `ForyVsJacksonSpec` writes a shape with every Smithy type (escapes, non-ASCII, extremes, all three timestamp formats, sparse lists, nested maps) with both engines, under both protocol settings. The bytes are identical, and each engine reads the other's output, and a pretty-printed copy, into the same values.
- **Smithy's compliance suite:** `ProtocolComplianceSpec` runs the restJson1 cases a second time with `ForyJsonCodec.engine`. All 240 pass; the 4 skipped are the same features skipped for Jackson (`@httpChecksumRequired`, `@requestCompression`).

Writing the shared suite showed that `JsonCodec` accepted content after the value (`{"Name":"x"} trailing` read as `x`). fory-json refuses it, and `JsonCodec` now does too.

A short JMH run (`bench/Jmh/run -i 5 -wi 3 -r 1 -w 1 -f 1 -p format=jackson,fory-json`), in µs per operation, lower is better:

| Benchmark | Jackson | fory-json |
|---|---|---|
| `GetForecastOutput` read | 0.618 | 0.527 |
| `GetForecastOutput` write | 0.497 | 0.282 |
| `Put` (50 attributes) read | 12.647 | 10.089 |
| `Put` write | 5.497 | 4.593 |

One run, one fork, one machine: indicative, not a verdict. fory-json also prints a JDK warning that it calls `sun.misc.Unsafe`, which a future JDK will remove.

#### What `fory-json-scala` adds

fory-json only knows Java's types: POJOs, records, `java.util` collections, `java.time`, boxed numbers and so on. `fory-json-scala` is a plug-in module that teaches it Scala's types, so that Scala values become natural JSON and come back as the same Scala values.

This value was run through fory-json 1.7.8, once without the module and once with it:

```scala
enum Units { case METRIC, IMPERIAL }
final case class Reading(city: String, high: Option[Int], low: Option[Int], tags: List[String],
                         byHour: Map[String, Int], units: Units, amount: BigDecimal)

Reading("Oslo", Some(4), None, List("cold", "clear"), Map("09" -> 2, "15" -> 4), Units.METRIC, BigDecimal("10.50"))
```

Without the module (`ForyJson.builder().build()`), it fails at the first Scala type it meets:

```text
ForyJsonException: Unsupported JSON object type class scala.Option
```

With the module (`ForyJson.builder().withModule(ForyJsonScala).build()`), it writes natural JSON:

```json
{"city":"Oslo","high":4,"low":null,"tags":["cold","clear"],"byHour":{"09":2,"15":4},"units":"METRIC","amount":10.50}
```

And `fromJson(json, classOf[Reading])` gave back `Reading(Oslo,Some(4),None,List(cold, clear),HashMap(09 -> 2, 15 -> 4),METRIC,10.50)`.

#### Why not `fory-json-scala`, given that the generated code is full of `Option`s?

Because in our design, Scala types are handled above the format codec. They never reach it.

`fory-json-scala` would do the same job our generated shape codecs already do, turning a Scala case class into JSON, but it does it from the Scala class instead of the Smithy schema. So it wouldn't sit under our codecs; it would replace them, and lose the Smithy rules.

**Where `Option` and friends are already handled.** The generated code doesn't hand case classes to a JSON library. Every generated type comes with a shape codec, derived with Hearth or Mirror from the schema, that walks its members:

```text
GetForecastInput(city = "Oslo", size = None, token = None, units = Units.METRIC, detail = …)
   │  shape codec, from the Smithy schema:
   │    None → leave the member out; Units → its enum value; Instant → the protocol's timestamp format
   ▼
writeStruct · writeString("city", "Oslo") · writeString("units", "METRIC") · …
   │  format codec: JSON syntax only
   ▼
{"city":"Oslo","units":"METRIC",…}
```

By the time the format codec runs, there's no `Option` left. The format codec only needs to write `{`, `"city"`, `"Oslo"` correctly and fast. That's the streaming level of plain fory-json, the same role Jackson's generator plays in `JsonCodec` today. `fory-json-scala` adds Scala type support, which that layer never sees.

### Speed: Jackson against ZIO Blocks

Jackson is the fastest codec in this table in all four columns, since its reader streams ([what made it faster](#what-made-the-jackson-codec-faster)). Times are in microseconds per operation; lower is better.

| Format | Small read | Small write | Large read | Large write |
|---|---|---|---|---|
| **Jackson `JsonCodec`** | **0.61** | **0.50** | **12.5** | **5.5** |
| ZIO Blocks JSON | 2.86 | 0.92 | 16.8 | 9.6 |
| MessagePack | 2.77 | 0.88 | 23.5 | 9.7 |
| Avro | 2.98 | 1.35 | 19.5 | 10.8 |
| YAML | 13.0 | 1.48 | 101.0 | 20.0 |

The small payload is a Weather `GetForecastOutput`. The large one is a DynamoDB `Put` with 50 attributes: strings, numbers, blobs, and nested lists and maps.

- **Writing:** Jackson streams straight from the shape codec to bytes. Each ZIO Blocks codec first builds a `DynamicValue` tree, and on the large item that step alone takes 5.5 µs, more than half of their 9.6 µs. Their own encoders are fast; the bridge's extra tree is the cost.
- **Reading:** the Jackson reader streams. It pulls tokens from Jackson's parser as the shape codec asks for them, without building a `JsonNode` tree, and one reader object serves the whole document. ZIO Blocks' JSON parser builds a `DynamicValue` tree first (about 8.5 µs of its 16.8 on the large item), then our reader walks it (the other 8.3).
- **Between the ZIO Blocks formats:** JSON, MessagePack and Avro are close; MessagePack's binary format gives no speed advantage through the bridge. YAML is 5–7 times slower than the others for reading.

`AvroSchemaCodec` against Jackson and the ZIO Blocks Avro codec, from a separate run with two forks (same units):

| Format | Small read | Small write | Large read | Large write |
|---|---|---|---|---|
| **Avro, shape schema (`AvroSchemaCodec`)** | **0.31** | **0.60** | **9.7** | **4.3** |
| Jackson `JsonCodec` (streaming reader) | 0.61 | 0.50 | 12.5 | 5.5 |
| Avro, ZIO Blocks `DynamicValue` (`AvroCodec`) | 2.85 | 0.96 | 20.2 | 10.4 |

It's the fastest codec here in all four columns: on the large item it reads in 9.7 µs against Jackson's 12.5, and on the small one in a half of Jackson's time. There are two reasons:
- **It streams both ways.** There's no `JsonNode` or `DynamicValue` tree on either side.
- **Avro has nothing to parse.** There are no field names to match and no quotes or escapes to scan, only varints and length-prefixed strings in a known order.

The ±0.50 margin on its small write (0.60) means only "about as fast as Jackson" is safe to say there.

#### What made the Jackson codec faster

Measured on 2026-11-29 with the same benchmarks, before and after (µs per operation, one fork; a back-to-back run with two forks gave the same picture):

| Jackson `JsonCodec` | Small read | Small write | Large read | Large write |
|---|---|---|---|---|
| Before: `readTree`, then walk the tree | 1.21 | 0.73 | 19.5 | 5.99 |
| After | 0.61 | 0.50 | 12.5 | 5.5 |
| Change | −50% | −32% | −36% | −8% |

Four changes, in [JsonCodec.scala](../../modules/codecs/json/src/main/scala/smithy/scala/runtime/codecs/JsonCodec.scala) and [Schema.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/Schema.scala):
- **A streaming reader.** The parser's current token is always the first token of the value about to be read, and every read leaves it on that value's last token. So one reader serves the whole document, and after each member, element or entry, `skipChildren()` skips whatever the codec didn't read (an unknown member, or a null it only checked with `isNull`). Successful responses stream straight into the output type. An error body is still parsed as a tree, to find its code, and then read again into the error's shape; errors are rare, so parsing twice costs nothing that matters.
- **The field-name index lives on the schema.** Each structure's members by JSON field name are a lazy `java.util.HashMap` on the target shape's `Schema`, built once. The old index was a `ConcurrentHashMap` keyed by schema, looked up on every `readStruct`, and it was the reader's largest single cost in the profile.
- **Whole-second timestamps are written as integers.** `Instant`s with no fraction skip the `BigDecimal` arithmetic and string, which every epoch timestamp used to pay.
- **Blobs are encoded in place.** Jackson's `writeBinary` writes base64 straight into its output buffer, from the blob's own array: no copy, no intermediate `String`. A decoded blob is wrapped without copying it.

The writer also allocates its two writers (one for structure members, one for everything else) once per call, where they used to be `lazy val`s created per level. What's left on the large read is mostly building the immutable `Map[String, AttributeValue]`s the DynamoDB types use.

Behaviour is the same, with one improvement: an integer too large for its type (`2147483648` for an `Integer`) used to be truncated silently, and is now a `SerializationException`. Thirteen tests in [JsonCodecSpec](../../modules/codecs/json/src/test/scala/smithy/scala/runtime/codecs/JsonCodecSpec.scala) cover skipping, nulls, error messages, invalid JSON, empty bodies, integer overflow, documents, timestamps and blobs.

These numbers come from one JMH run on an Apple M1 with JDK 25: 3 warmup and 5 measured iterations of 1 second, in one fork. That's enough to rank the codecs but not to separate close results; Avro's write figures have a wide margin (±1.9 µs on 1.35). The benchmarks are in [CodecBench.scala](../../modules/bench/src/main/scala/smithy/scala/bench/CodecBench.scala): `ForecastBench` and `PutBench` per format, and `BridgeBench` for the bridge alone. Run them with:

```
sbt --client "bench/Jmh/run -i 5 -wi 3 -f 1"
```

## How the generator reads the model

The example clients are generated from these files:

| Client | Model file | Format |
|---|---|---|
| SQS | `aws-models/sqs/sqs.json` | Smithy JSON AST, copied from aws/api-models-aws by `scripts/update-aws-models.sh` |
| DynamoDB | `aws-models/dynamodb/dynamodb.json` | Smithy JSON AST |
| Weather | `model/weather.smithy` | Smithy IDL 2.0 |

The generator never parses those files itself. [ModelLoader.load](../../modules/codegen/core/src/main/scala/smithy/scala/codegen/ModelLoader.scala) hands the file to Smithy's own Java `ModelAssembler`:

```scala
Model.assembler(getClass.getClassLoader)
  .discoverModels(getClass.getClassLoader)                 // prelude + trait definitions from the jars
  .putProperty(ModelAssembler.ALLOW_UNKNOWN_TRAITS, allowUnknownTraits)
  .addImport(path)                                         // .json or .smithy, a file or a directory
  .assemble()
  .unwrap()                                                // fails on validation errors
```

`Main` loads with `allowUnknownTraits = true`, because AWS models apply traits the generator has no definitions for. `EventSchemas` uses the default, `false`, so a misspelled trait in your own model (`@sensitve`) fails to load instead of being silently ignored.

So the format doesn't matter. The assembler:
- accepts JSON AST and IDL alike;
- validates the model;
- loads the trait definitions it finds on the classpath (`smithy-aws-traits`, `smithy-rules-engine` and the rest);
- returns one semantic `Model`.

The generator works only on that model's shapes, traits and indexes (`Walker`, `OperationIndex`, `ServiceIndex`, `PaginatedIndex`). The same path serves the smithy-build plugin (`scala-client-codegen`). There, smithy-build assembles the model and passes it in through `PluginContext`.

### Knowledge indexes

The assembled `Model` is already a resolved shape graph, not a raw AST:
- shape ids are absolute;
- the prelude is loaded;
- mixins are applied: their members and traits are copied into each shape that uses them.

What the model doesn't hold are answers that need a walk across the graph. "Which operations can this service reach?" is one; "Which errors can this operation return?" is another. Knowledge indexes in `software.amazon.smithy.model.knowledge` precompute those answers. Each implements `KnowledgeIndex`, and `X.of(model)` builds it once per `Model` and caches it there (`Model.getKnowledge`). Calling `of` again is cheap, and every plugin or generator sharing the model shares the index.

| Index | What it answers | Used here |
|---|---|---|
| `TopDownIndex` | `getContainedOperations` / `getContainedResources`: every operation and resource reachable from a service, including operations bound to resources nested inside resources. | Yes: the list of client methods. |
| `OperationIndex` | `getInputShape` / `getOutputShape` (the resolved structures) and `getErrors(operation)`. `getErrors(service, operation)` adds the errors declared on the service. It also answers the reverse question: `getInputBindings`, `getOutputBindings` and `getErrorBindings` give the operations that use a structure. | Yes: input, output and the error registry (`getErrors(service, op)`). |
| `ServiceIndex` | `getProtocols`: the service's traits that are marked `@protocolDefinition`. `getAuthSchemes`: the ones marked `@authDefinition`. `getEffectiveAuthSchemes(service, op)`: what actually applies to one operation once `@auth` and `@optionalAuth` are taken into account. It does **not** resolve errors; that's `OperationIndex`. | Yes: picking the protocol, and each operation's auth schemes. |
| `PaginatedIndex` | `getPaginationInfo(service, op)`: an operation's `@paginated` trait merged with the service's defaults, with the members resolved and their paths followed. | Yes: generated paginators. |
| `HttpBindingIndex` | Request and response bindings (`@httpLabel`, `@httpQuery`, `@httpHeader`, `@httpPrefixHeaders`, `@httpPayload`, body). Also the success status code, request and response content types, whether there is a body, and the timestamp format to use for each location. | No: needed for `restJson1` and `restXml`. |
| `NullableIndex` | `isMemberNullable(member, mode)`: whether *generated code* should treat a member as optional. This is about the type in the generated code, not the wire. It takes `@required`, `@default`, `@clientOptional` and `@input` into account, depending on the `CheckMode`. | No (see below). |
| `EventStreamIndex`, `BottomUpIndex`, `IdentifierBindingIndex`, `PropertyBindingIndex` | Event stream members; the path from a shape up to its services; resource identifier and property bindings. | No. |

`Walker` isn't an index. It's in `software.amazon.smithy.model.neighbor`. It walks a shape's closure, and the generator uses it to find every shape to write.

#### Optional members, and `NullableIndex`

The generator decides `Option[A]`, a Scala default or a plain required field with its own rule:
- `@required` without `@clientOptional` gives a required field;
- otherwise a non-null `@default` gives a default value;
- otherwise the field is an `Option`.

That rule is `NullableIndex`'s `SERVER` mode plus `@clientOptional`, and it isn't any built-in mode. It differs from `CLIENT` (what `isMemberNullable(member)` uses) in one place: `CLIENT` makes **every** member of an `@input` structure optional. In the Weather model `input := { @required city: CityName }` applies `@input`, so under `CLIENT` the generated `GetForecastInput` would take `city: Option[String]`.

`CLIENT` lets a service drop `@required` from an input member later without breaking generated clients. The cost is that callers lose compile-time checks on inputs; this generator keeps the checks. The `CheckMode`s:

| Mode | Optional when |
|---|---|
| `SERVER` | no `@required`, and no non-null `@default` |
| `CLIENT` | as `SERVER`, or the member has `@clientOptional`, or its structure has `@input` |
| `CLIENT_CAREFUL` | as `CLIENT`, or the member targets a structure or union (those can never gain a `@default`) |
| `CLIENT_ZERO_VALUE_V1`, `CLIENT_ZERO_VALUE_V1_NO_INPUT` | Unstable. Only Smithy 1.0-style zero-value defaults count, for generators that predate IDL 2.0. |

`ALLOW_UNKNOWN_TRAITS` is set so that an AWS model using a trait whose definition jar isn't on the generator's classpath still loads. Those traits don't affect the generated code.

### Which traits the generator keeps

A model carries far more traits than a client needs at run time: documentation, examples, endpoint rules, and wire traits for protocols the service doesn't use. SQS's `SendMessageRequest` still has `@xmlName` and `@xmlFlattened` from when it spoke awsQuery. The generated schema keeps only what the runtime reads, so the question is how to know which traits those are.

The model itself says which traits a protocol honours. Every protocol trait is declared with `@protocolDefinition(traits: [...])`, and that list names the traits the protocol reads. These are the actual definitions in smithy-aws-traits 1.74.0 and smithy-protocol-traits 1.74.0:

| Protocol | Traits it honours |
|---|---|
| `awsJson1_0`, `awsJson1_1` | `timestampFormat`, `cors`, `endpoint`, `hostLabel` |
| `rpcv2Json`, `rpcv2Cbor` | `cors`, `endpoint`, `hostLabel`, `httpError`, `requestCompression` |
| `restJson1` | the awsJson ones, plus `http`, `httpError`, `httpHeader`, `httpLabel`, `httpPayload`, `httpPrefixHeaders`, `httpQuery`, `httpQueryParams`, `httpResponseCode`, `httpChecksum`, `httpChecksumRequired`, **`jsonName`** |
| `restXml` | the same HTTP bindings, plus **`xmlAttribute`, `xmlFlattened`, `xmlName`, `xmlNamespace`** |
| `awsQuery` | the awsJson ones, plus `awsQueryError` and the four `xml*` traits |
| `ec2Query` | the awsJson ones, plus `ec2QueryName` and the four `xml*` traits |

For example, `awsJson1_0` is declared like this in `aws.protocols.smithy`:

```smithy
@protocolDefinition(
    traits: [timestampFormat, cors, endpoint, hostLabel]
)
@trait(selector: "service")
structure awsJson1_0 with [HttpConfiguration] {}
```

That list explains several choices in this runtime:
- **`@xmlName` and `@xmlFlattened` aren't on awsJson's list,** so an SQS client ignores them.
- **`@jsonName` isn't on awsJson's list either,** so awsJson writes plain member names. That's why `AwsJsonProtocol` uses `JsonSettings(useJsonName = false, …)`. `restJson1` lists it and honours it.
- **`@timestampFormat` is on awsJson's list but not on rpcv2Json's.** That's why awsJson honours it and rpcv2Json always writes epoch seconds.

The list only covers protocol-specific traits. Some traits are part of the model's meaning, and every client needs them whatever the protocol: `@required`, `@default`, `@sparse`, `@error`, `@retryable`, `@idempotencyToken` and `@paginated`. So the full rule is:

```text
traits to keep = core semantic traits
               ∪ the traits in the service's protocol's @protocolDefinition(traits: [...])
```

The generator used to keep a hand-written list: `jsonName`, `timestampFormat`, `required`, `sparse`, `error`, `httpError`, `retryable` and `idempotencyToken`. It was right for the three protocols supported here, but hard-coded rather than read from the model. It kept `@jsonName` for awsJson services even though `JsonSettings` then ignored it.

It now computes the list from the model, in [ScalaClientGenerator.scala](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala):

```scala
private val coreTraits: List[ShapeId] =
  List(RequiredTrait.ID, SparseTrait.ID, ErrorTrait.ID, RetryableTrait.ID, IdempotencyTokenTrait.ID, MediaTypeTrait.ID)

private val protocolTraits: List[ShapeId] =
  serviceIndex.getProtocols(service).keySet.asScala.toList.sortBy(_.toString).flatMap { protocol =>
    model.getShape(protocol).toScala.flatMap(_.getTrait(classOf[ProtocolDefinitionTrait]).toScala)
      .fold(List.empty[ShapeId])(_.getTraits.asScala.toList)
  }

private val keptTraits: List[ShapeId] = (coreTraits ++ protocolTraits).distinct

private def runtimeTraits(s: Shape): List[(String, String)] =
  keptTraits.flatMap(id => s.findTrait(id).toScala.map(t => id.toString -> traitValue(t)))
```

Then adding `restXml` support would bring in `@xmlName` and `@xmlFlattened` automatically, and an awsJson client would no longer carry `@jsonName`.

How the pieces work:
- **Finding the protocol:** `ServiceIndex.getProtocols` finds the service's protocol traits, such as `aws.protocols#awsJson1_0`.
- **Reading its list:** each protocol trait's own shape carries `ProtocolDefinitionTrait`, and its `getTraits` is the list in the table above.
- **Writing values:** `traitValue` turns each kept trait into the string the runtime's `Traits` map stores. A string trait gives its value, `@httpError(404)` gives `"404"`, an annotation trait such as `@required` gives `""`, and `@retryable(throttling: true)` gives `"throttling"`.
- **Core traits:** `@default` and `@paginated` aren't in the core list, because the generator uses them itself, for Scala default values and paginators, rather than passing them to the runtime.

What changed in the generated example clients (30 files):

| Client | Protocol | Change |
|---|---|---|
| SQS, DynamoDB | `awsJson1_0` | `@httpError` is no longer copied onto error structures; awsJson doesn't list it, and the runtime never read it. `@timestampFormat` stays. |
| Weather | `rpcv2Json` | `@timestampFormat` is no longer copied onto `Day.date`; rpcv2Json doesn't list it and always writes epoch seconds. |

A [generator test](../../modules/codegen/cli/src/test/scala/smithy/scala/codegen/ScalaClientGeneratorSpec.scala) checks this on a small awsJson1_0 model: `timestampFormat`, `required` and `error` are kept, while `jsonName`, `xmlName` and `httpError` are dropped.

#### On operations: the `traits` of `Operation.of`

`Operation.of` takes `traits: Traits = Traits.empty`, but the default only applies when the generator passes nothing.

What the generator writes ([ScalaClientGenerator.scala:277](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala#L277)):

```scala
val traits = runtimeTraits(o.op) match {
  case Nil => ""                         // nothing to keep: the argument is left out, so Traits.empty
  case ts  => s", ${traitsExpr(ts)}"     // e.g. , rt.Traits("smithy.api#http" -> "{\"uri\":...}")
}
```

`runtimeTraits` keeps the operation's traits from two lists ([lines 81–91](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala#L81-L91)):
- **The protocol's own list:** the traits in the service's protocol trait's `@protocolDefinition(traits: [...])`, the lists shown in [protocol-definitions.md](protocol-definitions.md). On an operation, that's mainly `@http` for REST protocols and `@endpoint` for any of them.
- **A fixed core list:** `@required`, `@sparse`, `@error`, `@retryable`, `@idempotencyToken`, `@mediaType`. These apply to members and shapes, not operations, so in practice they never appear here.

```scala
private def runtimeTraits(s: Shape): List[(String, String)] =
  keptTraits.flatMap(id => s.findTrait(id).toScala.map(t => id.toString -> traitValue(t)))
```

For each id in `keptTraits`, it asks the shape `s.findTrait(id)`. If the shape doesn't carry that trait, the result is empty and nothing is added. So the core list is a list of what to keep if present, not what to add.

**An operation is a shape.** In Smithy, an operation is a shape. Smithy models everything as shapes: values (strings, structures, lists), members, and the service-level parts (services, resources, operations).

```text
Shape (abstract)
├── SimpleShape → StringShape, IntegerShape, BlobShape, TimestampShape, …
├── StructureShape, UnionShape, ListShape, MapShape
├── MemberShape
├── OperationShape                       ← extends Shape directly
└── EntityShape → ServiceShape, ResourceShape
```

`ShapeType` lists `OPERATION` alongside `STRING`, `STRUCTURE`, `MEMBER`, `SERVICE` and the rest. So `runtimeTraits(o.op)` compiles because `o.op` is an `OperationShape`, which is a `Shape`.

**Selectors, which is where the difference lies.** Because traits could be attached to any shape, each trait's selector restricts where it may go. `@http` says `operation`; `@required` says `structure > member`. The method accepts any shape, and the model guarantees which traits a given kind of shape can have.

Each trait's definition has a selector that says which kind of shape it can be applied to:

| Trait | Selector (from Smithy's prelude) | Can it be on an operation? |
|---|---|---|
| `@required` | `structure > member` | no: members of structures only |
| `@sparse` | `:is(list, map)` | no |
| `@error` | `structure` | no |
| `@retryable` | `structure[trait\|error]` | no: error structures only |
| `@idempotencyToken` | `structure > :test(member > string)` | no: string members only |
| `@mediaType` | `:is(blob, string)` | no |
| `@http` | `operation` | yes |
| `@endpoint` | `operation` | yes |

Smithy enforces selectors when the model is loaded: putting `@required` on an operation is a validation error (`TraitTarget`), so a valid model can't contain it. So when `runtimeTraits(o.op)` asks an operation for `@required`, `@error` and the rest, `findTrait` always comes back empty, and only the operation-level traits (`@http`, `@endpoint`) can survive. That's why `traits` on `Operation.of` never shows them.

**Why they're in the list anyway.** `keptTraits` isn't only for operations. The same `runtimeTraits` runs on every kind of shape the generator writes:

| Call site in `ScalaClientGenerator.scala` | Shape | What it can find |
|---|---|---|
| [line 108](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala#L108) | structure members | `@required`, `@idempotencyToken`, and protocol traits such as `@jsonName` or `@timestampFormat` |
| [lines 114](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala#L114), [213](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala#L213) | structures, lists, maps | `@error`, `@retryable`, `@sparse` |
| [line 102](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala#L102) | simple target shapes | `@mediaType` |
| [line 277](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala#L277) | operations | `@http`, `@endpoint` |

One shared list, and each call site keeps only what its kind of shape can carry. The core traits are used in the schemas the generator writes (member schemas with `@required`, error structures with `@error` and `@retryable`), not in `Operation.of`.

Where the runtime reads them:
- **REST protocols:** [HttpBindingProtocol.scala:132](../../modules/protocols/rest-json/src/main/scala/smithy/scala/runtime/protocols/HttpBindingProtocol.scala#L132) needs `@http` (method, URI, status) and throws `"… has no @http trait"` if it's missing. So for `restJson1`, `traits` is never empty.
- **Any protocol:** [HostPrefix.scala:13](../../modules/protocols/common/src/main/scala/smithy/scala/runtime/protocols/HostPrefix.scala#L13) reads `@endpoint` for a host prefix: an operation with `@endpoint(hostPrefix: "data-")` is sent to `data-<endpoint host>`. RPC protocols list `endpoint` in their protocol definition, so an `awsJson1_0` or `rpcv2` operation with that trait gets a non-empty `traits` too. None of the example clients' operations have one, which is why all 541 are empty.

## What the generator writes

For each shape in the service closure ([Walker](https://github.com/smithy-lang/smithy/blob/main/smithy-model/src/main/java/software/amazon/smithy/model/neighbor/Walker.java)), one file in the target package:

| Smithy | Scala |
|---|---|
| `structure` | a `final case class` that `derives CanEqual`. `@required` members are plain types, `@default` members get the default value (except in an `@input` structure, where they're `Option`: an unset default isn't sent, unless the member is also `@required`), and a member with both is a plain type with the default value, everything else is an `Option` defaulting to `None`. The companion has `schema` and `given codec = smithy.scala.hearth.HearthCodec.derived[X](schema)` (`rt.ShapeCodec.struct[X](schema)` with `--derivation=mirror`): no serialization code. |
| `@error` structure | the same, extending `rt.ServiceException`; `@retryable` overrides `smithyRetryable` (and `smithyThrottling`). |
| `union` | an `enum` with one case per member, in member order (no fields for `Unit` members), plus `UnknownMember(name)` last. The companion has `schema` and `given codec = smithy.scala.hearth.HearthCodec.derived[X](schema)` (`rt.ShapeCodec.union[X](schema)` with `--derivation=mirror`). |
| `enum`, `intEnum` | an `enum` with a `value`, plus `UnknownValue(raw)`. `knownValues` is `smithy.scala.hearth.HearthCodec.enumValues[X]` (`rt.ShapeCodec.enumValues[X]` with `--derivation=mirror`), `fromValue` looks a value up, and the codec is built from the two. |
| A named simple shape (`string TableName`) | No file: members use the plain Scala type (`String`), with the shape's traits folded into the member's schema. With `--opaque-types`, `opaque type TableName <: String = String` with `apply` and its base type's codec ([below](#opaque-types-for-named-simple-shapes)). |
| `list`, `map` | a type alias to `List` or `Map[String, _]` (elements are `Option` when `@sparse`), and a companion with just `schema`. The runtime's generic `List` and `Map` codecs read the element schema from the member. |
| An inline `[A]` or `{K: V}` (IDL 2.1) | No file. The assembler turns it into a list or map shape named `_SyntheticListOf__…` and marks it `@synthetic`; members that target it get the plain `List[A]` / `Map[String, V]` type, and the schema is written inline in the `MemberDef`. Member indexes (`1. title`) load as `@smithy.protocols#idx` and need nothing from the generator. |
| `service` | `<SdkId>Client`: a trait with a method per operation and a `<operation>Paginator` per `@paginated` operation, a companion with `ServiceInfo`, one `rt.Operation.of[I, O](id, rt.TypeRegistry.of[...], auth)` per operation (plus its runtime traits, such as restJson1's `@http`, when it has any), and `apply(config)`. |

Member names become camelCase. Names that are Scala keywords are backticked (`` `type` ``), and names a case class already has get a trailing underscore (`copy_`). A missing `@idempotencyToken` member is filled with a UUID when the input is serialized, so the same token is sent on every retry.

The generated SQS `SendMessageRequest`, for example, is [SendMessageRequest.scala](../../examples/aws/sqs/src/main/scala/example/sqs/SendMessageRequest.scala), and the client is [SQSClient.scala](../../examples/aws/sqs/src/main/scala/example/sqs/SQSClient.scala).

### Opaque types for named simple shapes

By default a named simple shape is its plain Scala type: DynamoDB's `TableName`, `IndexName` and `BackupArn` are all `String`. With `--opaque-types` (smithy-build: `"opaqueTypes": true`), each one gets its own opaque type, so one can't be passed where another belongs. For example, [CityName.scala](../../examples/integration/src/test/scala/example/opaque/weather/CityName.scala) from the Weather model:

```scala
opaque type CityName <: java.lang.String = java.lang.String

object CityName {

  inline def apply(value: java.lang.String): CityName = value

  given codec: rt.SimpleCodec[CityName] = rt.ShapeCodec.string

}
```

Members take the opaque type: `GetForecastInput(city = CityName("Oslo"), token = Some(PageToken("t-1")))`. `GetForecastInput(city = "Oslo")` doesn't compile, and neither does a `CityName` passed as a `PageToken`.

- **It is still a `String` when you read it.** The `<: java.lang.String` bound makes a `CityName` usable wherever a `String` is; only the other direction needs `CityName(…)` ([why the bound](#why-the-opaque-types-are-bounded-by-their-base-type)).
- **Nothing changes on the wire, or at runtime.** An opaque type is its base type once compiled, and its member uses the same schema (`rt.Prelude.String` with the shape's traits), so the JSON is byte for byte the plain client's. Default values are wrapped (`ErrorCount(0L)`), and an error's `message` goes to `getMessage` as it is.
- **The codec is the base type's.** Inside its companion, `CityName` is a `String`, so the companion hands over the runtime's `String` codec (`ShapeCodec.string`). Mirror finds it by implicit search, which looks in the companion of an opaque type. An empty `@idempotencyToken` member is filled in for any type bounded by `String`.
- **Hearth writes it inline, as fast as a `String`.** The companion's given is typed `rt.SimpleCodec`, a sealed subtype of `ShapeCodec` that only the runtime's simple-type codecs have. When the Hearth macro meets an opaque type over a simple type whose codec is a `SimpleCodec`, it writes `writer.writeString(…)` and reads `reader.readString(…)` inline, exactly as for a `String` member. Calling the companion's codec instead cost 0.6–1 µs per write of the 50-attribute DynamoDB item, about 100 extra calls through a lazy val and a function value; [the benchmarks](#what-opaque-types-cost) have the numbers. A codec of your own for an opaque type is a plain `ShapeCodec`, so Hearth still calls it.
- **Paginators convert between token types.** IAM's operations take a `markerType` and return a `responseMarkerType`. The paginator passes the returned token back as `markerType(t)`.
- **Equality comes from the base type.** Under `-language:strictEquality` two `CityName`s are comparable because two `String`s are. Only an opaque type over a timestamp gets a `CanEqual` of its own, because `java.time.Instant` has none. The check can't tell two opaque types over `String` apart: `cityName == pageToken` compiles.
- **Constraints aren't checked.** `apply` accepts any value, even where the model has `@length`, `@pattern` or `@range`. Like the AWS SDKs, the client leaves those to the service, whose limits can change without a new client.
- **Names that are only the type stay plain.** AWS models name some shapes after their type: `String`, `Long`, `BoxedInteger`, `NullableLong`, `PrimitiveBoolean`, `IntegerObject`, `BooleanType`, `Binary` for a blob. An opaque type adds nothing there, so these stay `String`, `Long` and so on.
- **Enums aren't affected.** They're already their own types.

#### Why the opaque types are bounded by their base type

Each opaque type is declared with its base type as an upper bound:

```scala
opaque type CityName <: java.lang.String = java.lang.String
```

The bound only lets the value go one way: a `CityName` is a `String`, but a `String` is not a `CityName`.

```scala
val city: CityName = CityName("Oslo")

city.length                                     // compiles: String methods
s"weather in $city"                             // compiles: interpolation
val s: String = city                            // compiles: a CityName is a String
assertEquals(out.user.userName, "alice")        // compiles: compared as Strings

GetForecastInput(city = "Oslo")                 // doesn't compile: a String isn't a CityName
GetForecastInput(city = CityName("Oslo"))       // compiles
GetForecastInput(city = city, token = Some(PageToken("t-1")))  // compiles
GetForecastInput(city = city, token = Some(city))              // doesn't compile: not a PageToken
```

So the bound keeps all of the safety (no raw `String` where a `CityName` belongs, no `CityName` where a `PageToken` belongs), and drops the cost of reading values.

**Without the bound** (`opaque type CityName = java.lang.String`), outside its companion a `CityName` has no relation to `String` at all. Each type would need a method such as `value`, and every read would have to call it:
- `city.value.length` instead of `city.length`;
- `assertEquals(out.user.userName.value, "alice")`, because munit's `assertEquals` only compares two types when one is a subtype of the other.

That came to dozens of `.value` calls across the specs once the example clients were generated with opaque types, for no extra safety. With the bound, the generated types have no `value` method, because the value already is a `String`.

The bound doesn't change any of the following:
- **Construction.** `CityName("Oslo")` is still the only way in, so a value's type still records which shape it came from.
- **One opaque type for another.** `CityName` and `PageToken` share a supertype (`String`), but neither is a subtype of the other.
- **The wire format.** It's the same `String` at runtime.

What remains:
- **Sometimes the static type has to be exactly `String`**, for example in a generic method whose type parameter would otherwise be inferred as `CityName`. Say so with a type: `val text: String = city`, or `(city: String)`.
- **Comparing an `Option` needs the expected side wrapped.** An `Option[CityName]` and a `Some[String]` aren't subtypes of each other, so `assertEquals(e.message, Some("slow down"))` doesn't compile. Write `Some(ErrorMessage("slow down"))`, or give the option its wider type: `(e.message: Option[String])`.

#### What opaque types cost

Nothing at runtime, once Hearth inlines them. The JMH benchmarks measured three versions of the same clients: plain types, opaque types going through the companion's codec, and opaque types inlined (the current one). Times are in µs per operation, one fork, medians of 5 iterations:

| Benchmark | Plain types | Opaque, through the codec | Opaque, inlined |
|---|---|---|---|
| `Put` write, Jackson | 5.52 | 6.16 | 5.51 |
| `Put` write, fory-json | 4.80 | 5.49 | 4.71 |
| `Put` write, Avro (`AvroSchemaCodec`) | 4.88 | 5.82 | 4.44 |
| `Put` read, fory-json | 10.2 | 11.3 | 9.2 |
| `Put` to `DynamicValue` (the ZIO Blocks bridge) | 5.56 | 6.65 | 5.50 |
| `GetForecastOutput` write, Jackson | 0.50 | 0.49 | 0.50 |

The small Weather payload has one opaque field, so it never showed a difference. The large DynamoDB item has about 100 opaque values (`StringAttributeValue`, `NumberAttributeValue`, `BooleanAttributeValue`…). Going through each one's codec cost every format 0.6–1 µs per write, and inlining took all of it back.

#### What opaque types cost in the API: the model's quirks become types

Inlining removed the runtime cost. What's left comes from the models: a generated type follows the model's shape names, and AWS models aren't always consistent about them.

Take a common task: list your DynamoDB tables, then delete the first one. With plain types (the default), every table name is a `String`:

```scala
val name = client.listTables(ListTablesInput()).tableNames.get.head   // a String
client.deleteTable(DeleteTableInput(name))                            // compiles
```

With opaque types (`--opaque-types`):

```scala
val name = client.listTables(ListTablesInput()).tableNames.get.head   // a TableName
client.deleteTable(DeleteTableInput(name))                            // doesn't compile:
                                                                      // DeleteTableInput wants a TableArn
client.deleteTable(DeleteTableInput(TableArn(name)))                  // compiles
```

Both values are the same thing: a table's name, like `"orders"`. The DynamoDB model calls it a `TableName` when AWS sends it to you (`ListTablesOutput.tableNames`, `TableDescription.tableName`), and a `TableArn` when you send it back (`DescribeTableInput`, `DeleteTableInput` and the other inputs). AWS split the two when it started accepting a full ARN (`arn:aws:dynamodb:…:table/orders`) as well as a plain name, and changed only the inputs. Plain types hide that, because both are `String`. Opaque types turn it into two Scala types, and your code has to convert between them.

`TableArn(name)` doesn't catch a mistake; it only follows the model. The mistakes opaque types do catch, such as an index name passed where a table name goes, are still caught. So for a service whose model you don't own, the choice is between:
- **Opaque types:** names that can't be mixed up, at the cost of conversions like this one. Also, a model update that retargets a member (as AWS did here) stops callers' code compiling.
- **Plain types:** source compatibility with whatever AWS does to its model, and less wrapping, but no help telling one name from another.

For a model you own, like Weather, the friction mostly goes away, because you choose the names and change them on purpose.

How many opaque types each example client gets with `--opaque-types`:

| Client | Opaque types |
|---|---|
| SQS | 5 (`MessageAttributeName`, `TagKey`, `TagValue`, `Token`, `ExceptionMessage`; its queue URLs and bodies are plain `String` shapes) |
| DynamoDB | 116 |
| KMS | 46 |
| Secrets Manager | 51 |
| Cognito | 127 |
| IAM | 167 |
| ELBv2 | 120 |
| Weather | 4 (`CityName`, `PageSize`, `PageToken`, `ErrorMessage`) |

The option is off by default, and the example clients are generated without it: for the AWS clients, the [API cost above](#what-opaque-types-cost-in-the-api-the-models-quirks-become-types) outweighs the safety. [OpaqueTypesSpec](../../examples/integration/src/test/scala/example/OpaqueTypesSpec.scala) runs against two copies of Weather generated with it, one per derivation, in [src/test/scala/example/opaque](../../examples/integration/src/test/scala/example/opaque). It checks the compile-time errors, the JSON against the plain client, error messages and missing required members.

### `ServiceInfo`: the service's facts

Each client's companion holds one `ServiceInfo` ([ServiceInfo.scala](../../modules/runtime/client-core/src/main/scala/smithy/scala/runtime/ServiceInfo.scala)), written from the service shape's traits:

```scala
final case class ServiceInfo(
    id: ShapeId,
    sdkId: String,
    endpointPrefix: Option[String],
    signingName: Option[String],
    protocol: ProtocolInfo
)
```

**An AWS service: DynamoDB.** The model is JSON in the original. Here it is in IDL, keeping only the traits that matter:

```smithy
namespace com.amazonaws.dynamodb

use aws.api#service
use aws.auth#sigv4
use aws.protocols#awsJson1_0

@service(sdkId: "DynamoDB", endpointPrefix: "dynamodb", arnNamespace: "dynamodb", ...)
@sigv4(name: "dynamodb")
@awsJson1_0
service DynamoDB_20120810 {
    version: "2012-08-10"
    operations: [GetItem, PutItem, ...]
}
```

The generated [DynamoDBClient.scala](../../examples/aws/dynamodb/src/main/scala/example/dynamodb/DynamoDBClient.scala):

```scala
val service: rt.ServiceInfo = rt.ServiceInfo(
  rt.ShapeId("com.amazonaws.dynamodb", "DynamoDB_20120810"),  // id
  "DynamoDB",                                                 // sdkId
  scala.Some("dynamodb"),                                     // endpointPrefix
  scala.Some("dynamodb"),                                     // signingName
  rt.ProtocolInfo.AwsJson1_0                                  // protocol
)
```

**A plain Smithy service: Weather.** This one has no AWS traits:

```smithy
namespace example.weather

use smithy.protocols#rpcv2Json

@rpcv2Json
service Weather { ... }
```

The generated [WeatherClient.scala](../../examples/weather/src/main/scala/example/weather/WeatherClient.scala):

```scala
val service: rt.ServiceInfo = rt.ServiceInfo(
  rt.ShapeId("example.weather", "Weather"),
  "Weather",                    // no @aws.api#service: the shape's name
  scala.None,                   // no @aws.api#service
  scala.None,                   // no @aws.auth#sigv4: requests aren't signed
  rt.ProtocolInfo.RpcV2Json
)
```

**Where each field comes from**, in [ScalaClientGenerator.scala](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala):

| Field | Read from | When it's missing |
|---|---|---|
| `id` | the service shape's id: namespace and name | always present |
| `sdkId` | `@aws.api#service(sdkId)` | the shape's name (`Weather`) |
| `endpointPrefix` | `@aws.api#service(endpointPrefix)` | `None` |
| `signingName` | `@aws.auth#sigv4(name)` | `None` |
| `protocol` | the protocol trait, in the order `awsJson1_0`, `awsJson1_1`, `rpcv2Json` | generation fails |

Why the runtime needs each one:
- **`id`:** error messages, and rpcv2Json's path `/service/Weather/operation/...`.
- **`sdkId`:** the client's name. `DynamoDB` becomes `DynamoDBClient`, which reads better than `DynamoDB_20120810`.
- **`endpointPrefix`:** the default host, `https://dynamodb.<region>.amazonaws.com`. Without it, as for Weather, the client needs `ClientConfig.endpoint`, or it fails with "Weather has no endpoint prefix".
- **`signingName`:** goes into the SigV4 credential scope (`.../us-east-1/dynamodb/aws4_request`).
- **`protocol`:** picks the protocol class and its codec ([Who chooses the format](#who-chooses-the-format)).

DynamoDB shows why `id` and `sdkId` are separate. The shape name carries the API version (`DynamoDB_20120810`), while the SDK uses the short name, and awsJson's `X-Amz-Target` header uses the shape name: `DynamoDB_20120810.GetItem`.

SQS works the same way: `@service(sdkId: "SQS", endpointPrefix: "sqs")` and `@sigv4(name: "sqs")` give `"SQS"`, `Some("sqs")` and `Some("sqs")`. The generator ignores the other members of `@aws.api#service`, such as `arnNamespace`, `cloudFormationName` and `cloudTrailEventSource`, and also SQS's `@awsQueryCompatible` trait.

## Scala 3 features in use

The first version of the generator wrote serialization code as text. Every structure, union, list and map got hand-shaped `write` and `read` methods, about 24,000 lines across the three example clients. The second version uses Scala 3 to move that work into the compiler. Generated code now only describes shapes, and the runtime derives everything else.

The sections below describe the runtime's own `Mirror` derivation, which needs nothing beyond the runtime and is what `--derivation=mirror` generates. Generated clients use [the Hearth derivation](#the-hearth-derivation-the-default) by default.

The table is the summary; each feature has a section after it saying why it was used and what it changed.

| Feature | Where | Problem it solved |
|---|---|---|
| [Mirror derivation](#mirror-derivation-for-structures) | `ShapeCodec.struct` | A `write`/`read` pair generated as text for every structure |
| [Sum mirrors](#sum-mirrors-for-unions) | `ShapeCodec.union` | The same for every union, plus pattern matches kept in sync by hand |
| [`summonFrom` and `ValueOf`](#summonfrom-and-valueof-for-enum-values) | `ShapeCodec.enumValues` | A list of enum values written out a second time |
| [A quoted macro](#a-quoted-macro-for-default-values) | `Defaults.of` | Default values duplicated in the reading code |
| [Inline tuple traversal](#inline-tuple-traversal-for-error-registries) | `TypeRegistry.of` | Error registrations as boilerplate lambdas, with no type check |
| [By-name context parameters](#by-name-context-parameters-for-recursive-shapes) | `Option`, `List`, `Map` codecs | Recursive shapes, which derivation alone would loop on |
| [Context bounds with `as`](#context-bounds-with-as) | `Operation.of` | Seven positional constructor arguments per operation |
| [Opaque types](#opaque-types-and-inline-val) | `Traits`; with `--opaque-types`, [named simple shapes](#opaque-types-for-named-simple-shapes) | A wrapper object around a `Map`; plain `String`s that could be swapped |
| [Named tuples](#named-tuples) | `Headers` | `_1` and `_2`, or `(k, v)` patterns everywhere |
| [Union types](#union-types) | `CallFailure` | A `Throwable` parameter with a catch-all case |
| [`derives CanEqual`](#derives-canequal) | generated structures, unions and enums | Equality under `-language:strictEquality` |

### Mirror derivation for structures

**Why.** A structure codec only needs two things: each field's type and its position. The generator was writing that knowledge out as text. For each structure it emitted one `var` per field, a `match` on member indexes, and the constructor call, for SQS's 100 shapes and DynamoDB's 400 alike. The same template ran hundreds of times, so a template bug became a bug in hundreds of files.

**How.** A `Mirror.ProductOf[A]` gives the field types as a tuple type. `ShapeCodec.struct` walks it with `inline erasedValue[T] match` and `summonInline` to find a codec per field. At runtime, field `i` is written with schema member `i` (`productElement(i)`, `members(i)`) and built back with `mirror.fromProduct`.

**What it changed.** A structure's companion went from about 40 lines to one:

```scala
given codec: rt.SchemaCodec[GetForecastInput] = rt.ShapeCodec.struct[GetForecastInput](schema)
```

The serialization logic now exists once, in [ShapeCodec.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/ShapeCodec.scala), where it's tested directly. If a field type has no codec, compiling the generated file fails, rather than the call failing at runtime.

### Sum mirrors for unions

**Why.** Generated unions had a `write` that matched every case and a `read` that switched on every member index. Both had to agree with the enum's case order, and nothing checked that.

**How.** `Mirror.SumOf[U]` lists the cases in declaration order. For each case, `ShapeCodec.union` takes its name (`constValue[MirroredLabel]`), its value's codec, or none for a `Unit` member, and a constructor. Writing uses the case's `ordinal` as the member index. The generator only has to declare cases in member order, with `UnknownMember` last.

**What it changed.** There are no per-union matches left to fall out of sync. `DerivationSpec` checks the mapping directly: `Kind.Sunny` writes `{"sunny":{}}`, `Kind.Rain(3)` writes `{"rain":3}`, and an unknown member reads as `UnknownMember("hail")`.

### `summonFrom` and `ValueOf` for enum values

**Why.** Every enum listed its values twice: once as cases, and again in a hand-built `knownValues` list. Adding a case meant changing both.

**How.** `ShapeCodec.enumValues[E]` walks the enum's cases. `summonFrom { case v: ValueOf[C] => ... }` keeps the ones that are singletons, which is every case except `UnknownValue(raw)`.

**What it changed.** `knownValues` is now `rt.ShapeCodec.enumValues[Units]`, so the cases are the only list. The test checks that `Units.knownValues == List(METRIC, IMPERIAL)`.

### A quoted macro for default values

**Why.** A `@default` member is a case-class parameter with a default. When it was missing from a response, the old `read` method used a copy of that default, which the generator wrote a second time. `Mirror` exposes field types and names, but not defaults, so derivation alone couldn't do this.

**How.** [Defaults.scala](../../modules/runtime/core/src/main/scala/smithy/scala/runtime/Defaults.scala) is a `scala.quoted` macro. It finds the constructor parameters flagged `HasDefault` and calls the companion's synthetic default getters, giving a `Map` from field index to default value.

**What it changed.** Each default exists in one place, the case-class parameter list. The test reads `{"city":"Oslo"}` and gets `units = METRIC, detail = LOW`. It also checks `Defaults.of` directly.

### Inline tuple traversal for error registries

**Why.** Each operation registered its errors with one `new rt.ErrorType(X.schema, r => X.read(r, X.schema))` line per error, 13 lines for SQS `SendMessage`. Nothing stopped a non-error type from being listed.

**How.** `TypeRegistry.of[E1 *: E2 *: EmptyTuple]` walks the tuple type at compile time. For each type it checks `case _: ServiceException`, summons the codec, and otherwise calls `compiletime.error`.

**What it changed.** The registry is one type expression, and a wrong type is a compile error with a clear message. The test confirms this with munit's `compileErrors`: `TypeRegistry.of[String *: EmptyTuple]` fails with "every error type must extend ServiceException".

### By-name context parameters for recursive shapes

**Why.** DynamoDB's `AttributeValue` is a union whose `M` and `L` cases hold maps and lists of `AttributeValue`. To build the `Map` codec you need the `AttributeValue` codec, which is the very thing being built. If either were evaluated eagerly while the other is still being initialized, that would be an initialization loop.

**How.** Two things defer the lookup:

- The `Option`, `List` and `Map` givens take `(using inner: => ShapeCodec[A])` and keep it in a `lazy val`.
- Derived structure and union codecs wrap their field codecs in a thunk.

In both cases, nothing is resolved until the first `write` or `read`, after every companion's `given codec` exists.

**What it changed.** Recursive models compile and run with nothing special in the generator. `DerivationSpec` round-trips a nested `M`-of-`L`-of-`M` value. This was the riskiest part of the change, which is why the DynamoDB client was compiled before anything else. Whether either deferral alone would be enough hasn't been tested. Both are cheap, so both stay.

### Context bounds with `as`

**Why.** `Operation` took seven positional arguments: id, input schema, input writer, output schema, output reader, errors and auth. The four serde arguments were the same pattern every time.

**How.** `Operation.of[I: SchemaCodec as in, O: SchemaCodec as out](id, errors, auth)`. A codec carries its own schema, so the context bounds supply four of the seven arguments. `as` names the evidence without a separate `using` clause.

**What it changed.** Each operation is now one line in the generated client.

### Opaque types and `inline val`

**Why.** `Traits` was a case class wrapping a `Map[String, String]`: an extra object per schema, and an API that leaked `values`.

**How.** `opaque type Traits = Map[String, String]` exposes only `has`, `get` and `++` as extension methods. The trait ids (`Traits.JsonName` and so on) are `inline val`s, so uses compile to string literals.

**What it changed.** There's no wrapper at runtime and nothing extra in the API. Generated code is unaffected: `rt.Traits("smithy.api#required" -> "")` reads the same.

### Named tuples

**Why.** Headers were `Vector[(String, String)]`, read with `(k, v)` patterns or `_1` and `_2`. SigV4 does a lot of header handling, and positional access there is easy to get wrong.

**How.** `Vector[(name: String, value: String)]`. Named tuples are still tuples, so building and matching them works as before.

**What it changed.** Code reads `h.name` and `h.value`. The transport's response-header conversion became a `for` comprehension that yields `(name = ..., value = ...)`.

### Union types

**Why.** `RetryStrategy.isRetryable` took a `Throwable`, so it needed a `case _ => false`. That catch-all would quietly swallow a new kind of failure.

**How.** `type CallFailure = ServiceException | TransportException`. The retry loop's `Either` uses it, its `catch` catches exactly that union, and `isRetryable` matches the two cases with no default.

**What it changed.** The compiler checks that every failure kind is handled. Adding a third kind would turn the match into a warning instead of hiding the gap.

### `derives CanEqual`

**Why.** The build turns on `-language:strictEquality`, so `==` only compiles between types that allow it. Generated enums are compared in `fromValue`, and callers compare structures: `tags == List(Tag("team", "a"))`.

**How.** Generated structures, errors, unions and enums say `derives CanEqual`.

**What it changed.** Equality keeps its type checks without casts. Comparing a generated type with an unrelated one is still a compile error.

### Costs

- **Errors move.** A missing codec now shows up as a compile error in the generated file that uses it. That's earlier than before, but the message comes out of an inline expansion.
- **Runtime type information is erased.** Derived codecs read fields as `productElement(i)` and keep codecs as `ShapeCodec[Any]`. That means some boxing and casts that the old hand-written code didn't need. The serde tests cover correctness, but nothing here measures speed.
- **The macro needs separate compilation.** `Defaults` lives in the runtime module, compiled before the generated code that expands it.

None of this uses experimental features. The build's strict flags (`-Wvalue-discard`, `-Wnonunit-statement`, `-language:strictEquality`, `-Xcheck-macros`) report nothing for the runtime or the 544 generated files. Overall, the generated sources shrank from about 24,000 lines to about 11,000. In one run here, the example module also compiled in 42 seconds instead of 88.

## The Hearth derivation (the default)

The runtime's own derivation is the `Mirror` one above. [modules/derivation/hearth](../../modules/derivation/hearth) (sbt project `hearth`) holds a second, which generated code uses by default. It is built on [Hearth](https://github.com/kubuszok/hearth), the macro standard library behind [Kindlings](https://github.com/kubuszok/kindlings)' circe and jsoniter derivations. It follows Hearth's [derivation checklist](https://github.com/kubuszok/hearth/blob/master/docs/user-guide/derivation-checklist.md). The runtime doesn't depend on it, but generated code does, so a project using the generated clients depends on `hearth`: Hearth and its Cross Quotes compiler plugin come with it.

The generator picks one with its `derivation` setting:

```sh
sbt --client "codegen/runMain smithy.scala.codegen.Main --derivation=mirror <model> <service id> <package> <output dir>"
```

In smithy-build, add `"derivation": "mirror"` to the `scala-client-codegen` plugin settings. The default is `hearth`, and the generated code differs only in what its `given codec`s and `knownValues` call:

| | `mirror` | `hearth` (default) |
|---|---|---|
| Structures | `rt.ShapeCodec.struct[X](schema)` | `smithy.scala.hearth.HearthCodec.derived[X](schema)` |
| Unions | `rt.ShapeCodec.union[X](schema)` | `smithy.scala.hearth.HearthCodec.derived[X](schema)` |
| Enum values | `rt.ShapeCodec.enumValues[X]` | `smithy.scala.hearth.HearthCodec.enumValues[X]` |
| Dependencies | the runtime only | Hearth 0.4.7 and its Cross Quotes compiler plugin |
| Writing a field | `productElement(i)` on a `ShapeCodec[Any]` (boxing, casts) | a direct call, such as `w.writeString(member, value.name)` |
| Reading a structure | an `Array[Any]`, then `Tuple.fromArray` | one typed `var` per field, then the constructor |
| Default values | a separate quoted macro (`Defaults.of`) | Hearth's `Parameter.defaultValue` |
| Recursion | implicit search, by-name givens, runtime thunks | one helper `def` per type, declared before its body |
| Overriding a field type | not possible | a codec in implicit scope wins |
| A type it can't handle | the first missing given, from inside an inline expansion | every failure, each with its reasons, and a hint about logging |
| Derivation log | none | `import smithy.scala.hearth.debug.logDerivation`, or `-Xmacro-settings:smithy.scala.hearth.logDerivation=true` |

`scripts/generate-scala-clients.sh` also generates Mirror-derived copies of the DynamoDB and Weather clients (packages `example.mirror.*`) into the root project's tests. [ParitySpec](../../examples/integration/src/test/scala/example/ParitySpec.scala) checks that both derivations write the same JSON and read each other's, for:
- recursive `AttributeValue` items;
- unknown union members;
- missing required members (the same error);
- defaults, sparse lists, `Unit` union members and timestamps.

Where Hearth sits in that picture: it runs only at compile time, and what it produces is the shape codec, the walk in the diagram under [Schema, shape codec and format codec](#schema-shape-codec-and-format-codec). At run time there is no Hearth code on the path, and the format codecs never see it:

```text
┌─ 1. Generator  (sbt codegen: build time) ──────────────────────────────────────────────────────┐
│ reads the Smithy model and writes Day.scala: the same two lines for every shape                │
│   lazy val schema = rt.Schema.aggregate(ShapeId("example.weather", "Day"), …)(members…)        │
│   given codec: rt.SchemaCodec[Day] = smithy.scala.hearth.HearthCodec.derived[Day](schema)      │
│   (or ShapeCodec.struct[Day](schema) with --derivation=mirror)                                 │
└─────────────────────────────────────────────────────┬──────────────────────────────────────────┘
                                                      ▼
┌─ 2. Scala compiler + Hearth macro (compile time) ──────┐  ┌─ or --derivation=mirror ───────────┐
│ HearthCodec.derived[Day] is a macro. It looks at Day   │  │ ShapeCodec.struct[Day] instead:    │
│ and, for each field, tries in order:                   │  │ inline code over Scala 3's Mirror, │
│   1. a codec already in scope (a user override)        │  │ no macro library.                  │
│   2. a Smithy simple type   3. an Option               │  │                                    │
│   4. a list or a map        5. a value type            │  │ Generic: productElement(i),        │
│   6. a case class   7. a union (enum or sealed type)   │  │ Array[Any] and casts; a separate   │
│ It emits one write_Day and one read_Day helper,        │  │ macro for defaults; slower to      │
│ declared before their bodies (so recursion works),     │  │ compile on big services.           │
│ or one error listing every field that failed.          │  │                                    │
│                                                        │  │                                    │
└─────────────────────────────────────────────────────┬──┘  └────────────────────────────────────┘
                                                      ▼
┌─ 3. Compiled into Day's class (run time) ──────────────────────────────────────────────────────┐
│ write_Day(w, s, v) = w.writeStruct(s) { w =>                                                   │
│   v.date.foreach(w.writeTimestamp(s.members(0), _))    // a direct, typed call per field       │
│   v.copy_.foreach(w.writeString(s.members(1), _)) }    // no productElement, no boxing         │
│ read_Day(r, s) = a typed var per field, one r.readStruct pass, then Day(date, copy_)           │
│ given codec = HearthCodec.instance(s, write_Day, read_Day, absent): a ShapeCodec[Day]          │
│ Hearth did its work in step 2: the compiled code calls only HearthCodec.instance               │
└─────────────────────────────────────────────────────┬──────────────────────────────────────────┘
                                                      ▼
┌────────────────────────────────────────────────────────────────────────────────────────────────┐
│ used like any ShapeCodec (first diagram): it only ever talks to a ShapeWriter or ShapeReader   │
└────────────────────────────────────────────────────────────────────────────────────────────────┘
```

In short:
- **The generator** decides what each shape *is* and writes its schema.
- **Hearth**, at compile time, writes the code that walks a shape.
- **The format codecs** decide what the walk turns into: JSON, Avro or ZIO Blocks.

Hearth and the format codecs never meet; they connect only through the `ShapeWriter` / `ShapeReader` interface. The code in box 3 is simplified: the real expansion also handles defaults and required-member errors, but it keeps the same form, one direct, typed call per field.

### How it works

**Why have a second one.** The `Mirror` derivation above works, with the costs it lists. Hearth's checklist describes the alternative a production library would use, and it fixes those costs:
- Every field went through `productElement(i)` on a `ShapeCodec[Any]`, so values were boxed and cast.
- Reads went through `Array[Any]` and `Tuple.fromArray`.
- Recursion relied on implicit search, by-name givens and runtime thunks.
- Default values needed a second, hand-written quoted macro.
- A type with no codec failed with a bare "no given instance" error from deep inside an inline expansion.
- Nothing could override how one field type was written.

**In short.** Generated code still has one line per type, `given codec = smithy.scala.hearth.HearthCodec.derived[X](schema)`. The macro behind it works like this:

- **It walks the type itself.** For each type it tries, in order:
  1. a codec someone provides;
  2. a Smithy simple type;
  3. an `Option`;
  4. a list or map;
  5. a value type (an `AnyVal` class or an opaque type), written as the value it wraps;
  6. a structure;
  7. a union.

  Each rule that doesn't apply records why.
- **Writes and reads are direct calls,** such as `w.writeString(member, value.name)`. The `Mirror` derivation's `productElement`, `ShapeCodec[Any]`, `Array[Any]` and casts don't appear. Reads use one typed `var` per field and a single pass over the input.
- **Each type is derived once.** It gets a helper `def` per direction, declared before its body, so recursive types call their own helper. No implicit-search, by-name or thunk workaround is needed.
- **Users can override any field type.** A codec in scope is used instead of deriving one. The library's own fallback instances are skipped, and so is the type being derived.
- **Default values come from Hearth's case-class support,** so it doesn't need the `Mirror` derivation's separate `Defaults` macro.
- **Errors are reported together.** Every failing field or case appears in one compile error, each with its reason and a hint about logging.

The details:

[HearthCodecMacrosImpl.scala](../../modules/derivation/hearth/src/main/scala/smithy/scala/hearth/internal/HearthCodecMacrosImpl.scala) is one Hearth macro, a Scala 3 adapter over shared logic, written with Hearth's Cross Quotes (`Expr.quote` / `Expr.splice`):

- **It walks the type itself.** For each type it tries rules in order:
  1. a codec someone provides (`Expr.summonImplicitIgnoring`);
  2. a Smithy simple type, written with a direct call such as `w.writeString(member, value)`;
  3. an Option (`IsOption`);
  4. a list or a map (`IsCollection` and `IsMapOf`): elements are added to the collection's builder, and the builder becomes the collection through Hearth's `build` for that type. That is a plain constructor for `List`, `Vector` or `Map`, or a validating one: cats' `NonEmptyList` refuses an empty list with a `SerializationException` naming the member, and a missing one is reported missing instead of becoming empty;
  5. a value type (`IsValueType`): an `AnyVal` class, a Scala 3 opaque type, a Java boxed primitive, or a type a Hearth extension on the classpath recognises. It's written as the value it wraps. Reading wraps the value with the type's constructor; a smart constructor returning `Either[String, A]` validates while reading, and its `Left` becomes a `SerializationException` naming the member;
  6. a structure (`CaseClass`, with `caseFieldValuesAt` to write and `parConstruct` to build);
  7. a union (`Enum.parMatchOn`).

  Each rule that doesn't apply says why.
- **One helper `def` per type and direction.** `write_X(w, s, v)` and `read_X(r, s)` live in a `ValDefsCache` and are declared before their bodies are derived. Each type is derived once, and a recursive type calls its own helper.
- **Provided codecs come first.** The generated `given codec` of a nested type, or one a user writes, is used as is and cached in a `lazy val` of the instance. The library's own fallback givens are excluded from that search, and so is the type being derived.
- **Reading builds no temporary collections.** It declares one typed `var` per field (`ValDefs.createVar`), runs a single `readStruct`, and calls the constructor with `if (seen) value else <missing>`. A structure of more than 64 members keeps its values in two arrays instead: the callback captures every `var`, two for each member, and a JVM method takes at most 255 parameters.
- **Wide shapes compile.** [FlatCode.scala](../../modules/derivation/hearth/src/main/scala/smithy/scala/hearth/internal/FlatCode.scala), after Kindlings' `FlatNameDispatch`, keeps the generated code flat: one `List(...)` call for an enum's values, one `match` on the member's index (a JVM switch) to read a member, and local defs of 64 members each beyond that. Nesting one expression per member overflowed the compiler's stack at an enum of 200 values, a structure of 120 members or a union of 250; [WideShapesSpec](../../modules/derivation/hearth/src/test/scala/smithy/scala/hearth/WideShapesSpec.scala) covers sizes past the enum and structure limits.
- **Missing members.** A missing member gets, in order: its default value (Hearth reads the case class's default getters from `Parameter.defaultValue`); `null` for a Java boxed primitive; `None` (or the `absent` of a codec provided for that `Option`); an empty collection; a simple type's zero; a provided codec's `absent`; or a `SerializationException` naming it. A structure reads a JSON `null` member as missing (Smithy's rule), so a boxed `null` round-trips as `null`. Other value types get no zero: wrapping `""` in `RoomName` could break its invariant, and a smart constructor could reject it.
- **Errors are typed and collected.** Fields and cases are derived with `parTraverse`, and the write and read bodies side by side with `parTuple`, so every failure of both is reported in one compile error; a message both bodies produce appears once. The error is a small ADT, rendered once by `runToExprOrFail`, with a hint about logging.
- **The log is opt-in.** It's switched on by `import smithy.scala.hearth.debug.logDerivation` (which `-Wunused` counts as used), or by `-Xmacro-settings:smithy.scala.hearth.logDerivation=` with `true` (every expansion), a file (`Day.scala`), or one expansion's position (`Day.scala:12` or `Day.scala:12:41`, as the compile log prints it).
- **The timeout is configurable.** `-Xmacro-settings:smithy.scala.hearth.timeout=90` gives each expansion 90 seconds instead of 30, for big services on a loaded CI machine; a duration such as `90s` works too. An invalid value is a warning and the default is used; that warning sits at the expansion's position, where Scala 3's reporter then hides the expansion's log, so fix the value before reading the log. Settings can share one flag, separated by commas (`-Xmacro-settings:a=1,b=2`), or each have their own `-Xmacro-settings` flag.
- **Compile-time profiling comes with Hearth's runner.** `-Xmacro-settings:hearth.mioBenchmarkScopes=true` and `-Xmacro-settings:hearth.mioBenchmarkFlameGraphDir=<dir>` write one [speedscope](https://www.speedscope.app) flame graph per `HearthCodec.derived` call (for example `HearthDerivationSpec.scala_108_41_HearthCodec.derived.speedscope.json`). Its frames are the log's scopes (`write Booking`, `field room: RoomName`, ...), which shows where a large service's compile time goes.
- **Instances come from a factory.** They're built through `HearthCodec.instance(schema, write, read, absent)` from lambdas, not one anonymous class per type.

`HearthCodec.enumValues[E]` is a second, small macro on the same base. It lists an enum's singleton cases (`Expr.singletonOf`), which is every value but `UnknownValue(raw)`.

**What it changed.**

- **Generated code is still one line per type:** `given codec: rt.SchemaCodec[X] = smithy.scala.hearth.HearthCodec.derived[X](schema)`. Default values need no separate macro.
- **Writes and reads are direct calls**, with no `productElement`, no `Array[Any]` and no casts.
- **Users can override a field type.** [HearthDerivationSpec](../../modules/derivation/hearth/src/test/scala/smithy/scala/hearth/HearthDerivationSpec.scala) gives `Celsius` its own codec (written as `"21.5C"`), and the derived `Reading` codec uses it. A codec for an `Option` type is used the same way, for members, list elements and map values: its `isEmpty` says which values a structure leaves out and a collection writes as `null`.
- **Value types are written as what they wrap.** In the same spec, `RoomName(value: String) extends AnyVal` and `opaque type Seats = Int` are written as `"hall"` and `12`, not as `{"value": ...}`, and `opaque type Iban = String` with a validating `Iban.from(text): Either[String, Iban]` rejects bad input on read: `Invalid value for test#Booking$iban: an IBAN starts with two letters`. Chimney handles value types the same way, through Hearth's `IsValueType`.
- **Libraries plug in without changes here.** Hearth extensions on the classpath add types to `IsValueType` and `IsCollection`, and the derivation picks them up. [KindlingsIntegrationSpec](../../modules/derivation/hearth/src/test/scala/smithy/scala/hearth/KindlingsIntegrationSpec.scala) puts two [Kindlings](https://github.com/kubuszok/kindlings) integrations on the test classpath: an Iron refined type (`String :| MinLength[3]`) is written as a string and checked on read, and a cats `NonEmptyList` is a list that can't be empty. Kindlings also has integrations for Neotype, Newtype and Refined.
- **Recursive case classes need nothing special.** `case class Tree(name: String, children: List[Tree])` derives as is, and round-trips.
- **Errors arrive all at once**, each with its reason:

  ```text
  HearthCodec.derived failed for smithy.scala.hearth.HearthDerivationSpec.Unsupported:
  scala.collection.immutable.Map[scala.Int, java.lang.String]: Smithy maps have String keys, but this one has scala.Int
  No rule could derive a codec for java.util.UUID:
    - not a provided ShapeCodec: none in implicit scope
    - not a Smithy simple type: not one of them
    - not an Option: not an Option
    - not a list or a map: not a collection
    - not a value type: not a value type
    - not a structure: java.util.UUID is not a case class
    - not a union: java.util.UUID is not sealed, not an enumeration, and not a union type
  See how it was derived with: import smithy.scala.hearth.debug.logDerivation, or the scalac option -Xmacro-settings:smithy.scala.hearth.logDerivation=true
  ```

- **The log shows every decision**, for example:

  ```text
  ├ field temperature: smithy.scala.hearth.HearthDerivationSpec.Celsius:
  │ └ write smithy.scala.hearth.HearthDerivationSpec.Celsius:
  │   ├ [Info]  Using the provided smithy.scala.runtime.ShapeCodec[smithy.scala.hearth.HearthDerivationSpec.Celsius]
  │   └ [Info]  smithy.scala.hearth.HearthDerivationSpec.Celsius: handled as a provided ShapeCodec
  ```

- **Methods stay small.** Of 17,081 methods in the compiled SQS and DynamoDB companions, none exceeds the 8,000-byte limit above which HotSpot won't JIT-compile a method. The largest, `TableDescription`'s read helper, is 1,260 bytes.

### Costs of the Hearth derivation

- **A dependency and a compiler plugin.** Hearth 0.4.7 and its Cross Quotes plugin are built for Scala 3.3.9, and Hearth's own CI runs them on Scala 3.9.0, the version this build uses. A plugin depends on compiler internals, so a compiler upgrade can need a Hearth upgrade. Keeping it in its own module keeps that out of the runtime.
- **Captured variables.** The read side's per-field `var`s are captured by the `readStruct` callback, so Scala boxes each in a small `ObjectRef` or `BooleanRef` per call. Nothing here measures throughput.
- **Expansion time.** Each derivation runs in Hearth's `MIO` with a 30-second timeout. In two clean builds, the 544 Hearth-derived example files compiled in 19 and 11 seconds; the `Mirror` version took 42 in the earlier measurement.

### Alternatives to Hearth

Hearth's main selling point is writing a macro once and having it work on both Scala 2.13 and Scala 3. This repo is Scala 3 only, so it gets little from that. What it does use Hearth for is turning a case class into calls to `ShapeWriter` and `ShapeReader`, and there are several other ways to do that:

| Option | How it works | Good | Less good |
|---|---|---|---|
| **Codecs written by the generator** | `ScalaClientGenerator` writes each `SchemaCodec` out in full, member by member, as plain code | No macros and no derivation dependency. Should compile fast (nothing to expand), you can step through it in the debugger, and errors point at real lines. [smithy4s](https://disneystreaming.github.io/smithy4s/) does this: it writes every schema out explicitly. | The generator gets bigger, and the generated files are longer |
| **Scala 3 `Mirror` + `inline`** | What `--derivation=mirror` already does ([above](#mirror-derivation-for-structures)) | No dependency, standard Scala 3 | Generic inline code compiles slowly on huge services such as DynamoDB and Cognito (42 s against Hearth's 11–19 s, see [Costs of the Hearth derivation](#costs-of-the-hearth-derivation)). Defaults need a separate macro, and errors are poor. |
| **Raw `scala.quoted` macros** | A hand-written macro using `Quotes` and the reflection API | Full control, generates the tightest code, Scala 3 only | The most code to write and maintain, and the reflection API is low-level. Hearth is largely a friendlier layer over this. |
| **[Magnolia](https://github.com/softwaremill/magnolia)** (SoftwareMill) | You write `join` (for case classes) and `split` (for sealed types), and it derives a type class | Mature and widely used. Gives you annotations, default values and type names. A good fit for a `SchemaCodec[A]` type class. | Builds the codec at runtime through its own abstractions, so it's a bit slower than a direct macro |
| **[shapeless-3](https://github.com/typelevel/shapeless-3)** (Typelevel) | Generic programming over `Mirror`, as used by [kittens](https://github.com/typelevel/kittens) | Fits the FP/Typelevel style | Steep learning curve; for this job it's `Mirror` with more ceremony |
| **ZIO Blocks `Schema.derived`** | Derive a ZIO Blocks schema for each shape and use its format codecs directly | One derivation covers every format | We'd lose control of the wire format: Smithy's JSON rules (`@jsonName`, how timestamps and unions are written, sparse lists) would have to fit their model. Their Thrift and XML codecs also can't read a `DynamicValue` back ([Other formats through ZIO Blocks](#other-formats-through-zio-blocks)). |
| **[jsoniter-scala](https://github.com/plokhotnyuk/jsoniter-scala) macros** | A compile-time JSON codec for each type | The fastest JSON on the JVM | JSON only, so it doesn't fit the format-neutral `ShapeWriter` design |

**Which fits this project:**

1. **Long term: codecs written by the generator.** The generator already knows every member, trait and protocol rule, so the macro only rebuilds information the generator threw away. Writing the codecs out removes the Hearth dependency and its compiler plugin, and should compile faster on the big AWS services (not measured yet).
2. **Keep `Mirror`** as the no-dependency fallback. It already exists, and [ParitySpec](../../examples/integration/src/test/scala/example/ParitySpec.scala) checks it against Hearth.
3. **Magnolia** only for a hand-written type class over user-defined types outside generated code.

ZIO Blocks derivation and jsoniter-scala are better used as *format* codecs underneath our own shape codec, which is how the [format bridge](#other-formats-through-zio-blocks) already works, than as the shape codec itself.

## Using a generated client

```scala
import java.net.URI
import smithy.scala.runtime.*
import example.sqs.*

val sqs = SQSClient(
  ClientConfig(
    region = "us-east-1",
    endpoint = Some(URI.create("https://127.0.0.1:9297")), // omit for https://sqs.<region>.amazonaws.com
    // The default, shown for clarity: the AWS chain on this client's transport. See "Credentials" below.
    credentials = CredentialsProvider.Default
  )
)

val sent = sqs.sendMessage(SendMessageRequest(queueUrl = "https://127.0.0.1:9297/000000000000/orders", messageBody = "hello", delaySeconds = Some(5)))

try sqs.sendMessage(SendMessageRequest(queueUrl = "missing", messageBody = "x"))
catch { case e: QueueDoesNotExist => println(e.smithyMetadata.flatMap(_.requestId)) }

val allQueues = sqs.listQueuesPaginator(ListQueuesRequest()).flatMap(_.queueUrls.getOrElse(Nil)).toList
```

To talk to the [AWS Emulator](../aws-emulator/README.md), pass `transport = JavaHttpTransport(sslContext = Some(ctx))` with an `SSLContext` that trusts its certificate.

### Credentials

`ClientConfig.credentials` defaults to `CredentialsProvider.Default`. Each client replaces it with `CredentialsProvider.defaultChain()`, built on the client's own `transport` and `clock`. That is the AWS SDKs' chain, in their order, in [Credentials.scala](../../modules/runtime/auth/src/main/scala/smithy/scala/runtime/auth/Credentials.scala):

| Order | Provider | Configured by | Where it's used |
|---|---|---|---|
| 1 | `fromEnvironment` | `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY`, `AWS_SESSION_TOKEN` | CI, local runs |
| 2 | `webIdentity` | `AWS_WEB_IDENTITY_TOKEN_FILE`, `AWS_ROLE_ARN`, `AWS_ROLE_SESSION_NAME` | EKS IRSA, GitHub Actions OIDC |
| 3 | `profile` | `AWS_PROFILE` (else `default`) in `~/.aws/credentials` and `~/.aws/config` | developer machines |
| 4 | `container` | `AWS_CONTAINER_CREDENTIALS_RELATIVE_URI` or `_FULL_URI`, `AWS_CONTAINER_AUTHORIZATION_TOKEN[_FILE]` | ECS tasks, EKS Pod Identity |
| 5 | `instanceMetadata` | IMDSv2 at `169.254.169.254`; `AWS_EC2_METADATA_DISABLED`, `AWS_EC2_METADATA_SERVICE_ENDPOINT` | EC2 |

A profile resolves in this order:
- **`role_arn` with `web_identity_token_file`:** `AssumeRoleWithWebIdentity`.
- **`role_arn` with `source_profile` or `credential_source`:** `AssumeRole`, signed with the source's credentials. `source_profile` is resolved recursively, and a loop is an error. `credential_source` is `Environment`, `EcsContainer` or `Ec2InstanceMetadata`. `external_id` and `role_session_name` are passed on.
- **`sso_session` or `sso_start_url`:** IAM Identity Center's `GetRoleCredentials`, with the token `aws sso login` cached under `~/.aws/sso/cache`.
- **`credential_process`:** the command's JSON output.
- **The static keys.**

How the pieces behave:
- **Chain:** a provider that isn't configured throws `CredentialsUnavailable`, and the chain moves on to the next one. If none is configured, the error lists what each provider looked for. A provider that is configured but fails throws `CredentialsException`, and the chain stops there. For example, STS refusing the role is reported; it doesn't fall through to the instance role, a different identity.
- **Cache:** `cached` keeps the credentials; ones without an `expiration` are fetched once. From 5 minutes before their `expiration`, the first call to arrive refreshes them while the other calls keep getting the current ones; if the refresh fails, that call still gets the current credentials and the next call tries again. Only when there are none yet, or they have expired, does every call wait, while one thread fetches them. Pass `background = CredentialsProvider.refreshThread` to refresh on a daemon thread instead, so no call waits. These are aws-sdk-java-v2's `CachedSupplier` defaults: `OneCallerBlocks`, with `NonBlocking` opt-in (`asyncCredentialUpdateEnabled`).
- **Profile:** `profile(...)` keeps the provider its files describe (an assumed role's credentials included, behind `cached`), and reads the files again when their modification time changes, checked at most once a second. aws-sdk-java-v2's `ProfileCredentialsProvider` does the same through `ProfileFileSupplier.reloadWhenModified`.
- **Per client:** the client asks `ClientConfig.credentials` on every call and keeps nothing itself, as the AWS SDKs do: the provider decides what to cache. The default chain is cached already.
- **Signing key:** SigV4 derives its key with four HMACs, and the key only changes with the UTC day, the secret key, the region and the service. [SigningKeyCache](../../modules/runtime/auth/src/main/scala/smithy/scala/runtime/auth/SigningKeyCache.scala) keeps it for the rest of that day: one cache for the whole process, keyed on (secret, region, service), at most 300 entries with the oldest dropped first. This is aws-sdk-java-v2's `V4SigningKeyCache`.
- **STS:** the two operations are plain Query-protocol forms, built by hand, with the response parsed by `XmlCodec`. Their endpoint is `AWS_ENDPOINT_URL_STS`, then `AWS_ENDPOINT_URL`, then `https://sts.<region>.amazonaws.com`.
- **TLS:** with the default, calls to STS and to IAM Identity Center go through the client's `transport`, so a client that trusts the emulator's CA assumes roles through it too. A provider built by hand uses the `transport` passed to it. The container and IMDS providers keep their own short-timeout transports: those endpoints are local and plain HTTP.
- **Re-read files:** the web identity token file and the container authorization token file are read on every refresh, because Kubernetes and ECS rotate them in place.
- **Container URIs:** a full URI over plain HTTP must point at a loopback address or one of the container agents' addresses (`169.254.170.2`, `169.254.170.23`, `fd00:ec2::23`), so credentials never cross the network in clear.

```scala
// A named profile, with STS behind the emulator's certificate:
val creds = CredentialsProvider.profile(Some("app"), transport = emulatorTransport)
// An explicit chain, without instance metadata:
val chain = CredentialsProvider.cached(CredentialsProvider.chain(CredentialsProvider.environment, CredentialsProvider.profile()))
```

### Retries, and a wrong clock

`RetryStrategy` makes at most 3 attempts, with a random pause that grows each time. It retries throttling, transient codes, the statuses 429, 500, 502, 503 and 504, errors the model marks `@retryable`, and network failures. Every attempt is signed again, with the time of that attempt.

- **A refused certificate isn't retried.** `TransportException.isCertificateFailure` is true when the server's certificate isn't trusted, has expired or is for another host. The next attempt would get the same certificate.
- **A wrong clock is corrected.** SigV4 puts the time in the signature, and AWS refuses a request whose time is too far from its own. When a refusal can come from a wrong clock (`RequestTimeTooSkewed`, `RequestExpired`, `RequestInTheFuture`, `InvalidSignatureException`, `SignatureDoesNotMatch`, `AuthFailure`) and the response's `Date` header is at least 4 minutes from the time the request was signed with, the client takes over the difference and tries again at once. It keeps the difference, so its later calls are signed with the right time from the start. The codes and the 4 minutes are aws-sdk-java-v2's ([ClockSkew.scala](../../modules/runtime/client-runtime/src/main/scala/smithy/scala/runtime/ClockSkew.scala)).
- **A wrong secret key isn't retried** when the clock is right, although `SignatureDoesNotMatch` is on that list.

## Tests

| Test | What it checks |
|---|---|
| [CredentialsSpec](../../modules/runtime/auth/src/test/scala/smithy/scala/runtime/auth/CredentialsSpec.scala) | Every credential provider against stub servers and temporary files: the chain's skip-or-stop rule, the cache's refresh window (one caller, or the background thread), both profile files (kept, and read again when changed), `credential_process`, `source_profile` (signed `AssumeRole`, loops), STS errors, SSO, web identity token rotation, container URIs and tokens, and IMDSv2. |
| [ClientCredentialsSpec](../../modules/runtime/client-runtime/src/test/scala/smithy/scala/runtime/ClientCredentialsSpec.scala) | Which credentials a client uses: the default chain calls STS through the client's transport, and an explicit provider is kept. |
| [EmulatorCredentialsSpec](../../examples/integration/src/test/scala/example/EmulatorCredentialsSpec.scala) | A `role_arn` + `source_profile` profile against the AWS Emulator's STS: it assumes a role created for the test, then signs an SQS call with the session credentials. Skipped when the emulator isn't running. |
| [EmulatorSuite](../../examples/integration/src/test/scala/example/EmulatorSuite.scala) and the `Emulator…Spec`s | The generated SQS, DynamoDB, KMS, Secrets Manager, IAM, Elastic Load Balancing v2 and Cognito clients against the AWS Emulator: values stored and read back, modelled errors, paginators, a lost answer whose retry takes effect once, a wrong clock, a wrong key and an untrusted certificate. Skipped when the emulator isn't running. |
| [ClockSkewSpec](../../examples/integration/src/test/scala/example/ClockSkewSpec.scala) | A client whose clock is slow or fast: it is corrected once and stays corrected, and a wrong key isn't retried as if it were the clock. |
| [RetryStrategySpec](../../modules/runtime/client-runtime/src/test/scala/smithy/scala/runtime/RetryStrategySpec.scala) | Which statuses, codes and network failures are retried. |
| [SigV4Spec](../../modules/runtime/auth/src/test/scala/smithy/scala/runtime/auth/SigV4Spec.scala) | Signatures from the AWS SigV4 test suite (`get-vanilla`, `post-vanilla`, `get-vanilla-query-order-key`) session tokens, and whitespace in header values. |
| [SigningKeyCacheSpec](../../modules/runtime/auth/src/test/scala/smithy/scala/runtime/auth/SigningKeyCacheSpec.scala) | The signing-key cache: one UTC day per key, each part of the key, copies in and out, the oldest entry evicted first, and `get-vanilla` still signed right the day after a key was cached. |
| [JsonCodecSpec](../../modules/codecs/json/src/test/scala/smithy/scala/runtime/codecs/JsonCodecSpec.scala) | `@jsonName` and `@timestampFormat` per protocol settings, `NaN`, base64 blobs, skipping unknown fields. |
| [ScalaClientGeneratorSpec](../../modules/codegen/cli/src/test/scala/smithy/scala/codegen/ScalaClientGeneratorSpec.scala) | Generator output for a small model, rejection of unsupported protocols, and a run through `SmithyBuild` as a plugin. |
| [HearthDerivationSpec](../../modules/derivation/hearth/src/test/scala/smithy/scala/hearth/HearthDerivationSpec.scala) | The Hearth derivation: a user-provided codec wins, a recursive case class derives as is, and an unsupported type reports every reason in one error. |
| [ParitySpec](../../examples/integration/src/test/scala/example/ParitySpec.scala) | Both derivations on the same generated types (the default Hearth clients and their Mirror copies) write the same JSON and read each other's. |
| [DerivationSpec](../../examples/integration/src/test/scala/example/DerivationSpec.scala) | The derived codecs on the generated clients: default values, error correction, enum values, union ordinals, recursive round-trips, and the compile error from `TypeRegistry.of`. |
| [AvroSchemaCodecSpec](../../modules/codecs/avro/src/test/scala/smithy/scala/runtime/codecs/AvroSchemaCodecSpec.scala) | Avro for the shape: round-trips (recursive unions, `@sparse` nulls, microsecond timestamps), the derived Avro schema, Apache Avro's `GenericDatumReader` reading our bytes and our reader reading `GenericDatumWriter` output, and sizes against the other codecs. |
| [FormatBridgeSpec](../../modules/codecs/zio-blocks/src/test/scala/smithy/scala/runtime/codecs/FormatBridgeSpec.scala) | Generated DynamoDB and Weather shapes written as ZIO Blocks JSON, MessagePack, Avro and YAML and read back. Also checks the JSON text, Thrift writing only, and the `DynamicValue` shape. |
| [ProtocolComplianceSpec](../../modules/protocol-tests/src/test/scala/protocoltests/ProtocolComplianceSpec.scala) | Smithy's protocol compliance tests for restJson1, rpcv2Cbor, awsQuery, awsJson1_0 and awsJson1_1, every client request and response test case ([above](#protocol-compliance-tests)). |
| [AwsQueryClientSpec](../../examples/integration/src/test/scala/example/AwsQueryClientSpec.scala) | The generated IAM and Elastic Load Balancing v2 clients against a local server: forms, XML lists, nested structures, enums, timestamps, paginators, `@awsQueryError` codes, and the exchanges recorded from the AWS Emulator. |
| [XmlCodecSpec](../../modules/codecs/xml/src/test/scala/smithy/scala/runtime/codecs/XmlCodecSpec.scala) | The XML parser refuses external entities (XXE) and entity expansion. |
| [OverHttpSpec](../../modules/protocol-tests/src/test/scala/protocoltests/OverHttpSpec.scala) | One restJson1 and one rpcv2Cbor call through the whole client against a local server. |
| [GeneratedClientSpec](../../examples/integration/src/test/scala/example/GeneratedClientSpec.scala) | The generated SQS, DynamoDB and Weather clients against a local server: wire format, signing, modelled and unknown errors, retries, paginators, recursive unions, idempotency tokens, `rpcv2Json` paths and Unit input. |

Run them all with `sbt --client test` from the root, which aggregates every module.

## What it leaves out

- **Protocols:** `awsJson1_0`, `awsJson1_1`, `rpcv2Json`, `rpcv2Cbor`, `restJson1` and `awsQuery`. The generator refuses other services and names their protocol, so S3 or EC2 need `restXml` or `ec2Query` support first. There are no `@httpChecksumRequired` / `@httpChecksum` and no `@requestCompression`.
- **Endpoints:** no rules engine. An explicit endpoint wins; otherwise `https://<endpointPrefix>.<region>.amazonaws.com`. That's wrong for global services such as IAM (`https://iam.amazonaws.com`, region `us-east-1`), which need the endpoint set. FIPS, dual-stack and partitions other than `aws` aren't handled.
- **Credentials:** the default chain [above](#credentials), with gaps. An expired SSO token isn't refreshed (run `aws sso login`). There is no IMDSv1 fallback, and no retries inside the container and IMDS providers (the cache retries on the next call). A role assumed from a profile always gets STS's default session length.
- **Streaming:** no event streams (such operations are skipped) and no streaming bodies: a `@streaming` blob payload works, but is held in memory.
- **API style:** calls are blocking. They run well on virtual threads, but there is no async or effect-typed API.
- **Not generated:** waiters, client-side validation beyond `@required` being a non-optional type, and endpoint discovery (DynamoDB doesn't need it).
- **Error correction:** a required member missing from a response gets its `@default` if it has one, otherwise a zero value, as the Smithy spec suggests. A missing required structure is the exception: it fails deserialization.

For production Scala clients, [smithy4s](https://disneystreaming.github.io/smithy4s/) is the established generator; it's already in this playground's `project/plugins.sbt`.

Back to [the overview](README.md).
