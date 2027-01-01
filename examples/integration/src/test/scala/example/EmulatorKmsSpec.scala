package example

import java.nio.charset.StandardCharsets.UTF_8
import java.security.spec.X509EncodedKeySpec
import java.security.KeyFactory
import java.security.Signature

import smithy.scala.runtime.Blob
import example.kms.*

/**
  * The generated KMS client (`awsJson1_1`) against the emulator.
  */
class EmulatorKmsSpec extends EmulatorSuite {

  private lazy val kms = KMSClient(emulatorConfig)

  private val message = "a message ✓".getBytes(UTF_8)

  private def withKey[A](createKeyRequest: CreateKeyRequest)(use: String => A): A = {
    val keyId = kms.createKey(createKeyRequest).keyMetadata.get.keyId
    try use(keyId)
    finally {
      val _ = kms.scheduleKeyDeletion(
        ScheduleKeyDeletionRequest(keyId = keyId, pendingWindowInDays = Some(7))
      )
    }
  }

  emulatorTest("decrypts what it encrypted, and only with the same context") {
    withKey(CreateKeyRequest()) { keyId =>
      val ciphertext = kms
        .encrypt(
          EncryptRequest(
            keyId = keyId,
            plaintext = Blob(message),
            encryptionContext = Some(Map("tenant" -> "42"))
          )
        )
        .ciphertextBlob
      def decrypt(tenant: String): DecryptResponse = kms.decrypt(
        DecryptRequest(
          ciphertextBlob = ciphertext,
          encryptionContext = Some(Map("tenant" -> tenant))
        )
      )
      assertEquals(decrypt("42").plaintext, Some(Blob(message)))
      intercept[InvalidCiphertextException](decrypt("43")): Unit
    }
  }

  emulatorTest("the JDK accepts a signature made by KMS") {
    val signingKey = CreateKeyRequest(
      keyUsage = Some(KeyUsageType.SIGN_VERIFY),
      keySpec = Some(KeySpec.ECC_NIST_P256)
    )
    withKey(signingKey) { keyId =>
      val signature = kms
        .sign(
          SignRequest(
            keyId = keyId,
            message = Blob(message),
            signingAlgorithm = SigningAlgorithmSpec.ECDSA_SHA_256
          )
        )
        .signature
        .get
      val encodedPublicKey = kms.getPublicKey(GetPublicKeyRequest(keyId)).publicKey.get
      val verifier         = Signature.getInstance("SHA256withECDSA")
      verifier.initVerify(
        KeyFactory
          .getInstance("EC")
          .generatePublic(new X509EncodedKeySpec(encodedPublicKey.toArray))
      )
      verifier.update(message)
      assert(verifier.verify(signature.toArray))
    }
  }

}
