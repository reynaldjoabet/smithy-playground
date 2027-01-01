package smithy.scala.runtime
package codecs

import java.math.BigDecimal as JBigDecimal
import java.nio.charset.StandardCharsets
import java.time.format.DateTimeFormatter
import java.time.Instant
import java.util.Base64

import org.apache.fory.json.reader.Utf8JsonReader
import org.apache.fory.json.writer.Utf8JsonWriter
import org.apache.fory.json.ForyJson
import org.apache.fory.json.ForyJsonException
import tools.jackson.databind.JsonNode

/**
  * Smithy JSON written and read with Apache Fory's JSON engine (`org.apache.fory:fory-json`)
  * instead of Jackson. The format and the rules are [[JsonCodec]]'s: `@jsonName` and
  * `@timestampFormat` as the settings say, `"NaN"` and `"Infinity"` as strings, base64 blobs,
  * documents, `__type` ignored in structures. Only the engine differs, so the same protocols can
  * use it: `JsonProtocols.registry(ForyJsonCodec.engine).resolve(service)`.
  *
  * Both directions stream, as [[JsonCodec]]'s do. Writing drives fory-json's `Utf8JsonWriter`
  * (`writeObjectStart`, `writeComma`, `writeFieldName`, the value writers); reading pulls from its
  * `Utf8JsonReader` as the shape codec asks. fory-json's reader has no current token, so this one
  * peeks at the next character instead, and skips any value a callback left unread (an unknown
  * member, or a null the shape codec only checked with `isNull`).
  *
  * [[readTree]], which protocols use to find an error's code before they know its shape, stays on
  * Jackson: it returns Jackson's `JsonNode`, and error bodies are small.
  *
  * @param settings
  *   the protocol's JSON settings
  * @param foryJson
  *   the fory-json instance; thread-safe, so one is shared by default
  */
final class ForyJsonCodec(
    val settings: JsonSettings,
    foryJson: ForyJson = ForyJsonCodec.DefaultForyJson
) extends TreeCodec {

  val mediaType: String = "application/json"

  /**
    * The Jackson codec with the same settings: field names, timestamp formats and [[readTree]] come
    * from it.
    */
  private[codecs] val rules: JsonCodec = new JsonCodec(settings)

  def serialize(writeShape: ShapeWriter => Unit): Array[Byte] =
    foryJson.writeUtf8(w => writeShape(ForyShapeWriter.root(w, this)))

  /**
    * Reads a body as it streams; an empty body reads as `{}`. Trailing content after the value is
    * an error.
    */
  def deserialize[A](bytes: Array[Byte])(readShape: ShapeReader => A): A = {
    val body = if (bytes.isEmpty) ForyJsonCodec.EmptyObject else bytes
    try
      foryJson.readUtf8(body, 0, body.length, r => new ForyShapeReader(r, this).readRoot(readShape))
    catch {
      case e: ForyJsonException =>
        throw new SerializationException(s"Invalid JSON body: ${e.getMessage}", e)
    }
  }

  def readTree(bytes: Array[Byte]): JsonNode = rules.readTree(bytes)

}

object ForyJsonCodec {

  private val EmptyObject: Array[Byte] = "{}".getBytes(StandardCharsets.UTF_8)

  /**
    * One fory-json instance for every codec that isn't given its own.
    */
  val DefaultForyJson: ForyJson = ForyJson.builder().build()

  /**
    * The JSON protocols on fory-json:
    * `JsonProtocols.registry(ForyJsonCodec.engine).resolve(service)`.
    */
  val engine: JsonEngine = settings => new ForyJsonCodec(settings)

}

/**
  * Writes to a fory-json writer. fory-json writes a comma only when told, with `writeComma(index)`
  * before every value but the first in an object or array, so the writers share a stack of counts,
  * one per open object or array.
  *
  * A serialization uses three writers, made by [[ForyShapeWriter.root]], that hand each other on as
  * the shape codec enters and leaves values: one for structure members (a comma, then the field
  * name), one for list elements and the top-level value (a comma when inside an array), and one for
  * a map entry's value, whose comma and key the map writer has already written.
  */
