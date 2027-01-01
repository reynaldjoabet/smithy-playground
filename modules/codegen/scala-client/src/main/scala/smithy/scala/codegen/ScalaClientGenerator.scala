package smithy.scala.codegen

import software.amazon.smithy.aws.traits.protocols.AwsJson1_0Trait
import software.amazon.smithy.aws.traits.protocols.AwsJson1_1Trait
import software.amazon.smithy.aws.traits.protocols.AwsQueryTrait
import software.amazon.smithy.aws.traits.protocols.RestJson1Trait
import software.amazon.smithy.model.shapes.{ShapeId, ShapeType}
import smithy.scala.codegen.ir.*
import software.amazon.smithy.model.traits.*
import software.amazon.smithy.model.Model
import software.amazon.smithy.protocol.traits.Rpcv2CborTrait
import software.amazon.smithy.protocol.traits.Rpcv2JsonTrait
import Naming.*
import ClientRenderer.*
import ShapeIR.*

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
      ModelAnalyzer.service(model, serviceId),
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
    analyzed: ServiceDef,
    pkg: String,
    derivation: Derivation,
    opaqueTypes: Boolean
) {

  private val graph   = analyzed.model
  private val service = graph(graph.root)
  private val types   = new ScalaTypeResolver(analyzed, opaqueTypes)
  import types.*

  private val shapes = graph.shapes.valuesIterator
    .filterNot(s => s.prelude || s.inlineCollection)
    .filter { s =>
      s.shapeType match {
        case ShapeType.STRUCTURE | ShapeType.UNION | ShapeType.ENUM | ShapeType.INT_ENUM |
            ShapeType.LIST | ShapeType.SET | ShapeType.MAP =>
          true
        case _ => isOpaque(s)
      }
    }
    .toList
    .sortBy(_.id.toString)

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

  private val keptTraits = (coreTraits ++ analyzed.protocolTraits).distinct

  private def runtimeTraits(s: Annotated): List[(String, String)] =
    SchemaAnalysis.traits(s, keptTraits)

  /**
    * A member definition. Simple targets use the prelude schema with the target's traits folded in.
    */
  private def memberDef(m: ir.MemberDef): String = {
    val target              = graph(m.target)
    val (schemaExpr, extra) = kind(m.target) match {
      case Kind.Simple(_, _, prelude) => (s"rt.Prelude.$prelude", runtimeTraits(target))
      case Kind.Opaque(_, base)       => (s"rt.Prelude.${base.prelude}", runtimeTraits(target))
      case Kind.UnitK                 => ("rt.Prelude.Unit", Nil)
      case Kind.InlineCollection(_)   => (inlineSchema(target), Nil)
      case _                          => (s"${typeName(m.target)}.schema", Nil)
    }
    val traits = extra ++ runtimeTraits(m)
    s"rt.MemberDef(${lit(m.name)}, () => $schemaExpr, ${traitsExpr(traits)})"
  }

  private def schemaVal(s: ShapeDef, shapeType: String): String = {
    val members = s.members
    val traits  = traitsExpr(runtimeTraits(s))
    ShapeRenderer.schemaVal(s.id, shapeType, traits, members.map(memberDef))
  }

  private def doc(s: ShapeDef, indent: String): String =
    s.documentation
      .map(t => scaladoc(t, indent))
      .getOrElse("")

  // ----------------------------------------------------------------------------------------------- structures

  private def structure(s: ShapeDef): Definition = {
    val fs            = fields(s)
    val error         = s.traits.get(ErrorTrait.ID)
    val extendsClause = error.fold("") { e =>
      val message = fs
        .filter(_.smithyName.equalsIgnoreCase("message"))
        .flatMap { f =>
          kind(f.target) match {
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
      s" extends rt.ServiceException(${shapeIdExpr(s.id)}, $message, ${lit(e.toNode.expectStringNode.getValue)})"
    }
    val retry =
      s.traits.get(RetryableTrait.ID).collect { case t: RetryableTrait => t }.fold("") { t =>
        " {\n  override def smithyRetryable: scala.Boolean = true\n" +
          (if (t.getThrottling) "  override def smithyThrottling: scala.Boolean = true\n"
           else "") + "}"
      }
    Definition.Structure(fs, extendsClause, retry, schemaVal(s, "Structure"))
  }

  // ----------------------------------------------------------------------------------------------- unions

  private def union(u: ShapeDef): Definition = {
    val used         = scala.collection.mutable.Set("UnknownMember")
    val alternatives = u.members.map { m =>
      var n = escape(upperCamel(m.name))
      while (used.contains(n)) n = n.stripSuffix("`") + "_"
      used += n
      n    -> Option.unless(m.target.equals(UnitId))(scalaType(m.target))
    }
    Definition.Union(alternatives, schemaVal(u, "Union"))
  }

  // ----------------------------------------------------------------------------------------------- enums

  private def enumeration(
      s: ShapeDef,
      values: List[(String, String)],
      valueType: String,
      shapeType: String
  ): Definition = {
    val used = scala.collection.mutable.Set(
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
    Definition.Enumeration(s.id, cases, valueType, shapeType)
  }

  // ----------------------------------------------------------------------------------------------- opaque types

  /**
    * A named simple shape as an opaque type over its Scala type, bounded by it: a `CityName` is a
    * `String` wherever one is expected (comparisons, string methods), but a `String` isn't a
    * `CityName`. Inside the companion the two are the same type, so the base type's codec serves it
    * as is. Constraint traits (`@length`, `@pattern`, `@range`) aren't checked here: like the AWS
    * SDKs, the client leaves that to the service, whose limits can change without a new client.
    */
  private def opaqueType(s: ShapeDef): Definition = {
    val base = simpleKind(s).get
    Definition.Opaque(base.scalaType, base.prelude.head.toLower.toString + base.prelude.tail)
  }

  /**
    * The schema of an inline collection, as one expression: the same shape the named form's
    * `schema` would hold.
    */
  private def inlineSchema(s: ShapeDef): String = {
    val shapeType = if (s.shapeType == ShapeType.MAP) "Map" else "List"
    s"rt.Schema.aggregate(${shapeIdExpr(s.id)}, rt.ShapeType.$shapeType, ${traitsExpr(runtimeTraits(s))})(" +
      s.members.map(memberDef).mkString(", ") + ")"
  }

  // ----------------------------------------------------------------------------------------------- client

  private lazy val protocolExpr: String =
    if (service.hasTrait(AwsJson1_0Trait.ID)) "rt.ProtocolInfo.AwsJson1_0"
    else if (service.hasTrait(AwsJson1_1Trait.ID)) "rt.ProtocolInfo.AwsJson1_1"
    else if (service.hasTrait(Rpcv2JsonTrait.ID)) "rt.ProtocolInfo.RpcV2Json"
    else if (service.hasTrait(Rpcv2CborTrait.ID)) "rt.ProtocolInfo.RpcV2Cbor"
    else if (service.hasTrait(RestJson1Trait.ID)) "rt.ProtocolInfo.RestJson1"
    else if (service.hasTrait(AwsQueryTrait.ID)) "rt.ProtocolInfo.AwsQuery"
    else {
      val found = analyzed.protocols.mkString(", ")
      throw new UnsupportedOperationException(
        s"${service.id}: no supported protocol (supported: awsJson1_0, awsJson1_1, rpcv2Json, rpcv2Cbor, restJson1, awsQuery; " +
          s"the service has: $found)"
      )
    }

  private val sdkId = analyzed.sdkId

  val clientName: String = sdkId.filter(_.isLetterOrDigit).capitalize + "Client"

  private def ioType(id: ShapeId): String = if (id.equals(UnitId)) "scala.Unit" else typeName(id)

  private def pagination(op: OperationDef): Option[PaginationIR] =
    op.pagination.flatMap { info =>
      val outPath = info.outputPath
      val inField = fields(graph(op.input))
        .find(_.smithyName == info.inputToken)
      val outField = outPath match {
        case single :: Nil =>
          fields(graph(op.output))
            .find(_.smithyName == single)
        case _ => None
      }
      for {
        i <- inField if i.mode == Mode.Optional
        o <- outField
      } yield {
        // The two tokens can be different shapes (IAM: `responseMarkerType` out, `markerType` in): as
        // opaque types, the output token goes back in through their shared base type.
        val token = (kind(o.target), kind(i.target)) match {
          case (a, b) if a == b                       => None
          case (Kind.Opaque(_, _), Kind.Opaque(n, _)) => Some(s"t => $n(t.value)")
          case (Kind.Opaque(_, _), _)                 => Some("t => t.value")
          case (_, Kind.Opaque(n, _))                 => Some(s"t => $n(t)")
          case _                                      => None
        }
        PaginationIR(i.name, i.elemType, o.name, o.mode == Mode.Optional, token)
      }
    }

  private def analyzeService(): ServiceIR = {
    val ops = analyzed.operations.filterNot(_.eventStream).map { op =>
      OperationIR(
        op.id,
        ioType(op.input),
        ioType(op.output),
        op.input.equals(UnitId),
        doc(graph(op.id), "  "),
        op.errors.map(typeName),
        op.auth.map(_.toString),
        runtimeTraits(graph(op.id)),
        pagination(op)
      )
    }
    ServiceIR(
      service.id,
      clientName,
      sdkId,
      doc(service, ""),
      analyzed.endpointPrefix,
      analyzed.signingName,
      protocolExpr,
      Option.when(protocolExpr == "rt.ProtocolInfo.AwsQuery")(analyzed.version),
      ops
    )
  }

  // ----------------------------------------------------------------------------------------------- files

  private def file(body: String): String =
    s"${GeneratedSources.header(service.id.toString)}\npackage $pkg\n\nimport smithy.scala.{runtime as rt}\n\n$body"

  def files(): Map[String, String] = {
    val dir         = pkg.replace('.', '/')
    val definitions = shapes.map { s =>
      val body = s.shapeType match {
        case ShapeType.STRUCTURE => structure(s)
        case ShapeType.UNION     => union(s)
        case ShapeType.ENUM      =>
          enumeration(s, s.enumValues.map((k, v) => k -> lit(v)), "java.lang.String", "Enum")
        case ShapeType.INT_ENUM             => enumeration(s, s.enumValues, "scala.Int", "IntEnum")
        case ShapeType.LIST | ShapeType.SET =>
          Definition.Collection(collectionType(s), schemaVal(s, "List"))
        case ShapeType.MAP    => Definition.Collection(collectionType(s), schemaVal(s, "Map"))
        case _ if isOpaque(s) => opaqueType(s)
        case _                => throw new IllegalStateException(s"unexpected shape ${s.id}")
      }
      ShapeIR(typeName(s.id), doc(s, ""), body)
    }
    val sources = definitions.map(shape =>
      shape.name -> file(ShapeRenderer.render(shape, derivation))
    ) :+ (clientName -> file(ClientRenderer.render(analyzeService())))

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
