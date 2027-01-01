package smithy.scala.runtime
package auth

import java.net.URI
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Path
import java.time.Instant

import smithy.scala.runtime.codecs.XmlCodec
import smithy.scala.runtime.codecs.XmlNode
import smithy.scala.runtime.http.*

// ---------------------------------------------------------------------------------------------
// STS, over the Query protocol: two operations don't justify a generated client.
// ---------------------------------------------------------------------------------------------

private[auth] object Sts {

  import CredentialSupport.*

  /**
    * Where STS is: `AWS_ENDPOINT_URL_STS`, `AWS_ENDPOINT_URL`, else the regional endpoint.
    */
  final case class Target(region: String, endpoint: URI)

  object Target {

    def apply(env: Map[String, String], profileRegion: Option[String]): Target = {
      val region = env
        .get("AWS_REGION")
        .filter(_.nonEmpty)
        .orElse(env.get("AWS_DEFAULT_REGION").filter(_.nonEmpty))
        .orElse(profileRegion)
        .getOrElse("us-east-1")
      val endpoint = env
        .get("AWS_ENDPOINT_URL_STS")
        .filter(_.nonEmpty)
        .orElse(env.get("AWS_ENDPOINT_URL").filter(_.nonEmpty))
        .getOrElse(s"https://sts.$region.amazonaws.com")
      Target(region, URI.create(endpoint.stripSuffix("/") + "/"))
    }

  }

  def assumeRoleWithWebIdentity(
      tokenFile: Path,
      roleArn: String,
      sessionName: Option[String],
      target: Target,
      transport: HttpTransport,
      clock: () => Instant
  ): Credentials = {
    // Read on every call: Kubernetes rotates the projected token in place.
    val token = readFile(tokenFile, "web identity token").trim
    call(
      "AssumeRoleWithWebIdentity",
      Seq(
        "RoleArn"          -> roleArn,
        "RoleSessionName"  -> sessionName.getOrElse(defaultSessionName(clock)),
        "WebIdentityToken" -> token
      ),
      None,
      target,
      transport,
      clock
    )
  }

  def assumeRole(
      source: Credentials,
      roleArn: String,
      sessionName: Option[String],
      externalId: Option[String],
      target: Target,
      transport: HttpTransport,
      clock: () => Instant
  ): Credentials =
    call(
      "AssumeRole",
      Seq(
        "RoleArn"         -> roleArn,
        "RoleSessionName" -> sessionName.getOrElse(defaultSessionName(clock))
      ) ++
        externalId.map("ExternalId" -> _),
      Some(source),
      target,
      transport,
      clock
    )

  private def defaultSessionName(clock: () => Instant): String =
    s"smithy-scala-${clock().toEpochMilli}"

  private def call(
      action: String,
      params: Seq[(String, String)],
      signWith: Option[Credentials],
      target: Target,
      transport: HttpTransport,
      clock: () => Instant
  ): Credentials = {
    val form = (Seq("Action" -> action, "Version" -> "2011-06-15") ++ params)
      .map((k, v) => s"$k=${enc(v)}")
      .mkString("&")
    val request = HttpRequest(
      "POST",
      target.endpoint,
      Headers("Content-Type" -> "application/x-www-form-urlencoded; charset=utf-8"),
      form.getBytes(UTF_8)
    )
    val signed =
      signWith.fold(request)(c => SigV4.sign(request, c, target.region, "sts", clock()))
    val response = sendOrFail(transport, signed, s"sts $action")
    val root     =
      try XmlCodec.parse(response.body)
      catch {
        case e: SerializationException =>
          throw new CredentialsException(
            s"sts $action returned ${response.status}: ${e.getMessage}",
            e
          )
      }
    if (response.status != 200) {
      val error           = root.child("Error")
      def part(n: String) = error.flatMap(_.child(n)).map(_.text).getOrElse("")
      throw new CredentialsException(
        s"sts $action failed (${response.status}): ${part("Code")}: ${part("Message")}"
      )
    }
    def path(node: XmlNode, names: String*): Option[XmlNode] =
      names.foldLeft(Option(node))((n, name) => n.flatMap(_.child(name)))
    val c = path(root, s"${action}Result", "Credentials")
      .getOrElse(throw new CredentialsException(s"sts $action: no Credentials in the response"))
    def text(n: String) = c
      .child(n)
      .map(_.text.trim)
      .getOrElse(throw new CredentialsException(s"sts $action: no $n in the response"))
    Credentials(
      text("AccessKeyId"),
      text("SecretAccessKey"),
      Some(text("SessionToken")),
      Some(instant(text("Expiration"), s"sts $action"))
    )
  }

}
