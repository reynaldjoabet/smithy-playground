# Amazon Simple Queue Service

## Wire protocol

- **Protocol:** `awsJson1_0` (also `awsQueryCompatible`)
- **Request routing:** `POST /` with header `X-Amz-Target: AmazonSQS.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `SQS`
- **sigv4 signing name:** `sqs`
- **Endpoint prefix:** `sqs`
- **ARN namespace:** `sqs`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `sqs`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListQueues`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:sqs" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.0' \
  -H 'X-Amz-Target: AmazonSQS.ListQueues' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a queue, send a message, receive it, delete it, then delete the queue. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateQueue

The queue is created and addressed from now on by the URL the response returns, not by its name.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.CreateQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "orders",
  "Attributes": {
    "VisibilityTimeout": "30"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1d0f6395-bab2-4776-8d3c-7efdfcae0ebb
content-length: 57
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/orders"
}
```

### 2. SendMessage

The response carries the message id and the MD5 of the body, which a client compares against its own to detect corruption.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.SendMessage
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/orders",
  "MessageBody": "{\"orderId\": 42}"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: fbe19c4c-cca4-4937-9d2d-95d752d65f08
content-length: 106
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "MD5OfMessageBody": "654fc194a6077496f7f45fa26024c821",
  "MessageId": "4a59453c-5261-4f6f-987b-b3742f2d3429"
}
```

### 3. ReceiveMessage

Receiving does not remove the message: it becomes invisible for the visibility timeout and comes with a receipt handle, the token a delete needs.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.ReceiveMessage
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/orders",
  "MaxNumberOfMessages": 1,
  "WaitTimeSeconds": 1
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1808267d-c3b1-4345-bd5f-bbbbd69f9ca0
content-length: 316
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "Messages": [
    {
      "MessageId": "4a59453c-5261-4f6f-987b-b3742f2d3429",
      "ReceiptHandle": "NDNiYzg4YWUtNDU1NS00NWNlLWJjY2ItMGU5NTFmMTU0YjczIGVkZGMxZTUwLTUzMTQtNDI4Mi1hYThhLWNjYmU0ZTkyYWUzNiBhcm46YXdzOnNxczp1cy1lYXN0LTE6MDAwMDAwMDAwMDAwOm9yZGVycw==",
      "MD5OfBody": "654fc194a6077496f7f45fa26024c821",
      "Body": "{\"orderId\": 42}"
    }
  ]
}
```

### 4. DeleteMessage

Deleting with the receipt handle acknowledges the message; an empty 200 is success.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.DeleteMessage
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 232
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/orders",
  "ReceiptHandle": "NDNiYzg4YWUtNDU1NS00NWNlLWJjY2ItMGU5NTFmMTU0YjczIGVkZGMxZTUwLTUzMTQtNDI4Mi1hYThhLWNjYmU0ZTkyYWUzNiBhcm46YXdzOnNxczp1cy1lYXN0LTE6MDAwMDAwMDAwMDAwOm9yZGVycw=="
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: b948b5de-a0d0-42c2-b6e6-82aeba85820f
content-length: 2
date: Wed, 16 Dec 2026 09:58:32 GMT

{}
```

### 5. GetQueueAttributes

The attributes report the queue's ARN, its configuration and its live message counts.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.GetQueueAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/orders",
  "AttributeNames": [
    "All"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: d50d0afe-8ecb-4157-9732-ed348c228e33
content-length: 434
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "Attributes": {
    "MaximumMessageSize": "1048576",
    "CreatedTimestamp": "1797415112",
    "MessageRetentionPeriod": "345600",
    "VisibilityTimeout": "30",
    "SqsManagedSseEnabled": "true",
    "QueueArn": "arn:aws:sqs:us-east-1:000000000000:orders",
    "ApproximateNumberOfMessagesNotVisible": "0",
    "DelaySeconds": "0",
    "ReceiveMessageWaitTimeSeconds": "0",
    "ApproximateNumberOfMessages": "0",
    "ApproximateNumberOfMessagesDelayed": "0",
    "LastModifiedTimestamp": "1797415112"
  }
}
```

### 6. DeleteQueue

The queue and any messages left in it are removed.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.DeleteQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 2d95ef58-64db-4e1b-a230-d8dd02cf1a67
content-length: 2
date: Wed, 16 Dec 2026 09:58:32 GMT

{}
```

### 7. GetQueueUrl

Looking the deleted queue up again fails with `QueueDoesNotExist`; `__type` carries the error's fully qualified shape id.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.GetQueueUrl
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "orders"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1255c697-4ece-4e83-9a66-ef0ce620fc50
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 23 operations, 4 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AddPermission

Adds a permission to a queue for a specific principal .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.AddPermission
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "Label": "example",
  "AWSAccountIds": [
    "example"
  ],
  "Actions": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: eaa22eef-76ad-4eb1-b188-c32c4e6c1dc2
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CancelMessageMoveTask

Cancels a specified message movement task.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.CancelMessageMoveTask
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TaskHandle": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: ffb601b9-b2cb-4467-ba73-07f5e344aa71
x-amzn-query-error: InvalidParameterValue;Sender
content-length: 123
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazon.coral.service#InvalidParameterValueException",
  "message": "Value for parameter TaskHandle is invalid."
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### ChangeMessageVisibility

Changes the visibility timeout of a specified message in a queue to a new value.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.ChangeMessageVisibility
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "ReceiptHandle": "example",
  "VisibilityTimeout": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
x-amzn-requestid: 01fae112-190f-435b-8484-47c980137717
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ChangeMessageVisibilityBatch

