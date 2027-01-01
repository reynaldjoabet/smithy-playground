package smithy.scala.runtime
package auth

import tools.jackson.core.JsonToken
import tools.jackson.databind.json.JsonMapper

// ---------------------------------------------------------------------------------------------
// JSON: the credential documents are flat objects (SSO nests one level), so a token loop is enough.
// ---------------------------------------------------------------------------------------------

private[auth] object CredentialJson {

  private val mapper                           = JsonMapper.builder().build()
  private given CanEqual[JsonToken, JsonToken] = CanEqual.derived

  /**
    * The top-level scalar fields of an object, as text; nested values are skipped.
    */
  def flat(bytes: Array[Byte]): Map[String, String] = {
    val p = mapper.createParser(bytes)
    try {
      if (p.nextToken() != JsonToken.START_OBJECT)
        throw new CredentialsException("expected a JSON object")
      val out = Map.newBuilder[String, String]
      while (p.nextToken() == JsonToken.PROPERTY_NAME) {
        val name = p.currentName()
        p.nextToken() match {
          case JsonToken.START_OBJECT | JsonToken.START_ARRAY => p.skipChildren(): Unit
          case JsonToken.VALUE_NULL                           => ()
          case _                                              => out += name -> p.getString
        }
      }
      out.result()
    } catch {
      case e: tools.jackson.core.JacksonException =>
        throw new CredentialsException(s"invalid credentials JSON: ${e.getOriginalMessage}", e)
    } finally p.close()
  }

  /**
    * One nested object, re-serialized, for [[flat]].
    */
  def field(bytes: Array[Byte], name: String): Array[Byte] = {
    val tree =
      try mapper.readTree(bytes)
      catch {
        case e: tools.jackson.core.JacksonException =>
          throw new CredentialsException(s"invalid JSON: ${e.getOriginalMessage}", e)
      }
    Option(tree.get(name))
      .filter(_.isObject)
      .map(mapper.writeValueAsBytes)
      .getOrElse(
        throw new CredentialsException(s"the response has no $name object")
      )
  }

}