private final class ForyShapeWriter private (
    w: Utf8JsonWriter,
    codec: ForyJsonCodec,
    state: ForyShapeWriter.State,
    kind: Int
) extends ShapeWriter {

  import ForyShapeWriter.*

  private var structWriter: ForyShapeWriter = scala.compiletime.uninitialized
  private var valueWriter: ForyShapeWriter  = scala.compiletime.uninitialized
  private var entryWriter: ForyShapeWriter  = scala.compiletime.uninitialized

  private val mapWriter: MapWriter = new MapWriter {
    def writeEntry(key: String)(value: ShapeWriter => Unit): Unit = {
      state.comma(w)
      w.writeFieldName(key)
      value(entryWriter)
    }
  }

  /**
    * What comes before every value: its comma, and in a structure its field name.
    */
  private def start(schema: Schema): Unit =
    if (kind == Member) { state.comma(w); w.writeFieldName(codec.rules.fieldName(schema)) }
    else if (kind == Element) state.comma(w)

  def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit = {
    start(schema); w.writeObjectStart(); state.open(); members(structWriter); state.close();
    w.writeObjectEnd()
  }

  def writeList(schema: Schema, size: Int)(elements: ShapeWriter => Unit): Unit = {
    start(schema); w.writeArrayStart(); state.open(); elements(valueWriter); state.close();
    w.writeArrayEnd()
  }

  def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit = {
    start(schema); w.writeObjectStart(); state.open(); entries(mapWriter); state.close();
    w.writeObjectEnd()
  }

  def writeBoolean(schema: Schema, value: Boolean): Unit = { start(schema); w.writeBoolean(value) }
  def writeByte(schema: Schema, value: Byte): Unit       = { start(schema); w.writeInt(value.toInt) }
  def writeShort(schema: Schema, value: Short): Unit     = { start(schema); w.writeInt(value.toInt) }
  def writeInteger(schema: Schema, value: Int): Unit     = { start(schema); w.writeInt(value) }
  def writeLong(schema: Schema, value: Long): Unit       = { start(schema); w.writeLong(value) }

  /**
    * As [[JsonCodec]] does: a float is written as the double it widens to.
    */
  def writeFloat(schema: Schema, value: Float): Unit = writeDouble(schema, value.toDouble)

  /**
    * fory-json already writes non-finite numbers as Smithy wants them: `"NaN"`, `"Infinity"`,
    * `"-Infinity"`.
    */
  def writeDouble(schema: Schema, value: Double): Unit = { start(schema); w.writeDouble(value) }

  def writeBigInteger(schema: Schema, value: BigInt): Unit = {
    start(schema); w.writeBigInteger(value.bigInteger)
  }

  /**
    * Plain digits, as [[JsonCodec]] writes them: fory-json's `writeBigDecimal` would write `1E+3`
    * for 1000.
    */
  def writeBigDecimal(schema: Schema, value: BigDecimal): Unit = {
    start(schema); w.writeNumber(value.bigDecimal.toPlainString)
  }

  def writeString(schema: Schema, value: String): Unit = { start(schema); w.writeString(value) }

  /**
    * Base64 with padding, encoded by fory-json straight into its buffer.
    */
  def writeBlob(schema: Schema, value: Blob): Unit = {
    start(schema); w.writeBase64(value.unsafeBytes)
  }

  def writeTimestamp(schema: Schema, value: Instant): Unit = {
    start(schema)
    codec.rules.timestampFormat(schema) match {
      case "date-time"             => w.writeString(DateTimeFormatter.ISO_INSTANT.format(value))
      case "http-date"             => w.writeString(TextFormat.HttpDate.format(value))
      case _ if value.getNano == 0 => w.writeLong(value.getEpochSecond)
      case _                       => w.writeNumber(TextFormat.epochSeconds(value))
    }
  }

  def writeDocument(schema: Schema, value: Document): Unit = { start(schema); writeDoc(value) }

  private def writeDoc(value: Document): Unit = value match {
    case Document.DNull       => w.writeNull()
    case Document.DBoolean(b) => w.writeBoolean(b)
    case Document.DNumber(n)  => w.writeNumber(n.bigDecimal.toString)
    case Document.DString(s)  => w.writeString(s)
    case Document.DArray(vs)  =>
      w.writeArrayStart()
      var i = 0
      for (v <- vs) { w.writeComma(i); writeDoc(v); i += 1 }
      w.writeArrayEnd()
    case Document.DObject(fs) =>
      w.writeObjectStart()
      var i = 0
      for ((k, v) <- fs) { w.writeComma(i); w.writeFieldName(k); writeDoc(v); i += 1 }
      w.writeObjectEnd()
  }

  def writeNull(schema: Schema): Unit = { start(schema); w.writeNull() }

}

