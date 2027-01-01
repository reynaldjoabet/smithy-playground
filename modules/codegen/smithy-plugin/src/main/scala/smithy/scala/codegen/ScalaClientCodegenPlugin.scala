package smithy.scala.codegen

import software.amazon.smithy.build.FileManifest
import software.amazon.smithy.build.PluginContext
import software.amazon.smithy.build.SmithyBuildPlugin
import software.amazon.smithy.model.shapes.ShapeId

/**
  * `ScalaClientGenerator` as a smithy-build plugin (the generator [[Main]] runs from the command
  * line), found through `ServiceLoader`:
  *
  * {{{
  * "plugins": {
  *   "scala-client-codegen": { "service": "com.amazonaws.sqs#AmazonSQS", "package": "example.sqs", "derivation": "mirror",
  *                           "opaqueTypes": true }
  * }
  * }}}
  */
final class ScalaClientCodegenPlugin extends SmithyBuildPlugin {

  override def getName: String = "scala-client-codegen"

  override def execute(context: PluginContext): Unit = {
    val settings   = context.getSettings
    val service    = ShapeId.from(settings.expectStringMember("service").getValue)
    val pkg        = settings.expectStringMember("package").getValue
    val derivation = settings
      .getStringMember("derivation")
      .map(n => Derivation.parse(n.getValue))
      .orElse(Derivation.Hearth)
    val opaqueTypes            = settings.getBooleanMemberOrDefault("opaqueTypes", false)
    val manifest: FileManifest = context.getFileManifest
    ScalaClientGenerator.generate(context.getModel, service, pkg, derivation, opaqueTypes).foreach {
      (rel, src) =>
        manifest.writeFile(rel, src): Unit
    }
  }

}
