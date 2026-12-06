package smithy.scala.codegen

import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths

import scala.jdk.CollectionConverters.*

import software.amazon.smithy.model.shapes.ShapeId

/**
  * Command line: `Main [--derivation=hearth|mirror] [--no-opaque-types] <model file or directory>
  * <service shape id> <scala package> <output dir>`. The derivation defaults to `hearth`; named
  * simple shapes are opaque types unless `--no-opaque-types` is given.
  *
  * The package directory under the output directory is replaced, so files for shapes that left the
  * model don't linger.
  */
object Main {

  def main(args: Array[String]): Unit = {
    val (options, positional) = args.partition(_.startsWith("--"))
    val derivation            = options
      .collectFirst { case o if o.startsWith("--derivation=") => o.stripPrefix("--derivation=") }
      .fold(Derivation.Hearth)(Derivation.parse)
    run(positional, derivation, opaqueTypes = !options.contains("--no-opaque-types"))
  }

  private def run(args: Array[String], derivation: Derivation, opaqueTypes: Boolean): Unit =
    args match {
      case Array(modelPath, service, pkg, outDir) =>
        // AWS models apply traits the generator has no definitions for, so unknown traits are allowed.
        val model = ModelLoader.load(Paths.get(modelPath), allowUnknownTraits = true)
        val files =
          ScalaClientGenerator.generate(model, ShapeId.from(service), pkg, derivation, opaqueTypes)
        val root = Paths.get(outDir)
        deleteRecursively(root.resolve(pkg.replace('.', '/')))
        files.foreach { (rel, src) =>
          val path = root.resolve(rel)
          Files.createDirectories(path.getParent)
          Files.writeString(path, src): Unit
        }
        println(
          s"Generated ${files.size} files for $service into ${root.resolve(pkg.replace('.', '/'))}"
        )
      case _ =>
        System.err.println("usage: Main [--derivation=hearth|mirror] [--no-opaque-types] <model> <service shape id> <scala package> <output dir>")
        sys.exit(2)
    }

  private def deleteRecursively(dir: Path): Unit =
    if (Files.exists(dir)) {
      val paths = Files.walk(dir)
      try paths.iterator().asScala.toList.reverse.foreach(Files.delete)
      finally paths.close()
    }

}
