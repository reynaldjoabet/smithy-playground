# Amazon Simple Queue Service

## Wire protocol

- **Protocol:** `awsJson1_0` (also `awsQueryCompatible`)
- **Request routing:** `POST /` with header `X-Amz-Target: AmazonSQS.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `SQS`
- **sigv4 signing name:** `sqs`
- **Endpoint prefix:** `sqs`
- **ARN namespace:** `sqs`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `sqs`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261203T155719Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: defd90e0-c1a6-4f1b-a5cb-1bfe7ffb22e4
content-length: 57
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/orders",
  "MessageBody": "{\"orderId\": 42}"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 3e4cf5da-d744-4b42-9bad-8b1e3f1fa9cf
content-length: 106
date: Thu, 03 Dec 2026 15:57:19 GMT

{
  "MD5OfMessageBody": "654fc194a6077496f7f45fa26024c821",
  "MessageId": "93ec9747-db82-4f25-9a1f-1112b4ab03c1"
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
X-Amz-Date: 20261203T155719Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 9fe4833f-da2d-46df-953f-1153ee9bf31c
content-length: 316
date: Thu, 03 Dec 2026 15:57:19 GMT

{
  "Messages": [
    {
      "MessageId": "93ec9747-db82-4f25-9a1f-1112b4ab03c1",
      "ReceiptHandle": "MWQ5ODY5NDYtYTQ3Mi00MTU4LWI5YWMtYzEyNWU3YWU1YjJmIDllMjlhNTlkLTg2ODktNDQ5Mi05MmQzLTljNmI0NGQzOTJiMiBhcm46YXdzOnNxczp1cy1lYXN0LTE6MDAwMDAwMDAwMDAwOm9yZGVycw==",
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
X-Amz-Date: 20261203T155719Z
Content-Length: 232
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/orders",
  "ReceiptHandle": "MWQ5ODY5NDYtYTQ3Mi00MTU4LWI5YWMtYzEyNWU3YWU1YjJmIDllMjlhNTlkLTg2ODktNDQ5Mi05MmQzLTljNmI0NGQzOTJiMiBhcm46YXdzOnNxczp1cy1lYXN0LTE6MDAwMDAwMDAwMDAwOm9yZGVycw=="
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 540ca196-44d6-4bf2-9ba8-a88f446d9d68
content-length: 2
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 8c3c3a9e-a676-4689-a23a-f060fdb2ca77
content-length: 434
date: Thu, 03 Dec 2026 15:57:19 GMT

{
  "Attributes": {
    "ApproximateNumberOfMessagesDelayed": "0",
    "ReceiveMessageWaitTimeSeconds": "0",
    "MaximumMessageSize": "1048576",
    "MessageRetentionPeriod": "345600",
    "SqsManagedSseEnabled": "true",
    "CreatedTimestamp": "1796313439",
    "ApproximateNumberOfMessagesNotVisible": "0",
    "LastModifiedTimestamp": "1796313439",
    "VisibilityTimeout": "30",
    "ApproximateNumberOfMessages": "0",
    "QueueArn": "arn:aws:sqs:us-east-1:000000000000:orders",
    "DelaySeconds": "0"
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
X-Amz-Date: 20261203T155719Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 38f139b2-e8fb-4b10-8020-62c2cbd120c8
content-length: 2
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "orders"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1880e4d3-e98c-45c5-a1e9-f21e73a05dc6
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: b0349c00-e895-459b-9fe6-f046ba0e045f
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TaskHandle": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 91c84f99-dc2d-4dc1-aa17-749e4633056b
x-amzn-query-error: InvalidParameterValue;Sender
content-length: 123
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: d3c8082c-6dac-4f2f-80ae-1a5bdd275333
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 22f2d355-a885-4df0-a343-dfc2ce78f173
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1b4287a5-831f-4446-8a16-260fb3235e2c
content-length: 58
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "ReceiptHandle": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-query-error: ReceiptHandleIsInvalid;Sender
x-amzn-requestid: ca190ad9-7afa-4d38-8021-5b5193d11b68
content-length: 133
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: d9bcc51c-3ef8-4a28-a714-f594559cd546
content-length: 176
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 8ae4a4f0-a5d2-46fa-a07a-de182a183fc2
content-length: 2
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 9bb8a340-23b4-4ea3-b1ee-3cbf85715ed0
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: f91e7dae-ac86-41fe-bfe8-6e1599a92e07
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 4aebfa23-4fdf-40eb-b164-af69524d452a
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SourceArn": "arn:aws:sqs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: d9d69026-3d77-4c37-8101-71005c91b61c
x-amzn-query-error: ResourceNotFoundException;Sender
content-length: 143
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: bac030c3-4ab4-4b24-8ec8-193f1523ff88
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 80521dff-a400-458d-9088-41313a93b6c2
content-length: 2
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: a4dc049c-3250-4fb9-9943-7c4b85d02023
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
x-amzn-requestid: 16055e61-add8-4ece-a23a-2aef7f7d07f6
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "Label": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 7c76b389-9ba4-4c04-a5dd-4295f41fed6e
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "example",
  "MessageBody": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
x-amzn-requestid: 33b548ef-ed5a-40df-a666-c6f5bce24dae
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: c85549ab-80c5-4be8-b780-0139e5c68856
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 590ffe27-ce45-4adb-bffa-41de218b60d4
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SourceArn": "arn:aws:sqs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: 282f83ed-f092-4111-b355-89fee819f126
x-amzn-query-error: ResourceNotFoundException;Sender
content-length: 143
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 1072bf4a-b169-4894-8594-14390ae3bc74
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: c1f98ed8-c3d5-481e-a3f3-7e3483014fa2
x-amzn-query-error: AWS.SimpleQueueService.NonExistentQueue;Sender
content-length: 96
date: Thu, 03 Dec 2026 15:57:19 GMT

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
