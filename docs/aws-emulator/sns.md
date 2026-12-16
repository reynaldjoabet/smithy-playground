# Amazon Simple Notification Service

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `SNS`
- **sigv4 signing name:** `sns`
- **Endpoint prefix:** `sns`
- **ARN namespace:** `sns`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `sns`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListTopics`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:sns" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-www-form-urlencoded; charset=utf-8' \
  --data-binary 'Action=ListTopics&Version=2010-03-31' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Fan a message out from an SNS topic to an SQS queue, then read it from the queue. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. Amazon Simple Queue Service: CreateQueue

An SQS queue to subscribe to the topic.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.CreateQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "order-events"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 45e4e039-1624-4405-927a-d81f12d953e2
content-length: 63
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/order-events"
}
```

### 2. Amazon Simple Queue Service: GetQueueAttributes

SNS addresses the queue by ARN, so read it back.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.GetQueueAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/order-events",
  "AttributeNames": [
    "QueueArn"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 70d01cf6-0aa1-4b8e-996f-19fec3cd9ff4
content-length: 77
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "Attributes": {
    "QueueArn": "arn:aws:sqs:us-east-1:000000000000:order-events"
  }
}
```

### 3. CreateTopic

The topic's ARN is the handle every later call uses.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTopic
&Version=2010-03-31
&Name=order-events
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 295
date: Wed, 16 Dec 2026 09:58:32 GMT

<CreateTopicResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <CreateTopicResult>
    <TopicArn>arn:aws:sns:us-east-1:000000000000:order-events</TopicArn>
  </CreateTopicResult>
  <ResponseMetadata>
    <RequestId>66fd94b3-fba6-471a-b97f-1e4266a9a1fc</RequestId>
  </ResponseMetadata>
</CreateTopicResponse>
```

### 4. Amazon Simple Queue Service: SetQueueAttributes

