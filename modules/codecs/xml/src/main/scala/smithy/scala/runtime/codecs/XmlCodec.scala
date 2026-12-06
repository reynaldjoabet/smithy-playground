package smithy.scala.runtime
package codecs

import java.io.ByteArrayInputStream
import java.time.Instant
import java.util.Base64

import javax.xml.stream.XMLInputFactory
import javax.xml.stream.XMLStreamConstants
import javax.xml.stream.XMLStreamException

/**
  * How a protocol wants XML written.
  *
  * @param defaultNamespace
  *   the service's `@xmlNamespace`, put on the root element when the shape has none of its own
  * @param wrapInResult
  *   awsQuery wraps output in `<OperationResponse><OperationResult>`; ec2Query and restXml don't
  */
final case class XmlSettings(defaultNamespace: Option[String] = None, wrapInResult: Boolean = false)

/**
  * XML, as the query protocols answer (awsQuery now; ec2Query and restXml would share the reading).
  * It reads:
  *   - `@xmlName`: the element (or attribute) name instead of the member name;
  *   - `@xmlAttribute`: the member is an attribute of the enclosing element;
  *   - `@xmlFlattened`: a list or map without a wrapping element, one element per entry;
  *   - `@timestampFormat`: XML's default is `date-time`, not epoch seconds.
  *
  * Lists are `<member>` elements and maps `<entry><key/><value/></entry>` unless renamed or
  * flattened; blobs are base64. Namespaces are ignored on reading: elements match by local name.
  *
  * The body is parsed into a small tree first ([[XmlNode]]), then read: a flattened list is several
  * sibling elements with the same name, which a reader must see together. DTDs and external
  * entities are refused, so a hostile body can't read local files or expand entities without bound.
  *
  * Writing isn't implemented: awsQuery requests are forms ([[FormUrlCodec]]); restXml would need
  * it.
  */
final class XmlCodec(val settings: XmlSettings = XmlSettings()) extends Codec {

  val mediaType: String = "application/xml"

  def serialize(writeShape: ShapeWriter => Unit): Array[Byte] =
    throw new CodecNotImplemented("XmlCodec writing (restXml needs it)", mediaType)

  /**
    * Reads the root element as the shape.
    */
  def deserialize[A](bytes: Array[Byte])(readShape: ShapeReader => A): A = readShape(
    XmlCodec.reader(XmlCodec.parse(bytes))
  )

}

object XmlCodec {

  private val factory: XMLInputFactory = {
    val f = XMLInputFactory.newFactory()
    f.setProperty(XMLInputFactory.SUPPORT_DTD, false)
    f.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false)
    f.setProperty(XMLInputFactory.IS_NAMESPACE_AWARE, true)
    f.setProperty(XMLInputFactory.IS_COALESCING, true)
    f
  }

  /**
    * Parses a document into its root element.
    */
  def parse(bytes: Array[Byte]): XmlNode = {
    val r = factory.createXMLStreamReader(new ByteArrayInputStream(bytes))
    try {
      // A stack of the elements being built: (name, attributes, children, text).
      var stack =
        List.empty[(String, Map[String, String], Vector[XmlNode], java.lang.StringBuilder)]
      var root = Option.empty[XmlNode]
      while (r.hasNext) {
        r.next() match {
          case XMLStreamConstants.START_ELEMENT =>
            val attrs = (0 until r.getAttributeCount)
              .map(i => r.getAttributeLocalName(i) -> r.getAttributeValue(i))
              .toMap
            stack =
              (r.getLocalName, attrs, Vector.empty[XmlNode], new java.lang.StringBuilder) :: stack
          case XMLStreamConstants.CHARACTERS | XMLStreamConstants.CDATA |
              XMLStreamConstants.SPACE =>
            stack.headOption.foreach(_._4.append(r.getText))
          case XMLStreamConstants.END_ELEMENT =>
            val (name, attrs, children, text) = stack.head
            val node                          = XmlNode(name, attrs, children, text.toString)
            stack = stack.tail
            stack match {
              case (n, a, c, t) :: rest => stack = (n, a, c :+ node, t) :: rest
              case Nil                  => root = Some(node)
            }
          case _ => ()
        }
      }
      root.getOrElse(throw new SerializationException("Invalid XML body: no root element"))
    } catch {
      case e: XMLStreamException =>
        throw new SerializationException(s"Invalid XML body: ${e.getMessage}", e)
    } finally r.close()
  }

  /**
    * A reader positioned on one element.
    */
  def reader(node: XmlNode): ShapeReader = new XmlShapeReader(Vector(node), lenientNames = false)

  /**
    * A reader on an error's element. AWS errors put their message in `<Message>` while many models
    * name the member `message`, so a structure member with no exact match matches its element
    * ignoring case.
    */
  def errorReader(node: XmlNode): ShapeReader =
    new XmlShapeReader(Vector(node), lenientNames = true)

  private[codecs] def name(member: Schema): String =
    member.traitValue(Traits.XmlName).getOrElse(member.memberName)

}

/**
  * One element: its local name, attributes, child elements and text.
  */
