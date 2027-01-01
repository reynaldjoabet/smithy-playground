package protocoltests

import java.net.URI
import java.nio.charset.StandardCharsets.UTF_8
import java.util.Base64

import scala.jdk.CollectionConverters.*
import scala.jdk.OptionConverters.*

import smithy.scala.runtime.*
import smithy.scala.runtime.codecs.*
import smithy.scala.runtime.http.*
import smithy.scala.runtime.protocols.*
import software.amazon.smithy.model.knowledge.OperationIndex
import software.amazon.smithy.model.knowledge.TopDownIndex
import software.amazon.smithy.model.shapes.OperationShape
import software.amazon.smithy.model.shapes.ServiceShape
import software.amazon.smithy.model.shapes.ShapeId as SmithyShapeId
import software.amazon.smithy.model.Model
import software.amazon.smithy.protocoltests.traits.AppliesTo
import software.amazon.smithy.protocoltests.traits.HttpMessageTestCase
import software.amazon.smithy.protocoltests.traits.HttpRequestTestCase
import software.amazon.smithy.protocoltests.traits.HttpRequestTestsTrait
import software.amazon.smithy.protocoltests.traits.HttpResponseTestCase
import software.amazon.smithy.protocoltests.traits.HttpResponseTestsTrait
import tools.jackson.databind.json.JsonMapper
import tools.jackson.databind.JsonNode
import tools.jackson.dataformat.cbor.CBORMapper

/**
  * Runs Smithy's protocol compliance tests (`@httpRequestTests` and `@httpResponseTests`, from
  * smithy-protocol-tests and smithy-aws-protocol-tests) for the client side of each implemented
  * protocol, against clients generated for the test services:
  *   - a request test builds the input from the test's `params`, serializes it with the protocol,
  *     and checks the method, path, query, headers and body;
  *   - a response test deserializes the test's response with the protocol and compares it with the
  *     output (or error) built from `params`.
  *
  * Test cases for features the runtime doesn't have are listed in
  * [[ProtocolComplianceSpec.Skipped]] with the reason, and reported as ignored rather than left
  * out.
  */
class ProtocolComplianceSpec extends munit.FunSuite {

  import ProtocolComplianceSpec.*

  private val model: Model = {
    val loader = getClass.getClassLoader
    Model.assembler(loader).discoverModels(loader).assemble().unwrap()
  }

  private val suites = List(
    Suite(
      SmithyShapeId.from("aws.protocoltests.restjson#RestJson"),
      SmithyShapeId.from("aws.protocols#restJson1"),
      restjson.RestJsonProtocolClient.service,
      restjson.RestJsonProtocolClient.Operations,
      "protocoltests.restjson"
    ),
    // The same restJson1 cases with Apache Fory's JSON engine (ForyJsonCodec) in place of Jackson.
    Suite(
      SmithyShapeId.from("aws.protocoltests.restjson#RestJson"),
      SmithyShapeId.from("aws.protocols#restJson1"),
      restjson.RestJsonProtocolClient.service,
      restjson.RestJsonProtocolClient.Operations,
      "protocoltests.restjson",
      json = smithy.scala.runtime.codecs.ForyJsonCodec.engine,
      engine = " (fory-json)"
    ),
    Suite(
      SmithyShapeId.from("smithy.protocoltests.rpcv2Cbor#RpcV2Protocol"),
      SmithyShapeId.from("smithy.protocols#rpcv2Cbor"),
      rpcv2cbor.RpcV2ProtocolClient.service,
      rpcv2cbor.RpcV2ProtocolClient.Operations,
      "protocoltests.rpcv2cbor"
    ),
    Suite(
      SmithyShapeId.from("aws.protocoltests.query#AwsQuery"),
      SmithyShapeId.from("aws.protocols#awsQuery"),
      awsquery.QueryProtocolClient.service,
      awsquery.QueryProtocolClient.Operations,
      "protocoltests.awsquery"
    ),
    Suite(
      SmithyShapeId.from("aws.protocoltests.json10#JsonRpc10"),
      SmithyShapeId.from("aws.protocols#awsJson1_0"),
      awsjson10.JSONRPC10Client.service,
      awsjson10.JSONRPC10Client.Operations,
      "protocoltests.awsjson10"
    ),
    Suite(
      SmithyShapeId.from("aws.protocoltests.json#JsonProtocol"),
      SmithyShapeId.from("aws.protocols#awsJson1_1"),
      awsjson11.JsonProtocolClient.service,
      awsjson11.JsonProtocolClient.Operations,
      "protocoltests.awsjson11"
    )
  )

