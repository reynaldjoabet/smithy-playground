package smithy.scala.runtime
package codecs

/**
  * A format codec: turns what a shape codec writes ([[ShapeWriter]] calls) into bytes, and bytes
  * back into [[ShapeReader]] calls. It knows one format and nothing about HTTP; a protocol picks
  * the codec and its settings.
  *
  * The formats Smithy protocols use, and their state here:
  *
  * | Codec            | Format                              | Used by                                     | State           |
  * |:-----------------|:------------------------------------|:--------------------------------------------|:----------------|
  * | [[JsonCodec]]    | JSON                                | awsJson1_0/1_1, rpcv2Json, restJson1        | implemented     |
  * | [[XmlCodec]]     | XML                                 | restXml; awsQuery and ec2Query responses    | reading only    |
  * | [[FormUrlCodec]] | `application/x-www-form-urlencoded` | awsQuery and ec2Query requests              | awsQuery names  |
  * | [[CborCodec]]    | CBOR (RFC 8949)                     | rpcv2Cbor                                   | implemented     |
  * | (none)           | Protocol Buffers                    | the gRPC design in docs/smithy/protobuf.md  | not implemented |
  * | `ForyJsonCodec`  | JSON, with Fory's engine            | same as JsonCodec, through a [[JsonEngine]] | `codecs/fory`   |
  *
  * Formats no Smithy protocol uses come from ZIO Blocks, through a `DynamicValue` (see
  * [[DynamicValueCodec]]):
  *
  * | Codec                  | Format      | State                                                |
  * |:-----------------------|:------------|:-----------------------------------------------------|
  * | [[ZioBlocksJsonCodec]] | JSON        | round-trips; plain JSON, no Smithy JSON rules        |
  * | [[MessagePackCodec]]   | MessagePack | round-trips                                          |
  * | [[AvroCodec]]          | Avro        | round-trips                                          |
  * | [[YamlCodec]]          | YAML        | round-trips; reading re-types scalars ("007" -> "7") |
  * | [[ThriftCodec]]        | Thrift      | writes only                                          |
  *
  * [[AvroSchemaCodec]] is Avro for the shape itself, without the bridge: it streams with Apache
  * Avro's encoder, in the layout [[AvroSchemas.of]] derives from our schema, so other Avro tools
  * can read it.
  *
  * Unimplemented parts of a codec (XML writing, ec2Query names) fail with [[CodecNotImplemented]].
  */
trait Codec {

  /**
    * The media type of what this codec writes, e.g. `application/json`.
    */
  def mediaType: String

  /**
    * Runs `writeShape` against a writer for this format and returns the bytes.
    */
  def serialize(writeShape: ShapeWriter => Unit): Array[Byte]

  /**
    * Reads `bytes` with `readShape`, given a reader positioned on the whole document.
    */
  def deserialize[A](bytes: Array[Byte])(readShape: ShapeReader => A): A

}

/**
  * A part of a codec that isn't implemented yet.
  */
final class CodecNotImplemented(codec: String, mediaType: String)
    extends UnsupportedOperationException(s"$codec ($mediaType) is not implemented yet")
