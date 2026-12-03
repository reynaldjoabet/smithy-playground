# Amazon Simple Notification Service

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `SNS`
- **sigv4 signing name:** `sns`
- **Endpoint prefix:** `sns`
- **ARN namespace:** `sns`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `sns`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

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
X-Amz-Date: 20261203T155719Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "order-events"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 4fb18899-67db-4f87-96a6-10a538f29e3c
content-length: 63
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 7b30bacd-a4fe-4b80-8179-d8a6be1552e5
content-length: 77
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTopic
&Version=2010-03-31
&Name=order-events
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 295
date: Thu, 03 Dec 2026 15:57:19 GMT

<CreateTopicResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <CreateTopicResult>
    <TopicArn>arn:aws:sns:us-east-1:000000000000:order-events</TopicArn>
  </CreateTopicResult>
  <ResponseMetadata>
    <RequestId>fad3af89-31c1-45cc-aab0-4798e81f74f8</RequestId>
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
X-Amz-Date: 20261203T155719Z
Content-Length: 420
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: b88af9b8-b2f9-4c9d-85b1-1478cb8f68c0
content-length: 2
date: Thu, 03 Dec 2026 15:57:19 GMT

{}
```

### 5. Subscribe

An SQS subscription is confirmed immediately, so the response returns a real subscription ARN rather than `pending confirmation`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 209
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 03 Dec 2026 15:57:19 GMT

<SubscribeResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <SubscribeResult>
    <SubscriptionArn>arn:aws:sns:us-east-1:000000000000:order-events:5269f40d-a157-4201-b267-98dc3107748e</SubscriptionArn>
  </SubscribeResult>
  <ResponseMetadata>
    <RequestId>b86a73fd-1f3d-4e76-a857-bb71acc36c72</RequestId>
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
X-Amz-Date: 20261203T155719Z
Content-Length: 187
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 03 Dec 2026 15:57:19 GMT

<PublishResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <PublishResult>
    <MessageId>329a321e-ff59-42f9-9374-c48008cb1d13</MessageId>
  </PublishResult>
  <ResponseMetadata>
    <RequestId>63023500-c67b-466a-b1c4-87c6095ef28b</RequestId>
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
X-Amz-Date: 20261203T155719Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/order-events",
  "WaitTimeSeconds": 2
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 85474e89-dd10-4940-805c-0584dcd1a6a0
content-length: 1318
date: Thu, 03 Dec 2026 15:57:19 GMT

{
  "Messages": [
    {
      "MessageId": "84c09b3f-e08e-4c83-a040-b7855dbd8af5",
      "ReceiptHandle": "MDhlNGRhOWItODQwOS00YWExLWI5OGEtNDk2ODRlNmIyNjE2IGQ0NThkY2RjLTNkZDItNGIyMS1hNDE1LWYzY2Y5YjY0ZjMyNCBhcm46YXdzOnNxczp1cy1lYXN0LTE6MDAwMDAwMDAwMDAwOm9yZGVyLWV2ZW50cw==",
      "MD5OfBody": "64dec03ae280555fb2bff9a38ec2c863",
      "Body": "{\n  \"Type\" : \"Notification\",\n  \"MessageId\" : \"329a321e-ff59-42f9-9374-c48008cb1d13\",\n  \"TopicArn\" : \"arn:aws:sns:us-east-1:000000000000:order-events\",\n  \"Subject\" : \"order\",\n  \"Message\" : \"{\\\"orderId\\\": 42, \\\"status\\\": \\\"shipped\\\"}\",\n  \"Timestamp\" : \"2026-12-03T15:57:19.067Z\",\n  \"SignatureVersion\" : \"1\",\n  \"Signature\" : \"Oc3djTgrKQSdLNzf3xObRpeFEgpNxhnjisWQWcqgeXUoDNU35g4yB4lcTKzJddoCBSgsyXrNxcDjzkDfx9lwPXRvBLIL+CzrmlTrsxCsp0/SmAUJUGUNrzfScJ3E7e8YLAtV4XW8YEQOUn274Qn9tuR6/iBFfJBAWAv+x9F+ddrquYsmRR0wAI1mQ/zwRYM8fbHRxUkOM3/PBwPsC8QyVtgKvVQGaRYviMowiKQeFL5lqBHlNdIXQK+HvfBukGJ0FlOYKgp0IwXnm6BG4vRkuWxlwiSLZZBg8XhOS5a0Qw4intP5q90jDuMP284uRgIPPiAwfIKQqJQPvQlj3/h6jQ==\",\n  \"SigningCertURL\" : \"https://127.0.0.1:9297/SimpleNotificationService-964f6c692373be49184b23cbe5513bf6.pem\",\n  \"UnsubscribeURL\" : \"https://127.0.0.1:9297/?Action=Unsubscribe&SubscriptionArn=arn:aws:sns:us-east-1:000000000000:order-events:5269f40d-a157-4201-b267-98dc3107748e\"\n}"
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
X-Amz-Date: 20261203T155719Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Unsubscribe
&Version=2010-03-31
&SubscriptionArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aorder-events%3A24404949-7f8b-4991-a87f-f3e740c2aa88
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 227
date: Thu, 03 Dec 2026 15:57:19 GMT

<UnsubscribeResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <UnsubscribeResult></UnsubscribeResult>
  <ResponseMetadata>
    <RequestId>388fc3b5-e98a-4b64-b345-3b07f8996c93</RequestId>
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
X-Amz-Date: 20261203T155719Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTopic
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aorder-events
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 227
date: Thu, 03 Dec 2026 15:57:19 GMT

<DeleteTopicResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <DeleteTopicResult></DeleteTopicResult>
  <ResponseMetadata>
    <RequestId>97a82eab-7e1a-4393-81c4-d821a8a3ba5b</RequestId>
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
X-Amz-Date: 20261203T155719Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/order-events"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 4abf19e0-3e57-41b3-993d-fbb5c8018bbc
content-length: 2
date: Thu, 03 Dec 2026 15:57:19 GMT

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
X-Amz-Date: 20261203T155719Z
Content-Length: 188
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: af0a6101-a31e-4f73-adcb-6d2471f29800
content-length: 224
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: AddPermission&#xA;</Message>
  </Error>
  <RequestId>af0a6101-a31e-4f73-adcb-6d2471f29800</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CheckIfPhoneNumberIsOptedOut

Accepts a phone number and indicates whether the phone holder has opted out of receiving SMS messages from your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CheckIfPhoneNumberIsOptedOut
&Version=2010-03-31
&phoneNumber=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4543dd9e-98d2-430a-a823-7362cc8519cb
content-length: 239
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: CheckIfPhoneNumberIsOptedOut&#xA;</Message>
  </Error>
  <RequestId>4543dd9e-98d2-430a-a823-7362cc8519cb</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ConfirmSubscription

Verifies an endpoint owner's intent to receive messages by validating the token sent to the endpoint by an earlier Subscribe action.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ConfirmSubscription
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Token=<redacted>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9e5f19f0-5c0b-4b46-8a6b-27836b566fcb
content-length: 230
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ConfirmSubscription&#xA;</Message>
  </Error>
  <RequestId>9e5f19f0-5c0b-4b46-8a6b-27836b566fcb</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CreatePlatformApplication

Creates a platform application object for one of the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging), to which devices and mobile apps may register.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: bd3e19df-4a09-4d9e-a4eb-edae5746a573
content-length: 236
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: CreatePlatformApplication&#xA;</Message>
  </Error>
  <RequestId>bd3e19df-4a09-4d9e-a4eb-edae5746a573</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CreatePlatformEndpoint

Creates an endpoint for a device and mobile app on one of the supported push notification services, such as GCM (Firebase Cloud Messaging) and APNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 160
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePlatformEndpoint
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Token=<redacted>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 40ba1ac7-cda0-4adc-a16a-f5b0668afa07
content-length: 233
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: CreatePlatformEndpoint&#xA;</Message>
  </Error>
  <RequestId>40ba1ac7-cda0-4adc-a16a-f5b0668afa07</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CreateSMSSandboxPhoneNumber

Adds a destination phone number to an Amazon Web Services account in the SMS sandbox and sends a one-time password (OTP) to that phone number.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSMSSandboxPhoneNumber
&Version=2010-03-31
&PhoneNumber=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ca48e360-f9aa-4b16-8725-630f416ea904
content-length: 238
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: CreateSMSSandboxPhoneNumber&#xA;</Message>
  </Error>
  <RequestId>ca48e360-f9aa-4b16-8725-630f416ea904</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CreateTopic

Creates a topic to which notifications can be published.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTopic
&Version=2010-03-31
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0a88f6b0-be07-40eb-8785-b67b3c9f2194
content-length: 222
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: CreateTopic&#xA;</Message>
  </Error>
  <RequestId>0a88f6b0-be07-40eb-8785-b67b3c9f2194</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#3-createtopic) for a successful call.

### DeleteEndpoint

Deletes the endpoint for a device and mobile app from Amazon SNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 117
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteEndpoint
&Version=2010-03-31
&EndpointArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f6e63014-9f3c-4578-8880-032cd8757cd0
content-length: 225
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: DeleteEndpoint&#xA;</Message>
  </Error>
  <RequestId>f6e63014-9f3c-4578-8880-032cd8757cd0</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### DeletePlatformApplication

Deletes a platform application object for one of the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePlatformApplication
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 40a08716-6dc9-46f4-83bd-5816d29b46ae
content-length: 236
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: DeletePlatformApplication&#xA;</Message>
  </Error>
  <RequestId>40a08716-6dc9-46f4-83bd-5816d29b46ae</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### DeleteSMSSandboxPhoneNumber

Deletes an Amazon Web Services account's verified or pending phone number from the SMS sandbox.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSMSSandboxPhoneNumber
&Version=2010-03-31
&PhoneNumber=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f8ef67d1-195f-4aaa-a76c-6263b2e28e42
content-length: 238
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: DeleteSMSSandboxPhoneNumber&#xA;</Message>
  </Error>
  <RequestId>f8ef67d1-195f-4aaa-a76c-6263b2e28e42</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### DeleteTopic

Deletes a topic and all its subscriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTopic
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 163633c0-df06-434a-b2e1-730eef652a29
content-length: 222
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: DeleteTopic&#xA;</Message>
  </Error>
  <RequestId>163633c0-df06-434a-b2e1-730eef652a29</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#9-deletetopic) for a successful call.

### GetDataProtectionPolicy

Amazon SNS message data protection is no longer available to new customers.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetDataProtectionPolicy
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b7d4eaa4-8152-4a3c-8623-b02449bcacd7
content-length: 234
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetDataProtectionPolicy&#xA;</Message>
  </Error>
  <RequestId>b7d4eaa4-8152-4a3c-8623-b02449bcacd7</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetEndpointAttributes

Retrieves the endpoint attributes for a device on one of the supported push notification services, such as GCM (Firebase Cloud Messaging) and APNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetEndpointAttributes
&Version=2010-03-31
&EndpointArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7f19299d-383a-489f-b753-320e86595cf9
content-length: 232
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetEndpointAttributes&#xA;</Message>
  </Error>
  <RequestId>7f19299d-383a-489f-b753-320e86595cf9</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetPlatformApplicationAttributes

Retrieves the attributes of the platform application object for the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetPlatformApplicationAttributes
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2907f71e-4c74-4a72-9b73-982f808b4afe
content-length: 243
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetPlatformApplicationAttributes&#xA;</Message>
  </Error>
  <RequestId>2907f71e-4c74-4a72-9b73-982f808b4afe</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetSMSAttributes

Returns the settings for sending SMS messages from your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSMSAttributes
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2ccf1b8f-a80b-4180-b13f-8bc9350b1010
content-length: 227
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetSMSAttributes&#xA;</Message>
  </Error>
  <RequestId>2ccf1b8f-a80b-4180-b13f-8bc9350b1010</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetSMSSandboxAccountStatus

Retrieves the SMS sandbox status for the calling Amazon Web Services account in the target Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSMSSandboxAccountStatus
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 73537cd0-93de-470c-b03b-6e21cab8228c
content-length: 237
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetSMSSandboxAccountStatus&#xA;</Message>
  </Error>
  <RequestId>73537cd0-93de-470c-b03b-6e21cab8228c</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetSubscriptionAttributes

Returns all of the properties of a subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSubscriptionAttributes
&Version=2010-03-31
&SubscriptionArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5de98fd9-d688-4056-9b9d-0575bb6cd415
content-length: 236
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetSubscriptionAttributes&#xA;</Message>
  </Error>
  <RequestId>5de98fd9-d688-4056-9b9d-0575bb6cd415</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetTopicAttributes

Returns all of the properties of a topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTopicAttributes
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1b067018-0b68-4724-9a45-015cf19d68ba
content-length: 229
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: GetTopicAttributes&#xA;</Message>
  </Error>
  <RequestId>1b067018-0b68-4724-9a45-015cf19d68ba</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListEndpointsByPlatformApplication

Lists the endpoints and endpoint attributes for devices in a supported push notification service, such as GCM (Firebase Cloud Messaging) and APNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListEndpointsByPlatformApplication
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9e9d3db9-a731-4bcf-9d7f-cee054beb8fb
content-length: 245
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListEndpointsByPlatformApplication&#xA;</Message>
  </Error>
  <RequestId>9e9d3db9-a731-4bcf-9d7f-cee054beb8fb</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListOriginationNumbers

Lists the calling Amazon Web Services account's dedicated origination numbers and their metadata.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListOriginationNumbers
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c489f3ce-243a-4812-af74-25f1793b54f2
content-length: 233
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListOriginationNumbers&#xA;</Message>
  </Error>
  <RequestId>c489f3ce-243a-4812-af74-25f1793b54f2</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListPhoneNumbersOptedOut

Returns a list of phone numbers that are opted out, meaning you cannot send SMS messages to them.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPhoneNumbersOptedOut
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9000e12f-4b48-446d-9cef-e438039290d6
content-length: 235
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListPhoneNumbersOptedOut&#xA;</Message>
  </Error>
  <RequestId>9000e12f-4b48-446d-9cef-e438039290d6</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListPlatformApplications

Lists the platform application objects for the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPlatformApplications
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f8eedd82-1943-4da4-a50b-62f93adf451a
content-length: 235
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListPlatformApplications&#xA;</Message>
  </Error>
  <RequestId>f8eedd82-1943-4da4-a50b-62f93adf451a</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListSMSSandboxPhoneNumbers

Lists the calling Amazon Web Services account's current verified and pending destination phone numbers in the SMS sandbox.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSMSSandboxPhoneNumbers
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a2872338-1341-4a30-a323-dbc8075b3dca
content-length: 237
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListSMSSandboxPhoneNumbers&#xA;</Message>
  </Error>
  <RequestId>a2872338-1341-4a30-a323-dbc8075b3dca</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListSubscriptions

Returns a list of the requester's subscriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSubscriptions
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e0712824-5dd6-4a7e-aca4-14099b5ef5aa
content-length: 228
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListSubscriptions&#xA;</Message>
  </Error>
  <RequestId>e0712824-5dd6-4a7e-aca4-14099b5ef5aa</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListSubscriptionsByTopic

Returns a list of the subscriptions to a specific topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSubscriptionsByTopic
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 10f7c5d6-dde4-441d-9721-e96f4b340302
content-length: 235
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListSubscriptionsByTopic&#xA;</Message>
  </Error>
  <RequestId>10f7c5d6-dde4-441d-9721-e96f4b340302</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListTagsForResource

List all tags added to the specified Amazon SNS topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTagsForResource
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9e56f2a2-04b1-41e1-8180-6f6980e742fa
content-length: 230
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListTagsForResource&#xA;</Message>
  </Error>
  <RequestId>9e56f2a2-04b1-41e1-8180-6f6980e742fa</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListTopics

Returns a list of the requester's topics.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTopics
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e55440cd-894e-4961-b1b7-c1df0a8ce803
content-length: 221
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListTopics&#xA;</Message>
  </Error>
  <RequestId>e55440cd-894e-4961-b1b7-c1df0a8ce803</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### OptInPhoneNumber

Use this request to opt in a phone number that is opted out, which enables you to resume sending SMS messages to the number.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=OptInPhoneNumber
&Version=2010-03-31
&phoneNumber=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: af75ea6a-d4b8-43a4-9e04-b7f92719cb6c
content-length: 227
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: OptInPhoneNumber&#xA;</Message>
  </Error>
  <RequestId>af75ea6a-d4b8-43a4-9e04-b7f92719cb6c</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### Publish

Sends a message to an Amazon SNS topic, a text message (SMS message) directly to a phone number, or a message to a mobile platform endpoint (when you specify the TargetArn ).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Publish
&Version=2010-03-31
&Message=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 34adad4c-c356-4ab0-a501-30d617299125
content-length: 218
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: Publish&#xA;</Message>
  </Error>
  <RequestId>34adad4c-c356-4ab0-a501-30d617299125</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#6-publish) for a successful call.

### PublishBatch

Publishes up to 10 messages to the specified topic in a single batch.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 213
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PublishBatch
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&PublishBatchRequestEntries.member.1.Id=example
&PublishBatchRequestEntries.member.1.Message=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a8c251aa-0a3d-4a2e-bb56-c63b0a4484c2
content-length: 223
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: PublishBatch&#xA;</Message>
  </Error>
  <RequestId>a8c251aa-0a3d-4a2e-bb56-c63b0a4484c2</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### PutDataProtectionPolicy

Amazon SNS message data protection is no longer available to new customers.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 156
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutDataProtectionPolicy
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&DataProtectionPolicy=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3ec5610b-557d-4fa2-ace5-63c85e3097c1
content-length: 234
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: PutDataProtectionPolicy&#xA;</Message>
  </Error>
  <RequestId>3ec5610b-557d-4fa2-ace5-63c85e3097c1</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### RemovePermission

Removes a statement from a topic's access control policy.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemovePermission
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Label=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4d765f40-ffcc-47d2-9e94-d15ba7e24904
content-length: 227
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: RemovePermission&#xA;</Message>
  </Error>
  <RequestId>4d765f40-ffcc-47d2-9e94-d15ba7e24904</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetEndpointAttributes

Sets the attributes for an endpoint for a device on one of the supported push notification services, such as GCM (Firebase Cloud Messaging) and APNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 186
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetEndpointAttributes
&Version=2010-03-31
&EndpointArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Attributes.entry.1.key=key
&Attributes.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0bd6429c-a39c-40fa-8ea5-0c693f704227
content-length: 232
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: SetEndpointAttributes&#xA;</Message>
  </Error>
  <RequestId>0bd6429c-a39c-40fa-8ea5-0c693f704227</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetPlatformApplicationAttributes

Sets the attributes of the platform application object for the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 208
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetPlatformApplicationAttributes
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Attributes.entry.1.key=key
&Attributes.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c2a008dc-ff9c-4544-88a5-a825a76f8dc1
content-length: 243
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: SetPlatformApplicationAttributes&#xA;</Message>
  </Error>
  <RequestId>c2a008dc-ff9c-4544-88a5-a825a76f8dc1</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetSMSAttributes

Use this request to set the default settings for sending SMS messages and receiving daily SMS usage reports.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSMSAttributes
&Version=2010-03-31
&attributes.entry.1.key=key
&attributes.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 03fe624f-18b2-4023-a08e-a1ab349a02e8
content-length: 227
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: SetSMSAttributes&#xA;</Message>
  </Error>
  <RequestId>03fe624f-18b2-4023-a08e-a1ab349a02e8</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetSubscriptionAttributes

Allows a subscription owner to set an attribute of the subscription to a new value.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSubscriptionAttributes
&Version=2010-03-31
&SubscriptionArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&AttributeName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7291e953-ecbb-438f-b590-7a617db7d863
content-length: 236
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: SetSubscriptionAttributes&#xA;</Message>
  </Error>
  <RequestId>7291e953-ecbb-438f-b590-7a617db7d863</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetTopicAttributes

Allows a topic owner to set an attribute of the topic to a new value.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetTopicAttributes
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&AttributeName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a9036af3-5fbf-41f1-b478-43cd9d2f6291
content-length: 229
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: SetTopicAttributes&#xA;</Message>
  </Error>
  <RequestId>a9036af3-5fbf-41f1-b478-43cd9d2f6291</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### Subscribe

Subscribes an endpoint to an Amazon SNS topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 127
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Subscribe
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Protocol=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 75754b9a-2294-4fc0-af23-ad3a7eb5eb82
content-length: 220
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: Subscribe&#xA;</Message>
  </Error>
  <RequestId>75754b9a-2294-4fc0-af23-ad3a7eb5eb82</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#5-subscribe) for a successful call.

### TagResource

Add tags to the specified Amazon SNS topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagResource
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 885f6c74-f379-46a1-8c9d-542ba3839f1e
content-length: 222
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: TagResource&#xA;</Message>
  </Error>
  <RequestId>885f6c74-f379-46a1-8c9d-542ba3839f1e</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### Unsubscribe

Deletes a subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Unsubscribe
&Version=2010-03-31
&SubscriptionArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a2fda2b1-166b-499d-b87c-67020d684116
content-length: 222
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: Unsubscribe&#xA;</Message>
  </Error>
  <RequestId>a2fda2b1-166b-499d-b87c-67020d684116</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#8-unsubscribe) for a successful call.

### UntagResource

Remove tags from the specified Amazon SNS topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagResource
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&TagKeys.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 993ec40a-e405-4622-8948-ffb20e2126b9
content-length: 224
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: UntagResource&#xA;</Message>
  </Error>
  <RequestId>993ec40a-e405-4622-8948-ffb20e2126b9</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### VerifySMSSandboxPhoneNumber

Verifies a destination phone number with a one-time password (OTP) for the calling Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155719Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=VerifySMSSandboxPhoneNumber
&Version=2010-03-31
&PhoneNumber=1
&OneTimePassword=10000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 93b1234e-7995-413a-bfea-563ca8dbc12b
content-length: 238
date: Thu, 03 Dec 2026 15:57:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: VerifySMSSandboxPhoneNumber&#xA;</Message>
  </Error>
  <RequestId>93b1234e-7995-413a-bfea-563ca8dbc12b</RequestId>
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
