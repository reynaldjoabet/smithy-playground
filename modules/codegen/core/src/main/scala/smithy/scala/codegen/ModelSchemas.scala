package smithy.scala.codegen

import scala.collection.mutable

import smithy.scala.codegen.ir.{Annotated, ModelIR, ShapeDef}
import software.amazon.smithy.model.shapes.ShapeId as SmithyId
import software.amazon.smithy.model.Model
import smithy.scala.runtime as rt

/**
  * Builds the runtime's [[rt.Schema]] for a shape straight from a Smithy model, at build time, with
  * no generated code. It's the same schema the generator writes into each companion (`X.schema`),
  * so anything computed from a runtime schema, such as [[rt.codecs.AvroSchemas]], gives the same
  * answer from the model as from generated code.
  *
  * Only the traits that change a schema's encoding are carried: `@required`, `@sparse`, `@jsonName`
  * and `@timestampFormat`.
  */
object ModelSchemas {

  private val carried =
    List(rt.Traits.Required, rt.Traits.Sparse, rt.Traits.JsonName, rt.Traits.TimestampFormat)
      .map(SmithyId.from)

  def of(model: Model, id: SmithyId): rt.Schema = of(ModelAnalyzer.analyze(model, id))

  def of(graph: ModelIR): rt.Schema = new Builder(graph).schema(graph.root)

  private final class Builder(graph: ModelIR) {

    private val built = mutable.Map.empty[SmithyId, rt.Schema]

    // Members refer to their targets through thunks, so a recursive shape finds itself in `built`.
    def schema(id: SmithyId): rt.Schema = built.getOrElseUpdate(id, build(graph(id)))

    private def build(shape: ShapeDef): rt.Schema = {
      val id                                       = rt.ShapeId(shape.id.getNamespace, shape.id.getName)
      val traits                                   = traitsOf(shape)
      def aggregate(kind: rt.ShapeType): rt.Schema = {
        val members = shape.members
          .map(m => rt.MemberDef(m.name, () => schema(m.target), traitsOf(m)))
        rt.Schema.aggregate(id, kind, traits)(members*)
      }
      shape.kind match {
        case "STRUCTURE"    => aggregate(rt.ShapeType.Structure)
        case "UNION"        => aggregate(rt.ShapeType.Union)
        case "LIST" | "SET" => aggregate(rt.ShapeType.List)
        case "MAP"          => aggregate(rt.ShapeType.Map)
        case other          => rt.Schema.simple(id, simpleType(shape, other), traits)
      }
    }

    // Compared by name: Java enums have no CanEqual, and the build uses -language:strictEquality.
    private def simpleType(shape: ShapeDef, t: String): rt.ShapeType = t match {
      case "BOOLEAN"     => rt.ShapeType.Boolean
      case "BYTE"        => rt.ShapeType.Byte
      case "SHORT"       => rt.ShapeType.Short
      case "INTEGER"     => rt.ShapeType.Integer
      case "LONG"        => rt.ShapeType.Long
      case "FLOAT"       => rt.ShapeType.Float
      case "DOUBLE"      => rt.ShapeType.Double
      case "BIG_INTEGER" => rt.ShapeType.BigInteger
      case "BIG_DECIMAL" => rt.ShapeType.BigDecimal
      case "STRING"      => rt.ShapeType.String
      case "ENUM"        => rt.ShapeType.Enum
      case "INT_ENUM"    => rt.ShapeType.IntEnum
      case "BLOB"        => rt.ShapeType.Blob
      case "TIMESTAMP"   => rt.ShapeType.Timestamp
      case "DOCUMENT"    => rt.ShapeType.Document
      case _             =>
        throw new IllegalArgumentException(s"${shape.id} is a $t, which has no data schema")
    }

    private def traitsOf(shape: Annotated): rt.Traits =
      rt.Traits(SchemaAnalysis.traits(shape, carried)*)

  }

}
