package smithy.scala.runtime
package codecs

import java.time.Instant

import tools.jackson.core.util.ByteArrayBuilder
import tools.jackson.core.JacksonException
import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.databind.JsonNode
import tools.jackson.dataformat.cbor.CBORGenerator
import tools.jackson.dataformat.cbor.CBORMapper
import tools.jackson.dataformat.cbor.CBORReadFeature
import tools.jackson.dataformat.cbor.CBORWriteFeature

/**
  * CBOR ([RFC 8949](https://www.rfc-editor.org/rfc/rfc8949)), as `smithy.protocols#rpcv2Cbor` uses
  * it. It walks shapes the way [[JsonCodec]] does, on Jackson's CBOR generator and parser, with
  * these differences:
  *   - member names are always the Smithy member names (`@jsonName` does not apply), and
  *     `@timestampFormat` is ignored;
  *   - timestamps are tag 1 (epoch seconds) around a double; reads accept an integer too;
  *   - blobs are byte strings, not base64 text;
  *   - `bigInteger` is tag 2 or 3 and `bigDecimal` tag 4;
  *   - `NaN` and the infinities are native floating-point values, not strings;
  *   - `float` is written as a 32-bit float, `double` as 64-bit; reads accept any width, half
  *     floats included;
  *   - lists and maps are written with their length; structures are indefinite-length maps;
  *   - documents are not supported (the protocol forbids them).
  */
final class CborCodec extends TreeCodec {

  val mediaType: String = "application/cbor"

  private val mapper: CBORMapper = CBORMapper
    .builder()
    // Jackson's own encoding of negative big integers predates the RFC; Smithy uses the standard one.
    .enable(CBORWriteFeature.ENCODE_USING_STANDARD_NEGATIVE_BIGINT_ENCODING)
    .enable(CBORReadFeature.DECODE_USING_STANDARD_NEGATIVE_BIGINT_ENCODING)
    .build()

  def serialize(writeShape: ShapeWriter => Unit): Array[Byte] = {
    val out = new ByteArrayBuilder()
    val gen = mapper.createGenerator(out).asInstanceOf[CBORGenerator]
    try writeShape(CborShapeWriter.root(gen))
    finally gen.close()
    out.toByteArray
  }

  /**
    * Reads a body as it streams; an empty body reads as an empty map.
    */
  def deserialize[A](bytes: Array[Byte])(readShape: ShapeReader => A): A = {
    val parser = mapper.createParser(if (bytes.isEmpty) CborCodec.EmptyMap else bytes)
    try {
      parser.nextToken(): Unit
      readShape(new CborShapeReader(parser))
    } catch {
      case e: JacksonException =>
        throw new SerializationException(s"Invalid CBOR body: ${e.getOriginalMessage}", e)
    } finally parser.close()
  }

  /**
    * Parses a body into a tree, for looking at an error body's `__type`; an empty body reads as an
    * empty map.
    */
  def readTree(bytes: Array[Byte]): JsonNode =
    if (bytes.isEmpty) mapper.createObjectNode()
    else
      try mapper.readTree(bytes)
      catch { case e: JacksonException => throw new SerializationException("Invalid CBOR body", e) }

}

object CborCodec {

  /**
    * `{}`: major type 5 with length 0.
    */
  private val EmptyMap: Array[Byte] = Array(0xa0.toByte)

  /**
    * CBOR tag 1: epoch-based date/time.
    */
  private[codecs] inline val EpochTag = 1

}

/**
  * Writes to Jackson's CBOR generator; the same two linked writers as [[JsonShapeWriter]].
  */
