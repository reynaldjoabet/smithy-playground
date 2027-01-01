package smithy.scala.codegen

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.{Files, Path, Paths}

import software.amazon.smithy.model.shapes.ShapeId as SmithyId
import software.amazon.smithy.model.Model
import smithy.scala.runtime.codecs.JsonSettings

/**
  * Writes a JSON Schema and an Avro schema for Smithy shapes, for event payloads that go to Kafka,
  * a schema registry or a webhook consumer. See docs/smithy/json-schema.md and
  * docs/smithy/avro-schema.md.
  *
  * {{{
  * sbt --client "schemaExport/runMain smithy.scala.codegen.EventSchemas <model> <output dir> [--json=awsJson] <shape id>..."
  * }}}
  *
  * For each shape it writes `<Name>.schema.json` and `<Name>.avsc`. Both describe the bytes this
  * repo's codecs write:
  *   - the JSON Schema comes from Smithy's own converter (`smithy-jsonschema`), set up to match
  *     `JsonCodec` with the given [[JsonSettings]]: timestamps as epoch seconds unless the settings
  *     honour `@timestampFormat`, `@jsonName` only if they honour it, integers as `"integer"`, NaN
  *     and the infinities as strings, and nulls allowed in `@sparse` lists and maps (the converter
  *     itself ignores `@sparse`);
  *   - the Avro schema is the runtime's own [[AvroSchemas.of]], applied to a schema built from the
  *     model ([[ModelSchemas]]), so it's the schema `AvroSchemaCodec` writes with.
  */
object EventSchemas {

  export JsonSchemaExport.{awsJson, jsonSchema, rpcv2Json}
  export AvroSchemaExport.avroSchema

  /**
    * Writes both schemas for each shape, and returns the files written.
    */
  def write(
      model: Model,
      outDir: Path,
      ids: Seq[SmithyId],
      settings: JsonSettings = rpcv2Json
  ): Seq[Path] = {
    Files.createDirectories(outDir)
    ids.flatMap { id =>
      val graph = ModelAnalyzer.analyze(model, id)
      val json  = outDir.resolve(s"${id.getName}.schema.json")
      val avsc  = outDir.resolve(s"${id.getName}.avsc")
      Files.writeString(json, jsonSchema(graph, settings) + "\n", UTF_8)
      Files.writeString(avsc, avroSchema(graph) + "\n", UTF_8)
      Seq(json, avsc)
    }
  }

  def main(args: Array[String]): Unit = args.toList match {
    case modelPath :: outDir :: rest if rest.exists(!_.startsWith("--")) =>
      val settings = if (rest.contains("--json=awsJson")) awsJson else rpcv2Json
      val ids      = rest.filterNot(_.startsWith("--")).map(SmithyId.from)
      val written  = write(ModelLoader.load(Paths.get(modelPath)), Paths.get(outDir), ids, settings)
      written.foreach(p => println(s"wrote $p"))
    case _ =>
      System.err.println(
        "usage: EventSchemas <model file or directory> <output dir> [--json=awsJson] <shape id>..."
      )
      sys.exit(2)
  }

}
