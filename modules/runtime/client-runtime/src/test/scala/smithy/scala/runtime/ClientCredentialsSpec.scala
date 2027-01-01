package smithy.scala.runtime

import java.nio.charset.StandardCharsets.UTF_8
import java.nio.file.Files
import java.util.concurrent.ConcurrentLinkedQueue

import scala.jdk.CollectionConverters.*

import smithy.scala.runtime.auth.*
import smithy.scala.runtime.http.*

/**
  * Which credentials a client uses. The providers themselves are tested in `CredentialsSpec`, in
  * the auth module.
  */
class ClientCredentialsSpec extends munit.FunSuite {

  private val assumeRoleResponse =
    """<AssumeRoleResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
      |  <AssumeRoleResult>
      |    <Credentials>
      |      <AccessKeyId>ASIACLIENT</AccessKeyId>
      |      <SecretAccessKey>secret</SecretAccessKey>
      |      <SessionToken>token</SessionToken>
      |      <Expiration>2030-01-01T00:00:00Z</Expiration>
      |    </Credentials>
      |  </AssumeRoleResult>
      |</AssumeRoleResponse>""".stripMargin

  test("by default, the credential chain calls STS through the client's transport") {
    val homeDirectory = Files.createTempDirectory("creds")
    val awsDirectory  = Files.createDirectories(homeDirectory.resolve(".aws"))
    Files.writeString(
      awsDirectory.resolve("credentials"),
      "[base]\naws_access_key_id = AK\naws_secret_access_key = SK\n"
    ): Unit
    Files.writeString(
      awsDirectory.resolve("config"),
      "[default]\nrole_arn = arn:aws:iam::1:role/app\nsource_profile = base\n"
    ): Unit
    // No other AWS variables, so nothing leaks in from the machine running the tests.
    val environment = Map(
      "HOME"                      -> homeDirectory.toString,
      "AWS_EC2_METADATA_DISABLED" -> "true",
      "AWS_ENDPOINT_URL_STS"      -> "http://sts.test"
    )
    val requestedUris                  = new ConcurrentLinkedQueue[String]()
    val clientTransport: HttpTransport = request => {
      requestedUris.add(request.uri.toString)
      HttpResponse(200, Headers.empty, assumeRoleResponse.getBytes(UTF_8))
    }

    val config = ClientConfig(transport = clientTransport)
    assert(config.credentials eq CredentialsProvider.Default)
    val credentials = ClientPipeline.credentials(config, environment).resolve()
    assertEquals(credentials.accessKeyId, "ASIACLIENT")
    assertEquals(requestedUris.asScala.toList, List("http://sts.test/"))
  }

  test("an explicit credentials provider is kept") {
    val explicitProvider = CredentialsProvider.static(Credentials("AK", "SK"))
    val config           = ClientConfig(credentials = explicitProvider)
    assert(ClientPipeline.credentials(config, Map.empty) eq explicitProvider)
  }

}
