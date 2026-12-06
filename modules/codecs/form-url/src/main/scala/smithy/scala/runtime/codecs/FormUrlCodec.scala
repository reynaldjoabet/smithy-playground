package smithy.scala.runtime
package codecs

import java.nio.charset.StandardCharsets.UTF_8
import java.time.Instant
import java.util.Base64

import scala.collection.mutable.ArrayBuffer

/**
  * How a protocol wants form parameters named.
  *
  * @param ec2Names
  *   ec2Query's naming: `@ec2QueryName`, else the capitalized `@xmlName`, else the capitalized
  *   member name; lists are always flattened (`TagSpecification.1.Tag.1.Key`). Not implemented yet:
  *   only awsQuery's naming is.
  */
final case class FormUrlSettings(ec2Names: Boolean = false)

/**
  * `application/x-www-form-urlencoded` request bodies, as awsQuery writes them (IAM, STS, SNS,
  * Elastic Load Balancing, RDS ...). Responses of that protocol are XML ([[XmlCodec]]).
  *
  * The protocol adds `Action=<Operation>&Version=<service version>`; this codec writes the input's
  * members:
  *   - nested members join with dots: `Attributes.entry.1.key=VisibilityTimeout`;
  *   - lists are `Name.member.1=...`, or `Name.1=...` when `@xmlFlattened`;
  *   - maps are `Name.entry.1.key` / `Name.entry.1.value`, or `Name.1.key` when flattened;
  *   - `@xmlName` renames keys (on a list or map member, the `member`, `key` and `value` parts
  *     too);
  *   - timestamps are `date-time` unless `@timestampFormat` says otherwise; blobs are base64;
  *   - an empty list is written as `Name=`, so the server sees it was set.
  *
  * Writing only: query protocols never send form-encoded responses, so `deserialize` has nothing to
  * read.
  */
final class FormUrlCodec(val settings: FormUrlSettings = FormUrlSettings()) extends Codec {

  if (settings.ec2Names)
    throw new CodecNotImplemented("FormUrlCodec with ec2Query names", mediaType)

  def mediaType: String = "application/x-www-form-urlencoded"

  /**
    * The parameters, in the order they're written.
    */
  def params(writeShape: ShapeWriter => Unit): Vector[(String, String)] = {
    val out = ArrayBuffer.empty[(String, String)]
    writeShape(new FormWriter(out, "", inStruct = false))
    out.toVector
  }

  def serialize(writeShape: ShapeWriter => Unit): Array[Byte] =
    FormUrlCodec.encode(params(writeShape)).getBytes(UTF_8)

  def deserialize[A](bytes: Array[Byte])(readShape: ShapeReader => A): A =
    throw new UnsupportedOperationException(
      "FormUrlCodec only writes: query protocols answer in XML"
    )

}

object FormUrlCodec {

  /**
    * `k=v&k=v`, keys and values percent-encoded (RFC 3986).
    */
  def encode(params: Seq[(String, String)]): String =
    params
      .map((k, v) => s"${TextFormat.percentEncode(k)}=${TextFormat.percentEncode(v)}")
      .mkString("&")

  private[codecs] def name(member: Schema): String =
    member.traitValue(Traits.XmlName).getOrElse(member.memberName)

}

/**
  * Writes form parameters. Like the JSON writer, it has two modes: inside a structure each value is
  * a member, whose name is added to the prefix; elsewhere (a list element, a map value) the prefix
  * is already the whole key.
  */
