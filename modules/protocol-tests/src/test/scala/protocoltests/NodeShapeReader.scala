package protocoltests

import java.nio.charset.StandardCharsets.UTF_8
import java.time.Instant

import scala.jdk.CollectionConverters.*
import scala.jdk.OptionConverters.*

import smithy.scala.runtime.*
import software.amazon.smithy.model.node.Node

/**
  * Reads a protocol test's `params` (a Smithy node) as a shape, so the generated codecs build the
  * expected input or output value. The params follow the protocol tests' conventions, not any wire
  * format: member names as written in the model, timestamps as epoch seconds, blobs as UTF-8 text,
  * and `NaN` / `Infinity` / `-Infinity` as strings.
  */
final class NodeShapeReader(node: Node) extends ShapeReader {

  def isNull: Boolean = node.isNullNode

  private def fail(schema: Schema, expected: String): Nothing =
    throw new SerializationException(
      s"params: expected $expected for ${schema.id}, got ${node.getType}"
    )

  def readStruct(schema: Schema, onUnknown: String => Unit)(
      onMember: (Schema, ShapeReader) => Unit
  ): Unit =
    node.asObjectNode.toScala.getOrElse(fail(schema, "an object")).getMembers.asScala.foreach {
      (k, v) =>
        schema.member(k.getValue) match {
          case Some(m) => onMember(m, new NodeShapeReader(v))
          case None    => onUnknown(k.getValue)
        }
    }

  def readList(schema: Schema)(onElement: ShapeReader => Unit): Unit =
    node.asArrayNode.toScala
      .getOrElse(fail(schema, "an array"))
      .getElements
      .asScala
      .foreach(e => onElement(new NodeShapeReader(e)))

  def readMap(schema: Schema)(onEntry: (String, ShapeReader) => Unit): Unit =
    node.asObjectNode.toScala.getOrElse(fail(schema, "an object")).getMembers.asScala.foreach {
      (k, v) =>
        onEntry(k.getValue, new NodeShapeReader(v))
    }

  private def number(schema: Schema): BigDecimal =
    node.asNumberNode.toScala
      .map(n => BigDecimal(n.getValue.toString))
      .getOrElse(fail(schema, "a number"))

  def readBoolean(schema: Schema): Boolean =
    node.asBooleanNode.toScala.map(_.getValue).getOrElse(fail(schema, "a boolean"))

  def readByte(schema: Schema): Byte   = number(schema).toByte
  def readShort(schema: Schema): Short = number(schema).toShort
  def readInteger(schema: Schema): Int = number(schema).toInt
  def readLong(schema: Schema): Long   = number(schema).toLong
  def readFloat(schema: Schema): Float = readDouble(schema).toFloat

  def readDouble(schema: Schema): Double =
    if (node.isStringNode) node.expectStringNode.getValue match {
      case "NaN"       => Double.NaN
      case "Infinity"  => Double.PositiveInfinity
      case "-Infinity" => Double.NegativeInfinity
      case other       => fail(schema, s"a number, not '$other'")
    }
    else number(schema).toDouble

  def readBigInteger(schema: Schema): BigInt     = number(schema).toBigInt
  def readBigDecimal(schema: Schema): BigDecimal = number(schema)

  def readString(schema: Schema): String =
    node.asStringNode.toScala.map(_.getValue).getOrElse(fail(schema, "a string"))

  def readBlob(schema: Schema): Blob = Blob(readString(schema).getBytes(UTF_8))

  def readTimestamp(schema: Schema): Instant =
    if (node.isStringNode) java.time.OffsetDateTime.parse(node.expectStringNode.getValue).toInstant
    else {
      val seconds = number(schema).bigDecimal
      val whole   = seconds.setScale(0, java.math.RoundingMode.FLOOR)
      Instant.ofEpochSecond(
        whole.longValueExact,
        seconds.subtract(whole).movePointRight(9).longValue
      )
    }

  def readDocument(schema: Schema): Document = document(node)

  private def document(n: Node): Document =
    if (n.isNullNode) Document.DNull
    else if (n.isBooleanNode) Document.DBoolean(n.expectBooleanNode.getValue)
    else if (n.isNumberNode) Document.DNumber(BigDecimal(n.expectNumberNode.getValue.toString))
    else if (n.isStringNode) Document.DString(n.expectStringNode.getValue)
    else if (n.isArrayNode)
      Document.DArray(n.expectArrayNode.getElements.asScala.toList.map(document))
    else
      Document.DObject(
        n.expectObjectNode.getMembers.asScala.toList.map((k, v) => k.getValue -> document(v)).toMap
      )

}
