package smithy.scala.codegen

import org.apache.avro.SchemaFormatter
import smithy.scala.runtime.codecs.AvroSchemas
import software.amazon.smithy.model.shapes.ShapeId as SmithyId
import software.amazon.smithy.model.Model

object AvroSchemaExport {

  /**
    * The Avro schema (`.avsc`) for one shape.
    */
  def avroSchema(model: Model, id: SmithyId): String =
    SchemaFormatter.format("json/pretty", AvroSchemas.of(ModelSchemas.of(model, id)))

}
