package smithy.scala.runtime
package codecs

import java.math.BigDecimal as JBigDecimal
import java.nio.charset.StandardCharsets.UTF_8
import java.time.format.DateTimeFormatter
import java.time.Instant
import java.time.ZoneOffset

/**
  * How Smithy writes scalars as text, whatever the format: the three timestamp formats, decimals
  * without exponent notation, and RFC 3986 percent-encoding. The JSON, form-url and ZIO Blocks
  * codecs and the HTTP binding protocols all use it, so it lives here rather than in any one of
  * them.
  */
private[runtime] object TextFormat {

  /**
    * IMF-fixdate (RFC 9110), Smithy's `http-date`: `Mon, 02 Dec 2019 23:48:18 GMT`. Not
    * `RFC_1123_DATE_TIME`, which writes single-digit days without the leading zero. It parses
    * either.
    */
  val HttpDate: DateTimeFormatter =
    DateTimeFormatter
      .ofPattern("EEE, dd MMM yyyy HH:mm:ss 'GMT'", java.util.Locale.US)
      .withZone(ZoneOffset.UTC)

  def epochSeconds(t: Instant): String =
    JBigDecimal
      .valueOf(t.getEpochSecond)
      .add(JBigDecimal.valueOf(t.getNano.toLong, 9))
      .stripTrailingZeros()
      .toPlainString

  def fromEpochSeconds(value: JBigDecimal): Instant = {
    val seconds = value.setScale(0, java.math.RoundingMode.FLOOR)
    val nanos   = value.subtract(seconds).movePointRight(9).intValue()
    Instant.ofEpochSecond(seconds.longValueExact(), nanos.toLong)
  }

  def formatTimestamp(value: Instant, format: String): String = format match {
    case "http-date"     => HttpDate.format(value)
    case "epoch-seconds" => epochSeconds(value)
    case _               => DateTimeFormatter.ISO_INSTANT.format(value)
  }

  def parseTimestamp(schema: Schema, text: String, format: String): Instant =
    try
      format match {
        case "http-date"     => Instant.from(DateTimeFormatter.RFC_1123_DATE_TIME.parse(text))
        case "epoch-seconds" => fromEpochSeconds(new JBigDecimal(text))
        case _               => java.time.OffsetDateTime.parse(text).toInstant
      }
    catch {
      case e: (java.time.DateTimeException | NumberFormatException) =>
        throw new SerializationException(s"Invalid timestamp '$text' for ${schema.id}", e)
    }

  /**
    * A finite number without exponent notation (`1.1`, `10000000000.0`), and Smithy's names for the
    * others.
    */
  def decimal(text: String, value: Double): String =
    if (value.isNaN) "NaN"
    else if (value.isPosInfinity) "Infinity"
    else if (value.isNegInfinity) "-Infinity"
    else new JBigDecimal(text).toPlainString

  /**
    * RFC 3986 percent-encoding: everything but the unreserved characters.
    */
  def percentEncode(value: String): String = {
    val bytes = value.getBytes(UTF_8)
    val out   = new java.lang.StringBuilder(bytes.length)
    for (b <- bytes) {
      val c = (b & 0xff).toChar
      if (
        (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '-' || c == '.' || c == '_' || c == '~'
      )
        out.append(c)
      else
        out
          .append('%')
          .append("0123456789ABCDEF".charAt((b >> 4) & 0xf))
          .append("0123456789ABCDEF".charAt(b & 0xf))
    }
    out.toString
  }

}
