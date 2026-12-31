# Amazon EventBridge (CloudWatch Events)

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `CloudWatch Events`
- **sigv4 signing name:** `events`
- **Endpoint prefix:** `events`
- **ARN namespace:** `events`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `events`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261231T201357Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: eb442dca-a769-4362-9c84-2de0e774f78c
content-length: 75
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "docs-demo-events"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: a6dd30bb-3cc3-4646-aff2-fbdc9b749d12
content-length: 67
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: af031e74-d438-43df-be24-e45a80a9833b
content-length: 81
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: a89b0ae3-56cf-4c13-a14f-083873125c08
content-length: 79
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 224a54c9-e767-491f-a761-a71479870760
content-length: 41
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 7e93e0a6-2e90-4e84-a1a8-476189526d45
content-length: 85
date: Thu, 31 Dec 2026 20:13:57 GMT

{
  "FailedEntryCount": 0,
  "Entries": [
    {
      "EventId": "18f66fcf-5be2-a347-0000-00000000000b"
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
X-Amz-Date: 20261231T201357Z
Content-Length: 333
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "EventPattern": "{\"source\":[\"docs.demo.orders\"],\"detail-type\":[\"OrderPlaced\"]}",
  "Event": "{\"id\":\"1\",\"account\":\"000000000000\",\"source\":\"docs.demo.orders\",\"time\":\"2026-01-01T00:00:00Z\",\"region\":\"us-east-1\",\"resources\":[],\"detail-type\":\"OrderPlaced\",\"detail\":{\"orderId\":\"o-42\",\"amount\":19.99}}"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 13d27cb5-a2cd-482b-9529-112e76016e06
content-length: 15
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 334
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "EventPattern": "{\"source\":[\"docs.demo.orders\"],\"detail-type\":[\"OrderPlaced\"]}",
  "Event": "{\"id\":\"1\",\"account\":\"000000000000\",\"source\":\"docs.demo.orders\",\"time\":\"2026-01-01T00:00:00Z\",\"region\":\"us-east-1\",\"resources\":[],\"detail-type\":\"OrderShipped\",\"detail\":{\"orderId\":\"o-42\",\"amount\":19.99}}"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1aaf89cd-788c-4ed4-9456-ae11cd74255f
content-length: 16
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: f4a4315e-3f6a-4647-900f-ba41fde1c700
content-length: 41
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "order-placed",
  "EventBusName": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 24421b6d-6fab-4fbf-ba67-96285ac43e98
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

{}
```

### 11. DeleteEventBus

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSEvents.DeleteEventBus
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201357Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 32888a63-c0e0-4dd2-97d7-2cf2669b03a4
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

{}
```

### 12. Amazon Simple Queue Service: DeleteQueue

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.DeleteQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201357Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/docs-demo-events"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: e0c69c5f-f564-4909-9264-186b24af1917
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: dd2b4bf7-2098-41d3-a517-2cd877b23547
content-length: 217
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ReplayName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c625e206-e69b-4a77-99b8-8357944cfa87
content-length: 81
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 0a51fe81-01d8-4b4d-ad37-b341526496b6
content-length: 342
date: Thu, 31 Dec 2026 20:13:57 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:events:us-east-1:000000000000:example/example' at 'connectionArn' failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws([a-z]|\\-)*:events:([a-z]|\\d|\\-)*:([0-9]{12})?:connection\\/[\\.\\-_A-Za-z0-9]+\\/[\\-A-Za-z0-9]+$"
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
X-Amz-Date: 20261231T201357Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ArchiveName": "example",
  "EventSourceArn": "arn:aws:events:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 45009eb1-1ede-4b79-b7fc-5286ba748980
content-length: 122
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "AuthorizationType": "BASIC",
  "AuthParameters": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e6cbca26-09b8-4041-abd8-359f3a06bd6c
content-length: 201
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: b8b50aeb-cc42-4f00-83ef-6de3f8cd5a27
content-length: 73
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Account": "examplexxxxx"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9a504219-f754-40f0-b7b1-2869bed39fb5
content-length: 339
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9beeac70-c789-4230-bb2d-66aca93b5aeb
content-length: 217
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4570963a-569b-469e-9ab4-5c4b92879a42
content-length: 128
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d08c07db-e6f3-464f-a3c4-e24febd3d29d
content-length: 136
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ArchiveName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f66c81b4-2045-40dc-9baa-cbd46b3c7ed1
content-length: 82
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 44ea9ee4-8e43-4f66-89cb-6b7d28bae52d
content-length: 123
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a2e1589b-8a7d-49f0-a4e5-9a853559379c
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Account": "examplexxxxx"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 16c861a0-5755-4494-95b8-6b534a5d8da4
content-length: 339
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d5f8c2bb-298a-489c-b8d4-11590078fabd
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 29d0e8aa-7a6e-454f-973b-46a68cc8b51a
content-length: 138
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ArchiveName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e8cb3402-9983-40cb-bc05-b22ecf1c0804
content-length: 82
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0273bc7f-c175-4705-a274-ed08934712d2
content-length: 125
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a51c5915-25af-4b6b-89c7-dd2d0e26d713
content-length: 82
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1219a205-2446-4df0-b041-7942049a80b2
content-length: 217
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: adeedb82-e358-44e3-94a7-bd56660ec679
content-length: 217
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ReplayName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0eb41c08-8761-4314-98b8-7e5e7ee5a0f9
content-length: 81
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5efd0556-694b-473a-8a53-179189c609d0
content-length: 99
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f5b57b94-ef88-4acb-a55e-b98ca8764f18
content-length: 99
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f36a0c0e-bc75-4f81-b968-b5f5a2cf243b
content-length: 99
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 90cf3d1b-82c6-41fc-8647-a42b9b0ec692
content-length: 22
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6b6b0d4f-d784-437b-8546-e36f8d375526
content-length: 15
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: f574e229-16f0-414f-baff-76b8d2e3fcf3
content-length: 18
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: b0c747da-6954-4830-89ac-eb430473a63e
content-length: 99
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 799d1114-13c3-4b48-86b6-0139bed51994
content-length: 19
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "EventSourceName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 51c28f3e-50df-4bcd-bcdc-7056a115558c
content-length: 228
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "NamePrefix": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a9d830a4-3e67-40e4-bd1c-33c035fbccae
content-length: 238
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 78a22e98-7591-4f58-9c5e-ac94b20d1ff5
content-length: 14
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TargetArn": "arn:aws:events:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a278d24c-dcdf-4c0a-9ca2-3ddaac9738d5
content-length: 16
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: cd828cd6-681c-4abc-b867-9821d34d9086
content-length: 12
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:events:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1bfb6a0b-fa6c-477c-b99d-d925ae77390e
content-length: 198
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Rule": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e5ee1c44-ea95-493d-9e8a-3ab084ab407f
content-length: 99
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Entries": [
    {}
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: e68a9a25-bc54-4440-a8a5-ee3107fb2f2a
content-length: 153
date: Thu, 31 Dec 2026 20:13:57 GMT

{
  "FailedEntryCount": 1,
  "Entries": [
    {
      "ErrorCode": "InvalidArgument",
      "ErrorMessage": "Parameter Source is not valid. Reason: Source is a required argument."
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
X-Amz-Date: 20261231T201357Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Entries": [
    {}
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 222cf045-aeed-44f5-853b-637e4eea7529
content-length: 153
date: Thu, 31 Dec 2026 20:13:57 GMT

{
  "FailedEntryCount": 1,
  "Entries": [
    {
      "ErrorCode": "InvalidArgument",
      "ErrorMessage": "Parameter Source is not valid. Reason: Source is a required argument."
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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 811db6d0-3c16-4e4f-8437-4c93ff9dc706
content-length: 83
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d4d6e5cb-67e8-4715-82b0-4a6d91e19e65
content-length: 111
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 463df210-f610-473c-a2cd-307d076905c3
content-length: 99
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2fe8e8ba-75fb-4833-8b68-5d5438407750
content-length: 88
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 96704286-8b20-4ec2-b8ab-82b028a353ca
content-length: 99
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 229
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 7bed513a-25ec-4272-937d-ff9a72d4f5e5
content-length: 133
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: c1888b4d-b678-4a8c-a61e-48a05aae6632
content-length: 198
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "EventPattern": "example",
  "Event": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 74b7d1ee-bf52-4fb5-a99e-e7fa35442a9c
content-length: 260
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 2786c9bb-052d-4e61-a4e1-4467a4d89f5a
content-length: 198
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a9dae8a3-e909-4339-bed2-4ccd304e1f71
content-length: 136
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ArchiveName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b26e248c-e164-4a7b-8fee-a55e2b281036
content-length: 82
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/events/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f6d6a635-1af4-4a96-b918-232e66574ead
content-length: 123
date: Thu, 31 Dec 2026 20:13:57 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Failed to update the connection(s). Connection 'example' does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
