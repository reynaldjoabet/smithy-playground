package smithy.scala.codegen

import scala.jdk.CollectionConverters.*

import software.amazon.smithy.model.node.Node
import software.amazon.smithy.model.shapes.{ShapeId, ShapeType}
import software.amazon.smithy.model.traits.SparseTrait
import smithy.scala.codegen.ir.{ServiceDef, ShapeDef}
import Naming.*
import ShapeIR.*

/**
  * Resolve Scala types and constructor defaults from the analyzed service.
  */
private[codegen] final class ScalaTypeResolver(analyzed: ServiceDef, opaqueTypes: Boolean) {

  private val graph = analyzed.model
  val UnitId        = ShapeId.from("smithy.api#Unit")

  private val List_ = "scala.collection.immutable.List"
  private val Map_  = "scala.collection.immutable.Map"

  def typeName(id: ShapeId): String = analyzed.names(id)

  // ----------------------------------------------------------------------------------------------- types

  enum Kind derives CanEqual {

    case Simple(method: String, scalaType: String, prelude: String)
    case Opaque(name: String, base: Kind.Simple)
    case EnumK(name: String)
    case IntEnumK(name: String)
    case Aggregate(name: String)
    case InlineCollection(scalaType: String)
    case UnitK

  }

  /**
    * The Scala type of a simple shape (enums aside), whatever its name.
    */
  def simpleKind(s: ShapeDef): Option[Kind.Simple] = s.shapeType match {
    case ShapeType.BOOLEAN     => Some(Kind.Simple("Boolean", "scala.Boolean", "Boolean"))
    case ShapeType.BYTE        => Some(Kind.Simple("Byte", "scala.Byte", "Byte"))
    case ShapeType.SHORT       => Some(Kind.Simple("Short", "scala.Short", "Short"))
    case ShapeType.INTEGER     => Some(Kind.Simple("Integer", "scala.Int", "Integer"))
    case ShapeType.LONG        => Some(Kind.Simple("Long", "scala.Long", "Long"))
    case ShapeType.FLOAT       => Some(Kind.Simple("Float", "scala.Float", "Float"))
    case ShapeType.DOUBLE      => Some(Kind.Simple("Double", "scala.Double", "Double"))
    case ShapeType.BIG_INTEGER => Some(Kind.Simple("BigInteger", "scala.math.BigInt", "BigInteger"))
    case ShapeType.BIG_DECIMAL =>
      Some(Kind.Simple("BigDecimal", "scala.math.BigDecimal", "BigDecimal"))
    case ShapeType.STRING    => Some(Kind.Simple("String", "java.lang.String", "String"))
    case ShapeType.BLOB      => Some(Kind.Simple("Blob", "rt.Blob", "Blob"))
    case ShapeType.TIMESTAMP => Some(Kind.Simple("Timestamp", "java.time.Instant", "Timestamp"))
    case ShapeType.DOCUMENT  => Some(Kind.Simple("Document", "rt.Document", "Document"))
    case _                   => None
  }

  /**
    * Names AWS models give shapes that are only the type again: `String`, `BoxedInteger`,
    * `NullableLong`, `PrimitiveBoolean`, `LongObject`, `BooleanType`, `Binary`. An opaque type adds
    * nothing there.
    */
  private def restatesType(s: ShapeDef, base: Kind.Simple): Boolean = {
    val name = s.id.getName
    val bare = Seq("Boxed", "Nullable", "Primitive")
      .foldLeft(name)((n, p) => n.stripPrefix(p))
      .stripSuffix("Object")
      .stripSuffix("Type")
    bare.equalsIgnoreCase(base.prelude) || (base.prelude == "Blob" && bare == "Binary")
  }

  /**
    * A named simple shape that gets its own opaque type (only with `opaqueTypes`).
    */
  def isOpaque(s: ShapeDef): Boolean =
    opaqueTypes && !s.prelude &&
      simpleKind(s).exists(base => !restatesType(s, base))

  def kind(id: ShapeId): Kind =
    if (id.equals(UnitId)) Kind.UnitK
    else {
      val s = graph(id)
      s match {
        case _ if isOpaque(s)                       => Kind.Opaque(typeName(id), simpleKind(s).get)
        case _ if s.shapeType == ShapeType.INT_ENUM => Kind.IntEnumK(typeName(id))
        case _ if s.shapeType == ShapeType.ENUM     => Kind.EnumK(typeName(id))
        case _ if simpleKind(s).isDefined           => simpleKind(s).get
        case s if s.inlineCollection                => Kind.InlineCollection(collectionType(s))
        case s                                      => Kind.Aggregate(typeName(s.id))
      }
    }

  def scalaType(id: ShapeId): String = kind(id) match {
    case Kind.Simple(_, t, _)     => t
    case Kind.Opaque(n, _)        => n
    case Kind.EnumK(n)            => n
    case Kind.IntEnumK(n)         => n
    case Kind.Aggregate(n)        => n
    case Kind.InlineCollection(t) => t
    case Kind.UnitK               => "scala.Unit"
  }

  /**
    * A Scala literal for a `@default` value, if this generator supports it.
    */
  private def defaultExpr(node: Node, id: ShapeId): Option[String] =
    defaultExpr(node, id, kind(id))

  private def defaultExpr(node: Node, id: ShapeId, k: Kind): Option[String] =
    if (node.isNullNode) None
    else
      (k, graph(id).shapeType) match {
        case (Kind.Opaque(n, base), _)                               => defaultExpr(node, id, base).map(e => s"$n($e)")
        case (Kind.Simple("Boolean", _, _), _) if node.isBooleanNode =>
          Some(node.expectBooleanNode.getValue.toString)
        case (Kind.Simple(m, _, _), _) if node.isNumberNode =>
          val n = node.expectNumberNode.getValue
          m match {
            case "Byte"       => Some(s"${n.intValue}.toByte")
            case "Short"      => Some(s"${n.intValue}.toShort")
            case "Integer"    => Some(n.intValue.toString)
            case "Long"       => Some(s"${n.longValue}L")
            case "Float"      => Some(s"${n.floatValue}f")
            case "Double"     => Some(n.doubleValue.toString)
            case "BigInteger" => Some(s"scala.math.BigInt(${lit(n.toString)})")
            case "BigDecimal" => Some(s"scala.math.BigDecimal(${lit(n.toString)})")
            // A timestamp default is epoch seconds.
            case "Timestamp" =>
              val seconds = new java.math.BigDecimal(n.toString)
              val whole   = seconds.setScale(0, java.math.RoundingMode.FLOOR)
              val nanos   = seconds.subtract(whole).movePointRight(9).longValue
              Some(s"java.time.Instant.ofEpochSecond(${whole.longValueExact}L, ${nanos}L)")
            case _ => None
          }
        case (Kind.Simple("String", _, _), _) if node.isStringNode =>
          Some(lit(node.expectStringNode.getValue))
        case (Kind.Simple("Blob", _, _), _)
            if node.isStringNode && node.expectStringNode.getValue.isEmpty =>
          Some("rt.Blob.empty")
        // A blob default is base64 in the model.
        case (Kind.Simple("Blob", _, _), _) if node.isStringNode =>
          Some(
            s"rt.Blob(java.util.Base64.getDecoder.decode(${lit(node.expectStringNode.getValue)}))"
          )
        // A timestamp default can also be an RFC 3339 date-time string.
        case (Kind.Simple("Timestamp", _, _), _) if node.isStringNode =>
          Some(s"java.time.Instant.parse(${lit(java.time.OffsetDateTime.parse(node.expectStringNode.getValue).toInstant.toString)})")
        case (Kind.Simple("Document", _, _), _)      => Some(documentExpr(node))
        case (Kind.EnumK(n), _) if node.isStringNode =>
          Some(s"$n.fromValue(${lit(node.expectStringNode.getValue)})")
        case (Kind.IntEnumK(n), _) if node.isNumberNode =>
          Some(s"$n.fromValue(${node.expectNumberNode.getValue.intValue})")
        case (_, ShapeType.LIST | ShapeType.SET)
            if node.isArrayNode && node.expectArrayNode.isEmpty =>
          Some("scala.Nil")
        case (_, ShapeType.MAP) if node.isObjectNode && node.expectObjectNode.isEmpty =>
          Some(s"$Map_.empty")
        case _ => None
      }

  /**
    * A `@default` document value as a Scala expression.
    */
  private def documentExpr(node: Node): String =
    if (node.isNullNode) "rt.Document.DNull"
    else if (node.isBooleanNode) s"rt.Document.DBoolean(${node.expectBooleanNode.getValue})"
    else if (node.isNumberNode)
      s"rt.Document.DNumber(scala.math.BigDecimal(${lit(node.expectNumberNode.getValue.toString)}))"
    else if (node.isStringNode) s"rt.Document.DString(${lit(node.expectStringNode.getValue)})"
    else if (node.isArrayNode)
      node.expectArrayNode.getElements.asScala
        .map(documentExpr)
        .mkString(s"rt.Document.DArray($List_(", ", ", "))")
    else
      node.expectObjectNode.getMembers.asScala.toList
        .map((k, v) => s"${lit(k.getValue)} -> ${documentExpr(v)}")
        .mkString(s"rt.Document.DObject($Map_(", ", ", "))")

  def fields(s: ShapeDef): List[Field] = {
    val used = scala.collection.mutable.Set.empty[String]
    s.members.map { m =>
      var name = field(m.name)
      while (used.contains(name)) name = name.stripSuffix("`") + "_"
      used += name
      val default = m.defaultValue.filter(_ => !m.clientOptional).flatMap(defaultExpr(_, m.target))
      val mode    = default match {
        case Some(expr)                              => Mode.Default(expr)
        case None if m.required && !m.clientOptional => Mode.Required
        case None                                    => Mode.Optional
      }
      Field(m.name, m.target, name, scalaType(m.target), mode)
    }
  }

  // ----------------------------------------------------------------------------------------------- collections

  // Lists and maps need no codec of their own: the runtime's generic List and Map givens read
  // the element schema from the member schema they're given.

  /**
    * `List[A]` or `Map[String, A]`, with `Option` elements when `@sparse`.
    */
  def collectionType(s: ShapeDef): String = {
    def elem(target: ShapeId) = if (s.hasTrait(SparseTrait.ID))
      s"scala.Option[${scalaType(target)}]"
    else scalaType(target)
    s.shapeType match {
      case ShapeType.LIST | ShapeType.SET => s"$List_[${elem(s.members.head.target)}]"
      case ShapeType.MAP                  => s"$Map_[java.lang.String, ${elem(s.members(1).target)}]"
      case _                              => throw new IllegalStateException(s"not a collection: ${s.id}")
    }
  }

}
