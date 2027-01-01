package smithy.scala.codegen

import java.nio.file.Files

import scala.jdk.CollectionConverters.*

import software.amazon.smithy.build.model.SmithyBuildConfig
import software.amazon.smithy.build.SmithyBuild
import software.amazon.smithy.model.node.Node
import software.amazon.smithy.model.shapes.ShapeId
import software.amazon.smithy.model.Model

class ScalaClientGeneratorSpec extends munit.FunSuite {

  private val idl =
    """$version: "2"
      |namespace example.weather
      |
      |use smithy.protocols#rpcv2Json
      |
      |@rpcv2Json
      |service Weather {
      |    version: "2026-11-26"
      |    operations: [GetForecast, Ping]
      |}
      |
      |@paginated(inputToken: "token", outputToken: "next", items: "days", pageSize: "size")
      |operation GetForecast {
      |    input := {
      |        @required
      |        city: String
      |        size: Integer
      |        token: String
      |        units: Units = "METRIC"
      |        detail: Detail = 1
      |    }
      |    output := {
      |        days: Days
      |        next: String
      |        @required
      |        type: Kind
      |    }
      |    errors: [Busy]
      |}
      |
      |operation Ping {}
      |
      |enum Units {
      |    METRIC
      |    IMPERIAL
      |}
      |
      |intEnum Detail {
      |    LOW = 1
      |    HIGH = 2
      |}
      |
      |@sparse
      |list Days { member: Day }
      |
      |structure Day {
      |    @timestampFormat("date-time")
      |    date: Timestamp
      |    copy: String
      |}
      |
      |union Kind {
      |    sunny: Unit
      |    rain: Integer
      |}
      |
      |@error("server")
      |@retryable(throttling: true)
      |structure Busy {
      |    message: String
      |}
      |""".stripMargin

  private lazy val model: Model =
    Model.assembler().discoverModels().addUnparsedModel("weather.smithy", idl).assemble().unwrap()

  private lazy val files: Map[String, String] =
    ScalaClientGenerator.generate(model, ShapeId.from("example.weather#Weather"), "gen.weather")

  private def src(name: String): String =
    files.getOrElse(s"gen/weather/$name.scala", fail(s"no $name.scala in ${files.keys}"))

  test("analysis preserves Smithy member order, defaults and pagination before Scala rendering") {
    val service  = ModelAnalyzer.service(model, ShapeId.from("example.weather#Weather"))
    val forecast = service.operations.find(_.id.getName == "GetForecast").get
    val input    = service.model(forecast.input)
    assertEquals(input.members.map(_.name), List("city", "size", "token", "units", "detail"))
    assert(input.members.head.required && !input.members.head.clientOptional)
    val units = input.members.find(_.name == "units").get
    assert(units.clientOptional)
    assertEquals(units.defaultValue.map(_.expectStringNode.getValue), Some("METRIC"))
    assertEquals(forecast.pagination.map(_.outputPath), Some(List("next")))
    assertEquals(forecast.errors.map(_.getName), List("Busy"))
  }

  test("implicit operation inputs and outputs resolve even without explicit Unit members") {
    val ping = Model
      .assembler()
      .addUnparsedModel(
        "ping.smithy",
        """$version: "2"
        |namespace ping
        |service Ping { version: "1", operations: [Check] }
        |operation Check {}
        |""".stripMargin
      )
      .assemble()
      .unwrap()
    val service = ModelAnalyzer.service(ping, ShapeId.from("ping#Ping"))
    val op      = service.operations.head
    assertEquals(service.model(op.input).id.toString, "smithy.api#Unit")
    assertEquals(service.model(op.output).members.size, 0)
  }

  test("one file per shape, plus the client") {
    assertEquals(
      files.keySet.map(_.stripPrefix("gen/weather/")),
      Set(
        "Busy",
        "Day",
        "Days",
        "Detail",
        "GetForecastInput",
        "GetForecastOutput",
        "Kind",
        "Units",
        "WeatherClient"
      )
        .map(_ + ".scala")
    )
  }

