package smithy.scala.runtime
package codecs

import java.math.{BigDecimal as JBigDecimal}
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64

import tools.jackson.core.JacksonException
import tools.jackson.core.JsonGenerator
import tools.jackson.core.JsonParser
import tools.jackson.core.JsonToken
import tools.jackson.core.util.ByteArrayBuilder
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper

/**
  * How a protocol wants JSON written.
  *
  * @param useJsonName
  *   honour `@jsonName` (restJson1 does; awsJson and rpcv2Json don't)
  * @param useTimestampFormat
  *   honour `@timestampFormat` (awsJson does; rpcv2Json always uses epoch seconds)
  */
final case class JsonSettings(useJsonName: Boolean, useTimestampFormat: Boolean)

/**
  * The engine behind the JSON protocols: makes the codec a protocol uses from that protocol's settings. Jackson's
  * [[JsonCodec]] by default; `ForyJsonCodec.engine` (module `modules/fory`) writes and reads the same JSON with
  * Apache Fory's fory-json instead. Pass one to [[smithy.scala.runtime.ClientProtocol.forService]].
  */
trait JsonEngine {
  def codec(settings: JsonSettings): TreeCodec
}

object JsonEngine {
  val Jackson: JsonEngine = settings => new JsonCodec(settings)
}

/**
  * The JSON codec: knows the format, nothing about HTTP. Used by awsJson1_0/1_1, rpcv2Json and restJson1.
  *
  * Both directions stream: writing goes from the shape codec straight to a Jackson generator, and
  * reading pulls tokens from a Jackson parser as the shape codec asks for them. Neither builds a tree.
  * [[readTree]] is kept for protocols that need to look inside an error body before they know its shape.
  */
final class JsonCodec(val settings: JsonSettings) extends TreeCodec {
  val mediaType: String = "application/json"

  private val mapper = JsonMapper.builder().build()

  def serialize(write: ShapeWriter => Unit): Array[Byte] = {
    val out = new ByteArrayBuilder()
    val gen = mapper.createGenerator(out)
    try write(JsonShapeWriter.root(gen, this))
    finally gen.close()
    out.toByteArray
  }

  /** Reads a body as it streams; an empty body reads as `{}`. Content after the value is an error. */
  def deserialize[A](bytes: Array[Byte])(read: ShapeReader => A): A = {
    val parser = mapper.createParser(if (bytes.isEmpty) JsonCodec.EmptyObject else bytes)
    try {
      parser.nextToken(): Unit
      val value = read(new JsonShapeReader(parser, this))
      parser.skipChildren(): Unit // the root, if `read` didn't read it
      if (parser.nextToken() ne null) throw new SerializationException("Invalid JSON body: trailing content after the value")
      value
    } catch {
      case e: JacksonException => throw new SerializationException(s"Invalid JSON body: ${e.getOriginalMessage}", e)
    } finally parser.close()
  }

  /** Parses a body into a tree, for looking at an error body's code; an empty body reads as `{}`. */
  def readTree(bytes: Array[Byte]): JsonNode =
    if (bytes.isEmpty) mapper.createObjectNode()
    else
      try mapper.readTree(bytes)
      catch { case e: JacksonException => throw new SerializationException("Invalid JSON body", e) }

  private[runtime] def fieldName(member: Schema): String =
    if (settings.useJsonName) member.traitValue(Traits.JsonName).getOrElse(member.memberName)
    else member.memberName

  /** A structure's members by the field name this codec writes; the schema builds and keeps the index. */
  private[runtime] def membersByFieldName(schema: Schema): java.util.HashMap[String, Schema] =
    schema.membersByFieldName(settings.useJsonName)

  private[runtime] def timestampFormat(schema: Schema): String =
    if (settings.useTimestampFormat) schema.traitValue(Traits.TimestampFormat).getOrElse("epoch-seconds")
    else "epoch-seconds"
}

object JsonCodec {
  private val EmptyObject: Array[Byte] = "{}".getBytes(StandardCharsets.UTF_8)

