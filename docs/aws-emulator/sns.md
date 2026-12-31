# Amazon Simple Notification Service

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `SNS`
- **sigv4 signing name:** `sns`
- **Endpoint prefix:** `sns`
- **ARN namespace:** `sns`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `sns`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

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
X-Amz-Date: 20261231T201459Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "order-events"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: f1dd475e-2bb9-4fce-849f-58b37212c763
content-length: 63
date: Thu, 31 Dec 2026 20:14:59 GMT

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
X-Amz-Date: 20261231T201459Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: d83d440c-f474-412e-8144-c365c39b9de0
content-length: 77
date: Thu, 31 Dec 2026 20:14:59 GMT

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
X-Amz-Date: 20261231T201459Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTopic
&Version=2010-03-31
&Name=order-events
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 295
date: Thu, 31 Dec 2026 20:14:59 GMT

<CreateTopicResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <CreateTopicResult>
    <TopicArn>arn:aws:sns:us-east-1:000000000000:order-events</TopicArn>
  </CreateTopicResult>
  <ResponseMetadata>
    <RequestId>2a2e3cc0-6dd1-4760-a442-04f82ec2073a</RequestId>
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
X-Amz-Date: 20261231T201459Z
Content-Length: 420
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: dc64c4ee-93fb-4357-96a0-b1951d0e33ef
content-length: 2
date: Thu, 31 Dec 2026 20:14:59 GMT