  test("required and optional members; an @input structure's defaults are left to the service") {
    val s = src("GetForecastInput")
    assert(s.contains("city: java.lang.String,"), s)
    assert(s.contains("size: scala.Option[scala.Int] = scala.None"), s)
    // @input members are client-optional in Smithy: a default the caller didn't set isn't sent.
    assert(s.contains("units: scala.Option[Units] = scala.None"), s)
    assert(s.contains("detail: scala.Option[Detail] = scala.None"), s)
  }

  test("defaults outside @input structures become Scala default values, for every kind of shape") {
    val m = Model
      .assembler()
      .discoverModels()
      .addUnparsedModel(
        "d.smithy",
        """$version: "2"
          |namespace x
          |use smithy.protocols#rpcv2Json
          |@rpcv2Json
          |service S { operations: [Op] }
          |operation Op { output: Out }
          |structure Out {
          |  n: Integer = 10
          |  t: Timestamp = 1
          |  b: Blob = "YWJj"
          |  d: Document = "hi"
          |  e: Document = {}
          |}
          |""".stripMargin
      )
      .assemble()
      .unwrap()
    val out = ScalaClientGenerator.generate(m, ShapeId.from("x#S"), "x")("x/Out.scala")
    assert(out.contains("n: scala.Int = 10"), out)
    assert(out.contains("t: java.time.Instant = java.time.Instant.ofEpochSecond(1L, 0L)"), out)
    assert(out.contains("b: rt.Blob = rt.Blob(java.util.Base64.getDecoder.decode(\"YWJj\"))"), out)
    assert(out.contains("d: rt.Document = rt.Document.DString(\"hi\")"), out)
    assert(
      out.contains("e: rt.Document = rt.Document.DObject(scala.collection.immutable.Map())"),
      out
    )
  }

  test("@required with @default: the default wins, so a response that leaves the member out gets the model's value") {
    val m = Model
      .assembler()
      .discoverModels()
      .addUnparsedModel(
        "r.smithy",
        """$version: "2"
          |namespace x
          |use smithy.protocols#rpcv2Json
          |@rpcv2Json
          |service S { operations: [Op] }
          |operation Op {
          |  input := {
          |    @required
          |    n: Integer = 10
          |    @required
          |    s: String
          |  }
          |  output := {
          |    @required
          |    n: Integer = 10
          |    @required
          |    b: Boolean = true
          |    @required
          |    @clientOptional
          |    c: String = "hi"
          |  }
          |}
          |""".stripMargin
      )
      .assemble()
      .unwrap()
    val gen = ScalaClientGenerator.generate(m, ShapeId.from("x#S"), "x")
    val out = gen("x/OpOutput.scala")
    assert(out.contains("n: scala.Int = 10"), out)
    assert(out.contains("b: scala.Boolean = true"), out)
    // @clientOptional still wins over both: the member is an Option.
    assert(out.contains("c: scala.Option[java.lang.String] = scala.None"), out)
    val in = gen("x/OpInput.scala")
    // In an @input structure a @required member is never client-optional, so its default is kept too.
    assert(in.contains("n: scala.Int = 10"), in)
    assert(in.contains("s: java.lang.String\n"), in)
  }

  test("names that clash with Scala keywords or case class members are escaped") {
    assert(src("GetForecastOutput").contains("`type`: Kind"))
    assert(src("Day").contains("copy_ : scala.Option[java.lang.String]"))
  }

  test("runtime traits are carried in the schema") {
    // rpcv2Json's @protocolDefinition doesn't list timestampFormat: it always uses epoch seconds.
    assert(!src("Day").contains("timestampFormat"), src("Day"))
    assert(src("Days").contains("rt.Traits(\"smithy.api#sparse\" -> \"\")"))
    assert(src("Busy").contains("\"smithy.api#retryable\" -> \"throttling\""))
  }