  /**
    * IMF-fixdate (RFC 9110), Smithy's `http-date`: `Mon, 02 Dec 2019 23:48:18 GMT`. Not `RFC_1123_DATE_TIME`, which
    * writes single-digit days without the leading zero. It parses either.
    */
  private[runtime] val HttpDate: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, dd MMM yyyy HH:mm:ss 'GMT'", java.util.Locale.US).withZone(ZoneOffset.UTC)

  private[runtime] def epochSeconds(t: Instant): String =
    JBigDecimal.valueOf(t.getEpochSecond).add(JBigDecimal.valueOf(t.getNano.toLong, 9)).stripTrailingZeros().toPlainString

  private[runtime] def fromEpochSeconds(value: JBigDecimal): Instant = {
    val seconds = value.setScale(0, java.math.RoundingMode.FLOOR)
    val nanos   = value.subtract(seconds).movePointRight(9).intValue()
    Instant.ofEpochSecond(seconds.longValueExact(), nanos.toLong)
  }
}

/**
  * Writes to a Jackson generator. A serialization uses exactly two writers, made by [[JsonShapeWriter.root]]:
  * one for values inside a structure, which writes each value's field name first, and one for everything
  * else. They hand each other on as the shape codec enters and leaves structures.
  */
private final class JsonShapeWriter private (gen: JsonGenerator, codec: JsonCodec, inStruct: Boolean) extends ShapeWriter {
  private var structWriter: JsonShapeWriter = scala.compiletime.uninitialized
  private var valueWriter: JsonShapeWriter  = scala.compiletime.uninitialized

  private val mapWriter: MapWriter = new MapWriter {
    def writeEntry(key: String)(value: ShapeWriter => Unit): Unit = {
      gen.writeName(key): Unit
      value(valueWriter)
    }
  }

  /** In a structure every value is a member, so its field name comes first. */
  private def name(schema: Schema): Unit =
    if (inStruct) gen.writeName(codec.fieldName(schema)): Unit

  def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit = {
    name(schema); (gen.writeStartObject(): Unit); members(structWriter); (gen.writeEndObject(): Unit)
  }

  def writeList(schema: Schema, size: Int)(elements: ShapeWriter => Unit): Unit = {
    name(schema); (gen.writeStartArray(): Unit); elements(valueWriter); (gen.writeEndArray(): Unit)
  }

  def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit = {
    name(schema); (gen.writeStartObject(): Unit); entries(mapWriter); (gen.writeEndObject(): Unit)
  }

  def writeBoolean(schema: Schema, value: Boolean): Unit = { name(schema); (gen.writeBoolean(value): Unit) }
  def writeByte(schema: Schema, value: Byte): Unit       = { name(schema); (gen.writeNumber(value.toInt): Unit) }
  def writeShort(schema: Schema, value: Short): Unit     = { name(schema); (gen.writeNumber(value.toInt): Unit) }
  def writeInteger(schema: Schema, value: Int): Unit     = { name(schema); (gen.writeNumber(value): Unit) }
  def writeLong(schema: Schema, value: Long): Unit       = { name(schema); (gen.writeNumber(value): Unit) }

  def writeFloat(schema: Schema, value: Float): Unit = writeDouble(schema, value.toDouble)

  def writeDouble(schema: Schema, value: Double): Unit = {
    name(schema)
    // Smithy's JSON protocols send non-finite numbers as strings.
    if (value.isNaN) (gen.writeString("NaN"): Unit)
    else if (value.isPosInfinity) (gen.writeString("Infinity"): Unit)
    else if (value.isNegInfinity) (gen.writeString("-Infinity"): Unit)
    else (gen.writeNumber(value): Unit)
  }

  def writeBigInteger(schema: Schema, value: BigInt): Unit = { name(schema); (gen.writeNumber(value.bigInteger): Unit) }
  def writeBigDecimal(schema: Schema, value: BigDecimal): Unit = {
    name(schema); (gen.writeNumber(value.bigDecimal.toPlainString): Unit)
  }
  def writeString(schema: Schema, value: String): Unit = { name(schema); (gen.writeString(value): Unit) }