As in AWS, SNS may only deliver into a queue whose access policy allows the topic to `sqs:SendMessage`. Without this step the publish succeeds but nothing reaches the queue.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.SetQueueAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 420
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/order-events",
  "Attributes": {
    "Policy": "{\"Version\": \"2012-10-17\", \"Statement\": [{\"Effect\": \"Allow\", \"Principal\": {\"Service\": \"sns.amazonaws.com\"}, \"Action\": \"sqs:SendMessage\", \"Resource\": \"arn:aws:sqs:us-east-1:000000000000:order-events\", \"Condition\": {\"ArnEquals\": {\"aws:SourceArn\": \"arn:aws:sns:us-east-1:000000000000:order-events\"}}}]}"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: d90c036f-dd88-48f4-a4ff-f7b762933be1
content-length: 2
date: Wed, 16 Dec 2026 09:58:32 GMT

{}
```

### 5. Subscribe

An SQS subscription is confirmed immediately, so the response returns a real subscription ARN rather than `pending confirmation`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 209
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Subscribe
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aorder-events
&Protocol=sqs
&Endpoint=arn%3Aaws%3Asqs%3Aus-east-1%3A000000000000%3Aorder-events
&ReturnSubscriptionArn=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 338
date: Wed, 16 Dec 2026 09:58:32 GMT

<SubscribeResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <SubscribeResult>
    <SubscriptionArn>arn:aws:sns:us-east-1:000000000000:order-events:8dd9f9d1-5b3d-4f1b-ad56-b6b5171393fc</SubscriptionArn>
  </SubscribeResult>
  <ResponseMetadata>
    <RequestId>58f9e78a-eb7b-42f5-b1e0-384060b66420</RequestId>
  </ResponseMetadata>
</SubscribeResponse>
```

### 6. Publish

Publishing returns a message id; delivery to each subscriber happens after the call returns.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 187
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Publish
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aorder-events
&Message=%7B%22orderId%22%3A%2042%2C%20%22status%22%3A%20%22shipped%22%7D
&Subject=order
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 270
date: Wed, 16 Dec 2026 09:58:32 GMT

<PublishResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <PublishResult>
    <MessageId>63aa9411-3f4c-4e62-be00-5724198fe6e9</MessageId>
  </PublishResult>
  <ResponseMetadata>
    <RequestId>6f774871-f791-4f81-82b6-e8e94e4e0b35</RequestId>
  </ResponseMetadata>
</PublishResponse>
```

### 7. Amazon Simple Queue Service: ReceiveMessage

The message arrives in the queue wrapped in an SNS notification envelope (`Type`, `TopicArn`, `Message`, signature fields).

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.ReceiveMessage
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/order-events",
  "WaitTimeSeconds": 2
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: b7148e03-3227-4a76-96df-bef272f668ca
content-length: 1318
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "Messages": [
    {
      "MessageId": "8274cdad-5e09-42e5-b986-f972d0c19b66",
      "ReceiptHandle": "MTMzMjMyMzEtYWZhMi00OThhLWE2MDMtMGMzOGY4YjRlNDEwIDg4MTI5ZGQ5LWZiNDAtNGU2Ny1hNTg0LTM4ZGU0ODJlOGViYSBhcm46YXdzOnNxczp1cy1lYXN0LTE6MDAwMDAwMDAwMDAwOm9yZGVyLWV2ZW50cw==",
      "MD5OfBody": "5dd3955de8d57977987e2ae625d5594b",
      "Body": "{\n  \"Type\" : \"Notification\",\n  \"MessageId\" : \"63aa9411-3f4c-4e62-be00-5724198fe6e9\",\n  \"TopicArn\" : \"arn:aws:sns:us-east-1:000000000000:order-events\",\n  \"Subject\" : \"order\",\n  \"Message\" : \"{\\\"orderId\\\": 42, \\\"status\\\": \\\"shipped\\\"}\",\n  \"Timestamp\" : \"2026-12-16T09:58:32.278Z\",\n  \"SignatureVersion\" : \"1\",\n  \"Signature\" : \"mpVlGLzzO9FJxGLpSzw1zn1qkTpDo/hLiwayi/AFbKcsPqpFxV8YnTr0IJIMKnzi6YO73sC6S3oGbvqzA2olFhbR5DmlHfPOATNDAlvUCrPXfFxbxprk643rARmYtly10ZOunixoEQ7KHWKR8BH9nlxdMV09ZLXAc03BANQd3AzbA6Cc7v03cHvp2uPmiCuwMMygsZ1pU0rKZPH3qSwZpbNosDW72oVs6crS70aI9QIw1YGQtE/ld4rXKj0TTHAAkRjj09PHgn7CtGH3iNVnbt2LzAFXfNiuzUzCyD5sK7hb/p7kqSHb+pmLr2i1RecTQ4Zfv1hBx8z640kNR6sTgA==\",\n  \"SigningCertURL\" : \"https://127.0.0.1:9297/SimpleNotificationService-6b6f9caa9c6d1833a479099a7faf68b0.pem\",\n  \"UnsubscribeURL\" : \"https://127.0.0.1:9297/?Action=Unsubscribe&SubscriptionArn=arn:aws:sns:us-east-1:000000000000:order-events:8dd9f9d1-5b3d-4f1b-ad56-b6b5171393fc\"\n}"
    }
  ]
}
```

### 8. Unsubscribe

Removes the subscription.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Unsubscribe
&Version=2010-03-31
&SubscriptionArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aorder-events%3A24404949-7f8b-4991-a87f-f3e740c2aa88
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 227
date: Wed, 16 Dec 2026 09:58:32 GMT

<UnsubscribeResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <UnsubscribeResult></UnsubscribeResult>
  <ResponseMetadata>
    <RequestId>14f665a7-262c-4789-b46f-06e0e83aedca</RequestId>
  </ResponseMetadata>
</UnsubscribeResponse>
```

### 9. DeleteTopic

Deletes the topic.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTopic
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aorder-events
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 227
date: Wed, 16 Dec 2026 09:58:32 GMT

<DeleteTopicResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <DeleteTopicResult></DeleteTopicResult>
  <ResponseMetadata>
    <RequestId>bf674534-2856-4ad1-9390-d78287258c4c</RequestId>
  </ResponseMetadata>
</DeleteTopicResponse>
```

### 10. Amazon Simple Queue Service: DeleteQueue

Cleans up the queue.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.DeleteQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/order-events"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: b686d69b-8f21-4186-a2d6-16bd903cd2a9
content-length: 2
date: Wed, 16 Dec 2026 09:58:32 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 42 operations, 0 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AddPermission

Adds a statement to a topic's access control policy, granting access for the specified Amazon Web Services accounts to the specified actions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 188
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddPermission
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Label=example
&AWSAccountId.member.1=example
&ActionName.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a4646dcd-e47e-4c87-a78d-0499caa066b1
content-length: 224
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: AddPermission&#xA;</Message>
  </Error>
  <RequestId>a4646dcd-e47e-4c87-a78d-0499caa066b1</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CheckIfPhoneNumberIsOptedOut

Accepts a phone number and indicates whether the phone holder has opted out of receiving SMS messages from your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CheckIfPhoneNumberIsOptedOut
&Version=2010-03-31
&phoneNumber=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 720032dc-f25a-402c-b00b-d0a42f1da164
content-length: 239
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: CheckIfPhoneNumberIsOptedOut&#xA;</Message>
  </Error>
  <RequestId>720032dc-f25a-402c-b00b-d0a42f1da164</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ConfirmSubscription

Verifies an endpoint owner's intent to receive messages by validating the token sent to the endpoint by an earlier Subscribe action.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ConfirmSubscription
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Token=<redacted>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5329251a-d355-4878-96fb-d8645ee00717
content-length: 230
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ConfirmSubscription&#xA;</Message>
  </Error>
  <RequestId>5329251a-d355-4878-96fb-d8645ee00717</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CreatePlatformApplication

Creates a platform application object for one of the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging), to which devices and mobile apps may register.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePlatformApplication
&Version=2010-03-31
&Name=example
&Platform=example
&Attributes.entry.1.key=key
&Attributes.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f1a3cc2f-dc43-413c-bfde-9f333cfd508c
content-length: 236
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: CreatePlatformApplication&#xA;</Message>
  </Error>
  <RequestId>f1a3cc2f-dc43-413c-bfde-9f333cfd508c</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CreatePlatformEndpoint

