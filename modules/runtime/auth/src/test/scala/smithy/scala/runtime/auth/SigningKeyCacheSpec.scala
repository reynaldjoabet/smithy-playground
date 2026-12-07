package smithy.scala.runtime
package auth

import java.net.URI
import java.time.Instant

import smithy.scala.runtime.http.*

class SigningKeyCacheSpec extends munit.FunSuite {

  private val key   = SigningKeyCache.Key("secret", "us-east-1", "service")
  private val noon  = Instant.parse("2015-08-30T12:00:00Z")
  private val bytes = Array[Byte](1, 2, 3)

  test("a key is kept for the rest of its UTC day, and not after") {
    val cache = new SigningKeyCache(10)
    assertEquals(cache.get(key, noon).map(_.toList), None)
    cache.put(key, bytes, noon)
    assertEquals(
      cache.get(key, Instant.parse("2015-08-30T00:00:00Z")).map(_.toList),
      Some(List[Byte](1, 2, 3))
    )
    assertEquals(
      cache.get(key, Instant.parse("2015-08-30T23:59:59Z")).map(_.toList),
      Some(List[Byte](1, 2, 3))
    )
    assertEquals(cache.get(key, Instant.parse("2015-08-31T00:00:00Z")), None)
    assertEquals(cache.get(key, Instant.parse("2015-08-29T23:59:59Z")), None)
  }

  test("the secret, the region and the service are each part of the key") {
    val cache = new SigningKeyCache(10)
    cache.put(key, bytes, noon)
    assertEquals(cache.get(key.copy(secretAccessKey = "other"), noon), None)
    assertEquals(cache.get(key.copy(region = "eu-west-1"), noon), None)
    assertEquals(cache.get(key.copy(service = "s3"), noon), None)
  }

  test("callers get copies, so changing one doesn't change the cached key") {
    val cache  = new SigningKeyCache(10)
    val handed = bytes.clone()
    cache.put(key, handed, noon)
    handed(0) = 9
    cache.get(key, noon).get(1) = 9
    assertEquals(cache.get(key, noon).map(_.toList), Some(List[Byte](1, 2, 3)))
  }

  test("past maxSize the oldest entry goes first") {
    val cache = new SigningKeyCache(2)
    val keys  = List("a", "b", "c").map(s => key.copy(service = s))
    keys.foreach(cache.put(_, bytes, noon))
    assertEquals(cache.size, 2)
    assertEquals(keys.map(cache.get(_, noon).isDefined), List(false, true, true))
  }

  test("the secret never shows in the key's toString") {
    assert(!key.toString.contains("secret,"), key.toString)
  }

  // get-vanilla from the AWS SigV4 test suite, signed on the day after a key for the same
  // (secret, region, service) was cached: the old key must not be reused.
  test("a key cached the day before isn't used to sign today") {
    val cache = new SigningKeyCache(10)
    val creds = Credentials("AKIDEXAMPLE", "wJalrXUtnFEMI/K7MDENG+bPxRfiCYEXAMPLEKEY")
    val req   = HttpRequest(
      "GET",
      URI.create("https://example.amazonaws.com/"),
      Headers.empty,
      Array.emptyByteArray
    )
    def sign(at: String) =
      SigV4
        .sign(req, creds, "us-east-1", "service", Instant.parse(at), cache)
        .headers
        .get("Authorization")
        .get

    sign("2015-08-29T12:36:00Z"): Unit // fills the cache for the 29th
    val today = sign("2015-08-30T12:36:00Z")
    assert(
      today.endsWith("Signature=5fa00fa31553b73ebf1942676e86291e8372ff2a2260956d9b8aae1d763fbf31"),
      today
    )
    assertEquals(sign("2015-08-30T12:36:00Z"), today) // and from the cache, the same
    assertEquals(cache.size, 1)
  }

}
