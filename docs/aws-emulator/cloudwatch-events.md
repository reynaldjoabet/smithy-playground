# Amazon EventBridge (CloudWatch Events)

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `CloudWatch Events`
- **sigv4 signing name:** `events`
- **Endpoint prefix:** `events`
- **ARN namespace:** `events`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `events`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListEventBuses`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:events" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: AWSEvents.ListEventBuses' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create an event bus and a rule that sends matching events to an SQS queue, publish an event, and test the rule's pattern against events. The emulator accepts the event but doesn't deliver it to the queue. Then delete it all. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateEventBus

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.CreateEventBus
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: f4a0a9cc-15e4-46fb-aaca-aec09fccfeab
content-length: 75
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "EventBusArn": "arn:aws:events:us-east-1:000000000000:event-bus/docs-demo"
}
```

### 2. Amazon Simple Queue Service: CreateQueue

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.CreateQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "docs-demo-events"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 7e2914ed-fc3d-40a1-90c2-da18f8e95fcf
content-length: 67
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/docs-demo-events"
}
```

### 3. Amazon Simple Queue Service: GetQueueAttributes

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.GetQueueAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/docs-demo-events",
  "AttributeNames": [
    "QueueArn"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: edb3cc26-917c-40c2-bdc0-7461879691fa
content-length: 81
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "Attributes": {
    "QueueArn": "arn:aws:sqs:us-east-1:000000000000:docs-demo-events"
  }
}
```

### 4. PutRule

Matches on the fields of the event, here its source and type.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.PutRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "order-placed",
  "EventBusName": "docs-demo",
  "EventPattern": "{\"source\":[\"docs.demo.orders\"],\"detail-type\":[\"OrderPlaced\"]}"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: bba4944b-4408-417f-9e3e-dac06b2c6ce6
content-length: 79
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "RuleArn": "arn:aws:events:us-east-1:000000000000:rule/docs-demo/order-placed"
}
```

### 5. PutTargets

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.PutTargets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Rule": "order-placed",
  "EventBusName": "docs-demo",
  "Targets": [
    {
      "Id": "queue",
      "Arn": "arn:aws:sqs:us-east-1:000000000000:docs-demo-events"
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 43369181-8295-409c-acb8-b7006a761209
content-length: 41
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "FailedEntryCount": 0,
  "FailedEntries": []
}
```

### 6. PutEvents

`Detail` is a JSON object, sent as a string.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.PutEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Entries": [
    {
      "EventBusName": "docs-demo",
      "Source": "docs.demo.orders",
      "DetailType": "OrderPlaced",
      "Detail": "{\"orderId\":\"o-42\",\"amount\":19.99}"
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c72151c4-9e99-497d-b0cc-2aed3c48858d
content-length: 85
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "FailedEntryCount": 0,
  "Entries": [
    {
      "EventId": "18f1b36b-bdb5-1790-0000-00000000000c"
    }
  ]
}
```

### 7. TestEventPattern

Checks a pattern against an event, without sending anything: this is the event above, as the rule sees it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.TestEventPattern
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 333
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "EventPattern": "{\"source\":[\"docs.demo.orders\"],\"detail-type\":[\"OrderPlaced\"]}",
  "Event": "{\"id\":\"1\",\"account\":\"000000000000\",\"source\":\"docs.demo.orders\",\"time\":\"2026-01-01T00:00:00Z\",\"region\":\"us-east-1\",\"resources\":[],\"detail-type\":\"OrderPlaced\",\"detail\":{\"orderId\":\"o-42\",\"amount\":19.99}}"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1ac554fa-00a5-467a-8220-becc0e3d20d2
content-length: 15
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "Result": true
}
```

### 8. TestEventPattern

Another type of event from the same source doesn't match.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.TestEventPattern
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 334
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "EventPattern": "{\"source\":[\"docs.demo.orders\"],\"detail-type\":[\"OrderPlaced\"]}",
  "Event": "{\"id\":\"1\",\"account\":\"000000000000\",\"source\":\"docs.demo.orders\",\"time\":\"2026-01-01T00:00:00Z\",\"region\":\"us-east-1\",\"resources\":[],\"detail-type\":\"OrderShipped\",\"detail\":{\"orderId\":\"o-42\",\"amount\":19.99}}"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0d76c20c-670f-425d-b6ff-c92f56b53def
