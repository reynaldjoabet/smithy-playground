package example

import smithy.scala.runtime.protocols.ProtocolRegistry
import smithy.scala.runtime.ProtocolInfo
import example.weather.WeatherClient

class WeatherClasspathSpec extends munit.FunSuite {
  test("Weather runs with only the RPC v2 protocol module") {
    val service = WeatherClient.service
    assertEquals(ProtocolRegistry.default.resolve(service).id, ProtocolInfo.RpcV2Json.traitId)
    val _ = intercept[UnsupportedOperationException] {
      ProtocolRegistry.default.resolve(service.copy(protocol = ProtocolInfo.AwsJson1_0))
    }
  }
}