  /** Base64 with padding, encoded by Jackson straight into its output buffer. */
  def writeBlob(schema: Schema, value: Blob): Unit = {
    name(schema)
    val bytes = value.unsafeBytes
    gen.writeBinary(bytes, 0, bytes.length): Unit
  }

  def writeTimestamp(schema: Schema, value: Instant): Unit = {
    name(schema)
    codec.timestampFormat(schema) match {
      case "date-time" => (gen.writeString(DateTimeFormatter.ISO_INSTANT.format(value)): Unit)
      case "http-date" => (gen.writeString(JsonCodec.HttpDate.format(value)): Unit)
      // Whole seconds, the common case, need no decimal arithmetic.
      case _ if value.getNano == 0 => (gen.writeNumber(value.getEpochSecond): Unit)
      case _                       => (gen.writeNumber(JsonCodec.epochSeconds(value)): Unit)
    }
  }

  def writeDocument(schema: Schema, value: Document): Unit = { name(schema); writeDoc(value) }

  private def writeDoc(value: Document): Unit = value match {
    case Document.DNull        => (gen.writeNull(): Unit)
    case Document.DBoolean(b)  => (gen.writeBoolean(b): Unit)
    case Document.DNumber(n)   => (gen.writeNumber(n.bigDecimal): Unit)
    case Document.DString(s)   => (gen.writeString(s): Unit)
    case Document.DArray(vs)   => (gen.writeStartArray(): Unit); vs.foreach(writeDoc); (gen.writeEndArray(): Unit)
    case Document.DObject(fs) =>
      (gen.writeStartObject(): Unit)
      fs.foreach { (k, v) => (gen.writeName(k): Unit); writeDoc(v) }
      (gen.writeEndObject(): Unit)
  }

  def writeNull(schema: Schema): Unit = { name(schema); (gen.writeNull(): Unit) }
}

private object JsonShapeWriter {

  /** The two writers of one serialization, linked; returns the one for top-level values. */
  def root(gen: JsonGenerator, codec: JsonCodec): JsonShapeWriter = {
    val struct = new JsonShapeWriter(gen, codec, inStruct = true)
    val value  = new JsonShapeWriter(gen, codec, inStruct = false)
    for (w <- List(struct, value)) { w.structWriter = struct; w.valueWriter = value }
    value
  }
}

/**
  * Reads from a Jackson parser, one token at a time. The parser's current token is always the first
  * token of the value this reader is about to read, and every read leaves it on that value's last token
  * (the value itself, or its closing `}` or `]`). So one reader serves a whole document: it passes itself
  * to each member, element and entry. After each callback, `skipChildren` skips whatever the callback
  * didn't read (an unknown member, or a null the codec only checked with `isNull`); on a value that was
  * read, or on a scalar, it does nothing.
  */
private final class JsonShapeReader(p: JsonParser, codec: JsonCodec) extends ShapeReader {
  // The build uses strictEquality; Jackson's token enum needs these to be matched on.
  private given CanEqual[JsonToken, JsonToken] = CanEqual.derived

  def isNull: Boolean = {
    val t = p.currentToken
    (t eq null) || (t eq JsonToken.VALUE_NULL)
  }

  /** The same names the tree reader reported (Jackson's node types). */
  private def kind: String = p.currentToken match {
    case null                                                => "MISSING"
    case JsonToken.START_OBJECT                              => "OBJECT"
    case JsonToken.START_ARRAY                               => "ARRAY"
    case JsonToken.VALUE_STRING                              => "STRING"
    case JsonToken.VALUE_NUMBER_INT | JsonToken.VALUE_NUMBER_FLOAT => "NUMBER"
    case JsonToken.VALUE_TRUE | JsonToken.VALUE_FALSE        => "BOOLEAN"
    case JsonToken.VALUE_NULL                                => "NULL"
    case other                                               => other.toString
  }

  private def fail(schema: Schema, expected: String): Nothing =
    throw new SerializationException(s"Expected $expected for ${schema.id}, got $kind")