  test("sparse lists hold options; unions get Unit cases and an unknown case") {
    assert(src("Days").contains("type Days = scala.collection.immutable.List[scala.Option[Day]]"))
    val k = src("Kind")
    assert(k.contains("  case Sunny\n"), k)
    assert(k.contains("  case Rain(value: scala.Int)"), k)
    assert(k.contains("case UnknownMember(name: java.lang.String)"), k)
  }

  test("structures and errors can be compared under strictEquality") {
    for (name <- List("Day", "GetForecastInput", "Busy"))
      assert(src(name).contains(" derives CanEqual"), src(name))
  }

  test("errors extend ServiceException and say whether they're retryable") {
    val b = src("Busy")
    assert(
      b.contains("extends rt.ServiceException(rt.ShapeId(\"example.weather\", \"Busy\"), message.orNull, \"server\")"),
      b
    )
    assert(b.contains("override def smithyThrottling: scala.Boolean = true"), b)
  }

  test("the client: protocol, Unit input, paginator") {
    val c = src("WeatherClient")
    assert(c.contains("rt.ProtocolInfo.RpcV2Json"), c)
    assert(c.contains("def ping(): scala.Unit"), c)
    assert(c.contains("def getForecastPaginator(input: GetForecastInput)"), c)
    assert(c.contains("in.copy(token = scala.Some(t))"), c)
  }

  test("codecs are derived, not generated") {
    assert(src("GetForecastInput").contains("given codec: rt.SchemaCodec[GetForecastInput] = smithy.scala.hearth.HearthCodec.derived[GetForecastInput](schema)"))
    assert(
      src("Kind").contains(
        "given codec: rt.SchemaCodec[Kind] = smithy.scala.hearth.HearthCodec.derived[Kind](schema)"
      )
    )
    assert(src("Units").contains("lazy val knownValues: scala.collection.immutable.List[Units] = smithy.scala.hearth.HearthCodec.enumValues[Units]"))
    assert(src("Detail").contains("rt.ShapeCodec.intEnum(fromValue, _.value)"))
    assert(!src("Days").contains("def write"))
    assert(src("WeatherClient").contains("rt.TypeRegistry.of[Busy *: EmptyTuple]"))
  }

  test("derivation = mirror: the given codecs and enum values call the runtime's Mirror derivation instead") {
    val mirror = ScalaClientGenerator.generate(
      model,
      ShapeId.from("example.weather#Weather"),
      "gen.weather",
      Derivation.Mirror
    )
    def file(n: String) = mirror(s"gen/weather/$n.scala")
    assert(file("GetForecastInput").contains("= rt.ShapeCodec.struct[GetForecastInput](schema)"))
    assert(file("Kind").contains("= rt.ShapeCodec.union[Kind](schema)"))
    assert(file("Units").contains("= rt.ShapeCodec.enumValues[Units]"))
    assert(!file("GetForecastInput").contains("HearthCodec"))
  }

  private lazy val opaqueFiles: Map[String, String] = {
    val tokens =
      """$version: "2"
        |namespace example.tokens
        |
        |use smithy.protocols#rpcv2Json
        |
        |@rpcv2Json
        |service Tokens {
        |    version: "1"
        |    operations: [OpaqueToOpaque, OpaqueToPlain, PlainToOpaque, SameToken]
        |}
        |
        |string InToken
        |string OutToken
        |timestamp CreatedAt
        |
        |@readonly
        |@paginated(inputToken: "token", outputToken: "next")
        |operation OpaqueToOpaque {
        |    input := { token: InToken }
        |    output := { next: OutToken, createdAt: CreatedAt }
        |}
        |
        |@readonly
        |@paginated(inputToken: "token", outputToken: "next")
        |operation OpaqueToPlain {
        |    input := { token: String }
        |    output := { next: OutToken }
        |}
        |
        |@readonly
        |@paginated(inputToken: "token", outputToken: "next")
        |operation PlainToOpaque {
        |    input := { token: InToken }
        |    output := { next: String }
        |}
        |
        |@readonly
        |@paginated(inputToken: "token", outputToken: "next")
        |operation SameToken {
        |    input := { token: InToken }
        |    output := { next: InToken }
        |}
        |""".stripMargin
    val tokensModel =
      Model
        .assembler()
        .discoverModels()
        .addUnparsedModel("tokens.smithy", tokens)
        .assemble()
        .unwrap()
    ScalaClientGenerator.generate(
      tokensModel,
      ShapeId.from("example.tokens#Tokens"),
      "gen.tokens",
      opaqueTypes = true
    )
  }

