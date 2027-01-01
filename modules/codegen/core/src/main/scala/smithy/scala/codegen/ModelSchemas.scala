package smithy.scala.codegen

import scala.collection.mutable

import smithy.scala.codegen.ir.{Annotated, ModelIR, ShapeDef}
import software.amazon.smithy.model.shapes.{ShapeId as SmithyId, ShapeType}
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
      def simple(kind: rt.ShapeType): rt.Schema = rt.Schema.simple(id, kind, traits)
      shape.shapeType match {
        case ShapeType.STRUCTURE                                                             => aggregate(rt.ShapeType.Structure)
        case ShapeType.UNION                                                                 => aggregate(rt.ShapeType.Union)
        case ShapeType.LIST | ShapeType.SET                                                  => aggregate(rt.ShapeType.List)
        case ShapeType.MAP                                                                   => aggregate(rt.ShapeType.Map)
        case ShapeType.BOOLEAN                                                               => simple(rt.ShapeType.Boolean)
        case ShapeType.BYTE                                                                  => simple(rt.ShapeType.Byte)
        case ShapeType.SHORT                                                                 => simple(rt.ShapeType.Short)
        case ShapeType.INTEGER                                                               => simple(rt.ShapeType.Integer)
        case ShapeType.LONG                                                                  => simple(rt.ShapeType.Long)
        case ShapeType.FLOAT                                                                 => simple(rt.ShapeType.Float)
        case ShapeType.DOUBLE                                                                => simple(rt.ShapeType.Double)
        case ShapeType.BIG_INTEGER                                                           => simple(rt.ShapeType.BigInteger)
        case ShapeType.BIG_DECIMAL                                                           => simple(rt.ShapeType.BigDecimal)
        case ShapeType.STRING                                                                => simple(rt.ShapeType.String)
        case ShapeType.ENUM                                                                  => simple(rt.ShapeType.Enum)
        case ShapeType.INT_ENUM                                                              => simple(rt.ShapeType.IntEnum)
        case ShapeType.BLOB                                                                  => simple(rt.ShapeType.Blob)
        case ShapeType.TIMESTAMP                                                             => simple(rt.ShapeType.Timestamp)
        case ShapeType.DOCUMENT                                                              => simple(rt.ShapeType.Document)
        case ShapeType.MEMBER | ShapeType.OPERATION | ShapeType.RESOURCE | ShapeType.SERVICE =>
          throw new IllegalArgumentException(
            s"${shape.id} is a ${shape.shapeType.name}, which has no data schema"
          )
      }
    }

    private def traitsOf(shape: Annotated): rt.Traits =
      rt.Traits(SchemaAnalysis.traits(shape, carried)*)

  }

}