private final class CborShapeWriter private (gen: CBORGenerator, inStruct: Boolean)
    extends ShapeWriter {

  private var structWriter: CborShapeWriter = scala.compiletime.uninitialized
  private var valueWriter: CborShapeWriter  = scala.compiletime.uninitialized

  private val mapWriter: MapWriter = new MapWriter {
    def writeEntry(key: String)(value: ShapeWriter => Unit): Unit = {
      gen.writeName(key): Unit
      value(valueWriter)
    }
  }

  /**
    * A value, after its member name when it sits in a structure. Map entries write their own keys.
    */
  private inline def writeNamed(schema: Schema)(inline writeValue: Unit): Unit = {
    if (inStruct) gen.writeName(schema.memberName): Unit
    writeValue
  }

  def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit =
    writeNamed(schema) {
      gen.writeStartObject(): Unit
      members(structWriter)
      gen.writeEndObject(): Unit
    }

  def writeList(schema: Schema, size: Int)(elements: ShapeWriter => Unit): Unit =
    writeNamed(schema) {
      gen.writeStartArray(null, size): Unit
      elements(valueWriter)
      gen.writeEndArray(): Unit
    }

  def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit =
    writeNamed(schema) {
      gen.writeStartObject(null, size): Unit
      entries(mapWriter)
      gen.writeEndObject(): Unit
    }

  def writeBoolean(schema: Schema, value: Boolean): Unit =
    writeNamed(schema) {
      gen.writeBoolean(value): Unit
    }

  def writeByte(schema: Schema, value: Byte): Unit =
    writeNamed(schema) {
      gen.writeNumber(value.toInt): Unit
    }

  def writeShort(schema: Schema, value: Short): Unit =
    writeNamed(schema) {
      gen.writeNumber(value.toInt): Unit
    }

  def writeInteger(schema: Schema, value: Int): Unit =
    writeNamed(schema) {
      gen.writeNumber(value): Unit
    }

  def writeLong(schema: Schema, value: Long): Unit =
    writeNamed(schema) {
      gen.writeNumber(value): Unit
    }

  def writeFloat(schema: Schema, value: Float): Unit =
    writeNamed(schema) {
      gen.writeNumber(value): Unit
    }

  def writeDouble(schema: Schema, value: Double): Unit =
    writeNamed(schema) {
      gen.writeNumber(value): Unit
    }

  def writeBigInteger(schema: Schema, value: BigInt): Unit =
    writeNamed(schema) {
      gen.writeNumber(value.bigInteger): Unit
    }

  def writeBigDecimal(schema: Schema, value: BigDecimal): Unit =
    writeNamed(schema) {
      gen.writeNumber(value.bigDecimal): Unit
    }

  def writeString(schema: Schema, value: String): Unit =
    writeNamed(schema) {
      gen.writeString(value): Unit
    }

  /**
    * A byte string (major type 2).
    */
  def writeBlob(schema: Schema, value: Blob): Unit =
    writeNamed(schema) {
      val bytes = value.unsafeBytes
      gen.writeBinary(bytes, 0, bytes.length): Unit
    }

  /**
    * Tag 1 around the epoch seconds as a double, which keeps millisecond precision.
    */
  def writeTimestamp(schema: Schema, value: Instant): Unit =
    writeNamed(schema) {
      gen.writeTag(CborCodec.EpochTag): Unit
      gen.writeNumber(value.toEpochMilli / 1000.0): Unit
    }

  def writeDocument(schema: Schema, value: Document): Unit =
    throw new SerializationException(s"CBOR (rpcv2Cbor) doesn't support documents: ${schema.id}")

  def writeNull(schema: Schema): Unit =
    writeNamed(schema) {
      gen.writeNull(): Unit
    }

}

private object CborShapeWriter {

  def root(gen: CBORGenerator): CborShapeWriter = {
    val struct = new CborShapeWriter(gen, inStruct = true)
    val value  = new CborShapeWriter(gen, inStruct = false)
    for (w <- List(struct, value)) { w.structWriter = struct; w.valueWriter = value }
    value
  }

}

/**
  * Reads from Jackson's CBOR parser, with the same discipline as [[JsonShapeReader]]: the current
  * token is the first token of the value about to be read, and `skipChildren` skips what a callback
  * didn't read.
  */
private final class CborShapeReader(p: JsonParser) extends ShapeReader {

  private given CanEqual[JsonToken, JsonToken] = CanEqual.derived

  def isNull: Boolean = {
    val t = p.currentToken
    (t eq null) || (t eq JsonToken.VALUE_NULL)
  }

  private def kind: String = p.currentToken match {
    case null                                         => "nothing"
    case JsonToken.START_OBJECT                       => "a map"
    case JsonToken.START_ARRAY                        => "an array"
    case JsonToken.VALUE_STRING                       => "a text string"
    case JsonToken.VALUE_EMBEDDED_OBJECT              => "a byte string"
    case JsonToken.VALUE_NUMBER_INT                   => "an integer"
    case JsonToken.VALUE_NUMBER_FLOAT                 => "a float"
    case JsonToken.VALUE_TRUE | JsonToken.VALUE_FALSE => "a boolean"
    case JsonToken.VALUE_NULL                         => "null"
    case other                                        => other.toString
  }