  test("opaque types: only what the bound doesn't already give") {
    val token = opaqueFiles("gen/tokens/InToken.scala")
    assert(token.contains("opaque type InToken <: java.lang.String = java.lang.String"), token)
    assert(token.contains("inline def apply(value: java.lang.String): InToken = value"), token)
    assert(!token.contains("def value"), token)
    assert(!token.contains("CanEqual"), token)
    // Instant has no CanEqual to inherit.
    val createdAt = opaqueFiles("gen/tokens/CreatedAt.scala")
    assert(createdAt.contains("given scala.CanEqual[CreatedAt, CreatedAt]"), createdAt)
  }

  test("opaque types: a paginator wraps the output token only in another opaque type") {
    val client                               = opaqueFiles("gen/tokens/TokensClient.scala")
    def nextToken(operation: String): String = {
      val call = client.linesIterator.find(_.contains(s"in => $operation(in)")).get
      call.split("out => ")(1).split(", \\(in, t\\)")(0)
    }
    assertEquals(nextToken("opaqueToOpaque"), "out.next.map(t => InToken(t))")
    assertEquals(nextToken("opaqueToPlain"), "out.next")
    assertEquals(nextToken("plainToOpaque"), "out.next.map(t => InToken(t))")
    assertEquals(nextToken("sameToken"), "out.next")
  }

  test("services without a supported protocol are rejected with the reason") {
    val restXml = Model
      .assembler()
      .discoverModels()
      .addUnparsedModel(
        "r.smithy",
        "$version: \"2\"\nnamespace x\nuse aws.protocols#restXml\n@restXml\nservice S {}\n"
      )
      .assemble()
      .unwrap()
    val e = intercept[UnsupportedOperationException](
      ScalaClientGenerator.generate(restXml, ShapeId.from("x#S"), "x")
    )
    assert(e.getMessage.contains("aws.protocols#restXml"), e.getMessage)
  }

  test("runs as a smithy-build plugin") {
    val out    = Files.createTempDirectory("scala-client-codegen")
    val config = SmithyBuildConfig
      .builder()
      .version("1.0")
      .outputDirectory(out.toString)
      .plugins(
        Map[String, software.amazon.smithy.model.node.ObjectNode](
          "scala-client-codegen" -> Node
            .objectNode()
            .withMember("service", "example.weather#Weather")
            .withMember("package", "gen.weather")
        ).asJava
      )
      .build()
    val result  = new SmithyBuild().config(config).model(model).build()
    val written = result.allArtifacts().iterator().asScala.map(_.getFileName.toString).toSet
    assert(written.contains("WeatherClient.scala"), written)
  }

  test("both plugins are registered with ServiceLoader; the server one is a stub") {
    val names = java.util.ServiceLoader
      .load(classOf[software.amazon.smithy.build.SmithyBuildPlugin], getClass.getClassLoader)
      .iterator()
      .asScala
      .map(_.getName)
      .toSet
    assert(Set("scala-client-codegen", "scala-server-codegen").subsetOf(names), names)
    val config = SmithyBuildConfig
      .builder()
      .version("1.0")
      .outputDirectory(Files.createTempDirectory("scala-server-codegen").toString)
      .plugins(
        Map[String, software.amazon.smithy.model.node.ObjectNode](
          "scala-server-codegen" -> Node.objectNode()
        ).asJava
      )
      .build()
    val e = intercept[Throwable](new SmithyBuild().config(config).model(model).build())
    assert(e.getMessage.contains("server generation is not implemented yet"), e.getMessage)
  }

