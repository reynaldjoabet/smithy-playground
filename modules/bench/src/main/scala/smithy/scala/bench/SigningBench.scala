package smithy.scala.bench

import java.net.URI
import java.time.Instant
import java.util.concurrent.TimeUnit

import org.openjdk.jmh.annotations.*
import smithy.scala.runtime.*
import smithy.scala.runtime.auth.*
import smithy.scala.runtime.codecs.*
import smithy.scala.runtime.http.*
import example.dynamodb.PutItemInput

/**
  * The client's per-call work outside the HTTP round trip, step by step, for DynamoDB `PutItem`
  * with the 50-attribute item: serializing the input, signing it with SigV4, and resolving
  * credentials from a profile file.
  */
@State(Scope.Benchmark)
@BenchmarkMode(Array(Mode.AverageTime))
@OutputTimeUnit(TimeUnit.MICROSECONDS)
class SigningBench {

  private val codec = new JsonCodec(JsonSettings(useJsonName = false, useTimestampFormat = true))
  private val input = PutItemInput(tableName = "orders", item = Payloads.put.item)

  private val body =
    codec.serialize(w => PutItemInput.codec.write(w, PutItemInput.codec.schema, input))

  private val request = HttpRequest(
    "POST",
    URI.create("https://dynamodb.us-east-1.amazonaws.com/"),
    Headers(
      "Content-Type" -> "application/x-amz-json-1.0",
      "X-Amz-Target" -> "DynamoDB_20120810.PutItem",
      "User-Agent"   -> "smithy-scala-client/0.1.0"
    ),
    body
  )

  private val credentials = Credentials("AKIDEXAMPLE", "wJalrXUtnFEMI/K7MDENG+bPxRfiCYEXAMPLEKEY")
  private val now         = Instant.parse("2026-12-07T12:00:00Z")

  private var dir: java.nio.file.Path      = scala.compiletime.uninitialized
  private var profile: CredentialsProvider = scala.compiletime.uninitialized

  @Setup
  def setup(): Unit = {
    dir = java.nio.file.Files.createTempDirectory("bench-profile")
    val file = dir.resolve("credentials")
    java.nio.file.Files.writeString(
      file,
      "[default]\naws_access_key_id = AKIDEXAMPLE\naws_secret_access_key = secret\n"
    ): Unit
    profile = CredentialsProvider.profile(env =
      Map(
        "AWS_SHARED_CREDENTIALS_FILE" -> file.toString,
        "AWS_CONFIG_FILE"             -> dir.resolve("config").toString
      )
    )
  }

  @Benchmark
  def serialize(): Array[Byte] =
    codec.serialize(w => PutItemInput.codec.write(w, PutItemInput.codec.schema, input))

  @Benchmark
  def sign(): HttpRequest = SigV4.sign(request, credentials, "us-east-1", "dynamodb", now)

  @Benchmark
  def resolveProfile(): Credentials = profile.resolve()

}
