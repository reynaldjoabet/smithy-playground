package smithy.scala.runtime
package protocols

import java.nio.charset.StandardCharsets.UTF_8
import java.time.Instant
import java.util.Base64

import scala.collection.mutable.ArrayBuffer

import smithy.scala.runtime.codecs.*

/*
 * Values in a URI label, a query string or a header: the text rules every HTTP binding protocol shares (restJson1
 * today; restXml would use the same). Writing goes through HttpTextWriter, a ShapeWriter the member's shape codec
 * writes into, so the same walk that fills a body also fills a header. Reading goes through HttpTextReader.
 */

/**
  * How scalars look in a URI label, a query string or a header, and back.
  */
private[runtime] object HttpText {

  enum Location derives CanEqual { case Label, Query, Header }

  /**
    * One value as text; `quotable` for strings, which a header list quotes when they hold `,` or
    * `"`.
    */
  final case class Text(text: String, quotable: Boolean)

  def timestampFormat(schema: Schema, location: Location): String =
    schema
      .traitValue(Traits.TimestampFormat)
      .getOrElse(if (location == Location.Header) "http-date" else "date-time")

  export TextFormat.{decimal, formatTimestamp, parseTimestamp, percentEncode}

  /**
    * A header list: elements joined by `, `, and strings quoted when they hold a comma or a quote.
    */
  def headerList(values: Seq[Text]): String =
    values
      .map { v =>
        if (v.quotable && (v.text.contains(',') || v.text.contains('"')))
          "\"" + v.text.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
        else v.text
      }
      .mkString(", ")

  /**
    * Splits a header list on commas outside quotes, and unquotes the elements.
    */
  def splitHeaderList(value: String): Vector[String] = {
    val parts   = Vector.newBuilder[String]
    val current = new java.lang.StringBuilder
    var quoted  = false
    var i       = 0
    while (i < value.length) {
      val c = value.charAt(i)
      if (quoted && c == '\\' && i + 1 < value.length) {
        current.append(value.charAt(i + 1)); i += 1
      } else if (c == '"') quoted = !quoted
      else if (c == ',' && !quoted) { parts += current.toString.trim; current.setLength(0) }
      else current.append(c)
      i += 1
    }
    parts += current.toString.trim
    parts.result()
  }

  /**
    * Runs a write against a collector and returns the texts it produced: one for a scalar, one per
    * element for a list.
    */
  def collect(location: Location, writeShape: ShapeWriter => Unit): Vector[Text] = {
    val writer = new HttpTextWriter(location)
    writeShape(writer)
    writer.texts.toVector
  }

  /**
    * A header's texts; `None` when nothing was written (a null), `Some(empty)` for an empty list.
    */
  def collectHeader(writeShape: ShapeWriter => Unit): Option[Vector[Text]] = {
    val writer = new HttpTextWriter(Location.Header)
    writeShape(writer)
    if (writer.texts.isEmpty && !writer.sawList) None else Some(writer.texts.toVector)
  }

  /**
    * A writer for a map of strings or lists of strings (`@httpQueryParams`, `@httpPrefixHeaders`):
    * one call per value.
    */
  def mapCollector(location: Location, onValue: (String, Text) => Unit): ShapeWriter =
    new OnlyStructWriter {
      def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit =
        throw new SerializationException(
          s"${schema.id} can't be bound to a query string or headers"
        )
      override def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit =
        entries(new MapWriter {
          def writeEntry(key: String)(value: ShapeWriter => Unit): Unit =
            collect(location, value).foreach(onValue(key, _))
        })
    }

  /**
    * A ShapeWriter that turns scalar writes, and the elements of a list, into text for one
    * location.
    */
  private final class HttpTextWriter(location: Location) extends ShapeWriter {

    val texts                           = ArrayBuffer.empty[Text]
    var sawList                         = false
    private def add(text: String): Unit = texts += Text(text, quotable = false)

    def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit =
      throw new SerializationException(
        s"${schema.id}: a structure can't be bound to a label, query string or header"
      )

    def writeList(schema: Schema, size: Int)(elements: ShapeWriter => Unit): Unit = {
      sawList = true; elements(this)
    }

    def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit =
      throw new SerializationException(
        s"${schema.id}: a map can't be bound to a label, query string or header"
      )

    def writeBoolean(schema: Schema, value: Boolean): Unit = add(value.toString)
    def writeByte(schema: Schema, value: Byte): Unit       = add(value.toString)
    def writeShort(schema: Schema, value: Short): Unit     = add(value.toString)
    def writeInteger(schema: Schema, value: Int): Unit     = add(value.toString)
    def writeLong(schema: Schema, value: Long): Unit       = add(value.toString)

    def writeFloat(schema: Schema, value: Float): Unit = add(
      decimal(java.lang.Float.toString(value), value.toDouble)
    )

    def writeDouble(schema: Schema, value: Double): Unit = add(
      decimal(java.lang.Double.toString(value), value)
    )

    def writeBigInteger(schema: Schema, value: BigInt): Unit = add(value.toString)

    def writeBigDecimal(schema: Schema, value: BigDecimal): Unit = add(
      value.bigDecimal.toPlainString
    )

    /**
      * A header string with `@mediaType` is base64, so JSON and other text survive the header
      * syntax.
      */
    def writeString(schema: Schema, value: String): Unit =
      if (location == Location.Header && schema.hasTrait(Traits.MediaType))
        add(Base64.getEncoder.encodeToString(value.getBytes(UTF_8)))
      else texts += Text(value, quotable = true)

    def writeBlob(schema: Schema, value: Blob): Unit = add(
      Base64.getEncoder.encodeToString(value.unsafeBytes)
    )

    def writeTimestamp(schema: Schema, value: Instant): Unit = add(
      formatTimestamp(value, timestampFormat(schema, location))
    )

    def writeDocument(schema: Schema, value: Document): Unit =
      throw new SerializationException(
        s"${schema.id}: a document can't be bound to a label, query string or header"
      )

    def writeNull(schema: Schema): Unit = ()

  }

}