content-length: 16
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "Result": false
}
```

### 9. RemoveTargets

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.RemoveTargets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Rule": "order-placed",
  "EventBusName": "docs-demo",
  "Ids": [
    "queue"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 710b2307-85eb-4ff5-815d-27de696bc92e
content-length: 41
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "FailedEntryCount": 0,
  "FailedEntries": []
}
```

### 10. DeleteRule

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DeleteRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "order-placed",
  "EventBusName": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 69705efa-bbaf-4947-b5ff-fbfbe002229a
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

{}
```

### 11. DeleteEventBus

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DeleteEventBus
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 42bb386f-c6e7-4d11-8fee-b32e7fb67b81
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

{}
```

### 12. Amazon Simple Queue Service: DeleteQueue

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.DeleteQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/docs-demo-events"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 7b015c10-664a-4143-a588-c0b8c71f13f7
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 51 operations, 14 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### ActivateEventSource

Activates a partner event source that has been deactivated.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ActivateEventSource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 93c4fb50-5aea-4cd0-9d25-4b1a5d98b2fe
content-length: 217
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'name' failed to satisfy constraint: Member must satisfy regular expression pattern: aws\\.partner(/[\\.\\-_A-Za-z0-9]+){2,}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CancelReplay

Cancels the specified replay.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.CancelReplay
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ReplayName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 91d5703a-e09e-40d4-a45c-afc0c9264572
content-length: 81
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Replay example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateApiDestination

Creates an API destination, which is an HTTP invocation endpoint configured as a target for events.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.CreateApiDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ConnectionArn": "arn:aws:events:us-east-1:000000000000:example/example",
  "InvocationEndpoint": "example",
  "HttpMethod": "POST"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d5bd4ffb-16c3-447b-aed3-803e054e80f7
content-length: 340
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:events:us-east-1:000000000000:example/example' at 'connectionArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws([a-z]|\\-)*:events:([a-z]|\\d|\\-)*:([0-9]{12})?:connection\\/[\\.\\-_A-Za-z0-9]+\\/[\\-A-Za-z0-9]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateArchive

Creates an archive of events with the specified settings.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.CreateArchive
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ArchiveName": "example",
  "EventSourceArn": "arn:aws:events:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 31574eae-df01-4913-badd-d6641daa0c7d
content-length: 122
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "Parameter EventSourceArn is not valid. Reason: Must contain an event bus ARN."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateConnection

Creates a connection.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.CreateConnection
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "AuthorizationType": "BASIC",
  "AuthParameters": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c725e41e-ff49-4b30-ae3e-9d5e84aaf5b5
content-length: 201
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "Failed to create the connection(s). Parameter AuthParameters is not valid. Reason: The value for AuthParameters must include exactly one authorization type."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateEventBus

Creates a new event bus within your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.CreateEventBus
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: bc9c2c0f-a83a-4d6d-8fa5-2d207f4e17e8
content-length: 73
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "EventBusArn": "arn:aws:events:us-east-1:000000000000:event-bus/example"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreatePartnerEventSource

