package smithy.scala.codegen

import scala.jdk.CollectionConverters.*
import scala.jdk.OptionConverters.*

import software.amazon.smithy.aws.traits.auth.SigV4Trait
import software.amazon.smithy.aws.traits.protocols.AwsJson1_0Trait
import software.amazon.smithy.aws.traits.protocols.AwsJson1_1Trait
import software.amazon.smithy.aws.traits.protocols.AwsQueryTrait
import software.amazon.smithy.aws.traits.protocols.RestJson1Trait
import software.amazon.smithy.aws.traits.ServiceTrait
import software.amazon.smithy.model.knowledge.OperationIndex
import software.amazon.smithy.model.knowledge.PaginatedIndex
import software.amazon.smithy.model.knowledge.ServiceIndex
import software.amazon.smithy.model.knowledge.TopDownIndex
import software.amazon.smithy.model.loader.Prelude
import software.amazon.smithy.model.neighbor.Walker
import software.amazon.smithy.model.node.Node
import software.amazon.smithy.model.shapes.*
import software.amazon.smithy.model.traits.*
import software.amazon.smithy.model.Model
import software.amazon.smithy.protocol.traits.Rpcv2CborTrait
import software.amazon.smithy.protocol.traits.Rpcv2JsonTrait
import Naming.*

/**
  * Generates a Scala 3 client for one service: a case class, enum or type alias per shape (each
  * with a schema and schema-driven write/read methods), error classes, and the client.
  *
  * A named simple shape (`string TableName`) is its plain Scala type (`String`). With
  * `opaqueTypes`, it becomes `opaque type TableName <: String = String`, so a `TableName` and an
  * `IndexName` can't be swapped. Names that only restate a type (`String`, `BoxedInteger`,
  * `LongObject`…) stay plain.
  *
  * Generated code only describes shapes. The wire format lives in the runtime's codecs and
  * protocols, so supporting another protocol is a runtime change, not a generator change.
  */
object ScalaClientGenerator {

  /**
    * Returns generated files as relative path -> source.
    */
  def generate(
      model: Model,
      serviceId: ShapeId,
      packageName: String,
      derivation: Derivation = Derivation.Hearth,
      opaqueTypes: Boolean = false
  ): Map[String, String] =
    new Generator(
      model,
      model.expectShape(serviceId, classOf[ServiceShape]),
      packageName,
      derivation,
      opaqueTypes
    ).files()

}

/**
  * Which compile-time derivation the generated `given codec`s call:
  *   - `Hearth` (the default): `smithy.scala.hearth.HearthCodec` from the `hearth` module (a Hearth
  *     macro), so generated code needs that module, Hearth and its Cross Quotes plugin;
  *   - `Mirror`: the runtime's own `ShapeCodec.struct` / `union` / `enumValues` (Scala 3 `Mirror`s
  *     and inline code), which needs nothing beyond the runtime.
  */
enum Derivation(val struct: String, val union: String, val enumValues: String) derives CanEqual {

  case Mirror
      extends Derivation("rt.ShapeCodec.struct", "rt.ShapeCodec.union", "rt.ShapeCodec.enumValues")

  case Hearth
      extends Derivation(
        "smithy.scala.hearth.HearthCodec.derived",
        "smithy.scala.hearth.HearthCodec.derived",
        "smithy.scala.hearth.HearthCodec.enumValues"
      )

}

object Derivation {

  def parse(name: String): Derivation = name.toLowerCase(java.util.Locale.ROOT) match {
    case "mirror" => Mirror
    case "hearth" => Hearth
    case other    =>
      throw new IllegalArgumentException(s"derivation must be mirror or hearth, not $other")
  }

}