  private def fail(schema: Schema, expected: String): Nothing =
    throw new SerializationException(s"Expected $expected for ${schema.id}, got $kind")

  private def isNumber: Boolean = {
    val t = p.currentToken
    (t eq JsonToken.VALUE_NUMBER_INT) || (t eq JsonToken.VALUE_NUMBER_FLOAT)
  }

  def readStruct(schema: Schema, onUnknown: String => Unit)(
      onMember: (Schema, ShapeReader) => Unit
  ): Unit = {
    if (p.currentToken ne JsonToken.START_OBJECT) fail(schema, "a map")
    val byName = schema.membersByFieldName(useJsonName = false)
    var key    = p.nextName()
    while (key ne null) {
      p.nextToken(): Unit
      val member = byName.get(key)
      if (member ne null) onMember(member, this)
      else if (key != "__type") onUnknown(key)
      p.skipChildren(): Unit
      key = p.nextName()
    }
  }

  def readList(schema: Schema)(onElement: ShapeReader => Unit): Unit = {
    if (p.currentToken ne JsonToken.START_ARRAY) fail(schema, "an array")
    while (p.nextToken() ne JsonToken.END_ARRAY) {
      onElement(this)
      p.skipChildren(): Unit
    }
  }

  def readMap(schema: Schema)(onEntry: (String, ShapeReader) => Unit): Unit = {
    if (p.currentToken ne JsonToken.START_OBJECT) fail(schema, "a map")
    var key = p.nextName()
    while (key ne null) {
      p.nextToken(): Unit
      onEntry(key, this)
      p.skipChildren(): Unit
      key = p.nextName()
    }
  }

  def readBoolean(schema: Schema): Boolean = p.currentToken match {
    case JsonToken.VALUE_TRUE  => true
    case JsonToken.VALUE_FALSE => false
    case _                     => fail(schema, "a boolean")
  }

  private def integral(schema: Schema): Unit =
    if (p.currentToken ne JsonToken.VALUE_NUMBER_INT) fail(schema, "an integer")

  def readByte(schema: Schema): Byte = {
    integral(schema); IntegerRange.byte(schema, p.getIntValue)
  }

  def readShort(schema: Schema): Short = {
    integral(schema); IntegerRange.short(schema, p.getIntValue)
  }

  def readInteger(schema: Schema): Int = { integral(schema); p.getIntValue }
  def readLong(schema: Schema): Long   = { integral(schema); p.getLongValue }

  def readFloat(schema: Schema): Float = if (isNumber) p.getFloatValue else fail(schema, "a number")

  def readDouble(schema: Schema): Double =
    if (isNumber) p.getDoubleValue else fail(schema, "a number")

  def readBigInteger(schema: Schema): BigInt = { integral(schema); BigInt(p.getBigIntegerValue) }

  def readBigDecimal(schema: Schema): BigDecimal =
    if (isNumber) BigDecimal(p.getDecimalValue) else fail(schema, "a number")

  def readString(schema: Schema): String =
    if (p.currentToken eq JsonToken.VALUE_STRING) p.getString else fail(schema, "a text string")

  def readBlob(schema: Schema): Blob =
    if (p.currentToken eq JsonToken.VALUE_EMBEDDED_OBJECT) Blob.wrap(p.getBinaryValue)
    else fail(schema, "a byte string")

  /**
    * Epoch seconds, normally under tag 1: an integer, or a float kept to the millisecond.
    */
  def readTimestamp(schema: Schema): Instant =
    if (p.currentToken eq JsonToken.VALUE_NUMBER_INT) Instant.ofEpochSecond(p.getLongValue)
    else if (p.currentToken eq JsonToken.VALUE_NUMBER_FLOAT) {
      val seconds = p.getDoubleValue
      if (seconds.isNaN || seconds.isInfinite) fail(schema, "a finite timestamp")
      Instant.ofEpochMilli(math.round(seconds * 1000))
    } else fail(schema, "a timestamp")

  def readDocument(schema: Schema): Document =
    throw new SerializationException(s"CBOR (rpcv2Cbor) doesn't support documents: ${schema.id}")

}
