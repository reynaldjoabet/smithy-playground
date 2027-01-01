package smithy.scala.codegen

import scala.jdk.CollectionConverters.*

import software.amazon.smithy.jsonschema.{
  JsonSchemaConfig,
  JsonSchemaConverter,
  JsonSchemaMapper,
  Schema
}
import software.amazon.smithy.model.neighbor.Walker
import software.amazon.smithy.model.node.Node
import software.amazon.smithy.model.shapes.{Shape, ShapeId as SmithyId}
import software.amazon.smithy.model.traits.{SparseTrait, TimestampFormatTrait}
import software.amazon.smithy.model.transform.ModelTransformer
import software.amazon.smithy.model.Model
import smithy.scala.runtime.codecs.JsonSettings

object JsonSchemaExport {

  /**
    * How rpcv2Json writes JSON: no `@jsonName`, every timestamp as epoch seconds.
    */
  val rpcv2Json: JsonSettings = JsonSettings(useJsonName = false, useTimestampFormat = false)

  /**
    * How awsJson1_0 and awsJson1_1 write JSON: no `@jsonName`, `@timestampFormat` honoured.
    */
  val awsJson: JsonSettings = JsonSettings(useJsonName = false, useTimestampFormat = true)

  /**
    * A JSON Schema (draft-07) for one shape, with the shapes it uses under `definitions`.
    */
  def jsonSchema(model: Model, id: SmithyId, settings: JsonSettings = rpcv2Json): String = {
    // A protocol that ignores @timestampFormat writes epoch seconds everywhere, so the schema must too.
    val prepared =
      if (settings.useTimestampFormat) model
      else
        ModelTransformer
          .create()
          .removeTraitsIf(model, (_, t) => t.isInstanceOf[TimestampFormatTrait])
    val config = new JsonSchemaConfig()
    config.setDefaultTimestampFormat(TimestampFormatTrait.Format.EPOCH_SECONDS)
    config.setUseJsonName(settings.useJsonName)
    config.setUseIntegerType(true)          // byte, short, integer and long as "integer", not "number"
    config.setSupportNonNumericFloats(true) // JsonCodec writes NaN and the infinities as strings
    // Only the shapes this one uses: a model can hold unrelated shapes with the same name
    // (DynamoDB's Condition and smithy.rules#Condition), which would clash under definitions.
    // The converter checks for clashes across the whole model it's given, so it gets just those.
    val used =
      Model.builder().addShapes(new Walker(prepared).walkShapes(prepared.expectShape(id))).build()
    val document = JsonSchemaConverter
      .builder()
      .model(used)
      .config(config)
      .rootShape(id)
      .addMapper(SparseNulls)
      .build()
      .convert()
    val withDialect = Node
      .objectNode()
      .withMember("$schema", Node.from("http://json-schema.org/draft-07/schema#"))
      .merge(document.toNode.expectObjectNode)
    Node.prettyPrintJson(withDialect)
  }

  /**
    * Lets a `@sparse` list or map hold nulls, as JsonCodec writes them.
    */
  private object SparseNulls extends JsonSchemaMapper {

    private val nullSchema = Schema.builder().`type`("null").build()

    private def orNull(s: Schema): Schema =
      Schema.builder().anyOf(List(s, nullSchema).asJava).build()

    override def updateSchema(
        shape: Shape,
        builder: Schema.Builder,
        config: JsonSchemaConfig
    ): Schema.Builder =
      if (!shape.hasTrait(classOf[SparseTrait])) builder
      else {
        val current = builder.build()
        current.getItems.ifPresent(items => builder.items(orNull(items)): Unit)
        current.getAdditionalProperties.ifPresent(values =>
          builder.additionalProperties(orNull(values)): Unit
        )
        builder
      }

  }

}