private final class Generator(
    model: Model,
    service: ServiceShape,
    pkg: String,
    derivation: Derivation,
    opaqueTypes: Boolean
) {

  private val opIndex      = OperationIndex.of(model)
  private val serviceIndex = ServiceIndex.of(model)
  private val pagIndex     = PaginatedIndex.of(model)
  private val UnitId       = ShapeId.from("smithy.api#Unit")

  private val List_ = "scala.collection.immutable.List"
  private val Map_  = "scala.collection.immutable.Map"
  // Defined before `shapes`, which reads it while the class initializes.
  private val SyntheticTraitId = ShapeId.from("smithy.api#synthetic")

  // ----------------------------------------------------------------------------------------------- shapes

  private val operations: List[OperationShape] =
    TopDownIndex
      .of(model)
      .getContainedOperations(service)
      .asScala
      .toList
      .sortBy(_.getId.getName)
      .filterNot(isEventStream)

  private val shapes: List[Shape] = new Walker(model)
    .walkShapes(service)
    .asScala
    .toList
    .filter(s => !Prelude.isPreludeShape(s.getId))
    .filterNot(isInlineCollection)
    .filter {
      case _: StructureShape | _: UnionShape | _: EnumShape | _: IntEnumShape | _: ListShape |
          _: MapShape =>
        true
      case s => isOpaque(s)
    }
    .sortBy(_.getId.toString)

  private def isEventStream(op: OperationShape): Boolean =
    Seq(op.getInputShape, op.getOutputShape).exists { id =>
      model.expectShape(id).members().asScala.exists { m =>
        model.expectShape(m.getTarget).hasTrait(classOf[StreamingTrait]) && model
          .expectShape(m.getTarget)
          .isUnionShape
      }
    }

  private def typeName(id: ShapeId): String = service.getContextualName(model.expectShape(id))

  /**
    * A list or map written inline in IDL 2.1 (`tags: [String]`, `scores: {String: Integer}`). The
    * assembler turns it into a shape named `_SyntheticListOf__String` and marks it `@synthetic`. It
    * gets no file of its own: members use the plain `List` / `Map` type, with the schema inline.
    */
  private def isInlineCollection(s: Shape): Boolean =
    (s.isListShape || s.isMapShape) && s.hasTrait(SyntheticTraitId)

  private def shapeIdExpr(id: ShapeId): String =
    s"rt.ShapeId(${lit(id.getNamespace)}, ${lit(id.getName)})"

  // ----------------------------------------------------------------------------------------------- types

  private enum Kind derives CanEqual {

    case Simple(method: String, scalaType: String, prelude: String)
    case Opaque(name: String, base: Kind.Simple)
    case EnumK(name: String)
    case IntEnumK(name: String)
    case Aggregate(name: String)
    case InlineCollection(scalaType: String, schema: String)
    case UnitK

  }

  /**
    * The Scala type of a simple shape (enums aside), whatever its name.
    */
  private def simpleKind(s: Shape): Option[Kind.Simple] = s match {
    case _: EnumShape | _: IntEnumShape => None
    case _: BooleanShape                => Some(Kind.Simple("Boolean", "scala.Boolean", "Boolean"))
    case _: ByteShape                   => Some(Kind.Simple("Byte", "scala.Byte", "Byte"))
    case _: ShortShape                  => Some(Kind.Simple("Short", "scala.Short", "Short"))
    case _: IntegerShape                => Some(Kind.Simple("Integer", "scala.Int", "Integer"))
    case _: LongShape                   => Some(Kind.Simple("Long", "scala.Long", "Long"))
    case _: FloatShape                  => Some(Kind.Simple("Float", "scala.Float", "Float"))
    case _: DoubleShape                 => Some(Kind.Simple("Double", "scala.Double", "Double"))
    case _: BigIntegerShape             => Some(Kind.Simple("BigInteger", "scala.math.BigInt", "BigInteger"))
    case _: BigDecimalShape             =>
      Some(Kind.Simple("BigDecimal", "scala.math.BigDecimal", "BigDecimal"))
    case _: StringShape    => Some(Kind.Simple("String", "java.lang.String", "String"))
    case _: BlobShape      => Some(Kind.Simple("Blob", "rt.Blob", "Blob"))
    case _: TimestampShape => Some(Kind.Simple("Timestamp", "java.time.Instant", "Timestamp"))
    case _: DocumentShape  => Some(Kind.Simple("Document", "rt.Document", "Document"))
    case _                 => None
  }

  /**
    * Names AWS models give shapes that are only the type again: `String`, `BoxedInteger`,
    * `NullableLong`, `PrimitiveBoolean`, `LongObject`, `BooleanType`, `Binary`. An opaque type adds
    * nothing there.
    */
  private def restatesType(s: Shape, base: Kind.Simple): Boolean = {
    val name = s.getId.getName
    val bare = Seq("Boxed", "Nullable", "Primitive")
      .foldLeft(name)((n, p) => n.stripPrefix(p))
      .stripSuffix("Object")
      .stripSuffix("Type")
    bare.equalsIgnoreCase(base.prelude) || (base.prelude == "Blob" && bare == "Binary")
  }

  /**
    * A named simple shape that gets its own opaque type (only with `opaqueTypes`).
    */
  private def isOpaque(s: Shape): Boolean =
    opaqueTypes && !Prelude.isPreludeShape(s.getId) &&
      simpleKind(s).exists(base => !restatesType(s, base))

  private def kind(id: ShapeId): Kind =
    if (id.equals(UnitId)) Kind.UnitK
    else {
      val s = model.expectShape(id)
      s match {
        case _ if isOpaque(s)             => Kind.Opaque(typeName(id), simpleKind(s).get)
        case _: IntEnumShape              => Kind.IntEnumK(typeName(id))
        case _: EnumShape                 => Kind.EnumK(typeName(id))
        case _ if simpleKind(s).isDefined => simpleKind(s).get
        case s if isInlineCollection(s)   => Kind.InlineCollection(collectionType(s), inlineSchema(s))
        case s                            => Kind.Aggregate(typeName(s.getId))
      }
    }

  private def scalaType(id: ShapeId): String = kind(id) match {
    case Kind.Simple(_, t, _)        => t
    case Kind.Opaque(n, _)           => n
    case Kind.EnumK(n)               => n
    case Kind.IntEnumK(n)            => n
    case Kind.Aggregate(n)           => n
    case Kind.InlineCollection(t, _) => t
    case Kind.UnitK                  => "scala.Unit"
  }

  /**
    * A Scala literal for a `@default` value, if this generator supports it.
    */
  private def defaultExpr(node: Node, id: ShapeId): Option[String] =
    defaultExpr(node, id, kind(id))

  private def defaultExpr(node: Node, id: ShapeId, k: Kind): Option[String] =
    if (node.isNullNode) None
    else
      (k, model.expectShape(id)) match {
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
        case (_, _: ListShape) if node.isArrayNode && node.expectArrayNode.isEmpty =>
          Some("scala.Nil")
        case (_, _: MapShape) if node.isObjectNode && node.expectObjectNode.isEmpty =>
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

  // ----------------------------------------------------------------------------------------------- traits

  /**
    * The traits a client needs whatever the protocol: they're part of the model's meaning, not of
    * one wire format. `@default` and `@paginated` aren't here because the generator uses them
    * itself (Scala default values, paginators) rather than passing them to the runtime.
    */
  private val coreTraits: List[ShapeId] =
    List(
      RequiredTrait.ID,
      SparseTrait.ID,
      ErrorTrait.ID,
      RetryableTrait.ID,
      IdempotencyTokenTrait.ID,
      MediaTypeTrait.ID
    )

  /**
    * The traits the service's protocol honours, as its `@protocolDefinition(traits: [...])` lists
    * them: `timestampFormat` for awsJson, `jsonName` for restJson1, the `xml*` traits for restXml,
    * and so on.
    */
  private val protocolTraits: List[ShapeId] =
    serviceIndex.getProtocols(service).keySet.asScala.toList.sortBy(_.toString).flatMap { protocol =>
      model
        .getShape(protocol)
        .toScala
        .flatMap(_.getTrait(classOf[ProtocolDefinitionTrait]).toScala)
        .fold(List.empty[ShapeId])(_.getTraits.asScala.toList)
    }

  /**
    * Traits copied into generated schemas, in the order they're written. Everything else stays in
    * the model.
    */
  private val keptTraits: List[ShapeId] = (coreTraits ++ protocolTraits).distinct

  private def runtimeTraits(s: Shape): List[(String, String)] =
    keptTraits.flatMap(id => s.findTrait(id).toScala.map(t => id.toString -> traitValue(t)))

  /**
    * A trait's value as the runtime's `Traits` stores it: a string, `""` for annotation traits.
    */
  private def traitValue(t: Trait): String = t match {
    case r: RetryableTrait => if (r.getThrottling) "throttling" else ""
    case _                 =>
      val node = t.toNode
      if (node.isStringNode) node.expectStringNode.getValue
      else if (node.isNumberNode) node.expectNumberNode.getValue.toString
      else if (node.isBooleanNode) node.expectBooleanNode.getValue.toString
      else if (node.isObjectNode && node.expectObjectNode.isEmpty) ""
      else Node.printJson(node)
  }

  private def traitsExpr(traits: List[(String, String)]): String =
    if (traits.isEmpty) "rt.Traits.empty"
    else traits.map((k, v) => s"${lit(k)} -> ${lit(v)}").mkString("rt.Traits(", ", ", ")")

  /**
    * A member definition. Simple targets use the prelude schema with the target's traits folded in.
    */
  private def memberDef(m: MemberShape): String = {
    val target              = model.expectShape(m.getTarget)
    val (schemaExpr, extra) = kind(m.getTarget) match {
      case Kind.Simple(_, _, prelude)       => (s"rt.Prelude.$prelude", runtimeTraits(target))
      case Kind.Opaque(_, base)             => (s"rt.Prelude.${base.prelude}", runtimeTraits(target))
      case Kind.UnitK                       => ("rt.Prelude.Unit", Nil)
      case Kind.InlineCollection(_, schema) => (schema, Nil)
      case _                                => (s"${typeName(m.getTarget)}.schema", Nil)
    }
    val traits = extra ++ runtimeTraits(m)
    s"rt.MemberDef(${lit(m.getMemberName)}, () => $schemaExpr, ${traitsExpr(traits)})"
  }

  private def schemaVal(s: Shape, shapeType: String): String = {
    val members = s.members().asScala.toList
    val traits  = traitsExpr(runtimeTraits(s))
    if (members.isEmpty)
      s"  lazy val schema: rt.Schema = rt.Schema.aggregate(${shapeIdExpr(s.getId)}, rt.ShapeType.$shapeType, $traits)()\n"
    else
      s"  lazy val schema: rt.Schema = rt.Schema.aggregate(${shapeIdExpr(s.getId)}, rt.ShapeType.$shapeType, $traits)(\n" +
        members.map(m => s"    ${memberDef(m)}").mkString(",\n") + "\n  )\n"
  }

  private def doc(s: Shape, indent: String): String =
    s.getTrait(classOf[DocumentationTrait])
      .toScala
      .map(t => scaladoc(t.getValue, indent))
      .getOrElse("")

  // ----------------------------------------------------------------------------------------------- structures

  private enum Mode derives CanEqual {

    case Required
    case Optional
    case Default(expr: String)

  }

  private final case class Field(
      member: MemberShape,
      index: Int,
      name: String,
      elemType: String,
      mode: Mode
  ) {

    def fieldType: String = mode match {
      case Mode.Optional => s"scala.Option[$elemType]"
      case _             => elemType
    }

  }

  private def fields(s: Shape): List[Field] = {
    val used = scala.collection.mutable.Set.empty[String]
    // Smithy makes an @input structure's members client-optional, so a default the caller didn't set isn't sent:
    // the service applies its own. Required members stay required here, so a call can't leave them out.
    val input = s.hasTrait(classOf[InputTrait])
    s.members().asScala.toList.zipWithIndex.map { (m, i) =>
      var name = field(m.getMemberName)
      while (used.contains(name)) name = name.stripSuffix("`") + "_"
      used += name
      val clientOptional =
        m.hasTrait(classOf[ClientOptionalTrait]) || (input && !m.hasTrait(classOf[RequiredTrait]))
      // The default comes first: a member that is both @required and @default is never null, and when a response
      // leaves it out, the client fills in the model's default rather than the type's zero value.
      val default = m
        .getTrait(classOf[DefaultTrait])
        .toScala
        .filter(_ => !clientOptional)
        .flatMap(t => defaultExpr(t.toNode, m.getTarget))
      val mode = default match {
        case Some(expr)                                                    => Mode.Default(expr)
        case None if m.hasTrait(classOf[RequiredTrait]) && !clientOptional => Mode.Required
        case None                                                          => Mode.Optional
      }
      Field(m, i, name, scalaType(m.getTarget), mode)
    }
  }

  private def structure(s: StructureShape): String = {
    val name   = typeName(s.getId)
    val fs     = fields(s)
    val params = fs.map { f =>
      val default = f.mode match {
        case Mode.Optional      => " = scala.None"
        case Mode.Default(expr) => s" = $expr"
        case Mode.Required      => ""
      }
      // `copy_: T` would lex as one identifier, `copy_:`.
      val colon = if (f.name.endsWith("_")) " :" else ":"
      s"    ${f.name}$colon ${f.fieldType}$default"
    }
    val error         = s.getTrait(classOf[ErrorTrait]).toScala
    val extendsClause = error.fold("") { e =>
      val message = fs
        .filter(_.member.getMemberName.equalsIgnoreCase("message"))
        .flatMap { f =>
          kind(f.member.getTarget) match {
            case Kind.Simple("String", _, _) =>
              Some(if (f.mode == Mode.Optional) s"${f.name}.orNull" else f.name)
            case Kind.Opaque(_, Kind.Simple("String", _, _)) =>
              Some(
                if (f.mode == Mode.Optional) s"${f.name}.map(_.value).orNull"
                else s"${f.name}.value"
              )
            case _ => None
          }
        }
        .headOption
        .getOrElse("null")
      s" extends rt.ServiceException(${shapeIdExpr(s.getId)}, $message, ${lit(e.getValue)})"
    }
    val retry = s.getTrait(classOf[RetryableTrait]).toScala.fold("") { t =>
      " {\n  override def smithyRetryable: scala.Boolean = true\n" +
        (if (t.getThrottling) "  override def smithyThrottling: scala.Boolean = true\n"
         else "") + "}"
    }
    val header =
      if (params.isEmpty) s"final case class $name()$extendsClause$retry\n"
      else s"final case class $name(\n${params.mkString(",\n")}\n)$extendsClause$retry\n"

    doc(s, "") + header + s"\nobject $name {\n" + schemaVal(s, "Structure") + "\n" +
      s"  given codec: rt.SchemaCodec[$name] = ${derivation.struct}[$name](schema)\n}\n"
  }

  // ----------------------------------------------------------------------------------------------- unions

  private def union(u: UnionShape): String = {
    val name      = typeName(u.getId)
    val members   = u.members().asScala.toList.zipWithIndex
    val used      = scala.collection.mutable.Set("UnknownMember")
    val caseNames = members.map { (m, _) =>
      var n = escape(upperCamel(m.getMemberName))
      while (used.contains(n)) n = n.stripSuffix("`") + "_"
      used += n
      n
    }
    val cases = members.zip(caseNames).map { case ((m, _), c) =>
      if (m.getTarget.equals(UnitId)) s"  case $c"
      else s"  case $c(value: ${scalaType(m.getTarget)})"
    }
    doc(u, "") +
      s"enum $name derives CanEqual {\n${cases.mkString("\n")}\n\n  /** A member this client doesn't know (added to the model later). */\n" +
      s"  case UnknownMember(name: java.lang.String)\n}\n\nobject $name {\n" + schemaVal(
        u,
        "Union"
      ) + "\n" +
      s"  given codec: rt.SchemaCodec[$name] = ${derivation.union}[$name](schema)\n}\n"
  }

  // ----------------------------------------------------------------------------------------------- enums

  private def enumeration(
      s: Shape,
      values: List[(String, String)],
      valueType: String,
      shapeType: String
  ): String = {
    val name         = typeName(s.getId)
    val codecFactory = if (shapeType == "IntEnum") "intEnum" else "stringEnum"
    val used         = scala.collection.mutable.Set(
      "UnknownValue",
      "knownValues",
      "fromValue",
      "schema",
      "value",
      "ordinal"
    )
    val cases = values.map { (memberName, literal) =>
      var n = escape(memberName)
      while (used.contains(n)) n = n.stripSuffix("`") + "_"
      used += n
      n    -> literal
    }
    doc(s, "") +
      s"enum $name(val value: $valueType) derives CanEqual {\n" +
      cases.map((n, v) => s"  case $n extends $name($v)").mkString("\n") +
      s"\n\n  /** A value this client doesn't know (added to the model later). */\n  case UnknownValue(raw: $valueType) extends $name(raw)\n}\n\n" +
      s"object $name {\n  lazy val schema: rt.Schema = rt.Schema.simple(${shapeIdExpr(s.getId)}, rt.ShapeType.$shapeType)\n\n" +
      s"  /** The known values, found from the enum's Mirror at compile time. */\n" +
      s"  lazy val knownValues: $List_[$name] = ${derivation.enumValues}[$name]\n\n" +
      s"  def fromValue(value: $valueType): $name = knownValues.find(_.value == value).getOrElse(UnknownValue(value))\n\n" +
      s"  given codec: rt.ShapeCodec[$name] = rt.ShapeCodec.$codecFactory(fromValue, _.value)\n}\n"
  }

  // ----------------------------------------------------------------------------------------------- opaque types

  /**
    * A named simple shape as an opaque type over its Scala type, bounded by it: a `CityName` is a
    * `String` wherever one is expected (comparisons, string methods), but a `String` isn't a
    * `CityName`. Inside the companion the two are the same type, so the base type's codec serves it
    * as is. Constraint traits (`@length`, `@pattern`, `@range`) aren't checked here: like the AWS
    * SDKs, the client leaves that to the service, whose limits can change without a new client.
    */
  private def opaqueType(s: Shape): String = {
    val name  = typeName(s.getId)
    val base  = simpleKind(s).get
    val codec = base.prelude.head.toLower.toString + base.prelude.tail
    doc(s, "") +
      s"opaque type $name <: ${base.scalaType} = ${base.scalaType}\n\nobject $name {\n\n" +
      s"  def apply(value: ${base.scalaType}): $name = value\n\n" +
      s"  extension (self: $name) def value: ${base.scalaType} = self\n\n" +
      s"  given codec: rt.SimpleCodec[$name] = rt.ShapeCodec.$codec\n\n" +
      s"  given scala.CanEqual[$name, $name] = scala.CanEqual.derived\n}\n"
  }

  // ----------------------------------------------------------------------------------------------- collections

  // Lists and maps need no codec of their own: the runtime's generic List and Map givens read
  // the element schema from the member schema they're given.

  private def list(l: ListShape): String =
    doc(
      l,
      ""
    ) + s"type ${typeName(l.getId)} = ${collectionType(l)}\n\nobject ${typeName(l.getId)} {\n" + schemaVal(
      l,
      "List"
    ) + "}\n"

  private def map(mp: MapShape): String =
    doc(
      mp,
      ""
    ) + s"type ${typeName(mp.getId)} = ${collectionType(mp)}\n\nobject ${typeName(mp.getId)} {\n" +
      schemaVal(mp, "Map") + "}\n"

  /**
    * `List[A]` or `Map[String, A]`, with `Option` elements when `@sparse`.
    */
  private def collectionType(s: Shape): String = {
    def elem(target: ShapeId) = if (s.hasTrait(classOf[SparseTrait]))
      s"scala.Option[${scalaType(target)}]"
    else scalaType(target)
    s match {
      case l: ListShape => s"$List_[${elem(l.getMember.getTarget)}]"
      case m: MapShape  => s"$Map_[java.lang.String, ${elem(m.getValue.getTarget)}]"
      case other        => throw new IllegalStateException(s"not a collection: ${other.getId}")
    }
  }

  /**
    * The schema of an inline collection, as one expression: the same shape the named form's
    * `schema` would hold.
    */
  private def inlineSchema(s: Shape): String = {
    val shapeType = if (s.isListShape) "List" else "Map"
    s"rt.Schema.aggregate(${shapeIdExpr(s.getId)}, rt.ShapeType.$shapeType, ${traitsExpr(runtimeTraits(s))})(" +
      s.members().asScala.toList.map(memberDef).mkString(", ") + ")"
  }

  // ----------------------------------------------------------------------------------------------- client

  private def protocolExpr: String =
    if (service.hasTrait(classOf[AwsJson1_0Trait])) "rt.ProtocolInfo.AwsJson1_0"
    else if (service.hasTrait(classOf[AwsJson1_1Trait])) "rt.ProtocolInfo.AwsJson1_1"
    else if (service.hasTrait(classOf[Rpcv2JsonTrait])) "rt.ProtocolInfo.RpcV2Json"
    else if (service.hasTrait(classOf[Rpcv2CborTrait])) "rt.ProtocolInfo.RpcV2Cbor"
    else if (service.hasTrait(classOf[RestJson1Trait])) "rt.ProtocolInfo.RestJson1"
    else if (service.hasTrait(classOf[AwsQueryTrait])) "rt.ProtocolInfo.AwsQuery"
    else {
      val found = ServiceIndex.of(model).getProtocols(service).keySet.asScala.mkString(", ")
      throw new UnsupportedOperationException(
        s"${service.getId}: no supported protocol (supported: awsJson1_0, awsJson1_1, rpcv2Json, rpcv2Cbor, restJson1, awsQuery; " +
          s"the service has: $found)"
      )
    }

  private val sdkId: String =
    service.getTrait(classOf[ServiceTrait]).toScala.map(_.getSdkId).getOrElse(service.getId.getName)

  val clientName: String = sdkId.filter(_.isLetterOrDigit).capitalize + "Client"

  private def ioType(id: ShapeId): String = if (id.equals(UnitId)) "scala.Unit" else typeName(id)

  private def client(): String = {
    val ops = operations.map { op =>
      val in        = ioType(op.getInputShape)
      val out       = ioType(op.getOutputShape)
      val method    = escape(lowerCamel(op.getId.getName))
      val signature =
        if (op.getInputShape.equals(UnitId)) s"def $method(): $out"
        else s"def $method(input: $in): $out"
      (op = op, in = in, out = out, method = method, signature = signature)
    }

    val paginators = ops.flatMap { o =>
      val (op, in, out, method) = (o.op, o.in, o.out, o.method)
      pagIndex.getPaginationInfo(service, op).toScala.flatMap { info =>
        val outPath = info.getOutputTokenMemberPath.asScala.toList
        val inField = fields(model.expectShape(op.getInputShape))
          .find(_.member.getMemberName == info.getInputTokenMember.getMemberName)
        val outField = outPath match {
          case single :: Nil =>
            fields(model.expectShape(op.getOutputShape))
              .find(_.member.getMemberName == single.getMemberName)
          case _ => None
        }
        for {
          i <- inField if i.mode == Mode.Optional
          o <- outField
        } yield {
          // The two tokens can be different shapes (IAM: `responseMarkerType` out, `markerType` in): as
          // opaque types, the output token goes back in through their shared base type.
          val token = (kind(o.member.getTarget), kind(i.member.getTarget)) match {
            case (a, b) if a == b                       => None
            case (Kind.Opaque(_, _), Kind.Opaque(n, _)) => Some(s"t => $n(t.value)")
            case (Kind.Opaque(_, _), _)                 => Some("t => t.value")
            case (_, Kind.Opaque(n, _))                 => Some(s"t => $n(t)")
            case _                                      => None
          }
          val out_ = if (o.mode == Mode.Optional) s"out.${o.name}" else s"scala.Some(out.${o.name})"
          val next = token.fold(out_)(f => s"$out_.map($f)")
          doc(op, "  ") +
            s"  def ${lowerCamel(op.getId.getName)}Paginator(input: $in): scala.collection.Iterator[$out] =\n" +
            s"    rt.Paginator.pages[$in, $out, ${i.elemType}](input, in => $method(in), out => $next, (in, t) => in.copy(${i.name} = scala.Some(t)))\n"
        }
      }
    }

    val operationVals = ops.map { o =>
      val errors = opIndex
        .getErrors(service, o.op)
        .asScala
        .toList
        .map(e => typeName(e.getId) + " *: ")
        .mkString
      val auth = serviceIndex
        .getEffectiveAuthSchemes(service, o.op)
        .keySet
        .asScala
        .toList
        .map(id => lit(id.toString))
      // The operation's own runtime traits, such as restJson1's @http; most operations have none.
      val traits = runtimeTraits(o.op) match {
        case Nil => ""
        case ts  => s", ${traitsExpr(ts)}"
      }
      s"    lazy val ${o.op.getId.getName}: rt.Operation[${o.in}, ${o.out}] =\n" +
        s"      rt.Operation.of[${o.in}, ${o.out}](${shapeIdExpr(o.op.getId)}, rt.TypeRegistry.of[${errors}EmptyTuple], $List_(${auth.mkString(", ")})$traits)\n"
    }

    val impls = ops.map { o =>
      val arg = if (o.op.getInputShape.equals(UnitId)) "()" else "input"
      s"    ${o.signature} = pipeline.invoke(Operations.${o.op.getId.getName}, $arg)"
    }

    val endpointPrefix =
      service
        .getTrait(classOf[ServiceTrait])
        .toScala
        .map(t => s"scala.Some(${lit(t.getEndpointPrefix)})")
        .getOrElse("scala.None")
    // awsQuery sends the service version with every call; other protocols don't need it.
    val versionArg =
      if (protocolExpr == "rt.ProtocolInfo.AwsQuery") s",\n    version = ${lit(service.getVersion)}"
      else ""
    val signingName =
      service
        .getTrait(classOf[SigV4Trait])
        .toScala
        .map(t => s"scala.Some(${lit(t.getName)})")
        .getOrElse("scala.None")

    doc(service, "") +
      s"trait $clientName {\n" +
      ops.map(o => doc(o.op, "  ") + s"  ${o.signature}\n").mkString("\n") +
      (if (paginators.isEmpty) "" else "\n" + paginators.mkString("\n")) +
      s"}\n\nobject $clientName {\n" +
      s"  val service: rt.ServiceInfo = rt.ServiceInfo(\n    ${shapeIdExpr(service.getId)},\n    ${lit(sdkId)},\n" +
      s"    $endpointPrefix,\n    $signingName,\n    $protocolExpr$versionArg\n  )\n\n" +
      s"  def apply(config: rt.ClientConfig = rt.ClientConfig()): $clientName = new Impl(new rt.ClientPipeline(service, config))\n\n" +
      s"  object Operations {\n${operationVals.mkString("\n")}  }\n\n" +
      s"  private final class Impl(pipeline: rt.ClientPipeline) extends $clientName {\n${impls.mkString("\n")}\n  }\n}\n"
  }

  // ----------------------------------------------------------------------------------------------- files

  private def file(body: String): String =
    s"// Generated by smithy.scala.codegen from ${service.getId}. Do not edit.\npackage $pkg\n\nimport smithy.scala.{runtime as rt}\n\n$body"

  def files(): Map[String, String] = {
    val dir     = pkg.replace('.', '/')
    val sources = shapes.map { s =>
      val body = s match {
        case st: StructureShape => structure(st)
        case u: UnionShape      => union(u)
        case e: EnumShape       =>
          enumeration(
            e,
            e.getEnumValues.asScala.toList.map((k, v) => k -> lit(v)),
            "java.lang.String",
            "Enum"
          )
        case e: IntEnumShape =>
          enumeration(
            e,
            e.getEnumValues.asScala.toList.map((k, v) => k -> v.toString),
            "scala.Int",
            "IntEnum"
          )
        case l: ListShape             => list(l)
        case m: MapShape              => map(m)
        case other if isOpaque(other) => opaqueType(other)
        case other                    => throw new IllegalStateException(s"unexpected shape ${other.getId}")
      }
      typeName(s.getId) -> file(body)
    } :+ (clientName -> file(client()))

    // macOS file systems ignore case: keep `Foo.scala` and `FOO.scala` apart.
    val seen = scala.collection.mutable.Map.empty[String, Int]
    sources.map { (n, src) =>
      val count = seen.getOrElse(n.toLowerCase(java.util.Locale.ROOT), 0)
      seen(n.toLowerCase(java.util.Locale.ROOT)) = count + 1
      val fileName = if (count == 0) n else s"${n}_$count"
      s"$dir/$fileName.scala" -> src
    }.toMap
  }

}
