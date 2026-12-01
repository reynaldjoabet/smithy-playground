package smithy.scala.runtime
package codecs

/**
  * A format codec: turns what a shape codec writes ([[ShapeWriter]] calls) into bytes, and bytes back into
  * [[ShapeReader]] calls. It knows one format and nothing about HTTP; a protocol picks the codec and its settings.
  *
  * The formats Smithy protocols use, and their state here:
  *
  * | Codec            | Format                     | Used by                                         | State           |
  * |------------------|----------------------------|-------------------------------------------------|-----------------|
  * | [[JsonCodec]]    | JSON                       | awsJson1_0/1_1, rpcv2Json, restJson1            | implemented     |
  * | [[XmlCodec]]     | XML                        | restXml; awsQuery and ec2Query responses        | reading only    |
  * | [[FormUrlCodec]] | `application/x-www-form-urlencoded` | awsQuery and ec2Query requests         | awsQuery names  |
  * | [[CborCodec]]    | CBOR (RFC 8949)            | rpcv2Cbor                                       | implemented     |
  * | [[ProtobufCodec]]| Protocol Buffers           | the gRPC design in docs/smithy/protobuf.md      | not implemented |
  * | [[ForyJsonCodec]]| JSON, with Fory's engine   | same as JsonCodec; to compare with Jackson      | not implemented |
  *
  * Formats no Smithy protocol uses come from ZIO Blocks, through a `DynamicValue` (see [[DynamicValueCodec]]):
  *
  * | Codec                  | Format      | State                                                |
  * |------------------------|-------------|------------------------------------------------------|
  * | [[ZioBlocksJsonCodec]] | JSON        | round-trips; plain JSON, no Smithy JSON rules        |
  * | [[MessagePackCodec]]   | MessagePack | round-trips                                          |
  * | [[AvroCodec]]          | Avro        | round-trips                                          |
  * | [[YamlCodec]]          | YAML        | round-trips; reading re-types scalars ("007" -> "7") |
  * | [[ThriftCodec]]        | Thrift      | writes only                                          |
  *
  * [[AvroSchemaCodec]] is Avro for the shape itself, without the bridge: it streams with Apache Avro's encoder,
  * in the layout [[AvroSchemas.of]] derives from our schema, so other Avro tools can read it.
  *
  * The unimplemented ones describe what they would read from the schema and fail with
  * [[CodecNotImplemented]] if used.
  */
trait Codec {

  /** The media type of what this codec writes, e.g. `application/json`. */
  def mediaType: String

  /** Runs `write` against a writer for this format and returns the bytes. */
  def serialize(write: ShapeWriter => Unit): Array[Byte]

  /** Reads `bytes` with `read`, given a reader positioned on the whole document. */
  def deserialize[A](bytes: Array[Byte])(read: ShapeReader => A): A
}

/**
  * A codec whose bodies can also be parsed into a tree, so a protocol can look inside an error body for its code
  * before it knows which error shape to read. JSON and CBOR both parse into Jackson's `JsonNode`.
  */
trait TreeCodec extends Codec {
  def readTree(bytes: Array[Byte]): tools.jackson.databind.JsonNode
}

/** A codec that exists as a placeholder: its format isn't implemented yet. */
final class CodecNotImplemented(codec: String, mediaType: String)
    extends UnsupportedOperationException(s"$codec ($mediaType) is not implemented yet")

/** Base for the placeholders: every operation fails with [[CodecNotImplemented]]. */
abstract class PlannedCodec(name: String) extends Codec {
  final def serialize(write: ShapeWriter => Unit): Array[Byte]       = throw new CodecNotImplemented(name, mediaType)
  final def deserialize[A](bytes: Array[Byte])(read: ShapeReader => A): A = throw new CodecNotImplemented(name, mediaType)
}
