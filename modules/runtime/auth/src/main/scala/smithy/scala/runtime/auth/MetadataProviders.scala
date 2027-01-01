package smithy.scala.runtime
package auth

import java.net.InetAddress
import java.net.URI
import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Paths
import java.time.Duration

import smithy.scala.runtime.http.*

private[auth] object MetadataProviders {

  import CredentialSupport.*
  // ---------------------------------------------------------------------------------------------
  // Container credentials: ECS task roles, EKS Pod Identity.
  // ---------------------------------------------------------------------------------------------

  private val ContainerHosts =
    Set("169.254.170.2", "169.254.170.23", "fd00:ec2::23", "[fd00:ec2::23]")

  /**
    * `AWS_CONTAINER_CREDENTIALS_RELATIVE_URI` (ECS: a path on `169.254.170.2`) or
    * `AWS_CONTAINER_CREDENTIALS_FULL_URI` (EKS Pod Identity, local tools), with the `Authorization`
    * value from `AWS_CONTAINER_AUTHORIZATION_TOKEN_FILE` (read on every call: it's rotated) or
    * `AWS_CONTAINER_AUTHORIZATION_TOKEN`. A full URI over plain HTTP must point at a loopback
    * address or one of the container agents' link-local addresses.
    */
  def container(
      env: Map[String, String] = sys.env,
      transport: HttpTransport =
        JavaHttpTransport(timeout = Duration.ofSeconds(5), connectTimeout = Duration.ofSeconds(2))
  ): CredentialsProvider = () => {
    val uri = env.get("AWS_CONTAINER_CREDENTIALS_RELATIVE_URI").filter(_.nonEmpty) match {
      case Some(path) => URI.create("http://169.254.170.2" + path)
      case None       =>
        env.get("AWS_CONTAINER_CREDENTIALS_FULL_URI").filter(_.nonEmpty) match {
          case Some(full) => checkContainerUri(URI.create(full))
          case None       =>
            throw new CredentialsUnavailable(
              "container: AWS_CONTAINER_CREDENTIALS_RELATIVE_URI and AWS_CONTAINER_CREDENTIALS_FULL_URI are not set"
            )
        }
    }
    val token = env.get("AWS_CONTAINER_AUTHORIZATION_TOKEN_FILE").filter(_.nonEmpty) match {
      case Some(file) => Some(readFile(Paths.get(file), "container authorization token").trim)
      case None       => env.get("AWS_CONTAINER_AUTHORIZATION_TOKEN").filter(_.nonEmpty)
    }
    if (token.exists(t => t.contains('\r') || t.contains('\n')))
      throw new CredentialsException("container: the authorization token contains a line break")
    val request = HttpRequest(
      "GET",
      uri,
      token.fold(Headers.empty)(t => Headers("Authorization" -> t)),
      Array.emptyByteArray
    )
    val response = sendOrFail(transport, request, "container")
    if (response.status != 200)
      throw new CredentialsException(
        s"container: $uri returned ${response.status}: ${new String(response.body, UTF_8)}"
      )
    fromJson(CredentialJson.flat(response.body), "container")
  }

  private def checkContainerUri(uri: URI): URI = {
    def loopback = InetAddress.getAllByName(uri.getHost).forall(_.isLoopbackAddress)
    uri.getScheme match {
      case "https"                                                    => uri
      case "http" if ContainerHosts.contains(uri.getHost) || loopback => uri
      case _                                                          =>
        throw new CredentialsException(
          s"container: $uri must use HTTPS, or point at a loopback address or a container agent's address"
        )
    }
  }

  // ---------------------------------------------------------------------------------------------
  // EC2 instance metadata, IMDSv2 only.
  // ---------------------------------------------------------------------------------------------

  /**
    * IMDSv2: a session token from `PUT /latest/api/token`, then the role name and its credentials.
    * Off EC2 the token request fails within the transport's short timeouts and the provider is
    * unavailable. Set `AWS_EC2_METADATA_DISABLED=true` to skip it;
    * `AWS_EC2_METADATA_SERVICE_ENDPOINT` overrides the address.
    */
  def instanceMetadata(
      env: Map[String, String] = sys.env,
      transport: HttpTransport =
        JavaHttpTransport(timeout = Duration.ofSeconds(1), connectTimeout = Duration.ofSeconds(1))
  ): CredentialsProvider = () => {
    if (env.get("AWS_EC2_METADATA_DISABLED").exists(_.equalsIgnoreCase("true")))
      throw new CredentialsUnavailable("instance metadata: AWS_EC2_METADATA_DISABLED is true")
    val base =
      env.getOrElse("AWS_EC2_METADATA_SERVICE_ENDPOINT", "http://169.254.169.254").stripSuffix("/")

    def send(method: String, path: String, headers: Headers): HttpResponse =
      try
        transport.send(HttpRequest(method, URI.create(base + path), headers, Array.emptyByteArray))
      catch {
        case e: TransportException =>
          throw new CredentialsUnavailable(
            s"instance metadata: $base is unreachable (${e.getCause})"
          )
      }

    val tokenResponse =
      send("PUT", "/latest/api/token", Headers("X-aws-ec2-metadata-token-ttl-seconds" -> "21600"))
    if (tokenResponse.status != 200)
      throw new CredentialsUnavailable(
        s"instance metadata: the token request returned ${tokenResponse.status}"
      )
    val auth = Headers("X-aws-ec2-metadata-token" -> new String(tokenResponse.body, UTF_8).trim)

    val roles = send("GET", "/latest/meta-data/iam/security-credentials/", auth)
    if (roles.status == 404)
      throw new CredentialsUnavailable("instance metadata: the instance has no IAM role")
    if (roles.status != 200)
      throw new CredentialsException(
        s"instance metadata: listing the role returned ${roles.status}"
      )
    val role = new String(roles.body, UTF_8).linesIterator
      .map(_.trim)
      .find(_.nonEmpty)
      .getOrElse(
        throw new CredentialsUnavailable("instance metadata: the instance has no IAM role")
      )

    val creds = send("GET", s"/latest/meta-data/iam/security-credentials/$role", auth)
    if (creds.status != 200)
      throw new CredentialsException(s"instance metadata: role $role returned ${creds.status}")
    val fields = CredentialJson.flat(creds.body)
    fields.get("Code").filter(_ != "Success").foreach { code =>
      throw new CredentialsException(
        s"instance metadata: role $role: $code ${fields.getOrElse("Message", "")}"
      )
    }
    fromJson(fields, "instance metadata")
  }

}