{}
```

### 5. Subscribe

An SQS subscription is confirmed immediately, so the response returns a real subscription ARN rather than `pending confirmation`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 209
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 31 Dec 2026 20:14:59 GMT

<SubscribeResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <SubscribeResult>
    <SubscriptionArn>arn:aws:sns:us-east-1:000000000000:order-events:6b85cfe9-d3cc-4914-95a4-f943b8de3d08</SubscriptionArn>
  </SubscribeResult>
  <ResponseMetadata>
    <RequestId>bd320d22-882c-40a1-abc4-8c77104f96a9</RequestId>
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
X-Amz-Date: 20261231T201459Z
Content-Length: 187
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 31 Dec 2026 20:14:59 GMT

<PublishResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <PublishResult>
    <MessageId>e472320e-92b2-45b2-a997-de43df938e41</MessageId>
  </PublishResult>
  <ResponseMetadata>
    <RequestId>72d3834e-1e12-46d6-917d-9c4dfd5ee863</RequestId>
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
X-Amz-Date: 20261231T201459Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/order-events",
  "WaitTimeSeconds": 2
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 896757ee-ff62-49f1-b249-87e44da09259
content-length: 1318
date: Thu, 31 Dec 2026 20:14:59 GMT

{
  "Messages": [
    {
      "MessageId": "40a3504a-64bc-4822-b77a-f6f4e65762d5",
      "ReceiptHandle": "MzYzZTU3OWItNmQ1MS00MjA0LWFhYmItZTI3MjVkMDk5MjI4IDY3ZjhlZjdhLTNmMDUtNGY3YS1hZTQwLTAxZjcyNDhiN2I1YSBhcm46YXdzOnNxczp1cy1lYXN0LTE6MDAwMDAwMDAwMDAwOm9yZGVyLWV2ZW50cw==",
      "MD5OfBody": "f62100186e3641f5a069679336dd732b",
      "Body": "{\n  \"Type\" : \"Notification\",\n  \"MessageId\" : \"e472320e-92b2-45b2-a997-de43df938e41\",\n  \"TopicArn\" : \"arn:aws:sns:us-east-1:000000000000:order-events\",\n  \"Subject\" : \"order\",\n  \"Message\" : \"{\\\"orderId\\\": 42, \\\"status\\\": \\\"shipped\\\"}\",\n  \"Timestamp\" : \"2026-12-31T20:14:59.429Z\",\n  \"SignatureVersion\" : \"1\",\n  \"Signature\" : \"otxpFnUZ5uS4PHcmz2xYlvLEM/5FT3xJJg1bgJgF6GJ1zuEdgofiSyBajecsBgGpM8iGhAi/ecN3o6UV5UnFxnsxHHzZ2pyAFPs6ywoNoLvXHDvLFXjTKDPXCskW/CkjEf5A9xbgPA3tsM0VBzKyO1lxG2RzWI9G6/p9rnXmu162QIaVYeftL7nqEfn/AY18YrbnzsMRwbH2FPf0WWdMQa8Ibpt/owRt2cc4ZKprVgInNKyNBnJudlwkK52ftGbFP+IflQOn4suR9kJe2gO79RnfdCLRjRavgcOdwt4Akc1h87hkHRSk/Y+ebb3CjIRR4Gt8da3SMxkpd1dE7WZR3A==\",\n  \"SigningCertURL\" : \"https://127.0.0.1:9297/SimpleNotificationService-7ad9e2e23c44a302a7dc4757ad319826.pem\",\n  \"UnsubscribeURL\" : \"https://127.0.0.1:9297/?Action=Unsubscribe&SubscriptionArn=arn:aws:sns:us-east-1:000000000000:order-events:6b85cfe9-d3cc-4914-95a4-f943b8de3d08\"\n}"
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
X-Amz-Date: 20261231T201459Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Unsubscribe
&Version=2010-03-31
&SubscriptionArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aorder-events%3A24404949-7f8b-4991-a87f-f3e740c2aa88
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 227
date: Thu, 31 Dec 2026 20:14:59 GMT

<UnsubscribeResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <UnsubscribeResult></UnsubscribeResult>
  <ResponseMetadata>
    <RequestId>37e214d4-9ef0-4e03-86eb-38701d9941d0</RequestId>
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
X-Amz-Date: 20261231T201459Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTopic
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aorder-events
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 227
date: Thu, 31 Dec 2026 20:14:59 GMT

<DeleteTopicResponse xmlns="http://sns.amazonaws.com/doc/2010-03-31/">
  <DeleteTopicResult></DeleteTopicResult>
  <ResponseMetadata>
    <RequestId>f56fb82e-bb71-4019-be79-c7ebc81236b5</RequestId>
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
X-Amz-Date: 20261231T201459Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/order-events"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 5126e95d-4a74-47da-9c91-47d210d6d14a
content-length: 2
date: Thu, 31 Dec 2026 20:14:59 GMT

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
X-Amz-Date: 20261231T201459Z
Content-Length: 188
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 7490feec-d9a6-4cdf-8619-6e7a86c8c88f
content-length: 261
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation AddPermission&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>7490feec-d9a6-4cdf-8619-6e7a86c8c88f</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CheckIfPhoneNumberIsOptedOut

Accepts a phone number and indicates whether the phone holder has opted out of receiving SMS messages from your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CheckIfPhoneNumberIsOptedOut
&Version=2010-03-31
&phoneNumber=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 580bd465-d2b6-4a86-8b5e-2633698e22c6
content-length: 276
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation CheckIfPhoneNumberIsOptedOut&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>580bd465-d2b6-4a86-8b5e-2633698e22c6</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ConfirmSubscription

Verifies an endpoint owner's intent to receive messages by validating the token sent to the endpoint by an earlier Subscribe action.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ConfirmSubscription
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Token=<redacted>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f5e884e1-e255-43a3-8bfe-c1e845d4ccd7
content-length: 267
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation ConfirmSubscription&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>f5e884e1-e255-43a3-8bfe-c1e845d4ccd7</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CreatePlatformApplication

Creates a platform application object for one of the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging), to which devices and mobile apps may register.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: a63d10fe-a7df-4182-b307-8d147ac238ce
content-length: 273
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation CreatePlatformApplication&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>a63d10fe-a7df-4182-b307-8d147ac238ce</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CreatePlatformEndpoint

Creates an endpoint for a device and mobile app on one of the supported push notification services, such as GCM (Firebase Cloud Messaging) and APNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 160
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePlatformEndpoint
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Token=<redacted>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 427a5368-aac9-4eda-abbb-05bebb76fa73
content-length: 270
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation CreatePlatformEndpoint&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>427a5368-aac9-4eda-abbb-05bebb76fa73</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CreateSMSSandboxPhoneNumber

Adds a destination phone number to an Amazon Web Services account in the SMS sandbox and sends a one-time password (OTP) to that phone number.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSMSSandboxPhoneNumber
&Version=2010-03-31
&PhoneNumber=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 63207fb2-652d-4814-971e-7afe17802944
content-length: 275
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation CreateSMSSandboxPhoneNumber&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>63207fb2-652d-4814-971e-7afe17802944</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### CreateTopic

Creates a topic to which notifications can be published.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTopic
&Version=2010-03-31
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7a1f2ce0-8561-4127-b719-b1bce66a0808
content-length: 259
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation CreateTopic&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>7a1f2ce0-8561-4127-b719-b1bce66a0808</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#3-createtopic) for a successful call.

### DeleteEndpoint

Deletes the endpoint for a device and mobile app from Amazon SNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 117
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteEndpoint
&Version=2010-03-31
&EndpointArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 85b9167a-9ff8-4fa9-bd74-204977f45895
content-length: 262
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation DeleteEndpoint&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>85b9167a-9ff8-4fa9-bd74-204977f45895</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### DeletePlatformApplication

Deletes a platform application object for one of the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePlatformApplication
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b9ba15cc-830d-458e-89e9-e139708ec9ec
content-length: 273
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation DeletePlatformApplication&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>b9ba15cc-830d-458e-89e9-e139708ec9ec</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### DeleteSMSSandboxPhoneNumber

Deletes an Amazon Web Services account's verified or pending phone number from the SMS sandbox.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSMSSandboxPhoneNumber
&Version=2010-03-31
&PhoneNumber=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 01a07e57-2895-43d2-8e52-9668b623da13
content-length: 275
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation DeleteSMSSandboxPhoneNumber&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>01a07e57-2895-43d2-8e52-9668b623da13</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### DeleteTopic

Deletes a topic and all its subscriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTopic
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0f45ee6a-4fd4-4b82-bf83-0f29a728b3d5
content-length: 259
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation DeleteTopic&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>0f45ee6a-4fd4-4b82-bf83-0f29a728b3d5</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#9-deletetopic) for a successful call.

### GetDataProtectionPolicy

Amazon SNS message data protection is no longer available to new customers.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetDataProtectionPolicy
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9507b0f3-bded-4ab0-a924-79dcdb3d727a
content-length: 271
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation GetDataProtectionPolicy&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>9507b0f3-bded-4ab0-a924-79dcdb3d727a</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetEndpointAttributes

Retrieves the endpoint attributes for a device on one of the supported push notification services, such as GCM (Firebase Cloud Messaging) and APNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetEndpointAttributes
&Version=2010-03-31
&EndpointArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a820fad1-a36a-4d5a-a6df-f399973099cb
content-length: 269
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation GetEndpointAttributes&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>a820fad1-a36a-4d5a-a6df-f399973099cb</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetPlatformApplicationAttributes

Retrieves the attributes of the platform application object for the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetPlatformApplicationAttributes
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cb244530-8a14-40ad-8868-189e82d38bcd
content-length: 280
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation GetPlatformApplicationAttributes&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>cb244530-8a14-40ad-8868-189e82d38bcd</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetSMSAttributes

Returns the settings for sending SMS messages from your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSMSAttributes
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9e19f9cb-daf8-4360-9dfb-cea4c362aeef
content-length: 259
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation GetSMSAttributes&#xA; for version 2010-03-31</Message>
  </Error>
  <RequestId>9e19f9cb-daf8-4360-9dfb-cea4c362aeef</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetSMSSandboxAccountStatus

Retrieves the SMS sandbox status for the calling Amazon Web Services account in the target Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSMSSandboxAccountStatus
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 187469e4-2177-4fa7-a262-9b41b28c3f47
content-length: 269
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation GetSMSSandboxAccountStatus&#xA; for version 2010-03-31</Message>
  </Error>
  <RequestId>187469e4-2177-4fa7-a262-9b41b28c3f47</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetSubscriptionAttributes

Returns all of the properties of a subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSubscriptionAttributes
&Version=2010-03-31
&SubscriptionArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2568dab2-9b05-4bf7-8413-bea86f025a55
content-length: 273
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation GetSubscriptionAttributes&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>2568dab2-9b05-4bf7-8413-bea86f025a55</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### GetTopicAttributes

Returns all of the properties of a topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTopicAttributes
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b3c36e61-b45d-4c82-a124-55b0a599fd6f
content-length: 266
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation GetTopicAttributes&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>b3c36e61-b45d-4c82-a124-55b0a599fd6f</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListEndpointsByPlatformApplication

Lists the endpoints and endpoint attributes for devices in a supported push notification service, such as GCM (Firebase Cloud Messaging) and APNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListEndpointsByPlatformApplication
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 61d8a219-b47a-46d6-ad80-c23774029727
content-length: 282
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation ListEndpointsByPlatformApplication&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>61d8a219-b47a-46d6-ad80-c23774029727</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListOriginationNumbers

Lists the calling Amazon Web Services account's dedicated origination numbers and their metadata.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListOriginationNumbers
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1be5c22b-a120-47e8-9db4-ead6856d6e08
content-length: 265
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation ListOriginationNumbers&#xA; for version 2010-03-31</Message>
  </Error>
  <RequestId>1be5c22b-a120-47e8-9db4-ead6856d6e08</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListPhoneNumbersOptedOut

Returns a list of phone numbers that are opted out, meaning you cannot send SMS messages to them.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPhoneNumbersOptedOut
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f3d6daaf-7904-41a7-ba7a-37f00600f9d4
content-length: 267
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation ListPhoneNumbersOptedOut&#xA; for version 2010-03-31</Message>
  </Error>
  <RequestId>f3d6daaf-7904-41a7-ba7a-37f00600f9d4</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListPlatformApplications

Lists the platform application objects for the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPlatformApplications
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a2680b18-d65c-491b-99c6-75273d343644
content-length: 267
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation ListPlatformApplications&#xA; for version 2010-03-31</Message>
  </Error>
  <RequestId>a2680b18-d65c-491b-99c6-75273d343644</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListSMSSandboxPhoneNumbers

Lists the calling Amazon Web Services account's current verified and pending destination phone numbers in the SMS sandbox.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSMSSandboxPhoneNumbers
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7512717e-b69e-43bf-9bfd-45896c92ae74
content-length: 269
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation ListSMSSandboxPhoneNumbers&#xA; for version 2010-03-31</Message>
  </Error>
  <RequestId>7512717e-b69e-43bf-9bfd-45896c92ae74</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListSubscriptions

Returns a list of the requester's subscriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSubscriptions
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b16262ec-2b62-4d52-a3d2-aafeda9811d7
content-length: 260
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation ListSubscriptions&#xA; for version 2010-03-31</Message>
  </Error>
  <RequestId>b16262ec-2b62-4d52-a3d2-aafeda9811d7</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListSubscriptionsByTopic

Returns a list of the subscriptions to a specific topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSubscriptionsByTopic
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f11a5b7a-04a3-43af-972b-8cd65feb7890
content-length: 272
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation ListSubscriptionsByTopic&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>f11a5b7a-04a3-43af-972b-8cd65feb7890</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListTagsForResource

List all tags added to the specified Amazon SNS topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTagsForResource
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: df401a00-2753-45f3-9d74-eed7b7080c42
content-length: 267
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation ListTagsForResource&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>df401a00-2753-45f3-9d74-eed7b7080c42</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListTopics

Returns a list of the requester's topics.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTopics
&Version=2010-03-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ee45a0ba-91d6-4104-affe-82796ddd8597
content-length: 253
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation ListTopics&#xA; for version 2010-03-31</Message>
  </Error>
  <RequestId>ee45a0ba-91d6-4104-affe-82796ddd8597</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### OptInPhoneNumber

Use this request to opt in a phone number that is opted out, which enables you to resume sending SMS messages to the number.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=OptInPhoneNumber
&Version=2010-03-31
&phoneNumber=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 96bdba41-7e86-46c4-8dba-85fef880d902
content-length: 264
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation OptInPhoneNumber&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>96bdba41-7e86-46c4-8dba-85fef880d902</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### Publish

Sends a message to an Amazon SNS topic, a text message (SMS message) directly to a phone number, or a message to a mobile platform endpoint (when you specify the TargetArn ).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Publish
&Version=2010-03-31
&Message=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c98a54d2-3bcb-4d80-ace4-b8b05de27a27
content-length: 255
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation Publish&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>c98a54d2-3bcb-4d80-ace4-b8b05de27a27</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#6-publish) for a successful call.

### PublishBatch

Publishes up to 10 messages to the specified topic in a single batch.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 213
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PublishBatch
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&PublishBatchRequestEntries.member.1.Id=example
&PublishBatchRequestEntries.member.1.Message=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 74c5e5b9-afdc-4e28-ae05-a0b3d81dc099
content-length: 260
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation PublishBatch&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>74c5e5b9-afdc-4e28-ae05-a0b3d81dc099</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### PutDataProtectionPolicy

Amazon SNS message data protection is no longer available to new customers.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 156
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutDataProtectionPolicy
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&DataProtectionPolicy=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4503b911-5516-4982-bd10-fd6ed0c1a4e3
content-length: 271
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation PutDataProtectionPolicy&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>4503b911-5516-4982-bd10-fd6ed0c1a4e3</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### RemovePermission

Removes a statement from a topic's access control policy.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemovePermission
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Label=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fcac9d87-285d-4af6-83aa-639af6ae9b4b
content-length: 264
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation RemovePermission&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>fcac9d87-285d-4af6-83aa-639af6ae9b4b</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetEndpointAttributes

Sets the attributes for an endpoint for a device on one of the supported push notification services, such as GCM (Firebase Cloud Messaging) and APNS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 186
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetEndpointAttributes
&Version=2010-03-31
&EndpointArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Attributes.entry.1.key=key
&Attributes.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 16ba7ab0-4839-4b87-aade-a2639f254aa8
content-length: 269
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation SetEndpointAttributes&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>16ba7ab0-4839-4b87-aade-a2639f254aa8</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetPlatformApplicationAttributes

Sets the attributes of the platform application object for the supported push notification services, such as APNS and GCM (Firebase Cloud Messaging).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 208
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetPlatformApplicationAttributes
&Version=2010-03-31
&PlatformApplicationArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Attributes.entry.1.key=key
&Attributes.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cad2bb6c-12b3-4bfb-a47b-3d43a8f2f53d
content-length: 280
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation SetPlatformApplicationAttributes&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>cad2bb6c-12b3-4bfb-a47b-3d43a8f2f53d</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetSMSAttributes

Use this request to set the default settings for sending SMS messages and receiving daily SMS usage reports.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSMSAttributes
&Version=2010-03-31
&attributes.entry.1.key=key
&attributes.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e1827b5c-6dfc-4b96-bee7-5b5611eed309
content-length: 264
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation SetSMSAttributes&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>e1827b5c-6dfc-4b96-bee7-5b5611eed309</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetSubscriptionAttributes

Allows a subscription owner to set an attribute of the subscription to a new value.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSubscriptionAttributes
&Version=2010-03-31
&SubscriptionArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&AttributeName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6b74a5ab-e3ea-4c3d-b473-2b9a34a0367b
content-length: 273
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation SetSubscriptionAttributes&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>6b74a5ab-e3ea-4c3d-b473-2b9a34a0367b</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### SetTopicAttributes

Allows a topic owner to set an attribute of the topic to a new value.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetTopicAttributes
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&AttributeName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e54591f0-b2f6-4f6e-a066-177ac8622c4b
content-length: 266
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation SetTopicAttributes&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>e54591f0-b2f6-4f6e-a066-177ac8622c4b</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### Subscribe

Subscribes an endpoint to an Amazon SNS topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 127
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Subscribe
&Version=2010-03-31
&TopicArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Protocol=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 480098ab-fb7e-48e4-a4bd-b2f7a1c27acb
content-length: 257
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation Subscribe&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>480098ab-fb7e-48e4-a4bd-b2f7a1c27acb</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#5-subscribe) for a successful call.

### TagResource

Add tags to the specified Amazon SNS topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagResource
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a90de83b-5659-4002-a275-50e27e239da9
content-length: 259
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation TagResource&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>a90de83b-5659-4002-a275-50e27e239da9</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### Unsubscribe

Deletes a subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=Unsubscribe
&Version=2010-03-31
&SubscriptionArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3b8f9b3f-04f0-4f11-bb0e-897939686284
content-length: 259
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation Unsubscribe&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>3b8f9b3f-04f0-4f11-bb0e-897939686284</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#8-unsubscribe) for a successful call.

### UntagResource

Remove tags from the specified Amazon SNS topic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagResource
&Version=2010-03-31
&ResourceArn=arn%3Aaws%3Asns%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&TagKeys.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0ee2feec-391e-4400-89ce-06dd7b3889db
content-length: 261
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation UntagResource&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>0ee2feec-391e-4400-89ce-06dd7b3889db</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### VerifySMSSandboxPhoneNumber

Verifies a destination phone number with a one-time password (OTP) for the calling Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201459Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sns/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=VerifySMSSandboxPhoneNumber
&Version=2010-03-31
&PhoneNumber=1
&OneTimePassword=10000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8a870e7e-ea06-49b8-8940-d82636a2c338
content-length: 275
date: Thu, 31 Dec 2026 20:14:59 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>Could not find operation VerifySMSSandboxPhoneNumber&#xA; for version 2010-03-31&#xA;</Message>
  </Error>
  <RequestId>8a870e7e-ea06-49b8-8940-d82636a2c338</RequestId>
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
