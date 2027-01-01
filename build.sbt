import Dependencies.*

ThisBuild / scalaVersion := "3.9.0"
ThisBuild / version      := "0.1.0-SNAPSHOT"

ThisBuild / scalacOptions := Seq(
  "-encoding",
  "UTF-8",
  "-no-indent",
  "-deprecation",
  "-feature",
  "-unchecked",
  // "-Werror",
  // "-Wunused:all",
  "-Wvalue-discard",
  "-Wnonunit-statement",
  "-language:strictEquality",
  "-Xcheck-macros",
  "-Xmax-inlines:64"
)

Global / onChangedBuildSource := ReloadOnSourceChanges

val smithyVersion = "1.75.1"

val foryVersion = "1.7.8"

// ZIO Blocks schema and its format modules. JSON is built into zio-blocks-schema (zio.blocks.schema.json);
// there is no separate JSON or Protobuf module. Stay on 0.0.x: the "0.017" on Maven Central is a stray,
// mis-numbered release that sorts above 0.0.56, so sbt-updates will suggest it. Don't take it.
val zioBlocksVersion = "0.0.56"

// Kindlings (https://github.com/kubuszok/kindlings): type class derivations built on Hearth. Its Iron and cats
// integrations are on hearth's test classpath.
val kindlingsVersion = "0.4.2"

// The root only aggregates. Compile a single example with e.g. exampleWeather/compile.
lazy val root = rootProject.autoAggregate.settings(
  name           := "smithy-playground",
  publish / skip := true
)

val jacksonVersion = "3.3.0"

/**
  * A library module: `name` is its artifact, and munit is on its test classpath.
  */
def module(id: String, dir: String, artifact: String): Project =
  Project(id, file(dir))
    .settings(name := s"smithy-scala-$artifact", libraryDependencies += munit % Test)

// --------------------------------------------------------------------------------------- runtime

// Schemas, the ShapeWriter/ShapeReader interfaces, shape codecs (Mirror derivation), and the Codec interface every
// format implements. No dependencies beyond the Scala library.
lazy val runtimeCore = module("runtimeCore", "modules/runtime/core", "core")

// HTTP requests and responses, and the transport that sends them (java.net.http).
lazy val runtimeHttp = module("runtimeHttp", "modules/runtime/http", "http")

// Operations, services and errors: what a generated client describes itself with, and what protocols read.
lazy val clientCore = module("clientCore", "modules/runtime/client-core", "client-core")
  .dependsOn(runtimeCore, runtimeHttp)

// --------------------------------------------------------------------------------------- codecs

// Tests that every codec module runs on its own codecs.
lazy val testkit = module("testkit", "modules/testkit", "testkit")
  .dependsOn(runtimeCore)
  .settings(libraryDependencies += munit, publish / skip := true)

lazy val codecJson = module("codecJson", "modules/codecs/json", "codec-json")
  .dependsOn(runtimeCore, testkit % Test)
  .settings(
    libraryDependencies ++= Seq(
      "tools.jackson.core" % "jackson-core"     % jacksonVersion,
      "tools.jackson.core" % "jackson-databind" % jacksonVersion
    )
  )

// For rpcv2Cbor: Jackson's CBOR generator and parser, driven like the JSON ones. Depends on codecJson for TreeCodec,
// since both parse into Jackson's JsonNode.
lazy val codecCbor = module("codecCbor", "modules/codecs/cbor", "codec-cbor")
  .dependsOn(codecJson, testkit % Test)
  .settings(
    libraryDependencies += "tools.jackson.dataformat" % "jackson-dataformat-cbor" % jacksonVersion
  )

lazy val codecXml = module("codecXml", "modules/codecs/xml", "codec-xml").dependsOn(runtimeCore)

lazy val codecFormUrl =
  module("codecFormUrl", "modules/codecs/form-url", "codec-form-url").dependsOn(runtimeCore)