  for (suite <- suites) {
    val service  = model.expectShape(suite.serviceId, classOf[ServiceShape])
    val protocol = JsonProtocols.registry(suite.json).resolve(suite.info)
    val ops      =
      TopDownIndex.of(model).getContainedOperations(service).asScala.toList.sortBy(_.getId.getName)
    val errorsOf   = OperationIndex.of(model)
    val label      = suite.protocolId.getName + suite.engine
    val seenErrors = scala.collection.mutable.Set.empty[SmithyShapeId]

    // An operation without a generated counterpart is an event stream (the generator leaves those out); anything else
    // missing would silently drop its test cases, so it fails instead.
    for (op <- ops if suite.operation(op.getId.getName).isEmpty && !isEventStream(op))
      test(s"$label ${op.getId.getName} is generated")(
        fail(s"no Operations.${op.getId.getName} in the generated client")
      )

    for {
      op        <- ops
      operation <- suite.operation(op.getId.getName)
    } {
      for (
        tc <- cases(
                op.getTrait(classOf[HttpRequestTestsTrait]).toScala.map(_.getTestCasesFor(AppliesTo.CLIENT)),
                suite
              )
      )
        register(s"$label request ${tc.getId}", tc)(requestTest(protocol, operation, tc))

      for (
        tc <-
          cases(
            op.getTrait(classOf[HttpResponseTestsTrait]).toScala.map(_.getTestCasesFor(AppliesTo.CLIENT)),
            suite
          )
      )
        register(s"$label response ${tc.getId}", tc)(responseTest(protocol, operation, tc))

      // Error test cases sit on the error shapes; each runs once, through the first operation that can return it.
      for (error <- errorsOf.getErrors(service, op).asScala if seenErrors.add(error.getId)) {
        val errorCases = error
          .getTrait(classOf[HttpResponseTestsTrait])
          .toScala
          .map(_.getTestCasesFor(AppliesTo.CLIENT))
        for (tc <- cases(errorCases, suite))
          register(s"$label error ${tc.getId}", tc)(
            errorTest(protocol, operation, suite.errorCodec(error.getId.getName), tc)
          )
      }
    }
  }

  test("an unset idempotency token in the query is filled in with a fresh UUID") {
    val op      = suites.head.operation("QueryIdempotencyTokenAutoFill").get
    val request = ClientProtocol
      .forService(suites.head.info)
      .createRequest(
        op,
        op.readInput(new NodeShapeReader(software.amazon.smithy.model.node.Node.objectNode())),
        URI.create("https://example.com")
      )
    assert(
      request.uri.getRawQuery
        .matches("token=[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}"),
      request.uri.getRawQuery
    )
  }

  private def isEventStream(op: OperationShape): Boolean =
    Seq(op.getInputShape, op.getOutputShape).exists { id =>
      model
        .expectShape(id)
        .members()
        .asScala
        .exists(m =>
          model.expectShape(m.getTarget).hasTrait("smithy.api#streaming") && model
            .expectShape(m.getTarget)
            .isUnionShape
        )
    }

  private def cases[T <: HttpMessageTestCase](
      found: Option[java.util.List[T]],
      suite: Suite
  ): List[T] =
    found.toList.flatMap(_.asScala).filter(_.getProtocol.equals(suite.protocolId))

  private def register(name: String, tc: HttpMessageTestCase)(body: => Unit): Unit =
    Skipped.get(tc.getId) match {
      case Some(reason) => test(s"$name ($reason)".ignore)(body)
      case None         => test(name)(body)
    }

  // ------------------------------------------------------------------------------------------ requests

  private def requestTest(
      protocol: ClientProtocol,
      op: Operation[Any, Any],
      tc: HttpRequestTestCase
  ): Unit = {
    val input   = op.readInput(new NodeShapeReader(tc.getParams))
    val host    = tc.getHost.toScala.getOrElse("example.com")
    val request = protocol.createRequest(op, input, URI.create(s"https://$host"))
    val headers = Headers(
      request.headers.entries ++ (if (request.body.nonEmpty)
                                    JavaHttpTransport.addedHeaders(request).entries
                                  else Vector.empty)
    )

    assertEquals(request.method, tc.getMethod, "method")
    tc.getResolvedHost.toScala.foreach(expected =>
      assertEquals(request.uri.getHost, expected, "host")
    )
    assertEquals(request.uri.getRawPath, tc.getUri, "path")

    val query = Option(request.uri.getRawQuery).toList.flatMap(_.split('&')).filter(_.nonEmpty)
    for (expected <- tc.getQueryParams.asScala)
      assert(query.contains(expected), s"query should contain $expected: $query")
    val keys = query.map(_.takeWhile(_ != '='))
    for (k <- tc.getForbidQueryParams.asScala)
      assert(!keys.contains(k), s"query must not contain $k: $query")
    for (k <- tc.getRequireQueryParams.asScala)
      assert(keys.contains(k), s"query must contain $k: $query")

    checkHeaders(headers, tc)
    tc.getBody.toScala.foreach { expected =>
      checkBody(
        request.body,
        expected,
        tc.getBodyMediaType.toScala.orElse(headers.get("Content-Type"))
      )
    }
  }

