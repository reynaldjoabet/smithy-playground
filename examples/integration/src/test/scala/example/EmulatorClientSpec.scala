package example

import java.time.Instant

import smithy.scala.runtime.*
import smithy.scala.runtime.auth.*
import smithy.scala.runtime.http.*
import example.sqs.ListQueuesRequest
import example.sqs.SQSClient

/**
  * What every client does, whatever the service: signing, the clock and certificates.
  */
class EmulatorClientSpec extends EmulatorSuite {

  private def listQueues(config: ClientConfig): Unit = {
    val _ = SQSClient(config).listQueues(ListQueuesRequest())
  }

  emulatorTest("a clock 20 minutes slow is corrected") {
    val attemptCounter = new AttemptCounter
    listQueues(
      emulatorConfig.copy(
        clock = () => Instant.now().minusSeconds(20 * 60),
        interceptors = List(attemptCounter)
      )
    )
    assertEquals(attemptCounter.count, 2)
  }

  emulatorTest("a wrong secret key is refused, and not retried") {
    val attemptCounter   = new AttemptCounter
    val wrongCredentials =
      emulatorConfig.credentials.resolve().copy(secretAccessKey = "wrong")
    val exception = intercept[UnknownServiceException](
      listQueues(
        emulatorConfig.copy(
          credentials = CredentialsProvider.static(wrongCredentials),
          interceptors = List(attemptCounter)
        )
      )
    )
    assertEquals(exception.code, "SignatureDoesNotMatch")
    assertEquals(attemptCounter.count, 1)
  }

  emulatorTest("a certificate this JVM doesn't trust is refused, and not retried") {
    val attemptCounter = new AttemptCounter
    val exception      = intercept[TransportException](
      listQueues(
        emulatorConfig.copy(
          transport = JavaHttpTransport(),
          interceptors = List(attemptCounter)
        )
      )
    )
    assert(exception.isCertificateFailure, exception)
    assertEquals(attemptCounter.count, 1)
  }

}
