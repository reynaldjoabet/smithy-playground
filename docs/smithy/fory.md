# Smithy and Apache Fory

Three ways Smithy and [Apache Fory](https://fory.apache.org/) could be used together, from a drop-in engine to a new protocol. None of them is implemented yet: `ForyJsonCodec` is a placeholder, and the protocol below is a design.

## 1. Codec: Fory as the JSON engine (already planned)

This is [`ForyJsonCodec`](../../modules/client-runtime/src/main/scala/smithy/scala/runtime/codecs/ForyJsonCodec.scala): the existing protocols (`awsJson1_0`, `restJson1`, `rpcv2Json`) and the same JSON on the wire, with `fory-json` doing the byte-level work instead of Jackson.

How it would work, and why it uses `fory-json` and not `fory-json-scala`, is in [A second JSON engine: Fory](scala-client.md#a-second-json-engine-fory-planned).

## 2. A new protocol: Smithy operations, Fory binary on the wire

This is where Fory adds something JSON can't: compact binary, cross-language (Fory has Java, Python, Go, Rust, C++ and JavaScript implementations), and schema evolution. The design would follow `rpcv2Cbor`, with Fory's cross-language binary instead of CBOR.

```smithy
$version: "2"
namespace example.protocols

/// An RPC protocol: rpcv2's HTTP mapping, with bodies in Apache Fory's cross-language binary format.
@protocolDefinition(traits: [cors, endpoint, hostLabel, httpError])
@trait(selector: "service")
structure foryRpc {
    http: StringList
}

@private
list StringList {
    member: String
}
```

A call would look like this. The paths and status codes are rpcv2's; the media type and header value are our own choices, not a standard:

```text
POST /service/Weather/operation/GetForecast HTTP/1.1
Smithy-Protocol: fory-rpc
Content-Type: application/x-fory
Content-Length: …

<Fory binary: GetForecastInput>
```

## 3. Fory for data at rest: events and caches, no protocol

The repo already exports JSON Schema and Avro schemas for event shapes (`EventSchemas`). Fory could be a third choice for those events and for caches:
- Kafka events in Fory binary, registered by shape id, readable by Python or Go consumers that use Fory.
- Caching generated responses (a DynamoDB item in Redis, say) with `fory-scala`.

## Setting Fory's mode

The mode is set on the builder, when the `Fory` instance is created:

```scala
import org.apache.fory.config.CompatibleMode
import org.apache.fory.scala.ForyScala

val fory = ForyScala.builder()
  .withCompatibleMode(CompatibleMode.COMPATIBLE)   // or CompatibleMode.SCHEMA_CONSISTENT
  .build()

fory.register(classOf[PaymentSettled], "example.payments#PaymentSettled")
```

An instance built with no options, `ForyScala.builder().build()`, reports `getConfig.isCompatible` as `true`. So Fory 1.7.8 defaults to `COMPATIBLE` mode.

Back to [the overview](README.md).
