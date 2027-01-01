package smithy.scala.bench

import java.nio.file.{Files, Path}

import scala.jdk.CollectionConverters.*
import scala.util.Using

/**
  * Compile one generated service in a fresh output directory on every iteration.
  */
object CompileBench {

  def main(args: Array[String]): Unit = {
    val service = args.headOption.getOrElse("weather")
    val runs    = args.lift(1).fold(3)(_.toInt)
    require(
      runs > 0 && service.matches("[a-z0-9]+"),
      "Expected a service name and a positive run count"
    )
    val root = Iterator
      .iterate(Path.of("").toAbsolutePath)(_.getParent)
      .takeWhile(_ != null)
      .find(p => Files.exists(p.resolve("build.sbt")))
      .getOrElse(sys.error("Run inside the repository"))
    val examples = root.resolve("examples")
    val project  = service match {
      case "weather" | "notes" => examples.resolve(service)
      case _                   => examples.resolve("aws").resolve(service)
    }
    val sources = Using.resource(
      Files.list(project.resolve("src/main/scala/example").resolve(service))
    )(_.iterator.asScala.map(_.toString).filter(_.endsWith(".scala")).toList.sorted)
    require(sources.nonEmpty, s"No Scala sources for $service")
    for (i <- 0 to runs) {
      val out = Files.createTempDirectory("smithy-compile-")
      try {
        val options = List(
          "-classpath",
          sys.props("java.class.path"),
          "-d",
          out.toString,
          "-no-indent",
          "-language:strictEquality",
          "-Xcheck-macros",
          "-Xmax-inlines:64"
        )
        val start    = System.nanoTime()
        val reporter = dotty.tools.dotc.Main.process((options ++ sources).toArray)
        val millis   = (System.nanoTime() - start) / 1000000
        require(!reporter.hasErrors, "Example compilation failed")
        val label = if (i == 0) "warmup" else s"run $i"
        println(s"$service (${sources.size} sources) $label $millis ms")
      } finally
        Using.resource(Files.walk(out))(_.iterator.asScala.toList.reverse.foreach(Files.delete))
    }
  }

}