Creates an endpoint for a device and mobile app on one of the supported push notification services, such as GCM (Firebase Cloud Messaging) and APNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 160
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePlatformEndpoint
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Token=<redacted>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fbe6e4a5-c74e-43a8-8b44-ae0df100000b
content-length: 233
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: CreatePlatformEndpoint&#xA;</Message>
  </Error>
  <RequestId>fbe6e4a5-c74e-43a8-8b44-ae0df100000b</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CreateSMSSandboxPhoneNumber

Adds a destination phone number to an Amazon Web Services account in the SMS sandbox and sends a one-time password (OTP) to that phone number.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSMSSandboxPhoneNumber
&Version=2010-03-31
&PhoneNumber=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a2f2774f-3c33-4087-a1be-79ebbb49b0f1
content-length: 238
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: CreateSMSSandboxPhoneNumber&#xA;</Message>
  </Error>
  <RequestId>a2f2774f-3c33-4087-a1be-79ebbb49b0f1</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CreateTopic

Creates a topic to which notifications can be published.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTopic
&Version=2010-03-31
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0dd6e78f-7fcf-49b3-9c9b-fa52ac98d135
content-length: 222
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: CreateTopic&#xA;</Message>
  </Error>
  <RequestId>0dd6e78f-7fcf-49b3-9c9b-fa52ac98d135</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#3-createtopic) for a successful call.

### DeleteEndpoint

Deletes the endpoint for a device and mobile app from Amazon SNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 117
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteEndpoint
&Version=2010-03-31
&EndpointArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b0d7c050-6384-4321-a492-a26bd8f92742
content-length: 225
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: DeleteEndpoint&#xA;</Message>
  </Error>
  <RequestId>b0d7c050-6384-4321-a492-a26bd8f92742</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### DeletePlatformApplication

Deletes a platform application object for one of the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePlatformApplication
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 55c7d532-50cb-4dc2-8761-d4659e4cea43
content-length: 236
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: DeletePlatformApplication&#xA;</Message>
  </Error>
  <RequestId>55c7d532-50cb-4dc2-8761-d4659e4cea43</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### DeleteSMSSandboxPhoneNumber

Deletes an Amazon Web Services account's verified or pending phone number from the SMS sandbox.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSMSSandboxPhoneNumber
&Version=2010-03-31
&PhoneNumber=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9f383da3-41a4-4e49-89d1-81b3fcb498de
content-length: 238
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: DeleteSMSSandboxPhoneNumber&#xA;</Message>
  </Error>
  <RequestId>9f383da3-41a4-4e49-89d1-81b3fcb498de</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### DeleteTopic

