package smithy.scala.runtime
package auth

import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets.UTF_8
import java.security.MessageDigest
import java.time.format.DateTimeFormatter
import java.time.Instant
import java.time.ZoneOffset
import java.util.regex.Pattern
import java.util.HexFormat
import java.util.Locale

import smithy.scala.runtime.http.*
import javax.crypto.spec.SecretKeySpec
import javax.crypto.Mac

/**
  * AWS Signature Version 4 for a request body held in memory. It signs `host`, every header the
  * request carries, and `x-amz-date` (plus `x-amz-security-token` for session credentials).
  */
object SigV4 {

  private val AmzDate   = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
  private val ShortDate = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC)
  private val Hex       = HexFormat.of()
  private val Spaces    = Pattern.compile("\\s+")

  // Headers that proxies or the HTTP client may change, so they're never signed.
  private val unsigned = Set(
    "authorization",
    "user-agent",
    "x-amzn-trace-id",
    "expect",
    "transfer-encoding",
    "connection"
  )

  def sign(
      request: HttpRequest,
      credentials: Credentials,
      region: String,
      service: String,
      now: Instant
  ): HttpRequest = sign(request, credentials, region, service, now, SigningKeyCache.shared)

  private[auth] def sign(
      request: HttpRequest,
      credentials: Credentials,
      region: String,
      service: String,
      now: Instant,
      keys: SigningKeyCache
  ): HttpRequest = {
    val amzDate = AmzDate.format(now)
    val date    = ShortDate.format(now)
    // One digest and one MAC for the whole signature: looking them up is the costly part.
    val digest = MessageDigest.getInstance("SHA-256")
    val mac    = Mac.getInstance("HmacSHA256")

    val withDate = request.withHeader("X-Amz-Date", amzDate)
    val toSign   =
      credentials.sessionToken.fold(withDate)(t => withDate.withHeader("X-Amz-Security-Token", t))

    val headers = (("host" -> hostHeader(request.uri)) +: toSign.headers.entries
      .map(h => h.name.toLowerCase(Locale.ROOT) -> collapseSpaces(h.value.trim))
      .filterNot((k, _) => k == "host" || unsigned.contains(k)))
      .groupMap(_._1)(_._2)
      .toVector
      .sortBy(_._1)
    val signedHeaders    = headers.map(_._1).mkString(";")
    val canonicalHeaders = headers.map((k, vs) => s"$k:${vs.mkString(",")}\n").mkString

    val canonicalRequest = new java.lang.StringBuilder(canonicalHeaders.length + 256)
      .append(request.method)
      .append('\n')
      .append(canonicalPath(request.uri))
      .append('\n')
      .append(canonicalQuery(request.uri))
      .append('\n')
      .append(canonicalHeaders)
      .append('\n')
      .append(signedHeaders)
      .append('\n')
      .append(Hex.formatHex(digest.digest(request.body)))
      .toString

    val scope        = s"$date/$region/$service/aws4_request"
    val stringToSign =
      s"AWS4-HMAC-SHA256\n$amzDate\n$scope\n${Hex.formatHex(digest.digest(canonicalRequest.getBytes(UTF_8)))}"

    // The key changes once a day per (secret, region, service), so it's derived once and kept.
    val cacheKey = SigningKeyCache.Key(credentials.secretAccessKey, region, service)
    val key      = keys.get(cacheKey, now).getOrElse {
      val derived = signingKey(mac, credentials.secretAccessKey, date, region, service)
      keys.put(cacheKey, derived, now)
      derived
    }
    val signature = Hex.formatHex(hmac(mac, key, stringToSign))

    toSign.withHeader(
      "Authorization",
      s"AWS4-HMAC-SHA256 Credential=${credentials.accessKeyId}/$scope, SignedHeaders=$signedHeaders, Signature=$signature"
    )
  }

  /**
    * The Host header the HTTP client will send: the port only when it isn't the scheme's default.
    */
  private def hostHeader(uri: URI): String = {
    val port        = uri.getPort
    val defaultPort = if (uri.getScheme.equalsIgnoreCase("https")) 443 else 80
    if (port == -1 || port == defaultPort) uri.getHost else s"${uri.getHost}:$port"
  }

  // Services other than S3 encode the (already encoded) path a second time.
  private def canonicalPath(uri: URI): String = {
    val raw = Option(uri.getRawPath).filter(_.nonEmpty).getOrElse("/")
    raw.split("/", -1).map(encode).mkString("/")
  }

  private def canonicalQuery(uri: URI): String =
    Option(uri.getRawQuery).filter(_.nonEmpty).fold("") { q =>
      q.split("&")
        .toVector
        .map { p =>
          val i      = p.indexOf('=')
          val (k, v) = if (i < 0) (p, "") else (p.substring(0, i), p.substring(i + 1))
          encode(URLDecoder.decode(k, UTF_8)) -> encode(URLDecoder.decode(v, UTF_8))
        }
        .sorted
        .map((k, v) => s"$k=$v")
        .mkString("&")
    }

  /**
    * RFC 3986 encoding: everything except unreserved characters.
    */
  private def encode(s: String): String =
    URLEncoder.encode(s, UTF_8).replace("+", "%20").replace("*", "%2A").replace("%7E", "~")

  /**
    * The SigV4 key derivation: four HMACs, from the secret down to the `aws4_request` scope.
    */
  private def signingKey(
      mac: Mac,
      secretAccessKey: String,
      date: String,
      region: String,
      service: String
  ): Array[Byte] = {
    val kDate    = hmac(mac, ("AWS4" + secretAccessKey).getBytes(UTF_8), date)
    val kRegion  = hmac(mac, kDate, region)
    val kService = hmac(mac, kRegion, service)
    hmac(mac, kService, "aws4_request")
  }

  /**
    * `mac` re-keyed with `key`: `init` resets it, so one instance serves every step.
    */
  private def hmac(mac: Mac, key: Array[Byte], data: String): Array[Byte] = {
    mac.init(new SecretKeySpec(key, "HmacSHA256"))
    mac.doFinal(data.getBytes(UTF_8))
  }

  /**
    * Runs of whitespace become one space, as SigV4's canonical headers require. Most values have
    * none, so they skip the regular expression.
    */
  private def collapseSpaces(value: String): String = {
    var i     = 0
    var plain = true
    while (plain && i < value.length) {
      val c = value.charAt(i)
      if (
        Character.isWhitespace(c) && (c != ' ' || (i + 1 < value.length && Character.isWhitespace(
          value.charAt(i + 1)
        )))
      )
        plain = false
      i += 1
    }
    if (plain) value else Spaces.matcher(value).replaceAll(" ")
  }

}