  private def checkHeaders(headers: Headers, tc: HttpMessageTestCase): Unit = {
    def value(name: String) = {
      val values = headers.entries.filter(_.name.equalsIgnoreCase(name)).map(_.value)
      if (values.isEmpty) None else Some(values.mkString(", "))
    }
    for ((name, expected) <- tc.getHeaders.asScala)
      assertEquals(value(name), Some(expected), s"header $name in $headers")
    for (name <- tc.getForbidHeaders.asScala)
      assertEquals(value(name), None, s"header $name must be absent")
    for (name <- tc.getRequireHeaders.asScala)
      assert(value(name).isDefined, s"header $name must be present in $headers")
  }

  private def checkBody(actual: Array[Byte], expected: String, mediaType: Option[String]): Unit =
    if (expected.isEmpty) assertEquals(new String(actual, UTF_8), "", "body should be empty")
    else
      mediaType.getOrElse("") match {
        case t if t.contains("json") =>
          assert(actual.nonEmpty, s"body should be $expected")
          val a = json.readTree(actual)
          val e = json.readTree(expected)
          assert(sameTree(a, e), s"body\n  actual:   $a\n  expected: $e")
        case t if t.contains("cbor") =>
          val e = cbor.readTree(Base64.getDecoder.decode(expected))
          assert(actual.nonEmpty, s"body should be $e")
          val a = cbor.readTree(actual)
          assert(sameTree(a, e), s"body\n  actual:   $a\n  expected: $e")
        // Form parameters compare as a set: their order carries no meaning.
        case t if t.contains("x-www-form-urlencoded") =>
          assertEquals(formParams(new String(actual, UTF_8)), formParams(expected), "form body")
        case _ => assertEquals(new String(actual, UTF_8), expected, "body")
      }

  // ------------------------------------------------------------------------------------------ responses

  private def response(tc: HttpResponseTestCase, cborBody: Boolean): HttpResponse = {
    val text = tc.getBody.toScala.getOrElse("")
    val body =
      if (cborBody && text.nonEmpty) Base64.getDecoder.decode(text)
      else text.getBytes(UTF_8)
    HttpResponse(tc.getCode, Headers(tc.getHeaders.asScala.toSeq*), body)
  }

  private def isCbor(protocol: ClientProtocol) = protocol.id == ProtocolInfo.RpcV2Cbor.traitId

  private def responseTest(
      protocol: ClientProtocol,
      op: Operation[Any, Any],
      tc: HttpResponseTestCase
  ): Unit = {
    val actual   = protocol.deserializeResponse(op, response(tc, isCbor(protocol)))
    val expected = op.readOutput(new NodeShapeReader(tc.getParams))
    assertSameValue(w => op.writeOutput(w, actual), w => op.writeOutput(w, expected))
  }

  private def errorTest(
      protocol: ClientProtocol,
      op: Operation[Any, Any],
      codec: SchemaCodec[Any],
      tc: HttpResponseTestCase
  ): Unit = {
    val expected = codec.read(new NodeShapeReader(tc.getParams), codec.schema)
    val actual   =
      try {
        protocol.deserializeResponse(op, response(tc, isCbor(protocol)))
        fail("expected an error")
      } catch { case e: ServiceException => e }
    assertEquals(actual.getClass.getName, expected.getClass.getName, s"error: ${actual.getMessage}")
    assertSameValue(
      w => codec.write(w, codec.schema, actual),
      w => codec.write(w, codec.schema, expected)
    )
  }

  /**
    * Compares two values by what they write, as JSON trees: maps compare regardless of order, and
    * `NaN` equals `NaN` (JSON writes it as a string), which case class equality wouldn't give.
    */
  private def assertSameValue(actual: ShapeWriter => Unit, expected: ShapeWriter => Unit): Unit = {
    val a = plain.readTree(plain.serialize(actual))
    val e = plain.readTree(plain.serialize(expected))
    assert(sameTree(a, e), s"value\n  actual:   $a\n  expected: $e")
  }

}