Changes the visibility timeout of multiple messages.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.ChangeMessageVisibilityBatch
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "Entries": [
    {
      "Id": "example",
      "ReceiptHandle": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
x-amzn-requestid: 1eba8547-d9aa-4bf4-a829-21a5632f9eeb
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateQueue

Creates a new standard or FIFO queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.CreateQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: bfcc265c-0ff7-4ea2-9043-18e422fcfaa5
content-length: 58
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/example"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#1-createqueue) for a successful call.

### DeleteMessage

Deletes the specified message from the specified queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.DeleteMessage
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "ReceiptHandle": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-query-error: ReceiptHandleIsInvalid;Sender
x-amzn-requestid: 95301342-a83c-443b-9b44-3594b6557583
content-length: 133
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#ReceiptHandleIsInvalid",
  "message": "The input receipt handle \"example\" is not a valid receipt handle."
}
```

`404` `ReceiptHandleIsInvalid`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-deletemessage) for a successful call.

### DeleteMessageBatch

Deletes up to ten messages from the specified queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.DeleteMessageBatch
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "Entries": [
    {
      "Id": "example",
      "ReceiptHandle": "example"
    }
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: b6a0d9a2-9c6d-40ab-97a6-b4706a09b2ce
content-length: 176
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "Successful": [],
  "Failed": [
    {
      "Id": "example",
      "SenderFault": true,
      "Code": "ReceiptHandleIsInvalid",
      "Message": "The input receipt handle \"example\" is not a valid receipt handle."
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteQueue

Deletes the queue specified by the QueueUrl , regardless of the queue's contents.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.DeleteQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 6cdc4629-9ced-486f-ab06-396da41ea09c
content-length: 2
date: Wed, 16 Dec 2026 09:58:32 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#6-deletequeue) for a successful call.

### GetQueueAttributes

Gets attributes for the specified queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.GetQueueAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 9dade6be-07dc-4d8a-84ec-de4db53fd59b
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-getqueueattributes) for a successful call.

### GetQueueUrl

The GetQueueUrl API returns the URL of an existing Amazon SQS queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.GetQueueUrl
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 836d25ae-cffa-439a-910b-75477255ee9f
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDeadLetterSourceQueues

Returns a list of your queues that have the RedrivePolicy queue attribute configured with a dead-letter queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.ListDeadLetterSourceQueues
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: eba13f29-c660-4e43-8419-1e7f75cb54be
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListMessageMoveTasks

Gets the most recent message movement tasks (up to 10) under a specific source queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.ListMessageMoveTasks
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SourceArn": "arn:aws:sqs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: c2f50d56-3a82-4f55-bded-9458cb214222
x-amzn-query-error: ResourceNotFoundException;Sender
content-length: 143
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#ResourceNotFoundException",
  "message": "The resource that you specified for the SourceArn parameter doesn't exist."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListQueueTags

List all cost allocation tags added to the specified Amazon SQS queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.ListQueueTags
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: a3e0be18-ef49-4ade-a3ce-c9d722701554
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListQueues

Returns a list of your queues in the current region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.ListQueues
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 5ee1dfb7-7a34-4cc7-9806-ed745e848597
content-length: 2
date: Wed, 16 Dec 2026 09:58:32 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PurgeQueue

Deletes available messages in a queue (including in-flight messages) specified by the QueueURL parameter.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.PurgeQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: a2e446ae-b0bf-4fda-a8be-398e564a85cf
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ReceiveMessage

Retrieves one or more messages (up to 10), from the specified queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.ReceiveMessage
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
x-amzn-requestid: 6db64de0-6e49-4f37-ae5c-8d87d3e8ed2f
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-receivemessage) for a successful call.

### RemovePermission

Revokes any permissions in the queue policy that matches the specified Label parameter.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.RemovePermission
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "Label": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: b4527e93-807f-4329-9f6b-caf0666005d1
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SendMessage

Delivers a message to the specified queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.SendMessage
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "MessageBody": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
x-amzn-requestid: bb4c55d0-1134-42e9-a0b8-819b4da7d6c2
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#2-sendmessage) for a successful call.

### SendMessageBatch

You can use SendMessageBatch to send up to 10 messages to the specified queue by assigning either identical or different values to each message (or by not assigning values at all).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.SendMessageBatch
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "Entries": [
    {
      "Id": "example",
      "MessageBody": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
x-amzn-requestid: 18ef4e3a-fea4-47ad-ac65-408458021557
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SetQueueAttributes

Sets the value of one or more queue attributes, like a policy.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.SetQueueAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "Attributes": {
    "key": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: c9da4431-3347-4ec6-a4ba-095c367bace8
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StartMessageMoveTask

Starts an asynchronous task to move messages from a specified source queue to a specified destination queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.StartMessageMoveTask
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SourceArn": "arn:aws:sqs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: ba9253c4-f1ff-4a5f-a53d-a6e3435cb29c
x-amzn-query-error: ResourceNotFoundException;Sender
content-length: 143
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#ResourceNotFoundException",
  "message": "The resource that you specified for the SourceArn parameter doesn't exist."
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagQueue

Add cost allocation tags to the specified Amazon SQS queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.TagQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "Tags": {
    "key": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: e78c4d49-abe0-42fd-8177-bbbb671d30c9
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagQueue

Remove cost allocation tags from the specified Amazon SQS queue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.UntagQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 46c96835-3e47-47dd-8997-f427c1e576b2
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "com.amazonaws.sqs#QueueDoesNotExist",
  "message": "The specified queue does not exist."
}
```

`400` `QueueDoesNotExist`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/sqs/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with the operation named in the `X-Amz-Target` header and a JSON body of the input's member names.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon Simple Queue Service answers in AWS: a JSON body. Errors captured on this page are a JSON body with `__type`, `message`.