final case class XmlNode(
    name: String,
    attributes: Map[String, String],
    children: Vector[XmlNode],
    text: String
) {
  def child(name: String): Option[XmlNode] = children.find(_.name == name)
}

/**
  * Reads shapes from [[XmlNode]]s. A value is usually one element; a flattened list or map is all
  * the sibling elements with its name, so the reader holds a group. An empty group is an absent
  * value.
  */
private final class XmlShapeReader(nodes: Vector[XmlNode], lenientNames: Boolean)
    extends ShapeReader {

  def isNull: Boolean = nodes.isEmpty

  private def node(schema: Schema): XmlNode =
    nodes.headOption.getOrElse(
      throw new SerializationException(s"Expected an element for ${schema.id}")
    )

  private def text(schema: Schema): String = node(schema).text

  private def flattened(schema: Schema): Boolean = schema.hasTrait(Traits.XmlFlattened)

  def readStruct(schema: Schema, onUnknown: String => Unit)(
      onMember: (Schema, ShapeReader) => Unit
  ): Unit = {
    val element = node(schema)
    val names   = scala.collection.mutable.Set.empty[String]
    for (m <- schema.members) {
      val name = XmlCodec.name(m)
      names += name
      if (m.hasTrait(Traits.XmlAttribute))
        element.attributes
          .get(name)
          .foreach(v =>
            onMember(
              m,
              new XmlShapeReader(Vector(XmlNode(name, Map.empty, Vector.empty, v)), false)
            )
          )
      else {
        val exact    = element.children.filter(_.name == name)
        val matching =
          if (exact.isEmpty && lenientNames) element.children.filter(_.name.equalsIgnoreCase(name))
          else exact
        if (matching.nonEmpty) {
          val group =
            if (flattened(m) && (m.shapeType == ShapeType.List || m.shapeType == ShapeType.Map))
              matching
            else matching.take(1)
          onMember(m, new XmlShapeReader(group, false))
        }
      }
    }
    // Unions record the variant they don't know; structures ignore it.
    element.children
      .map(_.name)
      .distinct
      .filterNot(n => names.contains(n) || (lenientNames && names.exists(_.equalsIgnoreCase(n))))
      .foreach(onUnknown)
  }

  def readList(schema: Schema)(onElement: ShapeReader => Unit): Unit = {
    val elements =
      if (flattened(schema)) nodes
      else {
        val memberName = schema.members(0).traitValue(Traits.XmlName).getOrElse("member")
        node(schema).children.filter(_.name == memberName)
      }
    elements.foreach(e => onElement(new XmlShapeReader(Vector(e), false)))
  }

  def readMap(schema: Schema)(onEntry: (String, ShapeReader) => Unit): Unit = {
    val keyName   = schema.members(0).traitValue(Traits.XmlName).getOrElse("key")
    val valueName = schema.members(1).traitValue(Traits.XmlName).getOrElse("value")
    val entries   = if (flattened(schema)) nodes else node(schema).children.filter(_.name == "entry")
    for (entry <- entries) {
      val key = entry
        .child(keyName)
        .map(_.text)
        .getOrElse(
          throw new SerializationException(s"A map entry of ${schema.id} has no <$keyName>")
        )
      onEntry(key, new XmlShapeReader(entry.child(valueName).toVector, false))
    }
  }

  private def number[A](schema: Schema)(parse: String => A): A =
    try parse(text(schema).trim)
    catch {
      case e: NumberFormatException =>
        throw new SerializationException(s"Invalid number '${text(schema)}' for ${schema.id}", e)
    }

  def readBoolean(schema: Schema): Boolean = text(schema).trim match {
    case "true"  => true
    case "false" => false
    case other   => throw new SerializationException(s"Invalid boolean '$other' for ${schema.id}")
  }

  def readByte(schema: Schema): Byte   = number(schema)(_.toByte)
  def readShort(schema: Schema): Short = number(schema)(_.toShort)
  def readInteger(schema: Schema): Int = number(schema)(_.toInt)
  def readLong(schema: Schema): Long   = number(schema)(_.toLong)
  def readFloat(schema: Schema): Float = readDouble(schema).toFloat

  def readDouble(schema: Schema): Double = text(schema).trim match {
    case "NaN"       => Double.NaN
    case "Infinity"  => Double.PositiveInfinity
    case "-Infinity" => Double.NegativeInfinity
    case _           => number(schema)(_.toDouble)
  }

  def readBigInteger(schema: Schema): BigInt     = number(schema)(BigInt(_))
  def readBigDecimal(schema: Schema): BigDecimal = number(schema)(BigDecimal(_))
  def readString(schema: Schema): String         = text(schema)

  def readBlob(schema: Schema): Blob =
    try Blob.wrap(Base64.getMimeDecoder.decode(text(schema).trim))
    catch {
      case e: IllegalArgumentException =>
        throw new SerializationException(s"Invalid base64 for ${schema.id}", e)
    }

  def readTimestamp(schema: Schema): Instant =
    TextFormat.parseTimestamp(
      schema,
      text(schema).trim,
      schema.traitValue(Traits.TimestampFormat).getOrElse("date-time")
    )

  def readDocument(schema: Schema): Document =
    throw new SerializationException(s"XML doesn't support documents: ${schema.id}")

}