object ProtocolComplianceSpec {

  private val json  = JsonMapper.builder().build()
  private val cbor  = CBORMapper.builder().build()
  private val plain = new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = false))

  /**
    * A test service, its protocol, and the generated client for it.
    */
  final case class Suite(
      serviceId: SmithyShapeId,
      protocolId: SmithyShapeId,
      info: ServiceInfo,
      operations: AnyRef,
      pkg: String,
      json: JsonEngine = JsonEngine.Jackson,
      engine: String = ""
  ) {

    /**
      * The generated `Operations.<Name>`; none for operations the generator leaves out (event
      * streams).
      */
    def operation(name: String): Option[Operation[Any, Any]] =
      scala.util
        .Try(
          operations.getClass.getMethod(name).invoke(operations).asInstanceOf[Operation[Any, Any]]
        )
        .toOption

    /**
      * An error class's `given codec`, from its companion object.
      */
    def errorCodec(name: String): SchemaCodec[Any] = {
      val companion = Class.forName(s"$pkg.$name$$")
      val instance  = companion.getField("MODULE$").get(null)
      companion.getMethod("codec").invoke(instance).asInstanceOf[SchemaCodec[Any]]
    }

  }

  /**
    * Trees equal as data: objects regardless of key order, numbers by value. A 32-bit float on one
    * side is compared as a float, since CBOR may encode the same value at either width.
    */
  def sameTree(a: JsonNode, b: JsonNode): Boolean =
    if (a.isNumber && b.isNumber) {
      if (a.isFloat || b.isFloat) same(a.floatValue.toDouble, b.floatValue.toDouble)
      else if (a.isFloatingPointNumber || b.isFloatingPointNumber)
        same(a.doubleValue, b.doubleValue)
      else a.bigIntegerValue == b.bigIntegerValue
    } else if (a.isObject && b.isObject)
      a.size == b.size && a.propertyNames.asScala
        .forall(k => b.has(k) && sameTree(a.get(k), b.get(k)))
    else if (a.isArray && b.isArray)
      a.size == b.size && (0 until a.size).forall(i => sameTree(a.get(i), b.get(i)))
    else a.equals(b)

  private def formParams(body: String): List[(String, String)] =
    body
      .split('&')
      .toList
      .filter(_.nonEmpty)
      .map { p =>
        def decode(s: String) = java.net.URLDecoder.decode(s, UTF_8)
        p.indexOf('=') match {
          case -1 => decode(p)                 -> ""
          case i  => decode(p.substring(0, i)) -> decode(p.substring(i + 1))
        }
      }
      .sorted

  private def same(x: Double, y: Double): Boolean = (x.isNaN && y.isNaN) || x == y

  /**
    * Test cases for features this runtime doesn't implement yet, with the reason.
    */
  val Skipped: Map[String, String] = Map(
    "RestJsonHttpChecksumRequired"                   -> "@httpChecksumRequired (Content-MD5) isn't implemented",
    "SDKAppliedContentEncoding_restJson1"            -> "@requestCompression isn't implemented",
    "SDKAppendedGzipAfterProvidedEncoding_restJson1" -> "@requestCompression isn't implemented",
    // The test expects the fixed token an SDK's test token provider gives; the runtime always puts a random UUID
    // there. "an unset idempotency token in the query is filled in" below checks that it does.
    "RestJsonQueryIdempotencyTokenAutoFill"                   -> "expects a fixed token; the runtime generates a random UUID",
    "SDKAppliedContentEncoding_awsQuery"                      -> "@requestCompression isn't implemented",
    "SDKAppendsGzipAndIgnoresHttpProvidedEncoding_awsQuery"   -> "@requestCompression isn't implemented",
    "QueryProtocolIdempotencyTokenAutoFill"                   -> "expects a fixed token; the runtime generates a random UUID",
    "SDKAppliedContentEncoding_awsJson1_0"                    -> "@requestCompression isn't implemented",
    "SDKAppendsGzipAndIgnoresHttpProvidedEncoding_awsJson1_0" -> "@requestCompression isn't implemented",
    "SDKAppliedContentEncoding_awsJson1_1"                    -> "@requestCompression isn't implemented",
    "SDKAppendsGzipAndIgnoresHttpProvidedEncoding_awsJson1_1" -> "@requestCompression isn't implemented"
  )

}
