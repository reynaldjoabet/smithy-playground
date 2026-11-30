# Avro schemas from Smithy

[Apache Avro](https://avro.apache.org/) is a binary data format in which the schema isn't optional. The bytes hold values only: no field names, no type tags, no lengths for fixed-size values. A reader can't make sense of them without the schema they were written with. In return, Avro is compact and fast, and it has precise rules for reading data written with an older or newer version of the schema. Its schemas are JSON documents, usually saved as `.avsc` files.

This repo writes Avro with [AvroSchemaCodec](../../modules/client-runtime/src/main/scala/smithy/scala/runtime/codecs/AvroSchemaCodec.scala) ([Avro for the shape](scala-client.md#avro-for-the-shape-avroschemacodec)), and exports the matching `.avsc` for any Smithy shape with [EventSchemas.scala](../../modules/client-codegen/src/main/scala/smithy/scala/codegen/EventSchemas.scala). The companion page, [JSON Schema from Smithy](json-schema.md), does the same for JSON.

## Why you'd need one when you have Smithy

Because Avro readers *need* a schema, an Avro schema isn't documentation: nobody can read your events without it. Smithy describes the data, but the tools that read Avro don't read Smithy:

| Who | Why they want an Avro schema |
|---|---|
| **Kafka consumers** | High-volume topics use Avro for its size and speed. Consumers fetch the writer's schema from a schema registry and decode with it, in any language. |
| **A schema registry** | Confluent Schema Registry, AWS Glue Schema Registry and Apicurio store Avro schemas, give each version an id, and reject a new version that breaks the topic's compatibility mode (`BACKWARD`, `FORWARD`, `FULL`). |
| **Data platforms** | Spark, Flink, Hive, Iceberg and most lake ingestion tools read Avro natively, and map it to columnar formats such as Parquet. |
| **Long-term storage** | An Avro container file carries its schema in its header, so a file written today can still be read in ten years without the code that wrote it. |
| **Change data capture** | Debezium and similar tools can publish database changes as Avro, so events from your services and from your databases land in one format. |

## How Smithy shapes become Avro

There is no standard mapping from Smithy to Avro, so this repo defines one, in `AvroSchemas.of` ([AvroSchemaCodec.scala](../../modules/client-runtime/src/main/scala/smithy/scala/runtime/codecs/AvroSchemaCodec.scala)):

| Smithy | Avro | Why |
|---|---|---|
| `structure` | `record` named after the shape; every field `["null", T]` with default `null` | So writers never invent values, and fields can be added or removed without breaking readers |
| `union` | `record` with one field `member`, a union of `<Union>_<member>` records | Avro unions are unnamed; a recursive union (DynamoDB's `AttributeValue`) needs a name to refer back to |
| `list` / `map` | `array` / `map`, with `["null", T]` items when `@sparse` | |
| `boolean`, `string`, `blob` | `boolean`, `string`, `bytes` | Blobs are raw bytes, not base64 |
| `byte`, `short`, `integer`, `intEnum` | `int` | |
| `long`, `float`, `double` | `long`, `float`, `double` | |
| `bigInteger`, `bigDecimal` | `string` | Avro's `decimal` needs a fixed scale; Smithy's `bigDecimal` has none |
| `enum` | `string` | Smithy enums are open; an Avro `enum` would reject values added later |
| `timestamp` | `long` with logical type `timestamp-micros` | |
| `document` | `string` holding JSON | |

## One mapping, two entry points

The same `.avsc` can come from two places:

- **At run time, from generated code:** `AvroSchemas.of(PaymentSettled.schema)`. This is the schema `AvroSchemaCodec` writes with.
- **At build time, from the model:** `EventSchemas.avroSchema(model, id)`, which needs no generated code, so CI can register a schema before any service is built.

The build-time path doesn't reimplement the mapping. [ModelSchemas.scala](../../modules/client-codegen/src/main/scala/smithy/scala/codegen/ModelSchemas.scala) builds the runtime's `Schema` straight from the Smithy model (the same schema the generator writes into each companion), and passes it to the same `AvroSchemas.of`. So the exported schema can't drift from what the codec writes, and the tests check that the two paths give equal schemas.

## Example: a `PaymentSettled` event

The event from [JSON Schema from Smithy](json-schema.md#example-a-paymentsettled-event):

`model/events.smithy`:

```smithy
$version: "2.1"

namespace com.example.events

use com.example.money#Money
use com.example.payments#PaymentId
use com.example.payments#PaymentStatus

/// Published to the payments.settled topic when a payment settles.
structure PaymentSettled {
    @required
    eventId: String

    @required
    paymentId: PaymentId

    @required
    status: PaymentStatus

    @required
    amount: Money

    /// The fee charged, if any.
    fee: Money

    @required
    settledAt: Timestamp
}
```

Exported with:

```sh
sbt --client "clientCodegen/runMain smithy.scala.codegen.EventSchemas model/ schemas/ com.example.events#PaymentSettled"
```

`schemas/PaymentSettled.avsc`:

```json
{
  "type" : "record",
  "name" : "PaymentSettled",
  "namespace" : "com.example.events",
  "fields" : [ {
    "name" : "eventId",
    "type" : [ "null", "string" ],
    "default" : null
  }, {
    "name" : "paymentId",
    "type" : [ "null", "string" ],
    "default" : null
  }, {
    "name" : "status",
    "type" : [ "null", "string" ],
    "default" : null
  }, {
    "name" : "amount",
    "type" : [ "null", {
      "type" : "record",
      "name" : "Money",
      "namespace" : "com.example.money",
      "fields" : [ {
        "name" : "amountMinor",
        "type" : [ "null", "long" ],
        "default" : null
      }, {
        "name" : "currency",
        "type" : [ "null", "string" ],
        "default" : null
      } ]
    } ],
    "default" : null
  }, {
    "name" : "fee",
    "type" : [ "null", "com.example.money.Money" ],
    "default" : null
  }, {
    "name" : "settledAt",
    "type" : [ "null", {
      "type" : "long",
      "logicalType" : "timestamp-micros"
    } ],
    "default" : null
  } ]
}
```

What to notice:
- **Every field is `["null", T]` with `"default": null`, even `@required` ones.** Avro can't express "required", so the schema doesn't try. Required members are enforced where values are made and read: the generated case classes can't be built without them, and the shape codec fails on a missing one.
- **`Money` is defined once**, in its own namespace (`com.example.money`), and `fee` refers to it by full name.
- **`status` is a `string`**, not an Avro `enum`, so adding `CHARGEBACK` to `PaymentStatus` later doesn't break old consumers.
- **`settledAt` is `timestamp-micros`**: a `long` count of microseconds since the epoch.
- **`amountMinor` is a `long`**, exact for amounts in cents.

## Evolving the schema

Avro readers resolve the writer's schema against their own, matching fields by name. With every field nullable and defaulting to `null`:

| Change to the Smithy shape | New reader, old data | Old reader, new data |
|---|---|---|
| Add a member (optional or `@required`) | Works: the field is `null` | Works: the field is skipped |
| Remove a member | Works: the field is skipped | Works: the field is `null` |
| Add an enum value | Works: it's a string | Works |
| Rename a member | **Breaks**: Avro matches by name, and no `aliases` are generated | **Breaks** |
| Change a member's type | **Breaks** (except Avro's promotions, such as `int` to `long`) | **Breaks** |
| Add a union member | Works | **Breaks**: the old reader doesn't know the new branch |

The first three rows are why every field is nullable: under the registry's `FULL` mode, which needs both directions, adding and removing members is always allowed. A `@required` member that a new reader gets as `null` from old data fails in the shape codec, not in Avro, so adding a required member is still a breaking change for your code; `smithy diff` and the registry won't stop it.

## Using it with a schema registry

1. **Register in CI.** Export the `.avsc` from the model and register it under the topic's subject (for Confluent, `<topic>-value`). The registry rejects it if it breaks the subject's compatibility mode, so a breaking change fails the build before any producer ships.
2. **Prefix each message.** [Confluent's wire format](#confluents-wire-format) puts five bytes before the Avro data: a zero "magic" byte and the 4-byte schema id. `AvroSchemaCodec` writes plain Avro binary, without that header, so a producer adds it, and a consumer strips it and fetches the schema by id. AWS Glue Schema Registry uses its own header.
3. **Read with the writer's schema.** Consumers decode with the schema the message was written with, and resolve it against their own reader schema, which gives the evolution rules above.

### Confluent's wire format

Confluent's wire format is a fixed binary layout for one Kafka message value (or key). It belongs to Confluent's Schema Registry and its serializers and deserializers (SerDes), which convert between your application's objects and the bytes Kafka stores, not to Kafka itself: Kafka only stores bytes. Schema Registry supports Protocol Buffers and JSON Schema along with Avro, the original default format, and all three use this header ([the SerDes for each](protobuf-schema.md)). Instead of the raw Avro, JSON or Protobuf payload, the producer writes a short header first, and the header tells the consumer which schema to decode with. Any consumer that can reach the registry can then decode the message, in any language.

For Avro and JSON Schema:

```text
+-------+-----------------------------------------------------+
| Bytes | Content                                             |
+-------+-----------------------------------------------------+
| 0     | Magic byte: 0x00                                    |
| 1-4   | Schema id: signed int32, big-endian                 |
| 5-end | Payload: Avro binary, or UTF-8 JSON for JSON Schema |
+-------+-----------------------------------------------------+
```

- **Magic byte.** Always `0x00`. It marks the message as using the wire format: a Confluent deserializer that finds any other first byte, as it would in a raw Avro or JSON payload, throws a serialization exception ("Unknown magic byte") instead of decoding garbage. A different value would mean a future version of the format.
- **Schema id.** The id the registry gave the schema when it was registered: 4 bytes, a big-endian signed 32-bit integer.
- **Payload.** The value itself, exactly as the plain serializer would write it.

Protobuf adds a message index between the schema id and the payload, because one `.proto` file can define several messages: see [Protobuf schemas and Confluent's wire format](protobuf-schema.md#confluents-wire-format-for-protobuf).

Notice that the header never says which format the payload is in. The consumer looks up the schema id in the registry, and the registry entry records the type along with the schema: `GET /schemas/ids/1` returns the schema text and a `schemaType` of `JSON` or `PROTOBUF`, and leaves `schemaType` out for Avro, the default. So the format is chosen by the id, not by a field in the bytes. In practice each consumer is also configured with one deserializer (`KafkaAvroDeserializer`, `KafkaJsonSchemaDeserializer` or `KafkaProtobufDeserializer`), so a message whose id points to a schema of another type fails instead of being decoded wrongly.

### On the wire

The `PaymentSettled` event above, settled at `2026-11-30T10:15:00Z` for 10.50 EUR with no fee, as one Kafka message value. Produced by Confluent's own serializers (`kafka-avro-serializer`, `kafka-json-schema-serializer` and `kafka-protobuf-serializer` 8.0.0) against an in-memory mock registry, and read back by the matching deserializers. The registry gave each schema id 1, the first id it hands out.

All 66 bytes:

```text
00 00 00 00 01 02 0A 65 76 74 5F 31 02 30 70 61
79 5F 38 4B 66 32 51 78 37 4C 6D 34 4E 70 39 52
73 33 54 76 36 57 02 0E 53 45 54 54 4C 45 44 02
02 B4 10 02 06 45 55 52 00 02 80 C4 8B EB F5 DE
B0 06
```

Field by field:

```text
+----------------------------+------------------------------------------------------------+
| Bytes                      | Meaning                                                    |
+----------------------------+------------------------------------------------------------+
| 00                         | magic byte                                                 |
| 00 00 00 01                | schema id 1                                                |
| 02 0A 65 76 74 5F 31       | eventId: branch 1 (not null), length 5, "evt_1"            |
| 02 30 70 61 79 ... 57      | paymentId: branch 1, length 24, "pay_8Kf2Qx7Lm4Np9Rs3Tv6W" |
| 02 0E 53 45 ... 44         | status: branch 1, length 7, "SETTLED"                      |
| 02                         | amount: branch 1, a Money record follows                   |
| 02 B4 10                   |   amountMinor: branch 1, zigzag varint 2100 = 1050         |
| 02 06 45 55 52             |   currency: branch 1, length 3, "EUR"                      |
| 00                         | fee: branch 0, null                                        |
| 02 80 C4 8B EB F5 DE B0 06 | settledAt: branch 1, 1796033700000000 microseconds         |
+----------------------------+------------------------------------------------------------+
```

- **No field names and no lengths for numbers.** The reader knows the order and types from the schema, which is why Avro can't be read without it.
- **Every field starts with a union branch,** `02` for a value and `00` for `null`, because every field this repo exports is `["null", T]`.
- **Integers are zigzag varints:** 1050 is written as 2100 (`B4 10`), and `settledAt` takes 8 bytes.

Points to know:
- **The id is the registry's, not the schema's.** A consumer fetches the schema with `GET /schemas/ids/1` and caches it; it's the *writer's* schema, which the consumer resolves against its own reader schema (step 3 above).
- **The Avro payload is a single datum,** not an Avro object container file: there's no embedded schema and no sync markers, which is why the 5-byte header is enough.
- **It's a wire format, not a protocol.** It says what the bytes of one message mean. How they reach a broker (Kafka's own protocol), and how schemas are registered and looked up (the registry's REST API), are separate.
- **Other registries differ.** AWS Glue Schema Registry starts with its own header (a version byte, a compression byte and a 16-byte schema version UUID), so the two can't read each other's messages.

## How it's tested

[EventSchemasSpec](../../modules/client-example/src/test/scala/example/EventSchemasSpec.scala), on Weather's `GetForecastOutput` and DynamoDB's `TableDescription` and `Put`:
- **The two entry points agree:** the schema exported from the model equals `AvroSchemas.of` on the generated companion's schema.
- **Apache Avro reads our bytes:** values written by `AvroSchemaCodec` are decoded by Avro's own `GenericDatumReader`, with only the exported `.avsc` and no code from this repo. That includes the recursive `AttributeValue` union, a sparse list holding a `null`, and a timestamp read back as microseconds.

## Further reading

- [Apache Avro specification](https://avro.apache.org/docs/current/specification/), especially "Schema Resolution"
- [Confluent: schema evolution and compatibility](https://docs.confluent.io/platform/current/schema-registry/fundamentals/schema-evolution.html)
- [Confluent: wire format](https://docs.confluent.io/platform/current/schema-registry/fundamentals/serdes-develop/index.html#wire-format)
- [Protobuf schemas and Confluent's wire format](protobuf-schema.md)
- [JSON Schema from Smithy](json-schema.md), [A Scala client generator: Avro](scala-client.md#avro-for-the-shape-avroschemacodec), [Building a fintech on Smithy](fintech.md)