Deletes a topic and all its subscriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTopic
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b1116f4e-2963-43b3-bd5b-443c3e8e40fc
content-length: 222
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: DeleteTopic&#xA;</Message>
  </Error>
  <RequestId>b1116f4e-2963-43b3-bd5b-443c3e8e40fc</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#9-deletetopic) for a successful call.

### GetDataProtectionPolicy

Amazon SNS message data protection is no longer available to new customers.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetDataProtectionPolicy
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0f03eb60-b127-4515-8ef3-7e566e3d5abe
content-length: 234
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetDataProtectionPolicy&#xA;</Message>
  </Error>
  <RequestId>0f03eb60-b127-4515-8ef3-7e566e3d5abe</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetEndpointAttributes

Retrieves the endpoint attributes for a device on one of the supported push notification services, such as GCM (Firebase Cloud Messaging) and APNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetEndpointAttributes
&Version=2010-03-31
&EndpointArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: abbe9d61-78ce-4a56-9061-0ff4fa525918
content-length: 232
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetEndpointAttributes&#xA;</Message>
  </Error>
  <RequestId>abbe9d61-78ce-4a56-9061-0ff4fa525918</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetPlatformApplicationAttributes

Retrieves the attributes of the platform application object for the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetPlatformApplicationAttributes
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6f79d395-4f88-4efb-8f50-4438e0d89e04
content-length: 243
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetPlatformApplicationAttributes&#xA;</Message>
  </Error>
  <RequestId>6f79d395-4f88-4efb-8f50-4438e0d89e04</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetSMSAttributes

Returns the settings for sending SMS messages from your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSMSAttributes
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 59f1452e-e124-46ca-80fb-d6742eadc729
content-length: 227
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetSMSAttributes&#xA;</Message>
  </Error>
  <RequestId>59f1452e-e124-46ca-80fb-d6742eadc729</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetSMSSandboxAccountStatus

Retrieves the SMS sandbox status for the calling Amazon Web Services account in the target Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSMSSandboxAccountStatus
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 55fbfecc-7fc0-4bf8-9d04-485030a13da3
content-length: 237
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetSMSSandboxAccountStatus&#xA;</Message>
  </Error>
  <RequestId>55fbfecc-7fc0-4bf8-9d04-485030a13da3</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetSubscriptionAttributes

Returns all of the properties of a subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSubscriptionAttributes
&Version=2010-03-31
&SubscriptionArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b78c5f9c-acfe-4bc8-9991-85ce255db8ce
content-length: 236
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetSubscriptionAttributes&#xA;</Message>
  </Error>
  <RequestId>b78c5f9c-acfe-4bc8-9991-85ce255db8ce</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetTopicAttributes

Returns all of the properties of a topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTopicAttributes
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4aaa4845-c23b-481b-81e1-d63569576445
content-length: 229
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetTopicAttributes&#xA;</Message>
  </Error>
  <RequestId>4aaa4845-c23b-481b-81e1-d63569576445</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListEndpointsByPlatformApplication

Lists the endpoints and endpoint attributes for devices in a supported push notification service, such as GCM (Firebase Cloud Messaging) and APNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListEndpointsByPlatformApplication
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2cd2da18-cce1-47d7-b188-84ca2ab9a432
content-length: 245
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListEndpointsByPlatformApplication&#xA;</Message>
  </Error>
  <RequestId>2cd2da18-cce1-47d7-b188-84ca2ab9a432</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListOriginationNumbers

Lists the calling Amazon Web Services account's dedicated origination numbers and their metadata.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListOriginationNumbers
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 22b03d20-1316-40bd-847e-e078510dbfb6
content-length: 233
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListOriginationNumbers&#xA;</Message>
  </Error>
  <RequestId>22b03d20-1316-40bd-847e-e078510dbfb6</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListPhoneNumbersOptedOut

Returns a list of phone numbers that are opted out, meaning you cannot send SMS messages to them.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPhoneNumbersOptedOut
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 89eecc29-9ad8-4802-9878-c897ee30eb19
content-length: 235
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListPhoneNumbersOptedOut&#xA;</Message>
  </Error>
  <RequestId>89eecc29-9ad8-4802-9878-c897ee30eb19</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListPlatformApplications

