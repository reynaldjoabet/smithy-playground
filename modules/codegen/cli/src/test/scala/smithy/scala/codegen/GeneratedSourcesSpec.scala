package smithy.scala.codegen

import java.nio.file.{Files, Path}

import scala.jdk.CollectionConverters.*
import scala.util.Using

class GeneratedSourcesSpec extends munit.FunSuite {

  private def withRoot(test: Path => Unit): Unit = {
    val root = Files.createTempDirectory("smithy-codegen")
    try test(root)
    finally
      Using.resource(Files.walk(root))(_.iterator.asScala.toList.reverse.foreach(Files.delete))
  }

  private val service = "test#Service"
  private val src     = GeneratedSources.header(service) + "\npackage test\n"
  test("replace and prune only this service's generated files") {
    withRoot { root =>
      GeneratedSources.write(
        root,
        "test",
        service,
        Map("test/A.scala" -> src, "test/B.scala" -> src)
      )
      val manual = Files.writeString(root.resolve("test/User.scala"), "user")
      val other  =
        Files.writeString(root.resolve("test/Other.scala"), GeneratedSources.header("test#Other"))
      GeneratedSources.write(root, "test", service, Map("test/A.scala" -> (src + "class A")))
      assertEquals(Files.readString(root.resolve("test/A.scala")), src + "class A")
      assert(!Files.exists(root.resolve("test/B.scala")))
      assertEquals(Files.readString(manual), "user")
      assert(Files.exists(other))
    }
  }
  test("preflight all destinations before replacing any file") {
    withRoot { root =>
      GeneratedSources.write(root, "test", service, Map("test/A.scala" -> src))
      val manual = Files.writeString(root.resolve("test/User.scala"), "user")
      val _      = intercept[IllegalArgumentException] {
        GeneratedSources.write(
          root,
          "test",
          service,
          Map("test/A.scala" -> (src + "class A"), "test/User.scala" -> src)
        )
      }
      assertEquals(Files.readString(root.resolve("test/A.scala")), src)
      assertEquals(Files.readString(manual), "user")
      val _ = intercept[IllegalArgumentException](
        GeneratedSources.write(root, "../test", service, Map.empty)
      )
      val _ = intercept[IllegalArgumentException](
        GeneratedSources.write(root, "test", service, Map("other/A.scala" -> src))
      )
    }
  }

}
