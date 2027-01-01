package smithy.scala.runtime

import smithy.scala.runtime.http.*

class RetryStrategySpec extends munit.FunSuite {

  private def failure(status: Int, code: String): ServiceException = {
    val e = new UnknownServiceException(code, "message", status)
    e.attach(ErrorMetadata(code, status, None, Headers.empty))
    e
  }

  test(
    "429 and transient 5xx statuses are retried whatever the error code; other statuses aren't"
  ) {
    val retry = RetryStrategy()
    for (status <- List(429, 500, 502, 503, 504))
      assert(retry.isRetryable(failure(status, "SomethingNew")), s"$status")
    for (status <- List(400, 403, 404, 501))
      assert(!retry.isRetryable(failure(status, "SomethingNew")), s"$status")
  }

  test("a throttling code is retried whatever the status") {
    assert(RetryStrategy().isRetryable(failure(400, "ThrottlingException")))
  }

}