  test("kept traits follow the protocol's @protocolDefinition: awsJson keeps timestampFormat, drops jsonName and xmlName") {
    val awsIdl =
      """$version: "2"
        |namespace example.q
        |
        |use aws.protocols#awsJson1_0
        |
        |@awsJson1_0
        |service Q {
        |    version: "2026-11-27"
        |    operations: [Send]
        |}
        |
        |operation Send {
        |    input := {
        |        @required
        |        @jsonName("queue_url")
        |        @xmlName("Url")
        |        QueueUrl: String
        |        @timestampFormat("date-time")
        |        At: Timestamp
        |    }
        |    errors: [Gone]
        |}
        |
        |@error("client")
        |@httpError(404)
        |structure Gone {
        |    message: String
        |}
        |""".stripMargin
    val awsModel =
      Model.assembler().discoverModels().addUnparsedModel("q.smithy", awsIdl).assemble().unwrap()
    val out   = ScalaClientGenerator.generate(awsModel, ShapeId.from("example.q#Q"), "gen.q")
    val input = out("gen/q/SendInput.scala")
    assert(
      input.contains("rt.MemberDef(\"QueueUrl\", () => rt.Prelude.String, rt.Traits(\"smithy.api#required\" -> \"\"))"),
      input
    )
    assert(input.contains("rt.Traits(\"smithy.api#timestampFormat\" -> \"date-time\")"), input)
    assert(!input.contains("jsonName") && !input.contains("xmlName"), input)
    // httpError isn't in awsJson's list; error is a core trait.
    val gone = out("gen/q/Gone.scala")
    assert(gone.contains("\"smithy.api#error\" -> \"client\"") && !gone.contains("httpError"), gone)
  }

  test("IDL 2.1: inline collections become plain List / Map types; member indexes load as @idx") {
    val idl21 =
      """$version: "2.1"
        |namespace example.notes
        |
        |use smithy.protocols#rpcv2Json
        |
        |@rpcv2Json
        |service Notes {
        |    version: "2026-11-27"
        |    operations: [AddNote]
        |}
        |
        |operation AddNote {
        |    input := {
        |        @required
        |        1. title: String
        |        2. tags: [String]
        |        3. scores: {String: Integer}
        |    }
        |    output := { 1. id: String }
        |}
        |""".stripMargin
    val m =
      Model.assembler().discoverModels().addUnparsedModel("notes.smithy", idl21).assemble().unwrap()
    val out = ScalaClientGenerator.generate(m, ShapeId.from("example.notes#Notes"), "gen.notes")
    // The assembler's synthetic shapes get no file of their own.
    assertEquals(
      out.keySet.map(_.stripPrefix("gen/notes/")),
      Set("AddNoteInput.scala", "AddNoteOutput.scala", "NotesClient.scala")
    )
    val input = out("gen/notes/AddNoteInput.scala")
    assert(
      input.contains(
        "tags: scala.Option[scala.collection.immutable.List[java.lang.String]] = scala.None"
      ),
      input
    )
    assert(
      input.contains("scores: scala.Option[scala.collection.immutable.Map[java.lang.String, scala.Int]] = scala.None"),
      input
    )
    // Their schema is inline, keeping the synthetic shape id.
    assert(
      input.contains(
        "rt.ShapeId(\"example.notes\", \"_SyntheticListOf__String\"), rt.ShapeType.List"
      ),
      input
    )
    // `1. title` is @smithy.protocols#idx(1) in the model.
    val title = m.expectShape(ShapeId.from("example.notes#AddNoteInput$title"))
    assertEquals(
      title
        .findTrait(ShapeId.from("smithy.protocols#idx"))
        .map(_.toNode.expectNumberNode.getValue.intValue)
        .orElse(-1),
      1
    )
  }

}
