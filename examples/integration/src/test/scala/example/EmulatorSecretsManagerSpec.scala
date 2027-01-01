package example

import smithy.scala.runtime.Blob
import example.secretsmanager.*

/**
  * The generated Secrets Manager client (`awsJson1_1`) against the emulator.
  */
class EmulatorSecretsManagerSpec extends EmulatorSuite {

  emulatorTest("a secret created again after a lost answer has one version") {
    val transport      = new LostAnswerTransport(emulatorConfig.transport)
    val secretsManager = SecretsManagerClient(emulatorConfig.copy(transport = transport))
    val secretName     = uniqueName("spec")
    val secretBinary   = Blob(Array[Byte](0, -1, 127))
    val createdSecret  = secretsManager.createSecret(
      CreateSecretRequest(name = secretName, secretBinary = Some(secretBinary))
    )
    try {
      assertEquals(transport.requestCount, 2)
      val storedSecret = secretsManager.getSecretValue(GetSecretValueRequest(secretName))
      assertEquals(storedSecret.secretBinary, Some(secretBinary))
      assertEquals(storedSecret.versionId, createdSecret.versionId)
    } finally {
      val _ = secretsManager.deleteSecret(
        DeleteSecretRequest(secretId = secretName, forceDeleteWithoutRecovery = Some(true))
      )
    }
  }

}
