package example

import smithy.scala.runtime.codecs.ForyJsonCodec
import smithy.scala.runtime.protocols.JsonProtocols
import smithy.scala.runtime.Blob
import example.sqs.*

/**
  * The generated SQS client (`awsJson1_0`) against the emulator.
  */
class EmulatorSqsSpec extends EmulatorSuite {

  private lazy val sqs = SQSClient(emulatorConfig)

  private def withQueue[A](
      attributes: Map[String, String] = Map.empty,
      nameSuffix: String = ""
  )(use: String => A): A = {
    val queueUrl = sqs
      .createQueue(
        CreateQueueRequest(
          queueName = uniqueName("spec") + nameSuffix,
          attributes = Some(attributes)
        )
      )
      .queueUrl
      .get
    try use(queueUrl)
    finally sqs.deleteQueue(DeleteQueueRequest(queueUrl))
  }

  private def receive(client: SQSClient, queueUrl: String): List[Message] =
    client
      .receiveMessage(
        ReceiveMessageRequest(
          queueUrl = queueUrl,
          messageAttributeNames = Some(List("All")),
          maxNumberOfMessages = Some(10),
          waitTimeSeconds = Some(1)
        )
      )
      .messages
      .getOrElse(Nil)

  emulatorTest("a message keeps its text and binary attributes") {
    val messageBody       = "héllo 🚀 <tag> & \"quotes\"\n\tend"
    val messageAttributes = Map(
      "binary" -> MessageAttributeValue(
        binaryValue = Some(Blob(Array.tabulate[Byte](256)(_.toByte))),
        dataType = "Binary"
      ),
      // SQS drops trailing zeros from a number, so 1.50 would come back as 1.5.
      "number" -> MessageAttributeValue(stringValue = Some("1.5"), dataType = "Number")
    )
    withQueue() { queueUrl =>
      val sent = sqs.sendMessage(
        SendMessageRequest(
          queueUrl = queueUrl,
          messageBody = messageBody,
          messageAttributes = Some(messageAttributes)
        )
      )
      val received = receive(sqs, queueUrl)
      assertEquals(received.map(_.body), List(Some(messageBody)))
      assertEquals(received.map(_.messageAttributes), List(Some(messageAttributes)))
      assertEquals(received.map(_.md5OfBody), List(sent.md5OfMessageBody))
    }
  }

  emulatorTest("a batch returns what was sent and what was refused") {
    withQueue() { queueUrl =>
      val result = sqs.sendMessageBatch(
        SendMessageBatchRequest(
          queueUrl = queueUrl,
          entries = List(
            SendMessageBatchRequestEntry(id = "good", messageBody = "fine"),
            SendMessageBatchRequestEntry(
              id = "bad",
              messageBody = "too late",
              delaySeconds = Some(5000)
            )
          )
        )
      )
      assertEquals(result.successful.map(_.id), List("good"))
      assertEquals(result.failed.map(_.id), List("bad"))
      assert(result.failed.forall(_.senderFault), result)
    }
  }

  emulatorTest("a FIFO message sent again after a lost answer arrives once") {
    withQueue(Map("FifoQueue" -> "true"), nameSuffix = ".fifo") { queueUrl =>
      val transport = new LostAnswerTransport(emulatorConfig.transport)
      val _         = SQSClient(emulatorConfig.copy(transport = transport)).sendMessage(
        SendMessageRequest(
          queueUrl = queueUrl,
          messageBody = "once",
          messageDeduplicationId = Some("message-1"),
          messageGroupId = Some("group")
        )
      )
      assertEquals(transport.requestCount, 2)
      assertEquals(receive(sqs, queueUrl).map(_.body), List(Some("once")))
    }
  }

  emulatorTest("a modelled error has its own type, code and request id") {
    val exception = intercept[QueueDoesNotExist](
      sqs.sendMessage(
        SendMessageRequest(
          queueUrl = "https://127.0.0.1:9297/000000000000/no-such-queue",
          messageBody = "lost"
        )
      )
    )
    assertEquals(exception.smithyMetadata.map(_.statusCode), Some(400))
    assert(exception.smithyMetadata.flatMap(_.requestId).isDefined, exception.smithyMetadata)
  }

  emulatorTest("the Fory JSON engine sends and reads the same message") {
    val foryClient = SQSClient(
      emulatorConfig.copy(protocols = JsonProtocols.registry(ForyJsonCodec.engine))
    )
    withQueue() { queueUrl =>
      val _ = foryClient.sendMessage(SendMessageRequest(queueUrl, messageBody = "via Fory ✓"))
      assertEquals(receive(foryClient, queueUrl).map(_.body), List(Some("via Fory ✓")))
    }
  }

}
