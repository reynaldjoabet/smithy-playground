package example

import java.net.InetSocketAddress
import java.net.Socket
import java.nio.file.Files

import smithy.scala.runtime.*
import smithy.scala.runtime.auth.*
import smithy.scala.runtime.http.*
import example.iam.*
import example.sqs.*

/**
  * The credential providers against the AWS Emulator's real STS: a profile with `role_arn` and
  * `source_profile` assumes a role created for the test, and the session credentials sign an SQS
  * call. Skipped when the emulator isn't listening on 127.0.0.1:9297 (see docs/aws-emulator).
  */
class EmulatorCredentialsSpec extends munit.FunSuite {

  private def emulatorUp: Boolean =
    try {
      val s = new Socket(); s.connect(new InetSocketAddress("127.0.0.1", 9297), 500); s.close();
      true
    } catch { case _: java.io.IOException => false }

  test("profile role_arn + source_profile: AssumeRole on the emulator, then an SQS call signed with the session") {
    assume(emulatorUp, "the AWS Emulator isn't running on 127.0.0.1:9297")
    val transport = JavaHttpTransport(sslContext =
      Some(EmulatorDemo.trusting(EmulatorDemo.emulatorDir.resolve("ca.pem")))
    )
    val base = ClientConfig(
      region = "us-east-1",
      endpoint = Some(java.net.URI.create("https://127.0.0.1:9297")),
      transport = transport
    )
    val admin = base.copy(credentials =
      CredentialsProvider.profile(env = EmulatorDemo.emulatorEnv, transport = transport)
    )

    val iam  = IAMClient(admin)
    val role = s"creds-spec-${System.currentTimeMillis}"
    val arn  = iam
      .createRole(
        CreateRoleRequest(
          roleName = roleNameType(role),
          assumeRolePolicyDocument =
            policyDocumentType("""{"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"AWS":"arn:aws:iam::000000000000:root"},"Action":"sts:AssumeRole"}]}""")
        )
      )
      .role
      .arn
    iam.putRolePolicy(
      PutRolePolicyRequest(
        roleNameType(role),
        policyNameType("sqs-list"),
        policyDocumentType("""{"Version":"2012-10-17","Statement":[{"Effect":"Allow","Action":"sqs:ListQueues","Resource":"*"}]}""")
      )
    )
    try {
      val dir    = Files.createTempDirectory("emulator-profile")
      val config = dir.resolve("config")
      Files.writeString(
        config,
        s"""[profile app]
           |role_arn = $arn
           |source_profile = default
           |role_session_name = creds-spec
           |""".stripMargin
      )
      val env      = EmulatorDemo.emulatorEnv + ("AWS_CONFIG_FILE" -> config.toString)
      val provider = CredentialsProvider.cached(
        CredentialsProvider.profile(Some("app"), env = env, transport = transport)
      )

      val session = provider.resolve()
      assert(session.sessionToken.isDefined, session)
      assert(session.expiration.isDefined, session)
      assertNotEquals(
        session.accessKeyId,
        CredentialsProvider
          .profile(env = EmulatorDemo.emulatorEnv, transport = transport)
          .resolve()
          .accessKeyId
      )
      assert(provider.resolve() eq session, "cached until near expiry")

      val sqs = SQSClient(base.copy(credentials = provider))
      sqs.listQueues(ListQueuesRequest()): Unit
    } finally {
      iam.deleteRolePolicy(DeleteRolePolicyRequest(roleNameType(role), policyNameType("sqs-list")))
      iam.deleteRole(DeleteRoleRequest(roleNameType(role)))
    }
  }

}