Called by an SaaS partner to create a partner event source.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.CreatePartnerEventSource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Account": "examplexxxxx"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0cef50cf-650c-447f-89c6-296892da0b50
content-length: 339
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'name' failed to satisfy constraint: Member must satisfy regular expression pattern: aws\\.partner(/[\\.\\-_A-Za-z0-9]+){2,}; Value 'examplexxxxx' at 'account' failed to satisfy constraint: Member must satisfy regular expression pattern: \\d{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeactivateEventSource

You can use this operation to temporarily stop receiving events from the specified partner event source.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DeactivateEventSource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0b83909c-2fe9-4647-be5a-db838471d7a8
content-length: 217
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'name' failed to satisfy constraint: Member must satisfy regular expression pattern: aws\\.partner(/[\\.\\-_A-Za-z0-9]+){2,}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeauthorizeConnection

Removes all authorization parameters from the connection.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DeauthorizeConnection
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0ef591e9-2118-45c6-b7bc-f46bdbde305d
content-length: 128
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Failed to deauthorize the connection(s). Connection 'example' does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteApiDestination

Deletes the specified API destination.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DeleteApiDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7700c318-d37e-4a9d-9122-5b92f1c66814
content-length: 136
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Failed to delete the api-destination(s). An api-destination 'example' does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteArchive

Deletes the specified archive.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DeleteArchive
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ArchiveName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b44b1e0a-4f86-4efd-be32-13ffc6f63533
content-length: 82
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Archive example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteConnection

Deletes a connection.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DeleteConnection
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b23f6591-67aa-49a2-b6f5-a3887d373f9b
content-length: 123
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Failed to delete the connection(s). Connection 'example' does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteEventBus

Deletes the specified custom event bus or partner event bus.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DeleteEventBus
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: be2bb9d0-bf29-448f-bec2-c35ae3aaa6e9
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeletePartnerEventSource

This operation is used by SaaS partners to delete a partner event source.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DeletePartnerEventSource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Account": "examplexxxxx"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 106e4978-2fa6-4fc7-be13-b1221f7496a5
content-length: 339
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'name' failed to satisfy constraint: Member must satisfy regular expression pattern: aws\\.partner(/[\\.\\-_A-Za-z0-9]+){2,}; Value 'examplexxxxx' at 'account' failed to satisfy constraint: Member must satisfy regular expression pattern: \\d{12}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteRule

Deletes the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DeleteRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: f15dfa07-35e4-4791-a9ea-c129e957f0de
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeApiDestination

Retrieves details about an API destination.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DescribeApiDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 079d6d91-b632-4346-9777-507bed896b75
content-length: 138
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Failed to describe the api-destination(s). An api-destination 'example' does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeArchive

Retrieves details about an archive.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DescribeArchive
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ArchiveName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d288f61c-b306-4ee4-9a60-63d6f8028541
content-length: 82
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Archive example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeConnection

Retrieves details about a connection.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DescribeConnection
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f98116c6-84c9-40cb-9d51-50e23863c477
content-length: 125
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Failed to describe the connection(s). Connection 'example' does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeEventBus

Displays details about an event bus in your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DescribeEventBus
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6ba8d9fd-bc5c-47ce-9b6a-2b82e32714cb
content-length: 82
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "Name": "default",
  "Arn": "arn:aws:events:us-east-1:000000000000:event-bus/default"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeEventSource

This operation lists details about a partner event source that is shared with your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DescribeEventSource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 211a5a02-143f-4da9-b5f0-6965e11d3d0b
content-length: 217
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'name' failed to satisfy constraint: Member must satisfy regular expression pattern: aws\\.partner(/[\\.\\-_A-Za-z0-9]+){2,}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribePartnerEventSource

An SaaS partner can use this operation to list details about a partner event source that they have created.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DescribePartnerEventSource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f1243fac-6654-4262-9f3f-2146eb947ae8
content-length: 217
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'name' failed to satisfy constraint: Member must satisfy regular expression pattern: aws\\.partner(/[\\.\\-_A-Za-z0-9]+){2,}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeReplay

Retrieves details about a replay.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DescribeReplay
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ReplayName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 42696c85-e6f7-4fdf-aaba-61536857d56e
content-length: 81
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Replay example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeRule

Describes the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DescribeRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ae120d58-707d-4046-9666-ed0c7774c727
content-length: 99
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Rule example does not exist on EventBus default."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisableRule

Disables the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DisableRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 896949a1-96a2-48a0-9d21-9c53b3b2f2fc
content-length: 99
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Rule example does not exist on EventBus default."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableRule

Enables the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.EnableRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3a043e32-c163-4048-9e3d-b707e056db09
content-length: 99
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Rule example does not exist on EventBus default."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListApiDestinations

Retrieves a list of API destination in the account in the current Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ListApiDestinations
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 33663394-d970-4736-bcd9-f904a11ba9de
content-length: 22
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "ApiDestinations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListArchives

Lists your archives.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ListArchives
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4748f916-a4ca-4013-b1d4-7cf7f06dddb5
content-length: 15
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "Archives": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListConnections

Retrieves a list of connections from the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ListConnections
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3d5324b9-5be7-47b5-ba32-2e6a74c58bad
content-length: 18
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "Connections": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListEventBuses

Lists all the event buses in your account, including the default event bus, custom event buses, and partner event buses.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ListEventBuses
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3fdc4fd9-8a7a-47c2-a8f2-ed9879785c4d
content-length: 99
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "EventBuses": [
    {
      "Name": "default",
      "Arn": "arn:aws:events:us-east-1:000000000000:event-bus/default"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListEventSources

You can use this to see all the partner event sources that have been shared with your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ListEventSources
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: dd556d3c-b379-4fe8-a4e3-8b4e814a1f79
content-length: 19
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "EventSources": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListPartnerEventSourceAccounts

An SaaS partner can use this operation to display the Amazon Web Services account ID that a particular partner event source name is associated with.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ListPartnerEventSourceAccounts
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "EventSourceName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b936aff0-3260-476e-bba0-8cbd06c58923
content-length: 228
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'eventSourceName' failed to satisfy constraint: Member must satisfy regular expression pattern: aws\\.partner(/[\\.\\-_A-Za-z0-9]+){2,}"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListPartnerEventSources

An SaaS partner can use this operation to list all the partner event source names that they have created.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ListPartnerEventSources
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "NamePrefix": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ed0a8cca-0fc7-4d65-a9c1-cd0ef223ca9f
content-length: 238
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'namePrefix' failed to satisfy constraint: Member must satisfy regular expression pattern: aws\\.partner/[\\.\\-_A-Za-z0-9]+/[/\\.\\-_A-Za-z0-9]*"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListReplays

Lists your replays.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ListReplays
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d11f5329-f740-45cc-b40e-172cf4f4c53b
content-length: 14
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "Replays": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListRuleNamesByTarget

Lists the rules for the specified target.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ListRuleNamesByTarget
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TargetArn": "arn:aws:events:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 12ea13cd-c246-4d74-8bdd-0d6ecad9d908
content-length: 16
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "RuleNames": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListRules

Lists your Amazon EventBridge rules.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ListRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3a47435e-77e9-4d34-8975-18679a7dd3bf
content-length: 12
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "Rules": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Displays the tags associated with an EventBridge resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:events:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7ae082d7-f12c-4758-90e7-742edcdb6bc2
content-length: 198
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "Parameter ResourceARN is not valid. Reason: \"arn:aws:events:us-east-1:000000000000:example/example\" is not the ARN of an EventBridge rule or event bus."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListTargetsByRule

Lists the targets assigned to the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.ListTargetsByRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Rule": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: af2709c9-2948-458a-858f-557dd70477e9
content-length: 99
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Rule example does not exist on EventBus default."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutEvents

Sends custom events to Amazon EventBridge so that they can be matched to rules.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.PutEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Entries": [
    {}
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: dcbd3b20-fa5a-49a5-a6cb-4505868bb597
content-length: 153
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "FailedEntryCount": 1,
  "Entries": [
    {
      "ErrorCode": "InvalidArgument",
      "ErrorMessage": "Parameter Detail is not valid. Reason: Detail is a required argument."
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutPartnerEvents

This is used by SaaS partners to write events to a customer's partner event bus.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.PutPartnerEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Entries": [
    {}
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5ebeeb3f-a9da-4bb4-a92a-8de1a11dbd98
content-length: 153
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "FailedEntryCount": 1,
  "Entries": [
    {
      "ErrorCode": "InvalidArgument",
      "ErrorMessage": "Parameter Detail is not valid. Reason: Detail is a required argument."
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutPermission

Running PutPermission permits the specified Amazon Web Services account or Amazon Web Services organization to put events to the specified event bus.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.PutPermission
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1a41f6f2-3a78-47d0-aeb3-50f4a2d20d75
content-length: 83
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "Parameter(s) Action must be specified."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutRule

Creates or updates the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.PutRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6cdc64b8-ca69-4e36-a90c-a3928ffb64ab
content-length: 111
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "Parameter(s) EventPattern or ScheduleExpression must be specified."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-putrule) for a successful call.

### PutTargets

Adds the specified targets to the specified rule, or updates the targets if they are already associated with the rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.PutTargets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Rule": "example",
  "Targets": [
    {
      "Id": "example",
      "Arn": "arn:aws:events:us-east-1:000000000000:example/example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9542a865-db62-4d9b-937b-490757670581
content-length: 99
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Rule example does not exist on EventBus default."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-puttargets) for a successful call.

### RemovePermission

Revokes the permission of another Amazon Web Services account to be able to put events to the specified event bus.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.RemovePermission
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 388c3827-53b2-4c92-b79d-60b65ed20f0c
content-length: 88
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "Parameter(s) StatementId must be specified."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RemoveTargets

Removes the specified targets from the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.RemoveTargets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Rule": "example",
  "Ids": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9a22a963-51d9-4385-9ac9-8a5332ba9a9f
content-length: 99
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Rule example does not exist on EventBus default."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#9-removetargets) for a successful call.

### StartReplay

Starts the specified replay.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.StartReplay
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 229
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ReplayName": "example",
  "EventSourceArn": "arn:aws:events:us-east-1:000000000000:example/example",
  "EventStartTime": 1767225600,
  "EventEndTime": 1767225600,
  "Destination": {
    "Arn": "arn:aws:events:us-east-1:000000000000:example/example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 68a9979c-65ee-4ffd-a829-4d0715e50f9b
content-length: 133
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "Parameter EventEndTime is not valid. Reason: EventStartTime must be before EventEndTime."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TagResource

Assigns one or more tags (key-value pairs) to the specified EventBridge resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:events:us-east-1:000000000000:example/example",
  "Tags": [
    {
      "Key": "example",
      "Value": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5879701d-c1e0-4838-bc26-ec813fb2938c
content-length: 198
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "Parameter ResourceARN is not valid. Reason: \"arn:aws:events:us-east-1:000000000000:example/example\" is not the ARN of an EventBridge rule or event bus."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TestEventPattern

Tests whether the specified event pattern matches the provided event.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.TestEventPattern
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "EventPattern": "example",
  "Event": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 23ba5a64-f716-4f97-9c4b-1fafd3cc535f
content-length: 260
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "InvalidEventPatternException",
  "message": "Event pattern is not valid. Reason: Unrecognized token 'example': was expecting (JSON String, Number, Array, Object or token 'null', 'true' or 'false')\n at [Source: (String)\"example\"; line: 1, column: 1]"
}
```

`400` `InvalidEventPatternException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-testeventpattern) for a successful call.

### UntagResource

Removes one or more tags from the specified EventBridge resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:events:us-east-1:000000000000:example/example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ad3c4413-e3f3-4c02-9957-03ed0b98006b
content-length: 198
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ValidationException",
  "message": "Parameter ResourceARN is not valid. Reason: \"arn:aws:events:us-east-1:000000000000:example/example\" is not the ARN of an EventBridge rule or event bus."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateApiDestination

Updates an API destination.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.UpdateApiDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 93803ec3-aa15-4756-970e-a77519ef2264
content-length: 136
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Failed to update the api-destination(s). An api-destination 'example' does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateArchive

Updates the specified archive.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.UpdateArchive
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ArchiveName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ea124f4a-0d1b-4755-94a6-6dca7bd70420
content-length: 82
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Archive example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateConnection

Updates settings for a connection.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.UpdateConnection
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 63415eec-7c6c-4407-94b6-78930440f10b
content-length: 123
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Failed to update the connection(s). Connection 'example' does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