private object ForyShapeWriter {

  private val Member  = 0
  private val Element = 1
  private val Entry   = 2

  /**
    * How many values each open object or array holds so far, innermost last.
    */
  final class State {

    private var counts = new Array[Int](16)
    private var depth  = 0

    def open(): Unit = {
      if (depth == counts.length) counts = java.util.Arrays.copyOf(counts, depth * 2)
      counts(depth) = 0
      depth += 1
    }

    def close(): Unit = depth -= 1

    /**
      * The comma before a value inside an object or array; nothing at the top level.
      */
    def comma(w: Utf8JsonWriter): Unit =
      if (depth > 0) { w.writeComma(counts(depth - 1)); counts(depth - 1) += 1 }

  }

  /**
    * The three writers of one serialization, linked; returns the one for the top-level value.
    */
  def root(w: Utf8JsonWriter, codec: ForyJsonCodec): ForyShapeWriter = {
    val state  = new State
    val member = new ForyShapeWriter(w, codec, state, Member)
    val elem   = new ForyShapeWriter(w, codec, state, Element)
    val entry  = new ForyShapeWriter(w, codec, state, Entry)
    for (x <- List(member, elem, entry)) {
      x.structWriter = member; x.valueWriter = elem; x.entryWriter = entry
    }
    elem
  }

}

/**
  * Reads from a fory-json reader. The reader always sits just before the value this reader is about
  * to read, and `peekToken` shows that value's first character, which is all [[isNull]] and the
  * type checks need. Every read sets `consumed`; after each member, element or entry callback, a
  * value the callback didn't read is skipped, so one reader serves the whole document.
  */
private final class ForyShapeReader(r: Utf8JsonReader, codec: ForyJsonCodec) extends ShapeReader {

  private var consumed = false

  private def done[A](value: A): A = { consumed = true; value }

  /**
    * Runs `read` on the whole document, then skips the root if `read` didn't read it, as fory-json
    * then checks that nothing follows.
    */
  def readRoot[A](readShape: ShapeReader => A): A = {
    val value = readShape(this)
    if (!consumed) r.skipValue()
    value
  }

  /**
    * Runs one callback on the next value, then skips that value if the callback didn't read it.
    */
  private def visit(callback: => Unit): Unit = {
    consumed = false
    callback
    if (!consumed) r.skipValue()
  }

  def isNull: Boolean = r.peekToken() == 'n'

  /**
    * The same names [[JsonCodec]]'s messages use.
    */
  private def kind: String = r.peekToken() match {
    case '{'                        => "OBJECT"
    case '['                        => "ARRAY"
    case '"'                        => "STRING"
    case 't' | 'f'                  => "BOOLEAN"
    case 'n'                        => "NULL"
    case c if c == '-' || c.isDigit => "NUMBER"
    case c                          => s"'$c'"
  }

  private def fail(schema: Schema, expected: String): Nothing =
    throw new SerializationException(s"Expected $expected for ${schema.id}, got $kind")

  private def isNumber: Boolean = { val c = r.peekToken(); c == '-' || c.isDigit }
  private def isString: Boolean = r.peekToken() == '"'

  def readStruct(schema: Schema, onUnknown: String => Unit)(
      onMember: (Schema, ShapeReader) => Unit
  ): Unit = {
    if (r.peekToken() != '{') fail(schema, "an object")
    r.expect('{')
    val byName = codec.rules.membersByFieldName(schema)
    if (!r.consume('}')) {
      var more = true
      while (more) {
        val key = r.readFieldName()
        r.expect(':')
        val member = byName.get(key)
        visit {
          if (member ne null) onMember(member, this)
          else if (key != "__type") onUnknown(key)
        }
        more = r.consumeCommaOrEndObject()
      }
    }
    consumed = true
  }

  def readList(schema: Schema)(onElement: ShapeReader => Unit): Unit = {
    if (r.peekToken() != '[') fail(schema, "an array")
    r.expect('[')
    if (!r.consume(']')) {
      var more = true
      while (more) {
        visit(onElement(this))
        more = r.consumeCommaOrEndArray()
      }
    }
    consumed = true
  }

