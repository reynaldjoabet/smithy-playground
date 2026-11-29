# Protobuf schemas and Confluent's wire format

[Protocol Buffers](https://protobuf.dev/) (Protobuf) is a binary data format whose bytes, like Avro's, can't be read without the schema: a field is a number and a wire type, never a name. Its schemas are `.proto` files. Besides gRPC, Protobuf is used for Kafka events: Schema Registry supports Protocol Buffers and JSON Schema along with Avro, the original default format.

In Kafka, **serializers and deserializers (SerDes)** convert data between your application's objects and the bytes Kafka stores, using one of those formats. Confluent ships one pair per format, and each pair also writes and reads the registry's wire format:

| Format | Serializer | Deserializer | Schema |
|---|---|---|---|
| Avro | `KafkaAvroSerializer` | `KafkaAvroDeserializer` | `.avsc` |
| Protobuf | `KafkaProtobufSerializer` | `KafkaProtobufDeserializer` | `.proto` |
| JSON Schema | `KafkaJsonSchemaSerializer` | `KafkaJsonSchemaDeserializer` | `.json` |

A producer sets one as `value.serializer` (and `key.serializer`), a consumer the matching deserializer, and both point `schema.registry.url` at the registry. The byte examples on this page and the other two were made with these classes.

This page covers Protobuf messages in Kafka with a schema registry: the `.proto` a Smithy shape corresponds to, Confluent's wire format for Protobuf (which, unlike Avro's, has a message index), and how schemas evolve. The companion pages are [Avro schemas from Smithy](avro-schema.md) and [JSON Schema from Smithy](json-schema.md).

This repo has no Protobuf code: no `ProtobufCodec`, and `EventSchemas` doesn't export a `.proto`. The Smithy-to-Protobuf mapping is a design, worked out in [Adding a protocol: Protobuf over gRPC](protobuf.md), and this page builds on it.

## From a Smithy shape to a `.proto`

