package protocoltests

import java.net.InetSocketAddress
import java.net.URI
import java.nio.charset.StandardCharsets.UTF_8
import java.time.Instant
import java.util.concurrent.ConcurrentLinkedQueue

import scala.jdk.CollectionConverters.*

import com.sun.net.httpserver.HttpServer
import smithy.scala.runtime.*
import smithy.scala.runtime.auth.*
import tools.jackson.dataformat.cbor.CBORMapper

/**
  * One call per protocol through the whole client: the pipeline, SigV4 and the JDK transport
  * against a local server. [[ProtocolComplianceSpec]] checks the protocols in memory; this checks
  * that what they build survives a real `java.net.http` exchange (empty header values, a GET, raw
  * and CBOR bodies).
  */
class OverHttpSpec extends munit.FunSuite {

  import OverHttpSpec.*

  private val server = FunFixture[Server](_ => new Server, _.close())

  private def config(s: Server) = ClientConfig(
    endpoint = Some(s.endpoint),
    credentials = CredentialsProvider.static(Credentials("AKIDEXAMPLE", "secret")),
    clock = () => Instant.parse("2026-11-29T12:00:00Z"),
    sleep = _ => ()
  )

  server.test("restJson1: a header and a blob payload out, the same back") { s =>
    s.reply("world".getBytes(UTF_8), "X-Foo" -> "Bar", "Content-Type" -> "application/octet-stream")
    val out = restjson
      .RestJsonProtocolClient(config(s))
      .httpPayloadTraits(
        restjson
          .HttpPayloadTraitsInputOutput(foo = Some("Foo"), blob = Some(Blob.fromUtf8("hello")))
      )

    val req = s.requests.head
    assertEquals((req.method, req.path), ("POST", "/HttpPayloadTraits"))
    assertEquals(req.headers.get("x-foo"), Some("Foo"))
    assertEquals(req.headers.get("content-type"), Some("application/octet-stream"))
    assert(req.headers.get("authorization").exists(_.startsWith("AWS4-HMAC-SHA256 ")), req.headers)
    assertEquals(new String(req.body, UTF_8), "hello")
    assertEquals(
      out,
      restjson.HttpPayloadTraitsInputOutput(foo = Some("Bar"), blob = Some(Blob.fromUtf8("world")))
    )
  }

  server.test("restJson1: a GET with an empty string and an empty list header") { s =>
    s.reply(Array.emptyByteArray, "X-B" -> "", "X-C" -> "")
    val out = restjson
      .RestJsonProtocolClient(config(s))
      .nullAndEmptyHeadersClient(
        restjson.NullAndEmptyHeadersIO(a = None, b = Some(""), c = Some(Nil))
      )

    val req = s.requests.head
    assertEquals((req.method, req.path), ("GET", "/NullAndEmptyHeadersClient"))
    assertEquals(req.headers.get("x-a"), None)
    assertEquals(req.headers.get("x-b"), Some(""))
    assertEquals(req.headers.get("x-c"), Some(""))
    assertEquals(out.a, None)
    assertEquals(out.b, Some(""))
  }

  server.test("rpcv2Cbor: scalars and a blob out as CBOR, read back from CBOR") { s =>
    val input = rpcv2cbor.SimpleScalarStructure(
      trueBooleanValue = Some(true),
      byteValue = Some(1),
      doubleValue = Some(1.5),
      floatValue = Some(7.625f),
      integerValue = Some(256),
      longValue = Some(9876543210L),
      stringValue = Some("simple"),
      blobValue = Some(Blob.fromUtf8("foo"))
    )
    s.reply(
      Array.emptyByteArray,
      "Smithy-Protocol" -> "rpc-v2-cbor",
      "Content-Type"    -> "application/cbor"
    )
    s.echo = true
    val out = rpcv2cbor.RpcV2ProtocolClient(config(s)).simpleScalarProperties(input)

    val req = s.requests.head
    assertEquals(
      (req.method, req.path),
      ("POST", "/service/RpcV2Protocol/operation/SimpleScalarProperties")
    )
    assertEquals(req.headers.get("smithy-protocol"), Some("rpc-v2-cbor"))
    assertEquals(req.headers.get("content-type"), Some("application/cbor"))
    val tree = cbor.readTree(req.body)
    assertEquals(tree.get("longValue").longValue, 9876543210L)
    assert(tree.get("blobValue").isBinary, tree.toString)
    assertEquals(out, input)
  }

}

object OverHttpSpec {

  private val cbor = CBORMapper.builder().build()

  final case class Recorded(
      method: String,
      path: String,
      headers: Map[String, String],
      body: Array[Byte]
  )

  /**
    * Answers `200` with canned replies in order; with `echo`, the reply body is the request body.
    */
  final class Server extends AutoCloseable {

    private val replies  = new ConcurrentLinkedQueue[(Array[Byte], Seq[(String, String)])]()
    private val recorded = new ConcurrentLinkedQueue[Recorded]()
    private val http     = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0)
    @volatile var echo   = false

    http.createContext(
      "/",
      exchange => {
        val headers = exchange.getRequestHeaders.asScala
          .map((k, v) => k.toLowerCase -> v.asScala.mkString(","))
          .toMap
        val body = exchange.getRequestBody.readAllBytes()
        recorded.add(
          Recorded(exchange.getRequestMethod, exchange.getRequestURI.getRawPath, headers, body)
        ): Unit
        val (canned, replyHeaders) = Option(replies.poll()).getOrElse(Array.emptyByteArray -> Nil)
        val bytes                  = if (echo) body else canned
        replyHeaders.foreach((k, v) => exchange.getResponseHeaders.add(k, v))
        exchange.sendResponseHeaders(200, if (bytes.isEmpty) -1L else bytes.length.toLong)
        if (bytes.nonEmpty) exchange.getResponseBody.write(bytes)
        exchange.close()
      }
    )
    http.start()

    val endpoint: URI = URI.create(s"http://127.0.0.1:${http.getAddress.getPort}")

    def reply(body: Array[Byte], headers: (String, String)*): Unit =
      replies.add(body -> headers): Unit

    def requests: List[Recorded] = recorded.asScala.toList
    def close(): Unit            = http.stop(0)

  }

}
