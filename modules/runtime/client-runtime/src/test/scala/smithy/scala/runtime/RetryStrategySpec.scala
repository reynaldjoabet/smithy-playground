package smithy.scala.runtime

import java.io.EOFException
import java.io.IOException
import java.net.ConnectException
import java.security.cert.CertificateException

import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLPeerUnverifiedException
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

  private def handshakeFailure(cause: Throwable): SSLHandshakeException = {
    val handshakeException = new SSLHandshakeException("handshake failed")
    handshakeException.initCause(cause): Unit
    handshakeException
  }

  test("a refused certificate isn't retried: the next attempt would get the same one") {
    val refusedCertificates = List(
      handshakeFailure(new CertificateException("not trusted")),
      new IOException(handshakeFailure(new CertificateException("not trusted"))),
      new SSLPeerUnverifiedException("wrong host")
    )
    refusedCertificates.foreach { cause =>
      assert(!RetryStrategy().isRetryable(new TransportException("failed", cause)), s"$cause")
    }
  }

  test("other network failures are retried, a handshake cut off halfway included") {
    val passingFailures = List(
      new ConnectException("refused"),
      new IOException("closed"),
      handshakeFailure(new EOFException("closed"))
    )
    passingFailures.foreach { cause =>
      assert(RetryStrategy().isRetryable(new TransportException("failed", cause)), s"$cause")
    }
  }

  test("a chain of causes that refers to itself ends") {
    val first  = new IOException("first")
    val second = new IOException("second", first)
    first.initCause(second): Unit
    assert(RetryStrategy().isRetryable(new TransportException("failed", first)))
  }

}