Lists the platform application objects for the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPlatformApplications
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2713531c-a364-496f-a66c-f0070fa2c5d5
content-length: 235
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListPlatformApplications&#xA;</Message>
  </Error>
  <RequestId>2713531c-a364-496f-a66c-f0070fa2c5d5</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListSMSSandboxPhoneNumbers

Lists the calling Amazon Web Services account's current verified and pending destination phone numbers in the SMS sandbox.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSMSSandboxPhoneNumbers
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ef07a287-56a1-4b3a-b816-94b1cad63658
content-length: 237
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListSMSSandboxPhoneNumbers&#xA;</Message>
  </Error>
  <RequestId>ef07a287-56a1-4b3a-b816-94b1cad63658</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListSubscriptions

Returns a list of the requester's subscriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSubscriptions
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f69b3dde-0f0b-41b6-8015-361919d8f46a
content-length: 228
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListSubscriptions&#xA;</Message>
  </Error>
  <RequestId>f69b3dde-0f0b-41b6-8015-361919d8f46a</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListSubscriptionsByTopic

Returns a list of the subscriptions to a specific topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSubscriptionsByTopic
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c7ad2602-32fc-474f-8a30-d6d6ab020c4d
content-length: 235
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListSubscriptionsByTopic&#xA;</Message>
  </Error>
  <RequestId>c7ad2602-32fc-474f-8a30-d6d6ab020c4d</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListTagsForResource

List all tags added to the specified Amazon SNS topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTagsForResource
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: eedddb1e-f0be-4c8c-8c8a-450baa3d8bee
content-length: 230
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListTagsForResource&#xA;</Message>
  </Error>
  <RequestId>eedddb1e-f0be-4c8c-8c8a-450baa3d8bee</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListTopics

Returns a list of the requester's topics.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTopics
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 84fb41da-1d98-4abe-8e4e-7f3206bd6dae
content-length: 221
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListTopics&#xA;</Message>
  </Error>
  <RequestId>84fb41da-1d98-4abe-8e4e-7f3206bd6dae</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### OptInPhoneNumber

Use this request to opt in a phone number that is opted out, which enables you to resume sending SMS messages to the number.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=OptInPhoneNumber
&Version=2010-03-31
&phoneNumber=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 556c4a67-cd47-416d-b4bd-0d6e83af29f2
content-length: 227
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: OptInPhoneNumber&#xA;</Message>
  </Error>
  <RequestId>556c4a67-cd47-416d-b4bd-0d6e83af29f2</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### Publish

Sends a message to an Amazon SNS topic, a text message (SMS message) directly to a phone number, or a message to a mobile platform endpoint (when you specify the TargetArn ).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Publish
&Version=2010-03-31
&Message=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 365e3526-20f8-4fe1-95f4-a366d88141fb
content-length: 218
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: Publish&#xA;</Message>
  </Error>
  <RequestId>365e3526-20f8-4fe1-95f4-a366d88141fb</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#6-publish) for a successful call.

### PublishBatch

Publishes up to 10 messages to the specified topic in a single batch.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 213
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PublishBatch
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&PublishBatchRequestEntries.member.1.Id=example
&PublishBatchRequestEntries.member.1.Message=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5a2d2712-567d-498f-950e-f4480af0e18a
content-length: 223
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: PublishBatch&#xA;</Message>
  </Error>
  <RequestId>5a2d2712-567d-498f-950e-f4480af0e18a</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### PutDataProtectionPolicy

Amazon SNS message data protection is no longer available to new customers.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 156
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutDataProtectionPolicy
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&DataProtectionPolicy=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ab136602-bcae-41b6-8b98-fb10e4f0c32a
content-length: 234
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: PutDataProtectionPolicy&#xA;</Message>
  </Error>
  <RequestId>ab136602-bcae-41b6-8b98-fb10e4f0c32a</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### RemovePermission

Removes a statement from a topic's access control policy.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemovePermission
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Label=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 27707066-8035-4c19-aeb3-4d13ac05ad73
content-length: 227
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: RemovePermission&#xA;</Message>
  </Error>
  <RequestId>27707066-8035-4c19-aeb3-4d13ac05ad73</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetEndpointAttributes

Sets the attributes for an endpoint for a device on one of the supported push notification services, such as GCM (Firebase Cloud Messaging) and APNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 186
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetEndpointAttributes
&Version=2010-03-31
&EndpointArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Attributes.entry.1.key=key
&Attributes.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ff74c888-d153-4444-9093-4361a6c917d4
content-length: 232
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: SetEndpointAttributes&#xA;</Message>
  </Error>
  <RequestId>ff74c888-d153-4444-9093-4361a6c917d4</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetPlatformApplicationAttributes

