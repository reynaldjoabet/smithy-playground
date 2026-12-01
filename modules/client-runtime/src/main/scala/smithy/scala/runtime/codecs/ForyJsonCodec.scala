package smithy.scala.runtime
package codecs

/**
  * Not implemented: Smithy JSON written and read with Apache Fory's JSON library (`org.apache.fory:fory-json`)
  * instead of Jackson. Same format and same rules as [[JsonCodec]], a different engine; the point is to compare the
  * two on this repo's real shapes in the JMH benchmark (`modules/bench`).
  *
  * It would drive fory-json's streaming API, the way [[JsonCodec]] drives Jackson's generator and parser:
  *   - writing through `ForyJson.writeUtf8(Utf8JsonWriter => ...)`: `writeObjectStart`/`End`, `writeArrayStart`/
  *     `End`, `writeComma(index)` before every member or element but the first, `writeFieldName`, and the value
  *     writers (`writeString`, `writeLong`, `writeBigDecimal`, `writeBase64`, `writeNull`, ...);
  *   - reading through `ForyJson.readUtf8(bytes, offset, length, Utf8JsonReader => ...)`: `expectToken('{')`, then
  *     `readFieldName`, `expectToken(':')`, a value reader, and `consumeCommaOrEndObject` until the object ends;
  *     `skipValue` for unknown members, `readBase64` for blobs, `tryReadNullToken` for nulls.
  *
  * A throwaway check against fory-json 1.7.8 confirmed those calls, and that `writeBase64` and `writeDouble(NaN)`
  * already write what Smithy JSON wants (`"AQID"`, `"NaN"`).
  *
  * What it would take from [[JsonCodec]]: the protocol's settings (`@jsonName`, the default timestamp format and
  * `@timestampFormat`), documents, `@sparse` nulls, and reading `"NaN"`, `"Infinity"` and `"-Infinity"` back into
  * floating-point members. It would implement [[Codec]] but not [[TreeCodec]]: `readTree` returns Jackson's
  * `JsonNode`, so protocols would keep Jackson for finding error codes in error bodies.
  *
  * Not `fory-json-scala`: that derives codecs from Scala case classes by their field names, bypassing the schema and
  * Smithy's JSON rules. Not Fory's binary format (`fory-scala`) either: no Smithy protocol uses it.
  *
  * When implemented, it belongs in its own module with the `fory-json` dependency, as the Hearth derivation is, so
  * the runtime itself doesn't depend on Fory.
  */
final class ForyJsonCodec extends PlannedCodec("ForyJsonCodec") {
  val mediaType: String = "application/json"
}