// AvroSchemaCodec: Avro for the shape itself, with an Avro schema made from our Schema. Documents go in as JSON
// text, hence codecJson. Its tests write generated DynamoDB and Weather shapes, and compare sizes with codecZioBlocks.
lazy val codecAvro = module("codecAvro", "modules/codecs/avro", "codec-avro")
  .dependsOn(
    codecJson,
    testkit        % Test,
    codecZioBlocks % Test,
    exampleDynamo  % Test,
    exampleWeather % Test
  )
  .settings(libraryDependencies += "org.apache.avro" % "avro" % "1.12.2")

// The format bridge: shape codecs write a ZIO Blocks DynamicValue, and these modules turn it into bytes.
// Its tests write generated DynamoDB and Weather shapes.
lazy val codecZioBlocks = module("codecZioBlocks", "modules/codecs/zio-blocks", "codec-zio-blocks")
  .dependsOn(
    runtimeCore,
    testkit        % Test,
    exampleDynamo  % Test,
    exampleWeather % Test
  )
  .settings(
    libraryDependencies ++= Seq(
      "dev.zio" %% "zio-blocks-schema"             % zioBlocksVersion,
      "dev.zio" %% "zio-blocks-chunk"              % zioBlocksVersion, // Chunk, in DynamicValueBridge
      "dev.zio" %% "zio-blocks-schema-messagepack" % zioBlocksVersion,
      "dev.zio" %% "zio-blocks-schema-avro"        % zioBlocksVersion,
      "dev.zio" %% "zio-blocks-schema-yaml"        % zioBlocksVersion,
      "dev.zio" %% "zio-blocks-schema-thrift"      % zioBlocksVersion
    )
  )

// ForyJsonCodec: Smithy JSON written and read with Apache Fory's JSON engine (fory-json) instead of Jackson. The JSON
// protocols take it through ClientProtocol.forService's `json` parameter; ProtocolComplianceSpec runs the restJson1
// suite through it as well.
lazy val codecFory = module("codecFory", "modules/codecs/fory", "codec-fory")
  .dependsOn(codecJson)
  .settings(libraryDependencies += "org.apache.fory" % "fory-json" % foryVersion)

// ProtobufCodec (not written yet): Protocol Buffers for the gRPC design in docs/smithy/protobuf.md. Field numbers come
// from each member's smithy.protocols#idx trait; protobuf-java supplies CodedOutputStream / CodedInputStream.
lazy val codecProtobuf = module("codecProtobuf", "modules/codecs/protobuf", "codec-protobuf")
  .dependsOn(runtimeCore)
  .settings(libraryDependencies += "com.google.protobuf" % "protobuf-java" % "4.37.1")

// --------------------------------------------------------------------------------------- auth, protocols, client

// AWS Signature Version 4 and the default credential chain. STS answers in XML, hence codecXml.
lazy val runtimeAuth = module("runtimeAuth", "modules/runtime/auth", "auth")
  .dependsOn(runtimeHttp, codecXml)
  .settings(libraryDependencies += "tools.jackson.core" % "jackson-databind" % jacksonVersion)

// The runtime has no concrete protocol dependency. Each protocol registers a ProtocolProvider.
lazy val protocolApi = module("protocolApi", "modules/runtime/protocol-api", "protocol-api")
  .dependsOn(clientCore)

lazy val protocolCommon = module("protocolCommon", "modules/protocols/common", "protocol-common")
  .dependsOn(protocolApi, codecJson)

lazy val awsJson =
  module("awsJson", "modules/protocols/aws-json", "protocol-aws-json").dependsOn(protocolCommon)

lazy val awsQuery = module("awsQuery", "modules/protocols/aws-query", "protocol-aws-query")
  .dependsOn(protocolCommon, codecXml, codecFormUrl)

lazy val restJson =
  module("restJson", "modules/protocols/rest-json", "protocol-rest-json").dependsOn(protocolCommon)

lazy val rpcV2 =
  module("rpcV2", "modules/protocols/rpc-v2", "protocol-rpc-v2").dependsOn(
    protocolCommon,
    codecCbor
  )

lazy val protocols = module("protocols", "modules/protocols/default", "protocols")
  .dependsOn(awsJson, awsQuery, restJson, rpcV2)

lazy val clientRuntime = module("clientRuntime", "modules/runtime/client-runtime", "client-runtime")
  .dependsOn(protocolApi, runtimeAuth)

