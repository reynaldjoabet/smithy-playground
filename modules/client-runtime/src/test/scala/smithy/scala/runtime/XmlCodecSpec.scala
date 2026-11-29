package smithy.scala.runtime

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files

import smithy.scala.runtime.codecs.*

/** The XML parser refuses what a hostile response could use against the client. */
class XmlCodecSpec extends munit.FunSuite {

  private def parse(xml: String): XmlNode = XmlCodec.parse(xml.getBytes(UTF_8))

  test("an external entity isn't resolved (XXE): the file's content never reaches the result") {
    val secret = Files.createTempFile("xxe", ".txt")
    Files.writeString(secret, "top-secret")
    val xml =
      s"""<?xml version="1.0"?>
         |<!DOCTYPE r [<!ENTITY xxe SYSTEM "${secret.toUri}">]>
         |<r><v>&xxe;</v></r>""".stripMargin
    val result = scala.util.Try(parse(xml))
    assert(result.isFailure || !result.get.child("v").exists(_.text.contains("top-secret")), result)
    result.failed.foreach(e => assert(e.isInstanceOf[SerializationException], e))
  }

  test("internal entities aren't expanded either (no billion laughs)") {
    val xml =
      """<?xml version="1.0"?>
        |<!DOCTYPE r [<!ENTITY a "aaaaaaaaaa"><!ENTITY b "&a;&a;&a;&a;&a;&a;&a;&a;&a;&a;">]>
        |<r>&b;</r>""".stripMargin
    val result = scala.util.Try(parse(xml))
    assert(result.isFailure || !result.get.text.contains("aaaa"), result)
  }

  test("the predefined entities and CDATA still read") {
    val node = parse("<r><a>it&apos;s &lt;b&gt;</a><c><![CDATA[x < y]]></c></r>")
    assertEquals(node.child("a").map(_.text), Some("it's <b>"))
    assertEquals(node.child("c").map(_.text), Some("x < y"))
  }
}