Sets the attributes of the platform application object for the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 208
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetPlatformApplicationAttributes
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Attributes.entry.1.key=key
&Attributes.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ed852dd8-e5cf-401c-a85e-ccdc339bdb72
content-length: 243
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: SetPlatformApplicationAttributes&#xA;</Message>
  </Error>
  <RequestId>ed852dd8-e5cf-401c-a85e-ccdc339bdb72</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetSMSAttributes

Use this request to set the default settings for sending SMS messages and receiving daily SMS usage reports.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSMSAttributes
&Version=2010-03-31
&attributes.entry.1.key=key
&attributes.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c30ef10f-025a-4af8-84a1-e7cb304c585a
content-length: 227
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: SetSMSAttributes&#xA;</Message>
  </Error>
  <RequestId>c30ef10f-025a-4af8-84a1-e7cb304c585a</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetSubscriptionAttributes

Allows a subscription owner to set an attribute of the subscription to a new value.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSubscriptionAttributes
&Version=2010-03-31
&SubscriptionArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&AttributeName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 080102ea-676a-4223-9d5b-34e2b78e9810
content-length: 236
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: SetSubscriptionAttributes&#xA;</Message>
  </Error>
  <RequestId>080102ea-676a-4223-9d5b-34e2b78e9810</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetTopicAttributes

Allows a topic owner to set an attribute of the topic to a new value.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetTopicAttributes
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&AttributeName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2d28bb73-613b-4f26-9a1c-dcc088db864b
content-length: 229
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: SetTopicAttributes&#xA;</Message>
  </Error>
  <RequestId>2d28bb73-613b-4f26-9a1c-dcc088db864b</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### Subscribe

Subscribes an endpoint to an Amazon SNS topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 127
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Subscribe
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Protocol=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4a96bec6-8625-485b-b92b-fdc6bace405b
content-length: 220
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: Subscribe&#xA;</Message>
  </Error>
  <RequestId>4a96bec6-8625-485b-b92b-fdc6bace405b</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#5-subscribe) for a successful call.

### TagResource

Add tags to the specified Amazon SNS topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagResource
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 267666f3-a1d8-4b89-9dcd-3f6657907362
content-length: 222
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: TagResource&#xA;</Message>
  </Error>
  <RequestId>267666f3-a1d8-4b89-9dcd-3f6657907362</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### Unsubscribe

Deletes a subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Unsubscribe
&Version=2010-03-31
&SubscriptionArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4553a552-63e7-445b-ab09-f4b4e022d288
content-length: 222
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: Unsubscribe&#xA;</Message>
  </Error>
  <RequestId>4553a552-63e7-445b-ab09-f4b4e022d288</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#8-unsubscribe) for a successful call.

### UntagResource

Remove tags from the specified Amazon SNS topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagResource
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&TagKeys.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4fa85bfd-1d6a-4029-bbd7-418a19851871
content-length: 224
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: UntagResource&#xA;</Message>
  </Error>
  <RequestId>4fa85bfd-1d6a-4029-bbd7-418a19851871</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### VerifySMSSandboxPhoneNumber

Verifies a destination phone number with a one-time password (OTP) for the calling Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=VerifySMSSandboxPhoneNumber
&Version=2010-03-31
&PhoneNumber=1
&OneTimePassword=10000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2ff5a91e-ef0f-49a9-a7ac-f50db37c6541
content-length: 238
date: Wed, 16 Dec 2026 09:58:32 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: VerifySMSSandboxPhoneNumber&#xA;</Message>
  </Error>
  <RequestId>2ff5a91e-ef0f-49a9-a7ac-f50db37c6541</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/sns/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with a form-encoded body: `Action` names the operation, `Version` the API version, and every input member is a flattened key such as `Tags.member.1.Key`.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon Simple Notification Service answers in AWS: XML wrapped in `<OperationResponse><OperationResult>`. Errors captured on this page are an XML document rooted at `<ErrorResponse>`.

### Other services involved

The walkthrough also called [Amazon Simple Queue Service](sqs.md). They are separate services behind the same endpoint, sharing one account and one in-memory engine, so a resource created through one is immediately visible to the other.
