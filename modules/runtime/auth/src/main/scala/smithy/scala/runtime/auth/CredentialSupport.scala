package smithy.scala.runtime
package auth

import java.io.IOException
import java.net.URLEncoder
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files
import java.nio.file.Path
import java.time.format.DateTimeParseException
import java.time.Instant

import smithy.scala.runtime.http.*

private[auth] object CredentialSupport {

  /**
    * The `AccessKeyId`, `SecretAccessKey`, token and `Expiration` fields container, IMDS and
    * processes return.
    */
  def fromJson(
      f: Map[String, String],
      source: String,
      token: String = "Token"
  ): Credentials =
    Credentials(
      f.getOrElse(
        "AccessKeyId",
        throw new CredentialsException(s"$source: the response has no AccessKeyId")
      ),
      f.getOrElse(
        "SecretAccessKey",
        throw new CredentialsException(s"$source: the response has no SecretAccessKey")
      ),
      f.get(token),
      f.get("Expiration").map(instant(_, source))
    )

  /**
    * An ISO-8601 time from a credential document.
    */
  def instant(text: String, source: String): Instant =
    try Instant.parse(text)
    catch {
      case e: DateTimeParseException =>
        throw new CredentialsException(s"$source: invalid expiration '$text'", e)
    }

  /**
    * A time in milliseconds since the epoch, as IAM Identity Center sends it.
    */
  def epochMillis(text: String, source: String): Instant =
    try Instant.ofEpochMilli(text.toLong)
    catch {
      case e: NumberFormatException =>
        throw new CredentialsException(s"$source: invalid expiration '$text'", e)
    }

  def sendOrFail(
      transport: HttpTransport,
      request: HttpRequest,
      source: String
  ): HttpResponse =
    try transport.send(request)
    catch {
      case e: TransportException => throw new CredentialsException(s"$source: ${e.getMessage}", e)
    }

  def readFile(path: Path, what: String): String =
    try Files.readString(path)
    catch {
      case e: java.io.IOException =>
        throw new CredentialsException(s"cannot read the $what file $path: $e", e)
    }

  def enc(s: String): String = URLEncoder.encode(s, UTF_8).replace("+", "%20")

}