/**
  * The other direction: one header value (or status code) read as a scalar, or as a list when the
  * member is a list.
  */
private final class HttpTextReader(text: String, location: HttpText.Location)
    extends UnsupportedReader("a header") {

  private def number[A](schema: Schema)(parse: String => A): A =
    try parse(text.trim)
    catch {
      case e: NumberFormatException =>
        throw new SerializationException(s"Invalid number '$text' for ${schema.id}", e)
    }

  private def double(schema: Schema): Double = text.trim match {
    case "NaN"       => Double.NaN
    case "Infinity"  => Double.PositiveInfinity
    case "-Infinity" => Double.NegativeInfinity
    case other       => number(schema)(_ => other.toDouble)
  }

  override def readBoolean(schema: Schema): Boolean = text.trim match {
    case "true"  => true
    case "false" => false
    case _       => throw new SerializationException(s"Invalid boolean '$text' for ${schema.id}")
  }

  override def readByte(schema: Schema): Byte             = number(schema)(_.toByte)
  override def readShort(schema: Schema): Short           = number(schema)(_.toShort)
  override def readInteger(schema: Schema): Int           = number(schema)(_.toInt)
  override def readLong(schema: Schema): Long             = number(schema)(_.toLong)
  override def readFloat(schema: Schema): Float           = double(schema).toFloat
  override def readDouble(schema: Schema): Double         = double(schema)
  override def readBigInteger(schema: Schema): BigInt     = number(schema)(BigInt(_))
  override def readBigDecimal(schema: Schema): BigDecimal = number(schema)(BigDecimal(_))

  override def readString(schema: Schema): String =
    if (location == HttpText.Location.Header && schema.hasTrait(Traits.MediaType))
      try new String(Base64.getDecoder.decode(text.trim), UTF_8)
      catch {
        case e: IllegalArgumentException =>
          throw new SerializationException(s"Invalid base64 for ${schema.id}", e)
      }
    else text

  override def readBlob(schema: Schema): Blob =
    try Blob.wrap(Base64.getDecoder.decode(text.trim))
    catch {
      case e: IllegalArgumentException =>
        throw new SerializationException(s"Invalid base64 for ${schema.id}", e)
    }

  override def readTimestamp(schema: Schema): Instant =
    HttpText.parseTimestamp(schema, text.trim, HttpText.timestampFormat(schema, location))

  /**
    * A header list. `http-date` timestamps hold a comma themselves (`Mon, 16 Dec 2019 ...`), so a
    * list of them splits into twice as many parts, which are paired up again.
    */
  override def readList(schema: Schema)(onElement: ShapeReader => Unit): Unit = {
    val element = schema.members(0)
    val parts   = HttpText.splitHeaderList(text)
    val values  =
      if (
        element.shapeType == ShapeType.Timestamp && HttpText.timestampFormat(
          element,
          location
        ) == "http-date"
      )
        parts.grouped(2).map(_.mkString(", ")).toVector
      else parts
    values.foreach(v => onElement(new HttpTextReader(v, location)))
  }

}
