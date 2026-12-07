package smithy.scala.bench

import java.net.InetSocketAddress
import java.net.URI
import java.nio.charset.StandardCharsets.UTF_8
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

import org.openjdk.jmh.annotations.*
import smithy.scala.runtime.*
import smithy.scala.runtime.auth.*
import smithy.scala.runtime.codecs.*
import smithy.scala.runtime.http.*
import com.sun.net.httpserver.HttpServer
import example.dynamodb.DynamoDBClient
import example.dynamodb.PutItemInput
import example.weather.GetForecastInput
import example.weather.GetForecastOutput
import example.weather.WeatherClient

/**
  * One whole client call through java.net.http, against a local server that answers at once:
  *   - `rpcv2Json`: Weather `GetForecast`, a small request and a small nested response.
  *   - `awsJson1_0`: DynamoDB `PutItem` with the 50-attribute item, signed with SigV4.
  *
  * It measures the full path: serialization, signing, the HTTP round trip on loopback, and
  * deserialization. The server is the JDK's `HttpServer` on 16 threads.
  */
@State(Scope.Benchmark)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.MICROSECONDS)
class TransportBench {

  @Param(Array("rpcv2Json", "awsJson1_0"))
  var protocol: String = scala.compiletime.uninitialized

  private var server: HttpServer              = scala.compiletime.uninitialized
  private val serverThreads                   = Executors.newFixedThreadPool(16)
  private var weather: WeatherClient          = scala.compiletime.uninitialized
  private var dynamodb: DynamoDBClient        = scala.compiletime.uninitialized
  private val forecastInput: GetForecastInput = GetForecastInput("Oslo")

  private val putItemInput: PutItemInput =
    PutItemInput(tableName = "orders", item = Payloads.put.item)

  @Setup
  def setup(): Unit = {
    val forecast = new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = false))
      .serialize(w =>
        GetForecastOutput.codec.write(w, GetForecastOutput.codec.schema, Payloads.forecast)
      )
    val empty = "{}".getBytes(UTF_8)

    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 128)
    server.setExecutor(serverThreads)
    server.createContext(
      "/",
      exchange => {
        exchange.getRequestBody.readAllBytes(): Unit
        val (body, contentType) =
          if (exchange.getRequestURI.getPath.startsWith("/service/"))
            (forecast, "application/json")
          else (empty, "application/x-amz-json-1.0")
        exchange.getResponseHeaders.add("Content-Type", contentType)
        exchange.sendResponseHeaders(200, body.length.toLong)
        exchange.getResponseBody.write(body)
        exchange.close()
      }
    )
    server.start()

    val config = ClientConfig(
      region = "us-east-1",
      endpoint = Some(URI.create(s"http://127.0.0.1:${server.getAddress.getPort}")),
      credentials = CredentialsProvider.static(Credentials("AKIDEXAMPLE", "secret")),
      transport = JavaHttpTransport()
    )
    weather = WeatherClient(config)
    dynamodb = DynamoDBClient(config)
  }

  @TearDown
  def tearDown(): Unit = {
    server.stop(0)
    serverThreads.shutdownNow(): Unit
  }

  private def call(): Any = protocol match {
    case "rpcv2Json" => weather.getForecast(forecastInput)
    case _           => dynamodb.putItem(putItemInput)
  }

  /**
    * One caller: the latency of a call.
    */
  @Benchmark
  def oneThread(): Any = call()

  /**
    * Eight callers sharing one client: how the connection pool holds up under concurrency.
    */
  @Benchmark
  @Threads(8)
  def eightThreads(): Any = call()

}