  private def isNumber: Boolean = {
    val t = p.currentToken
    (t eq JsonToken.VALUE_NUMBER_INT) || (t eq JsonToken.VALUE_NUMBER_FLOAT)
  }

  def readStruct(schema: Schema, onUnknown: String => Unit)(onMember: (Schema, ShapeReader) => Unit): Unit = {
    if (p.currentToken ne JsonToken.START_OBJECT) fail(schema, "an object")
    val byName = codec.membersByFieldName(schema)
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
    if (p.currentToken ne JsonToken.START_OBJECT) fail(schema, "an object")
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

  def readByte(schema: Schema): Byte   = { integral(schema); p.getIntValue.toByte }
  def readShort(schema: Schema): Short = { integral(schema); p.getIntValue.toShort }
  def readInteger(schema: Schema): Int = { integral(schema); p.getIntValue }
  def readLong(schema: Schema): Long   = { integral(schema); p.getLongValue }
  def readFloat(schema: Schema): Float = readDouble(schema).toFloat

  def readDouble(schema: Schema): Double =
    if (isNumber) p.getDoubleValue
    else if (p.currentToken eq JsonToken.VALUE_STRING) p.getString match {
      case "NaN"       => Double.NaN
      case "Infinity"  => Double.PositiveInfinity
      case "-Infinity" => Double.NegativeInfinity
      case _           => fail(schema, "a number")
    }
    else fail(schema, "a number")

  def readBigInteger(schema: Schema): BigInt = { integral(schema); BigInt(p.getBigIntegerValue) }
  def readBigDecimal(schema: Schema): BigDecimal =
    if (isNumber) BigDecimal(p.getDecimalValue) else fail(schema, "a number")
  def readString(schema: Schema): String =
    if (p.currentToken eq JsonToken.VALUE_STRING) p.getString else fail(schema, "a string")

  def readBlob(schema: Schema): Blob =
    try Blob.wrap(Base64.getDecoder.decode(readString(schema)))
    catch { case e: IllegalArgumentException => throw new SerializationException(s"Invalid base64 for ${schema.id}", e) }

  def readTimestamp(schema: Schema): Instant =
    if (p.currentToken eq JsonToken.VALUE_NUMBER_INT) Instant.ofEpochSecond(p.getLongValue)
    else if (p.currentToken eq JsonToken.VALUE_NUMBER_FLOAT) JsonCodec.fromEpochSeconds(p.getDecimalValue)
    else if (p.currentToken eq JsonToken.VALUE_STRING) {
      val text = p.getString
      try {
        if (codec.timestampFormat(schema) == "http-date") Instant.from(DateTimeFormatter.RFC_1123_DATE_TIME.parse(text))
        else java.time.OffsetDateTime.parse(text).toInstant
      } catch {
        case e: java.time.format.DateTimeParseException =>
          throw new SerializationException(s"Invalid timestamp '$text' for ${schema.id}", e)
      }
    } else fail(schema, "a timestamp")

  def readDocument(schema: Schema): Document = document()

  private def document(): Document = p.currentToken match {
    case null | JsonToken.VALUE_NULL                                => Document.DNull
    case JsonToken.VALUE_TRUE                                       => Document.DBoolean(true)
    case JsonToken.VALUE_FALSE                                      => Document.DBoolean(false)
    case JsonToken.VALUE_NUMBER_INT | JsonToken.VALUE_NUMBER_FLOAT  => Document.DNumber(BigDecimal(p.getDecimalValue))
    case JsonToken.VALUE_STRING                                     => Document.DString(p.getString)
    case JsonToken.START_ARRAY =>
      val values = List.newBuilder[Document]
      while (p.nextToken() ne JsonToken.END_ARRAY) values += document()
      Document.DArray(values.result())
    case _ =>
      val fields = Map.newBuilder[String, Document]
      var key    = p.nextName()
      while (key ne null) {
        p.nextToken(): Unit
        fields += key -> document()
        key = p.nextName()
      }
      Document.DObject(fields.result())
  }
}
