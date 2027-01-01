package example

import java.nio.charset.StandardCharsets.UTF_8
import java.time.format.DateTimeFormatter
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.atomic.AtomicInteger

import smithy.scala.runtime.*
import smithy.scala.runtime.auth.*
import smithy.scala.runtime.http.*
import example.sqs.ListQueuesRequest
import example.sqs.SQSClient

/**
  * A client on a machine whose clock is wrong, against a service that checks the time a request was
  * signed with.
  */
class ClockSkewSpec extends munit.FunSuite {

  private val serviceTime = Instant.parse("2026-11-26T12:00:00Z")
  private val amzDate     = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmssX").withZone(ZoneOffset.UTC)
  private val httpDate    = DateTimeFormatter.RFC_1123_DATE_TIME.withZone(ZoneOffset.UTC)

  /**
    * Refuses a request signed more than 5 minutes from `serviceTime`, or every request.
    */
  private final class TimeCheckingService(
      refusalCode: String,
      refuseAll: Boolean = false,
      dateHeader: Option[String] = Some(httpDate.format(serviceTime))
  ) extends HttpTransport {

    val requestCount = new AtomicInteger

    def send(request: HttpRequest): HttpResponse = {
      requestCount.incrementAndGet(): Unit
      val signedAt = Instant.from(amzDate.parse(request.headers.get("X-Amz-Date").get))
      val tooFar   =
        Duration.between(signedAt, serviceTime).abs.compareTo(Duration.ofMinutes(5)) > 0
      val headers = dateHeader.fold(Headers.empty)(date => Headers("Date" -> date))
      if (refuseAll || tooFar)
        HttpResponse(403, headers, s"""{"__type":"$refusalCode"}""".getBytes(UTF_8))
      else HttpResponse(200, headers, "{}".getBytes(UTF_8))
    }

  }

  private def client(
      service: TimeCheckingService,
      clockError: Duration,
      retry: RetryStrategy = RetryStrategy()
  ): SQSClient =
    SQSClient(
      ClientConfig(
        region = "us-east-1",
        credentials = CredentialsProvider.static(Credentials("AKIDEXAMPLE", "secret")),
        transport = service,
        retry = retry,
        clock = () => serviceTime.plus(clockError),
        sleep = _ => fail("a corrected clock needs no pause")
      )
    )

  for (
    (description, clockError) <- List(
                                   "slow" -> Duration.ofMinutes(-20),
                                   "fast" -> Duration.ofHours(3)
                                 )
  )
    test(s"a $description clock is corrected once, and later calls start with the right time") {
      val service = new TimeCheckingService("RequestTimeTooSkewed")
      val sqs     = client(service, clockError)
      val _       = sqs.listQueues(ListQueuesRequest())
      assertEquals(service.requestCount.get, 2)
      val _ = sqs.listQueues(ListQueuesRequest())
      assertEquals(service.requestCount.get, 3)
    }

  test("a code that can also mean a wrong clock is corrected too") {
    val service = new TimeCheckingService("SignatureDoesNotMatch")
    val _       = client(service, Duration.ofMinutes(-20)).listQueues(ListQueuesRequest())
    assertEquals(service.requestCount.get, 2)
  }

  private def assertRefusedAfter(
      attempts: Int,
      service: TimeCheckingService,
      clockError: Duration,
      retry: RetryStrategy = RetryStrategy()
  ): Unit = {
    val _ = intercept[UnknownServiceException](
      client(service, clockError, retry).listQueues(ListQueuesRequest())
    )
    assertEquals(service.requestCount.get, attempts)
  }

  test("a wrong key with a right clock isn't retried") {
    assertRefusedAfter(
      1,
      new TimeCheckingService("SignatureDoesNotMatch", refuseAll = true),
      Duration.ofMinutes(-3)
    )
  }

  test("a wrong key with a wrong clock is tried once more, not until maxAttempts") {
    assertRefusedAfter(
      2,
      new TimeCheckingService("SignatureDoesNotMatch", refuseAll = true),
      Duration.ofMinutes(-20)
    )
  }

  test("an error that has nothing to do with time isn't retried because of the clock") {
    assertRefusedAfter(
      1,
      new TimeCheckingService("AccessDenied", refuseAll = true),
      Duration.ofMinutes(-20)
    )
  }

  test("without a readable Date header there is nothing to correct with") {
    for (dateHeader <- List(None, Some("yesterday")))
      assertRefusedAfter(
        1,
        new TimeCheckingService("RequestTimeTooSkewed", dateHeader = dateHeader),
        Duration.ofMinutes(-20)
      )
  }

  test("maxAttempts = 1 allows no retry, but the next call has the right time") {
    val service = new TimeCheckingService("RequestTimeTooSkewed")
    val sqs     = client(service, Duration.ofMinutes(-20), RetryStrategy(maxAttempts = 1))
    val _       = intercept[UnknownServiceException](sqs.listQueues(ListQueuesRequest()))
    val _       = sqs.listQueues(ListQueuesRequest())
    assertEquals(service.requestCount.get, 2)
  }

}