  def readMap(schema: Schema)(onEntry: (String, ShapeReader) => Unit): Unit = {
    if (r.peekToken() != '{') fail(schema, "an object")
    r.expect('{')
    if (!r.consume('}')) {
      var more = true
      while (more) {
        val key = r.readFieldName()
        r.expect(':')
        visit(onEntry(key, this))
        more = r.consumeCommaOrEndObject()
      }
    }
    consumed = true
  }

  def readBoolean(schema: Schema): Boolean = r.peekToken() match {
    case 't' | 'f' => done(r.readBoolean())
    case _         => fail(schema, "a boolean")
  }

  /**
    * An integer token: fory-json refuses a fraction or an overflow, and the message names the
    * shape.
    */
  private def integral[A](schema: Schema)(read: => A): A = {
    if (!isNumber) fail(schema, "an integer")
    try done(read)
    catch {
      case e: ForyJsonException =>
        throw new SerializationException(
          s"Expected an integer for ${schema.id}: ${e.getMessage}",
          e
        )
    }
  }

  def readByte(schema: Schema): Byte   = IntegerRange.byte(schema, integral(schema)(r.readInt()))
  def readShort(schema: Schema): Short = IntegerRange.short(schema, integral(schema)(r.readInt()))
  def readInteger(schema: Schema): Int = integral(schema)(r.readInt())
  def readLong(schema: Schema): Long   = integral(schema)(r.readLong())
  def readFloat(schema: Schema): Float = readDouble(schema).toFloat

  def readDouble(schema: Schema): Double =
    if (isNumber) done(r.readDouble())
    else if (isString) done(r.readString()) match {
      case "NaN"       => Double.NaN
      case "Infinity"  => Double.PositiveInfinity
      case "-Infinity" => Double.NegativeInfinity
      case _           => throw new SerializationException(s"Expected a number for ${schema.id}, got STRING")
    }
    else fail(schema, "a number")

  def readBigInteger(schema: Schema): BigInt = integral(schema)(BigInt(r.readBigInteger()))

  def readBigDecimal(schema: Schema): BigDecimal =
    if (isNumber) done(BigDecimal(r.readBigDecimal())) else fail(schema, "a number")

  def readString(schema: Schema): String =
    if (isString) done(r.readString()) else fail(schema, "a string")

  /**
    * Decoded as [[JsonCodec]] decodes it, so both accept and refuse the same base64.
    */
  def readBlob(schema: Schema): Blob =
    try Blob.wrap(Base64.getDecoder.decode(readString(schema)))
    catch {
      case e: IllegalArgumentException =>
        throw new SerializationException(s"Invalid base64 for ${schema.id}", e)
    }

  def readTimestamp(schema: Schema): Instant =
    if (isNumber) {
      val text = done(r.readNumberAsString())
      if (text.exists(c => c == '.' || c == 'e' || c == 'E'))
        TextFormat.fromEpochSeconds(new JBigDecimal(text))
      else Instant.ofEpochSecond(text.toLong)
    } else if (isString) {
      val text = done(r.readString())
      try
        if (codec.rules.timestampFormat(schema) == "http-date")
          Instant.from(DateTimeFormatter.RFC_1123_DATE_TIME.parse(text))
        else java.time.OffsetDateTime.parse(text).toInstant
      catch {
        case e: java.time.format.DateTimeParseException =>
          throw new SerializationException(s"Invalid timestamp '$text' for ${schema.id}", e)
      }
    } else fail(schema, "a timestamp")

  def readDocument(schema: Schema): Document = done(document())

  private def document(): Document = r.peekToken() match {
    case 'n'       => r.readNull(); Document.DNull
    case 't' | 'f' => Document.DBoolean(r.readBoolean())
    case '"'       => Document.DString(r.readString())
    case '['       =>
      r.expect('[')
      val values = List.newBuilder[Document]
      if (!r.consume(']')) {
        var more = true
        while (more) { values += document(); more = r.consumeCommaOrEndArray() }
      }
      Document.DArray(values.result())
    case '{' =>
      r.expect('{')
      val fields = Map.newBuilder[String, Document]
      if (!r.consume('}')) {
        var more = true
        while (more) {
          val key = r.readFieldName()
          r.expect(':')
          fields += key -> document()
          more = r.consumeCommaOrEndObject()
        }
      }
      Document.DObject(fields.result())
    case _ => Document.DNumber(BigDecimal(r.readBigDecimal()))
  }

}
