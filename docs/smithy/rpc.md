# RPC: how one service calls another

Once a system is split into services, they have to cooperate: ask each other for data, and ask each other to do things. RPC (Remote Procedure Call) is one answer to how they do that, and the most common one. It answers a narrower question, though: **how does one service ask another to do something now, and wait for the answer?** Its trick is to make that request look like an ordinary function call.

Services also communicate in ways that aren't RPC, such as queues and events, where nobody waits. This page places RPC among them, then covers what an RPC system is made of, what the network adds that a local call never has to handle, and how this repo's clients are RPC.

For the wire formats themselves (`awsJson1_0`, `rpcv2Json`, JSON-RPC 2.0, gRPC) and how RPC differs from REST, see [HTTP, data formats and protocols](http-and-formats.md#rpc-and-rest-are-styles-not-protocols).

## Interprocess communication: two axes first

Interprocess communication (IPC) is how services exchange data. Before choosing a protocol, place each interaction on two axes (as in Chris Richardson's *Microservices Patterns*, chapter 3):
- **How many receivers?** In a **one-to-one** interaction, exactly one service handles each request. In a **one-to-many** interaction, several services handle each message.
- **Does the caller wait?** In a **synchronous** interaction, the caller expects a timely response and may block until it arrives. In an **asynchronous** one, the caller doesn't block, and the response, if there is one, comes later.

| | One-to-one | One-to-many |
|---|---|---|
| **Synchronous** | Request/response | (none: one caller can't sensibly block on many receivers) |
| **Asynchronous** | Asynchronous request/response; one-way notification | Publish/subscribe; publish/async responses |

The five interaction styles:
- **Request/response:** the caller sends a request and waits for the reply. *Get the forecast for Oslo.*
- **Asynchronous request/response:** the caller sends a request and carries on; the reply arrives later, matched to the request by an id. *Start a report; be told when it's ready.*
- **One-way notification:** the caller sends a request and expects no reply. *Record this audit entry.*
- **Publish/subscribe:** the sender announces something, and any number of subscribers react, each in their own way. *A transfer was created.*
- **Publish/async responses:** the sender publishes a request and collects the replies that arrive within a time limit. *Ask every FX provider for a quote, and take the best one within two seconds.*

Only then pick the mechanism:

| Interaction style | Typical mechanisms |
|---|---|
| Request/response | RPC (gRPC, Smithy's `rpcv2Json` and `awsJson1_0`), REST (`restJson1`) |
| Asynchronous request/response | A request on a queue with a reply queue and a correlation id; or HTTP `202 Accepted`, then polling or a callback (webhook) |
| One-way notification | A message on a queue (SQS `SendMessage`); or an HTTP call answered with `202` and nothing else |
| Publish/subscribe | A topic: SNS (often fanned out to SQS queues), Kafka, EventBridge |
| Publish/async responses | A request published to a topic, with the replies gathered from a reply queue until a timeout |

Two things follow from the grid:
- **RPC covers one cell.** Request/response is where RPC belongs, which is why RPC answers only part of "how do services communicate?". The other four styles need a broker, or at least a way to deliver a reply later.
- **Synchronous describes the interaction, not the transport.** HTTP can carry an asynchronous interaction (`202` and a callback), and a caller can block on a reply queue, which makes a queue-based exchange synchronous. Decide the style first, then pick a transport that fits it.

## The ways services communicate

![Synchronous communication (immediate, response-based interactions such as HTTP and gRPC) and asynchronous communication (flexible, non-immediate interactions over messaging protocols such as Kafka) around the services they connect](images/sync-vs-async.png)

The two halves of that picture are the "does the caller wait?" axis: on the synchronous side the caller gets its answer in the same interaction (HTTP, gRPC); on the asynchronous side a broker such as Kafka carries messages and the answer, if any, comes later. The same choices, seen as concrete mechanisms:

| Style | How it works | Does the caller wait? | Must the other side be up? | Examples |
|---|---|---|---|---|
| **RPC** | Call a named operation with arguments; get a result or an error back | yes | yes | gRPC, Thrift, JSON-RPC 2.0, Smithy's `awsJson1_0` and `rpcv2Json` |
| **REST** | Act on resources (URLs) with HTTP's methods; get a representation back | yes | yes | `restJson1`, `restXml`, most public HTTP APIs |
| **Messaging (queues)** | Put a message on a queue; one consumer handles it later | no | no: the queue holds the message | SQS, RabbitMQ |
| **Events (publish/subscribe)** | Announce that something happened; any number of subscribers react | no | no | SNS, Kafka, EventBridge |
| **Streaming** | Keep a connection open and send messages either way | depends | yes | gRPC streams, WebSockets, Smithy event streams |
| **Shared database** | Both services read and write the same tables | no | the database must be | Best avoided between services: the tables become an API that nobody versions |

RPC and REST are both **request/response**: the caller is blocked until the answer arrives, and fails if the other side is down. Messaging and events are **asynchronous**: the sender hands off the work and moves on, and the two services don't even have to be running at the same time.

The styles combine. SQS is a messaging service, but you put a message on the queue with `SendMessage`, which is itself an RPC call (`awsJson1_0`): the call to the queue is synchronous, and delivery to the consumer is not.

## What RPC is

The idea, usually traced to Birrell and Nelson's 1984 paper "Implementing Remote Procedure Calls", is to make a call to another process look like a local procedure call. Generated code on each side, called **stubs**, hides the network:

```text
┌─ Caller (service A) ────────────────────┐              ┌─ Service (service B) ───────────────────┐
│ client.getForecast(input)               │              │ def getForecast(input): Output          │
│   looks like a local call               │              │   ordinary code, unaware of the network │
│                                         │              │                                         │
│ Client stub (generated): encodes the    │ ──request──► │ Server stub (generated): decodes the    │
│ input, sends it, waits, decodes the     │ ◄─response── │ input, calls the handler, encodes the   │
│ output or the error                     │              │ output or the error                     │
└─────────────────────────────────────────┘              └─────────────────────────────────────────┘
```

Every RPC system, from Sun RPC and CORBA to gRPC and Smithy, needs the same pieces:

| Piece | Its job | In gRPC | In Smithy (this repo) |
|---|---|---|---|
| Interface definition | Both sides agree on the operations and their types | a `service` in a `.proto` file | `service` and `operation` shapes in a model |
| Stubs | Generated code that makes the call look local | `protoc` plugins | [`ScalaClientGenerator`](../../modules/codegen/scala-client/src/main/scala/smithy/scala/codegen/ScalaClientGenerator.scala) (client side only) |
| Naming the operation | Which procedure to run | the path, `/package.Service/Method` | the protocol: the `X-Amz-Target` header (`awsJson1_0`) or the path `/service/Weather/operation/GetForecast` (`rpcv2Json`) |
| Serialization | Arguments and results as bytes | Protobuf | a codec: JSON, CBOR |
| Transport | Moving the bytes | HTTP/2 | HTTP/1.1 or HTTP/2 |
| Errors | How a failure comes back, and which one it was | `grpc-status` in trailers | error shapes, named by `__type` or `X-Amzn-Errortype` |

The interface definition is what makes RPC work between teams: it is the contract, and both stubs are generated from it, so neither side writes serialization by hand.

### How it looks local: the stub

RPC isn't a kind of socket; it sits on top of one. A TCP socket only carries bytes both ways, a wire protocol such as HTTP says where each message ends, and a wire format such as JSON turns values into bytes. RPC adds the meaning: this message is "call operation X with these arguments", and that one is "here's the result" or "here's the error".

The trick is generated code called a **stub** (or client proxy). It has the same signature as the real method, but its body does network I/O instead of the work. A sketch of what a generator could write for an `awsJson1_0` service:

```scala
// What you call:
trait Inventory {
  def getItem(in: GetItemInput): GetItemOutput
}

// What the generator writes for the client side:
final class InventoryClient(http: HttpClient, codec: Codec) extends Inventory {
  def getItem(in: GetItemInput): GetItemOutput = {
    val body    = codec.serialize(w => GetItemInput.write(in, w))  // 1. arguments → bytes
    val headers = Map("X-Amz-Target" -> "Inventory.GetItem")       //    which operation
    val reply   = http.post("/", headers, body)                    // 2. send, wait
    if (reply.status == 200)
      codec.deserialize(reply.body)(GetItemOutput.read)            // 3. bytes → result
    else
      throw decodeError(reply)                                     // 4. remote error → exception
  }
}
```

The caller writes `client.getItem(GetItemInput("A-100"))` and gets back a `GetItemOutput` or an exception, just like a local call. All the networking is inside the method body.

The server has the mirror image, often called a skeleton or dispatcher. It:
1. reads the operation name (`Inventory.GetItem`);
2. decodes the arguments;
3. calls the real implementation;
4. encodes the result or the error and sends it back.

This repo's generated stubs are shorter than the sketch because the four steps live in a shared runtime: each method is one call to the pipeline, as [RPC in this repo](#rpc-in-this-repo) shows. What the illusion can't hide is in [What a local call never has to deal with](#what-a-local-call-never-has-to-deal-with).

## Remote Procedure Invocation: REST vs gRPC

*Microservices Patterns* calls the request/response cell's pattern **Remote Procedure Invocation (RPI)**: a client invokes a remote service through a local proxy, the stub above, as if making a local call. REST and gRPC both implement it. They differ on the wire, but the caller's code looks the same.

The difference is the starting point. As an *API style*, REST is about resources, not procedures ([RPC and REST are styles](http-and-formats.md#rpc-and-rest-are-styles-not-protocols)). As an *IPC pattern*, a generated REST client is still a proxy you call methods on, so it is RPI too.

Here is the same call, Weather's `GetForecast` for Oslo, both ways. The REST form follows the `@http` bindings a `restJson1` model would declare. The gRPC form follows the path rule in [the Protobuf design](protobuf.md#grpc-on-the-wire).

```http
GET /forecasts/Oslo?units=METRIC HTTP/1.1
Accept: application/json
```

```text
:method: POST
:path: /example.weather.Weather/GetForecast
content-type: application/grpc+proto
te: trailers

<5-byte frame header><Protobuf bytes: city = "Oslo", units = METRIC>
```

| | REST | gRPC |
|---|---|---|
| Interface definition | Optional, often written afterwards: OpenAPI, or a Smithy model with `@restJson1` | Required, written first: a `.proto` file |
| How the operation is named | HTTP method + URL path, with inputs in the path, query, headers and body | Always `POST /package.Service/Method`; inputs in the message |
| Format | Usually JSON: text, readable, self-describing | Protobuf: binary, compact, needs the schema to read |
| Transport | HTTP/1.1 or HTTP/2 | HTTP/2 only |
| Errors | HTTP status codes, with details in the body | 17 gRPC status codes in the `grpc-status` trailer; HTTP status is `200` |
| Streaming | Awkward: chunked responses, server-sent events, or a WebSocket next to the API | Built in: server, client and bidirectional streams |
| Browsers | Work directly | Need gRPC-Web and a proxy, since browsers can't read HTTP/2 trailers |
| Tooling | `curl`, any HTTP client, caches and proxies that understand `GET` | `grpcurl`, server reflection; generic HTTP tools see opaque binary |
| Changing the contract | Rename-sensitive: members are matched by JSON key | Members are matched by field number, so names can change; numbers can't be reused |
| Load balancing | Per request, by any HTTP load balancer | Clients keep one HTTP/2 connection open and send many calls over it, so it needs a balancer that reads HTTP/2 or client-side balancing |

Rule of thumb: **REST for APIs that outsiders, browsers and generic tools must reach; gRPC between your own services**, where the shared `.proto` contract, small messages and streaming pay off and nobody needs `curl`.

What both share, because both are RPI:
- **Simple and familiar:** a method call on a client, with no broker in between.
- **Only request/response:** the other four interaction styles need something else, usually a message broker.
- **Reduced availability:** the caller and the service must both be up for the duration of the call.
- **The client must find the service:** a fixed URL, DNS, or a service registry. With a broker, the client only needs to find the broker.

In Smithy the choice is a protocol trait, not a rewrite. The operations stay the same; `@restJson1` with `@http` bindings gives the REST form, and a gRPC protocol trait such as the one designed in [Adding a protocol: Protobuf over gRPC](protobuf.md) gives the gRPC form. Either way the generated stub is still `weather.getForecast(input)`.

### Language-agnostic, and protocol-agnostic

**gRPC is language-agnostic.** A service is defined once in a `.proto` file, and `protoc` generates clients and servers in C++, Java, Go, Python, C#, Node.js, Ruby, PHP, Dart, Kotlin, Objective-C and Swift, with community implementations for others (tonic for Rust, ScalaPB and fs2-grpc for Scala). The wire is specified exactly (Protobuf encoding, plus the gRPC-over-HTTP/2 rules for paths, the 5-byte message prefix and `grpc-status` trailers), and a shared interoperability suite checks the implementations against each other. A Go server and a Python client agree on every byte without seeing each other's code.

But gRPC is **one protocol**: Protobuf over HTTP/2. Choosing gRPC fixes the format, the framing, the transport and the error model. Browsers can't read HTTP/2 trailers, so they need gRPC-Web and a proxy; a service that must also speak JSON over HTTP/1.1 needs a second definition, such as an OpenAPI file or gRPC-JSON transcoding rules.

**Smithy is both language-agnostic and protocol-agnostic.** A model describes operations and shapes without saying how they travel; the protocol trait on the service decides. The same `Weather` operations could be served as:
- `@awsJson1_0` or `@rpcv2Json`: JSON over HTTP, RPC-style;
- `@restJson1`: JSON over HTTP, REST-style, with `@http` bindings;
- `@rpcv2Cbor`: binary CBOR over HTTP;
- a gRPC protocol trait: Protobuf over HTTP/2 ([the design](protobuf.md));
- a JSON-RPC protocol trait, which doesn't need HTTP at all ([the design](json-rpc.md));
- `@smithy.mqtt#mqttJson`: JSON over MQTT topics, with no request/response ([the MQTT protocol](wire-protocols.md#a-smithy-protocol-without-http-mqtt)).

A service can even carry several protocol traits at once, and a client picks one it supports. Generators for each language turn the same model into clients and servers, as gRPC's do.

| | JSON-RPC 2.0 | gRPC | Smithy |
|---|---|---|---|
| Language-agnostic | yes: every language has JSON | yes: stubs generated from `.proto` | yes: clients and servers generated from the model |
| Protocol-agnostic | no: it *is* one protocol (though transport-agnostic: HTTP, WebSockets, stdio, TCP) | no: it *is* one protocol, on HTTP/2 only | yes: the protocol trait decides, and new protocols can be added |
| Interface definition | none required (OpenRPC is optional) | `.proto`, required | a Smithy model, required |
| Exact wire spec and shared tests | the specification only | yes | yes, for each protocol (`@httpRequestTests`, `@httpResponseTests`) |

The price of Smithy's flexibility is that each protocol has to be implemented in each language's runtime. The client generator for a language only supports the protocols its runtime implements: this repo's Scala runtime, for example, implements `awsJson1_0`, `awsJson1_1`, `rpcv2Json`, `rpcv2Cbor`, `restJson1` and `awsQuery`. It recognizes the JSON-RPC trait but refuses it, and has no gRPC at all ([`ClientProtocol.forService`](../../modules/runtime/protocol-api/src/main/scala/smithy/scala/runtime/protocols/ClientProtocol.scala)).

## What a local call never has to deal with

The stub makes a remote call *look* local, but it isn't, and the difference is where most of the work in RPC goes. Peter Deutsch's "fallacies of distributed computing" list the assumptions that fail: the network is reliable, latency is zero, and so on.

- **Partial failure.** A local call either runs or throws. A remote one can fail at any point: the request is lost, the service crashes halfway, or the work is done and the *response* is lost. On a timeout the caller can't tell which happened. That's why clients retry, and why a retry must be safe: Smithy marks operations `@readonly` or `@idempotent`, or gives them an `@idempotencyToken` member so the service can spot a repeat ([what the methods promise](http-and-formats.md#what-the-methods-promise)).
- **Latency.** A local call takes nanoseconds; a remote one, milliseconds. An interface that needs one call per item is slow over a network, which is why APIs offer batch operations such as SQS's `SendMessageBatch` and DynamoDB's `BatchGetItem`.
- **Availability.** If service B is down, service A's call fails, and failures add up along a chain: three services each up 99.9% of the time give a chain that is up about 99.7%. Timeouts, retries with backoff and circuit breakers limit the damage; moving the call to a queue removes the dependency.
- **Versioning.** Both sides are deployed separately, so for a while old clients talk to new services and the other way round. The contract can only change in compatible ways: add optional members, don't rename or reuse old ones. `smithy-diff` checks a model change for exactly this.
- **Identity.** In-process code trusts its caller; a service can't. Every call carries credentials, and the service decides what that caller may do ([who may do what](http-and-formats.md#who-may-do-what)).
- **No shared memory.** Arguments are copied into bytes and back. A reference to an object, a database connection or an open file can't cross; only data can.

## When to use RPC, and when not

Use RPC when **the caller needs the answer to continue**: reading a forecast, checking a balance, validating a quote before showing it.

Use messaging or events when **the caller doesn't need to wait**: the work can happen later, it must survive the other service being down, or several services care about it. Sending a receipt email and updating a search index are typical.

A single feature often uses both. `POST /v1/transfers` from [What HTTP leaves out](http-and-formats.md#whats-in-the-body) is a request/response call: the client needs to know at once whether the transfer was accepted. The service then publishes a `TransferCreated` event, and notifications, reporting and reconciliation each react to it in their own time, without the transfer call waiting for any of them.

## RPC in this repo

A Smithy model is RPC-shaped at heart: a service is a set of named operations, each with an input, an output and errors. The protocol trait only decides how a call travels. The generated Scala clients look the same whichever protocol is used:

```scala
weather.getForecast(GetForecastInput(city = "Oslo"))    // rpcv2Json: POST /service/Weather/operation/GetForecast
sqs.sendMessage(SendMessageRequest(queueUrl, "hello"))  // awsJson1_0: POST / with X-Amz-Target: AmazonSQS.SendMessage
```

Each method is a client stub: [`SQSClient.sendMessage`](../../examples/aws/sqs/src/main/scala/example/sqs/SQSClient.scala) is a single `pipeline.invoke(Operations.SendMessage, input)`, and the runtime's pipeline does the encoding, signing, sending, retrying and decoding.

## Further reading

- [HTTP, data formats and protocols](http-and-formats.md): RPC and REST compared, and one call in five protocols.
- [The protocol stack](protocol-stack.md): the layers under a client stub, in every Smithy runtime.
- [Adding a protocol: JSON-RPC 2.0](json-rpc.md) and [Protobuf over gRPC](protobuf.md): two RPC protocols designed for Smithy.
- [A Scala client generator](scala-client.md): how this repo's stubs and pipeline are built.
- Birrell and Nelson, ["Implementing Remote Procedure Calls"](https://dl.acm.org/doi/10.1145/2080.357392), ACM Transactions on Computer Systems, 1984.

Back to [the overview](README.md).
