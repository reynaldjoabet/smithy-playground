package smithy.scala.runtime
package http

import java.security.cert.CertificateException

import scala.annotation.tailrec

import javax.net.ssl.SSLPeerUnverifiedException

/**
  * A network failure: nothing came back, so the request may be retried.
  */
final class TransportException(message: String, cause: Throwable)
    extends RuntimeException(message, cause) {

  /**
    * True when the server's certificate was refused: not trusted, expired, or for another host. The
    * next attempt would get the same certificate. Other handshake failures, such as a connection
    * closed halfway, can go away by themselves.
    */
  def isCertificateFailure: Boolean =
    TransportException.causesOf(this).exists {
      case _: (CertificateException | SSLPeerUnverifiedException) => true
      case _                                                      => false
    }

}

object TransportException {

  // A chain of causes can refer back to itself.
  private val LongestCauseChain = 20

  private def causesOf(failure: Throwable): List[Throwable] = {
    @tailrec
    def loop(current: Option[Throwable], found: List[Throwable]): List[Throwable] =
      current match {
        case Some(throwable) if found.size < LongestCauseChain =>
          loop(Option(throwable.getCause), throwable :: found)
        case _ => found
      }
    loop(Option(failure.getCause), Nil)
  }

}