// Keep the original client artifact as the distribution with every built-in protocol.
lazy val client =
  module("client", "modules/runtime/client", "client").dependsOn(clientRuntime, protocols)

// The codec derivation generated code uses by default, built on Hearth (https://github.com/kubuszok/hearth).
// The runtime's own Mirror derivation stays available with the generator's --derivation=mirror.
val hearthVersion = "0.4.7"

lazy val hearth = module("hearth", "modules/derivation/hearth", "hearth")
  .dependsOn(runtimeCore, codecJson % Test)
  .settings(
    libraryDependencies ++= Seq(
      "com.kubuszok" %% "hearth" % hearthVersion,
      // Cross Quotes: Expr.quote / Expr.splice keep the Quotes context right inside Hearth's builders.
      compilerPlugin("com.kubuszok" % "hearth-cross-quotes_3" % hearthVersion),
      // Kindlings' integrations are Hearth macro extensions: on the classpath, HearthCodec.derived handles Iron
      // refined types (IsValueType) and cats' NonEmptyList/Chain (IsCollection) with no change to the derivation.
      // KindlingsIntegrationSpec checks it. Test scope: users add the integration they want themselves.
      "com.kubuszok" %% "kindlings-iron-integration" % kindlingsVersion % Test,
      "com.kubuszok" %% "kindlings-cats-integration" % kindlingsVersion % Test
    )
  )

// --------------------------------------------------------------------------------------- model and generator

// This repo's own trait definitions (JSON-RPC, OAuth 2.1, FAPI 2.0) and their validators. On the classpath, a model
// can use the traits and the validators run.
lazy val traits = module("traits", "modules/traits", "traits")
  .settings(
    libraryDependencies ++= Seq(
      "software.amazon.smithy" % "smithy-model" % smithyVersion,
      // FapiSpec's example models use aws.protocols#restJson1.
      "software.amazon.smithy" % "smithy-aws-traits" % smithyVersion % Test
    )
  )

lazy val codegenCore = module("codegenCore", "modules/codegen/core", "codegen-core")
  .dependsOn(runtimeCore, traits)
  .settings(
    libraryDependencies ++= Seq(
      "software.amazon.smithy" % "smithy-model"           % smithyVersion,
      "software.amazon.smithy" % "smithy-aws-traits"      % smithyVersion,
      "software.amazon.smithy" % "smithy-aws-iam-traits"  % smithyVersion,
      "software.amazon.smithy" % "smithy-aws-endpoints"   % smithyVersion,
      "software.amazon.smithy" % "smithy-rules-engine"    % smithyVersion,
      "software.amazon.smithy" % "smithy-waiters"         % smithyVersion,
      "software.amazon.smithy" % "smithy-protocol-traits" % smithyVersion,
      // smithy.test#smokeTests and aws.test#AwsVendorParams, which AWS models use: without them the models
      // load only with unknown traits allowed.
      "software.amazon.smithy" % "smithy-smoke-test-traits"    % smithyVersion,
      "software.amazon.smithy" % "smithy-aws-smoke-test-model" % smithyVersion
    )
  )

lazy val scalaClientGen =
  module("scalaClientGen", "modules/codegen/scala-client", "scala-client-gen").dependsOn(
    codegenCore
  )

lazy val smithyPlugin = module("smithyPlugin", "modules/codegen/smithy-plugin", "smithy-plugin")
  .dependsOn(scalaClientGen)
  .settings(libraryDependencies += "software.amazon.smithy" % "smithy-build" % smithyVersion)

// The command line. ScalaClientGeneratorSpec also runs the generator as a smithy-build plugin.
lazy val codegen = module("codegen", "modules/codegen/cli", "codegen")
  .dependsOn(scalaClientGen, smithyPlugin % Test)

// EventSchemas: a JSON Schema and an Avro schema for a Smithy shape, for event payloads.
lazy val schemaExport = module("schemaExport", "modules/schema-export", "schema-export")
  .dependsOn(codegenCore, codecJson, codecAvro)
  .settings(libraryDependencies += "software.amazon.smithy" % "smithy-jsonschema" % smithyVersion)