Protobuf identifies fields by number, and Smithy 1.75.0 added the [`@idx` trait](protobuf.md#field-numbers-already-exist-idx) for exactly that. With `@idx` on every member, each structure maps to a `message`, using the table in [Shape to wire mapping](protobuf.md#shape-to-wire-mapping). The Inventory example from that page:

```proto
syntax = "proto3";
package com.example.inventory;

message GetItemInput {
  string sku = 1;
  optional bool includeTags = 2;
}

message GetItemOutput {
  string sku = 1;
  optional int32 quantity = 2;
  repeated string tags = 3;
}
```

Two rules from that mapping matter most for events:
- **Nullable members are `optional`.** In proto3 a plain field holding its zero value isn't written, so a reader can't tell `0` from "not set". Smithy members without `@required` or `@default` become `optional`, which gives them explicit presence.
- **Some shapes have no Protobuf form.** Sparse lists and maps (`null` inside a repeated field) and `document` can't be written.

For Kafka, the `service` block isn't needed: the registry stores message types, and the topic decides which one a producer sends.

## Confluent's wire format for Protobuf

Confluent's wire format puts a header before each message value (or key), so a consumer knows which schema to decode with ([the Avro version](avro-schema.md#confluents-wire-format)). For Protobuf it has one more section than for Avro and JSON Schema:

```text
+------------+----------------------------------------------------+
| Bytes      | Content                                            |
+------------+----------------------------------------------------+
| 0          | Magic byte: 0x00                                   |
| 1-4        | Schema id: signed int32, big-endian                |
| 5 to 5+N-1 | Message indexes: N bytes of varints (usually 0x00) |
| 5+N to end | Payload: Protobuf binary (field tags and values)   |
+------------+----------------------------------------------------+
```

- **Magic byte.** Always `0x00`. It marks the message as using the wire format: a Confluent deserializer that finds any other first byte, as it would at the start of a raw Protobuf payload, throws a serialization exception ("Unknown magic byte") instead of decoding garbage.
- **Schema id.** The id the registry gave the `.proto` when it was registered: 4 bytes, a big-endian signed 32-bit integer.
- **Message indexes.** Which message in the `.proto` was encoded. Avro and JSON Schema don't need this, because their schemas describe one type; a `.proto` file can define many.
- **Payload.** The message itself, exactly as plain Protobuf serialization writes it.

### Message indexes

The indexes are a path to the message: the position of a top-level message in the file, then of a message nested in it, and so on, each counting from 0. They're written as a count followed by the indexes, all zigzag varints (so 1 is written `02`). The most common path, the file's first top-level message, is shortened to a single `00` instead of `02 00`:

```text
+---------------------------------------+---------+---------------------+
| Message                               | Indexes | Bytes               |
+---------------------------------------+---------+---------------------+
| GetItemInput (first top-level)        | [0]     | 00 (the short form) |
| GetItemOutput (second top-level)      | [1]     | 02 02               |
| first message nested in GetItemOutput | [1, 0]  | 04 02 00            |
+---------------------------------------+---------+---------------------+
```

So N is usually 1, but not always: a file whose event type isn't its first message pays two or more bytes. Because the section's length varies, a reader has to decode the varints to find where the payload starts.

The indexes are resolved against the schema the id names, the writer's `.proto`. Reordering messages in a later version of the file doesn't change what older messages mean.

### Example

Both messages of the Inventory `.proto`, registered as one schema. Produced by Confluent's own serializers (`kafka-avro-serializer`, `kafka-json-schema-serializer` and `kafka-protobuf-serializer` 8.0.0) against an in-memory mock registry, and read back by the matching deserializers. The registry gave each schema id 1, the first id it hands out.

`GetItemOutput {sku: "A-100", quantity: 150, tags: ["red", "xl"]}` is the file's second message, so its indexes are `[1]`, and the payload is the 19 bytes from [The bytes](protobuf.md#the-bytes). 26 bytes in all:

```text
00 00 00 00 01 02 02 0A 05 41 2D 31 30 30 10 96
01 1A 03 72 65 64 1A 02 78 6C
```

```text
+----------------------+---------------------------------------------------------------+
| Bytes                | Meaning                                                       |
+----------------------+---------------------------------------------------------------+
| 00                   | magic byte                                                    |
| 00 00 00 01          | schema id 1                                                   |
| 02 02                | message indexes [1]: one index (zigzag 2), index 1 (zigzag 2) |
| 0A 05 41 2D 31 30 30 | sku: tag idx 1, length 5, "A-100"                             |
| 10 96 01             | quantity: tag idx 2, varint 150                               |
| 1A 03 72 65 64       | tags: tag idx 3, length 3, "red"                              |
| 1A 02 78 6C          | tags: tag idx 3, length 2, "xl"                               |
+----------------------+---------------------------------------------------------------+
```

`GetItemInput {sku: "A-100", includeTags: true}` is the first message, so its index is the single byte `00`. 15 bytes in all:

```text
00 00 00 00 01 00 0A 05 41 2D 31 30 30 10 01
```

```text
+----------------------+-----------------------------------------+
| Bytes                | Meaning                                 |
+----------------------+-----------------------------------------+
| 00                   | magic byte                              |
| 00 00 00 01          | schema id 1                             |
| 00                   | message indexes [0], in the short form  |
| 0A 05 41 2D 31 30 30 | sku: tag idx 1, length 5, "A-100"       |
| 10 01                | includeTags: tag idx 2, varint 1 (true) |
+----------------------+-----------------------------------------+
```

The header is 6 bytes for the first message and 7 for the second. No field name appears anywhere: only the numbers from `@idx`.

## Evolving the schema

Protobuf matches fields by number, where Avro matches them by name. So the risky changes are different:

| Change | Protobuf | Avro, for comparison |
|---|---|---|
| Add a member | Works: old readers skip the unknown field number | Works |
| Remove a member | Works on the wire, if its number is never reused (`reserved`) | Works |
| Rename a member | Works: names aren't on the wire (but the JSON mapping and generated code change) | **Breaks** |
| Change a member's number | **Breaks** | Not applicable |
| Change a member's type | **Breaks**, except wire-compatible pairs such as `int32` and `int64` | **Breaks**, except Avro's promotions |

Smithy's `@idx` is stricter than Protobuf: indexes must be contiguous from 1, with no gaps and no `reserved`. Removing a member that isn't the last means renumbering the ones after it, which breaks every reader. With Smithy as the source, members in practice can only be added at the end, and a member you no longer want stays in the model, marked `@deprecated`.

## Using it with a schema registry

1. **Register in CI.** Generate the `.proto` from the model and register it under the topic's subject (for Confluent, `<topic>-value`, with schema type `PROTOBUF`). Imports such as `google/protobuf/timestamp.proto` are registered as schema references. The registry rejects a version that breaks the subject's compatibility mode.
2. **Prefix each message** with the header above. A Confluent serializer does this for you; a producer that writes the Protobuf bytes itself has to add the magic byte, the schema id and the message indexes.
3. **Read with the writer's schema.** A consumer fetches the `.proto` by id, follows the message indexes to the message type, and decodes the payload.

Other registries use other headers. AWS Glue Schema Registry starts with a version byte, a compression byte and a 16-byte schema version UUID, and has no message index, so a Confluent consumer can't read its messages, or the other way round.

## Further reading

- [Confluent: wire format](https://docs.confluent.io/platform/current/schema-registry/fundamentals/serdes-develop/index.html#wire-format), and [Protobuf serializer and deserializer](https://docs.confluent.io/platform/current/schema-registry/fundamentals/serdes-develop/serdes-protobuf.html)
- [Protobuf encoding](https://protobuf.dev/programming-guides/encoding/): varints, zigzag, tags and wire types
- [Adding a protocol: Protobuf over gRPC](protobuf.md), [Avro schemas from Smithy](avro-schema.md), [JSON Schema from Smithy](json-schema.md)
