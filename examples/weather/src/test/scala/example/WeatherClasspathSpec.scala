package example

import smithy.scala.runtime.protocols.ProtocolRegistry
import smithy.scala.runtime.ProtocolInfo
import example.weather.WeatherClient

class WeatherClasspathSpec extends munit.FunSuite {

  test("Weather runs with only the RPC v2 protocol module") {
    val service = WeatherClient.service
    assertEquals(ProtocolRegistry.default.resolve(service).id, ProtocolInfo.RpcV2Json.traitId)
  }

  test("a protocol whose module is missing is refused with the name of the artifact to add") {
    val artifacts = List(
      ProtocolInfo.AwsJson1_0 -> "smithy-scala-protocol-aws-json",
      ProtocolInfo.AwsJson1_1 -> "smithy-scala-protocol-aws-json",
      ProtocolInfo.AwsQuery   -> "smithy-scala-protocol-aws-query",
      ProtocolInfo.RestJson1  -> "smithy-scala-protocol-rest-json"
    )
    artifacts.foreach { (protocol, artifact) =>
      val error = intercept[UnsupportedOperationException] {
        ProtocolRegistry.default.resolve(WeatherClient.service.copy(protocol = protocol))
      }
      assert(error.getMessage.contains(s"add the $artifact dependency"), error.getMessage)
    }
  }

}