private final class FormWriter(
    out: ArrayBuffer[(String, String)],
    prefix: String,
    inStruct: Boolean
) extends ShapeWriter {

  private def key(schema: Schema): String =
    if (!inStruct) prefix
    else if (prefix.isEmpty) FormUrlCodec.name(schema)
    else s"$prefix.${FormUrlCodec.name(schema)}"

  private def add(schema: Schema, value: String): Unit = out += key(schema) -> value

  def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit =
    members(new FormWriter(out, key(schema), inStruct = true))

  def writeList(schema: Schema, size: Int)(elements: ShapeWriter => Unit): Unit = {
    val k = key(schema)
    if (size == 0) out += k -> ""
    else {
      val base =
        if (schema.hasTrait(Traits.XmlFlattened)) k
        else s"$k.${schema.members(0).traitValue(Traits.XmlName).getOrElse("member")}"
      elements(new IndexedWriter(i => new FormWriter(out, s"$base.$i", inStruct = false)))
    }
  }

  def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit = {
    val k         = key(schema)
    val base      = if (schema.hasTrait(Traits.XmlFlattened)) k else s"$k.entry"
    val keyName   = schema.members(0).traitValue(Traits.XmlName).getOrElse("key")
    val valueName = schema.members(1).traitValue(Traits.XmlName).getOrElse("value")
    var i         = 0
    entries(new MapWriter {
      def writeEntry(entryKey: String)(value: ShapeWriter => Unit): Unit = {
        i   += 1
        out += s"$base.$i.$keyName" -> entryKey
        value(new FormWriter(out, s"$base.$i.$valueName", inStruct = false))
      }
    })
  }

  def writeBoolean(schema: Schema, value: Boolean): Unit = add(schema, value.toString)
  def writeByte(schema: Schema, value: Byte): Unit       = add(schema, value.toString)
  def writeShort(schema: Schema, value: Short): Unit     = add(schema, value.toString)
  def writeInteger(schema: Schema, value: Int): Unit     = add(schema, value.toString)
  def writeLong(schema: Schema, value: Long): Unit       = add(schema, value.toString)

  def writeFloat(schema: Schema, value: Float): Unit =
    add(schema, TextFormat.decimal(java.lang.Float.toString(value), value.toDouble))

  def writeDouble(schema: Schema, value: Double): Unit =
    add(schema, TextFormat.decimal(java.lang.Double.toString(value), value))

  def writeBigInteger(schema: Schema, value: BigInt): Unit = add(schema, value.toString)

  def writeBigDecimal(schema: Schema, value: BigDecimal): Unit =
    add(schema, value.bigDecimal.toPlainString)

  def writeString(schema: Schema, value: String): Unit = add(schema, value)

  def writeBlob(schema: Schema, value: Blob): Unit =
    add(schema, Base64.getEncoder.encodeToString(value.unsafeBytes))

  def writeTimestamp(schema: Schema, value: Instant): Unit =
    add(
      schema,
      TextFormat.formatTimestamp(
        value,
        schema.traitValue(Traits.TimestampFormat).getOrElse("date-time")
      )
    )

  def writeDocument(schema: Schema, value: Document): Unit =
    throw new SerializationException(s"awsQuery doesn't support documents: ${schema.id}")

  def writeNull(schema: Schema): Unit = ()

}

/**
  * Hands each element of a list its own writer, numbered from 1.
  */
private final class IndexedWriter(writerFor: Int => ShapeWriter) extends ShapeWriter {

  private var i                   = 0
  private def next(): ShapeWriter = { i += 1; writerFor(i) }

  def writeStruct(schema: Schema)(members: ShapeWriter => Unit): Unit =
    next().writeStruct(schema)(members)

  def writeList(schema: Schema, size: Int)(elements: ShapeWriter => Unit): Unit =
    next().writeList(schema, size)(elements)

  def writeMap(schema: Schema, size: Int)(entries: MapWriter => Unit): Unit =
    next().writeMap(schema, size)(entries)

  def writeBoolean(schema: Schema, value: Boolean): Unit   = next().writeBoolean(schema, value)
  def writeByte(schema: Schema, value: Byte): Unit         = next().writeByte(schema, value)
  def writeShort(schema: Schema, value: Short): Unit       = next().writeShort(schema, value)
  def writeInteger(schema: Schema, value: Int): Unit       = next().writeInteger(schema, value)
  def writeLong(schema: Schema, value: Long): Unit         = next().writeLong(schema, value)
  def writeFloat(schema: Schema, value: Float): Unit       = next().writeFloat(schema, value)
  def writeDouble(schema: Schema, value: Double): Unit     = next().writeDouble(schema, value)
  def writeBigInteger(schema: Schema, value: BigInt): Unit = next().writeBigInteger(schema, value)

  def writeBigDecimal(schema: Schema, value: BigDecimal): Unit =
    next().writeBigDecimal(schema, value)

  def writeString(schema: Schema, value: String): Unit     = next().writeString(schema, value)
  def writeBlob(schema: Schema, value: Blob): Unit         = next().writeBlob(schema, value)
  def writeTimestamp(schema: Schema, value: Instant): Unit = next().writeTimestamp(schema, value)
  def writeDocument(schema: Schema, value: Document): Unit = next().writeDocument(schema, value)
  def writeNull(schema: Schema): Unit                      = next().writeNull(schema)

}