// --------------------------------------------------------------------------------------- examples and tests

def exampleProject(id: String, path: String, protocol: Project): Project =
  module(id, "examples/" + path, id)
    .dependsOn(clientRuntime, protocol, hearth)
    .settings(publish / skip := true)

lazy val exampleWeather = exampleProject("exampleWeather", "weather", rpcV2)
lazy val exampleNotes   = exampleProject("exampleNotes", "notes", rpcV2)
lazy val exampleDynamo  = exampleProject("exampleDynamo", "aws/dynamodb", awsJson)
lazy val exampleSqs     = exampleProject("exampleSqs", "aws/sqs", awsJson)
lazy val exampleIam     = exampleProject("exampleIam", "aws/iam", awsQuery)
lazy val exampleKms     = exampleProject("exampleKms", "aws/kms", awsJson)
lazy val exampleElb     = exampleProject("exampleElb", "aws/elbv2", awsQuery)
lazy val exampleCognito = exampleProject("exampleCognito", "aws/cognitoidp", awsJson)
lazy val exampleSecrets = exampleProject("exampleSecrets", "aws/secretsmanager", awsJson)

lazy val emulator = exampleProject("emulator", "emulator", awsJson).dependsOn(
  exampleDynamo,
  exampleSqs,
  exampleCognito,
  exampleSecrets
)

lazy val integration = exampleProject("integration", "integration", protocols)
  .dependsOn(
    emulator,
    exampleWeather,
    exampleNotes,
    exampleIam,
    exampleElb,
    exampleKms,
    codecFory    % Test,
    schemaExport % Test
  )
  .settings(libraryDependencies += "com.networknt" % "json-schema-validator" % "3.0.9" % Test)

// Smithy's own protocol compliance tests (smithy-protocol-tests, smithy-aws-protocol-tests), run against generated
// clients for the test services. scripts/generate-scala-clients.sh generates them; ProtocolComplianceSpec runs every
// request and response test case of the implemented protocols through the runtime's protocols.
val protocolTestModels = Seq(
  "software.amazon.smithy" % "smithy-protocol-tests"       % smithyVersion,
  "software.amazon.smithy" % "smithy-aws-protocol-tests"   % smithyVersion,
  "software.amazon.smithy" % "smithy-protocol-test-traits" % smithyVersion
)

lazy val protocolTests = module("protocolTests", "modules/protocol-tests", "protocol-tests")
  .dependsOn(client, hearth, codegen % Test, codecFory % Test)
  .settings(
    publish / skip       := true,
    libraryDependencies ++= protocolTestModels.map(_ % Test)
  )

// Runs the generator with the protocol test models on its classpath, for scripts/generate-scala-clients.sh. Separate
// from protocolTests so regenerating doesn't first compile specs that refer to the clients being regenerated.
lazy val protocolTestsGen =
  module("protocolTestsGen", "modules/protocol-tests/gen", "protocol-tests-gen")
    .dependsOn(codegen)
    .settings(
      publish / skip       := true,
      libraryDependencies ++= protocolTestModels
    )

// JMH benchmarks for the format codecs: Jackson's JsonCodec against fory-json's ForyJsonCodec and the ZIO Blocks bridge.
// Run with: sbt --client "bench/Jmh/run -i 5 -wi 3 -f 1"
lazy val bench = module("bench", "modules/bench", "bench")
  .dependsOn(emulator, exampleWeather, codecFory, codecAvro, codecZioBlocks)
  .enablePlugins(JmhPlugin)
  .settings(publish / skip := true)

// Launch dotc with only the runtime and derivation on the application classpath.
// In particular, no precompiled example classes are visible to the benchmark.
lazy val compileBench = module("compileBench", "modules/bench/compile", "compile-bench")
  .dependsOn(client, hearth)
  .settings(
    publish / skip               := true,
    libraryDependencies          += "org.scala-lang" %% "scala3-compiler" % scalaVersion.value,
    Compile / run / fork         := true,
    Compile / run / javaOptions ++= Seq("-Xmx4G", "-Xss4m")
  )
