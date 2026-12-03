# Amazon CloudWatch Logs

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `CloudWatch Logs`
- **sigv4 signing name:** `logs`
- **Endpoint prefix:** `logs`
- **ARN namespace:** `logs`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `logs`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `DescribeLogGroups`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:logs" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: Logs_20140328.DescribeLogGroups' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a log group with a retention period and a log stream, write events, read them back and filter them, add a metric filter, then delete the group. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateLogGroup

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CreateLogGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "tags": {
    "app": "docs-demo"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: abe6db52-2ebe-4c7c-a827-a63a634116ad
content-length: 2
date: Thu, 03 Dec 2026 17:02:07 GMT

{}
```

### 2. PutRetentionPolicy

Without one, events are kept forever.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutRetentionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "retentionInDays": 14
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 744c9702-f8c1-40e6-b1bf-0dafa639371f
content-length: 2
date: Thu, 03 Dec 2026 17:02:07 GMT

{}
```

### 3. CreateLogStream

One stream per source, such as an ECS task.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CreateLogStream
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "logStreamName": "task-1"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: daeac476-c3df-4fc3-a4b0-b3d76eadb8b4
content-length: 2
date: Thu, 03 Dec 2026 17:02:07 GMT

{}
```

### 4. PutLogEvents

Timestamps are milliseconds since the epoch, in order.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutLogEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 371
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "logStreamName": "task-1",
  "logEvents": [
    {
      "timestamp": 1796317266845,
      "message": "{\"level\":\"INFO\",\"msg\":\"started\"}"
    },
    {
      "timestamp": 1796317267845,
      "message": "{\"level\":\"ERROR\",\"msg\":\"payment failed\",\"orderId\":\"o-42\"}"
    },
    {
      "timestamp": 1796317268845,
      "message": "{\"level\":\"INFO\",\"msg\":\"order shipped\",\"orderId\":\"o-41\"}"
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1b547b44-2063-487d-ae59-a83b1dcdddcf
content-length: 80
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "nextSequenceToken": "00000000000000000000000000000000000000000000000000000003"
}
```

### 5. GetLogEvents

One stream, oldest first.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetLogEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "logStreamName": "task-1",
  "startFromHead": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d9f66a2c-8d38-4ffc-b1c6-f42d1515e112
content-length: 773
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "events": [
    {
      "timestamp": 1796317266845,
      "message": "{\"level\":\"INFO\",\"msg\":\"started\"}",
      "ingestionTime": 1796317327158,
      "eventId": "00000000000000000000000179631732715800000000000000000000"
    },
    {
      "timestamp": 1796317267845,
      "message": "{\"level\":\"ERROR\",\"msg\":\"payment failed\",\"orderId\":\"o-42\"}",
      "ingestionTime": 1796317327158,
      "eventId": "00000000000000000000000179631732715800000000000000000001"
    },
    {
      "timestamp": 1796317268845,
      "message": "{\"level\":\"INFO\",\"msg\":\"order shipped\",\"orderId\":\"o-41\"}",
      "ingestionTime": 1796317327158,
      "eventId": "00000000000000000000000179631732715800000000000000000002"
    }
  ],
  "nextForwardToken": "f/20000000000000000000000000001796317268845000000027646189/s",
  "nextBackwardToken": "b/20000000000000000000000000001796317266845000000007646189/s"
}
```

### 6. FilterLogEvents

Across every stream of the group, with a JSON filter pattern.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.FilterLogEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "filterPattern": "{ $.level = \"ERROR\" }"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 113a91e8-1774-43b1-aea3-28cd0998dbf7
content-length: 821
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "events": [
    {
      "logStreamName": "task-1",
      "timestamp": 1796317267845,
      "message": "{\"level\":\"ERROR\",\"msg\":\"payment failed\",\"orderId\":\"o-42\"}",
      "ingestionTime": 1796317327158,
      "eventId": "00000000000000000000000179631732715800000000000000000001"
    }
  ],
  "searchedLogStreams": [],
  "nextToken": "7b226b696e64223a2246696c7465724c6f674576656e7473222c226c6f6747726f75704e616d65223a222f646f63732d64656d6f2f617069222c226c6f6753747265616d4e616d6573223a5b5d2c226c6f6753747265616d4e616d65507265666978223a22222c22737461727454696d65223a6e756c6c2c22656e6454696d65223a6e756c6c2c2266696c7465725061747465726e223a227b20242e6c6576656c203d205c224552524f525c22207d222c22666f7277617264223a747275652c2274696d657374616d70223a313739363331373236373834352c22736571223a317d",
  "searchStatistics": {
    "approximateTotalLogStreamCount": 0,
    "completedLogStreamCount": 0
  }
}
```

### 7. PutMetricFilter

Turns matching events into a CloudWatch metric, for an alarm.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutMetricFilter
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 194
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "filterName": "errors",
  "filterPattern": "{ $.level = \"ERROR\" }",
  "metricTransformations": [
    {
      "metricName": "Errors",
      "metricNamespace": "DocsDemo",
      "metricValue": "1"
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 31088aab-807d-49f0-ac31-0159663a376d
content-length: 2
date: Thu, 03 Dec 2026 17:02:07 GMT

{}
```

### 8. DescribeLogGroups

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeLogGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupNamePrefix": "/docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 43423b0b-2d25-4ee4-8e6e-dad978d506f8
content-length: 387
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "logGroups": [
    {
      "logGroupName": "/docs-demo/api",
      "creationTime": 1796317327132,
      "retentionInDays": 14,
      "metricFilterCount": 1,
      "arn": "arn:aws:logs:us-east-1:000000000000:log-group:/docs-demo/api:*",
      "storedBytes": 0,
      "logGroupClass": "STANDARD",
      "logGroupArn": "arn:aws:logs:us-east-1:000000000000:log-group:/docs-demo/api",
      "deletionProtectionEnabled": false,
      "bearerTokenAuthenticationEnabled": false
    }
  ]
}
```

### 9. DeleteLogGroup

Deletes its streams and events too.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteLogGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: e240ed14-2e71-47c0-a4b9-10f75600db57
content-length: 2
date: Thu, 03 Dec 2026 17:02:07 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 118 operations, 29 accepted the placeholder call, 1 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AssociateKmsKey

Associates the specified KMS key with either one log group in the account, or with all stored CloudWatch Logs query insights results in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.AssociateKmsKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "kmsKeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e1101dd7-c802-46c5-a7bd-9dc91e8a62ea
content-length: 95
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "The specified KMS Key Id could not be found."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AssociateSourceToS3TableIntegration

Associates a data source with an S3 Table Integration for query access in the 'logs' namespace.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.AssociateSourceToS3TableIntegration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "integrationArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "dataSource": {
    "name": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c58f9205-ad3f-4078-b16e-b0c7c4aa25ae
content-length: 154
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value null at 'sourceType' failed to satisfy constraint: Member must not be null"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CancelExportTask

Cancels the specified export task.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CancelExportTask
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "taskId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fae931be-d7cd-4cfd-a5bb-7d2ec0147d8e
content-length: 92
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified export task does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CancelImportTask

Cancels an active import task and stops importing data from the CloudTrail Lake Event Data Store.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CancelImportTask
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "importId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 900da526-19de-4b07-9efe-930faed469ce
content-length: 87
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "ImportId must be a valid UUID format"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateDelivery

Creates a delivery.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CreateDelivery
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "deliverySourceName": "example",
  "deliveryDestinationArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0c958112-3348-4d76-bd0a-c0f5a01ac5fa
content-length: 113
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Requested Delivery Destination does not exist in this account."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateExportTask

Creates an export task so that you can efficiently export data from a log group to an Amazon S3 bucket.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CreateExportTask
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "from": 1,
  "to": 1,
  "destination": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1139ccfb-8c61-494e-8260-7fa670c18f5c
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateImportTask

Starts an import from a data source to CloudWatch Log and creates a managed log group as the destination for the imported data.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CreateImportTask
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "importSourceArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "importRoleArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ccca607e-0916-4412-a153-7ef506766c30
content-length: 132
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid Event Data Store ARN: arn:aws:logs:us-east-1:000000000000:example/example"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateLogAnomalyDetector

Creates an anomaly detector that regularly scans one or more log groups and look for patterns and anomalies in the logs.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CreateLogAnomalyDetector
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupArnList": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ce925ab8-ad58-4131-8be1-8b54a0d2f256
content-length: 119
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Unable to parse logGroupArnList example"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateLogGroup

Creates a log group with the specified name.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CreateLogGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a95629ff-8e49-4c4c-996a-ae5a46087252
content-length: 2
date: Thu, 03 Dec 2026 17:02:07 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateLogStream

Creates a log stream for the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CreateLogStream
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "logStreamName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d6601c5d-f3c7-4e7c-9a2d-2540226e1b00
content-length: 2
date: Thu, 03 Dec 2026 17:02:07 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateLookupTable

Creates a lookup table by uploading CSV data or from CloudWatch Logs query results.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CreateLookupTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "lookupTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2cac9c18-1593-4067-b3d8-885b3b28a272
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "Either tableBody or queryId must be provided."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateScheduledQuery

Creates a scheduled query that runs CloudWatch Logs Insights queries at regular intervals.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CreateScheduledQuery
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 169
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example",
  "queryLanguage": "CWLI",
  "queryString": "example",
  "scheduleExpression": "example",
  "executionRoleArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 67494dca-1f8d-42e1-abac-df893a93bbbf
content-length: 262
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'executionRoleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(?:aws|aws-cn|aws-us-gov|aws-iso-{0,1}[a-z]{0,1}):iam::([0-9]{12}):role\\/(.+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteAccountPolicy

Deletes a CloudWatch Logs account policy.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteAccountPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "policyName": "example",
  "policyType": "DATA_PROTECTION_POLICY"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9671ccdc-6e7d-4d28-8d37-b348061cd33f
content-length: 86
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Specified resource does not exists!"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDataProtectionPolicy

Deletes the data protection policy from the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteDataProtectionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9c4aaa08-d2c2-47bc-826e-a989bb0269a0
content-length: 179
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "In DeleteDataProtectionPolicyInternalImpl request, there is no related DataProtectionPolicy with policyKey 000000000000:example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDelivery

Deletes a delivery.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteDelivery
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e36ee92f-9eaa-4511-b065-c8bb8efb32a2
content-length: 101
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Requested Delivery does not exist in this account."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDeliveryDestination

Deletes a delivery destination.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteDeliveryDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 07a29e37-a83e-4a24-931d-0e9637d6e073
content-length: 113
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Requested Delivery Destination does not exist in this account."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDeliveryDestinationPolicy

Deletes a delivery destination policy.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteDeliveryDestinationPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "deliveryDestinationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 57370041-b5d8-438d-9981-2010b5be78ce
content-length: 113
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Requested Delivery Destination does not exist in this account."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDeliverySource

Deletes a delivery source.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteDeliverySource
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a7dd34fc-1375-41ea-9ea6-f834573c795d
content-length: 108
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Requested Delivery Source does not exist in this account."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDestination

Deletes the specified destination, and eventually disables all the subscription filters that publish to it.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "destinationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4909eea1-bb75-4769-b1a5-7f8746ff95c6
content-length: 92
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified destination does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteIndexPolicy

Deletes a log-group level field index policy that was applied to a single log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteIndexPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5c4b8a21-453f-4d2f-b8c2-4d044f9aba20
content-length: 85
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Specified resource does not exist!"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteIntegration

Deletes the integration between CloudWatch Logs and OpenSearch Service.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteIntegration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "integrationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5bf5e152-3449-43f7-97a7-58e930578c36
content-length: 96
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Integration with name example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteLogAnomalyDetector

Deletes the specified CloudWatch Logs anomaly detector.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteLogAnomalyDetector
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "anomalyDetectorArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 79208ab9-6c55-4807-8aa3-267115c48de1
content-length: 156
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified ARN does not exist or already deleted : arn:aws:logs:us-east-1:000000000000:example/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteLogGroup

Deletes the specified log group and permanently deletes all the archived log events associated with the log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteLogGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 24833f54-fe9e-498d-b7cd-563586197c06
content-length: 2
date: Thu, 03 Dec 2026 17:02:07 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteLogStream

Deletes the specified log stream and permanently deletes all the archived log events associated with the log stream.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteLogStream
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "logStreamName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fa5c4f9e-8ea2-49cd-a670-e363e1d200cb
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteLookupTable

Deletes a lookup table permanently.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteLookupTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "lookupTableArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 62aa63ea-6412-474c-8005-f70e579721e1
content-length: 93
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified lookup table does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteMetricFilter

Deletes the specified metric filter.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteMetricFilter
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "filterName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 64f65fe9-42b0-4ec4-829d-eda3915e2d38
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteQueryDefinition

Deletes a saved CloudWatch Logs Insights query definition.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteQueryDefinition
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "queryDefinitionId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ba9ef968-d124-45b1-8eef-39ed4ee20875
content-length: 221
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Query definition id is invalid. (Service: AWSLogs; Status Code: 400; Error Code: ResourceNotFoundException; Request ID: ba9ef968-d124-45b1-8eef-39ed4ee20875; Proxy: null)"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteResourcePolicy

Deletes a resource policy from this account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteResourcePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 52eefa87-27af-4cf6-a424-5a241f5e21c7
content-length: 73
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "policyName is required"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteRetentionPolicy

Deletes the specified retention policy.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteRetentionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0d224bd6-de9d-49d3-9e51-c1880562cc20
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteScheduledQuery

Deletes a scheduled query and stops all future executions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteScheduledQuery
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3851d24a-3e28-48e2-8866-11e410bf2918
content-length: 100
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Scheduled query with identifier example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSubscriptionFilter

Deletes the specified subscription filter.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteSubscriptionFilter
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "filterName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d564222e-fea4-4ab3-bb16-5c4d784f6215
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSyslogConfiguration

Deletes a syslog configuration for a log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteSyslogConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 29c80770-4bc0-48fb-bb8c-2f816b7b72e9
content-length: 76
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "vpcEndpointId is required"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteTransformer

Deletes the log transformer for the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteTransformer
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f9b2ab5d-db18-45fe-ab82-8f7e880d599c
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeAccountPolicies

Returns a list of all CloudWatch Logs account policies in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeAccountPolicies
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "policyType": "DATA_PROTECTION_POLICY"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6bbd2de1-94e7-4daf-bcf5-23eacd182a52
content-length: 22
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "accountPolicies": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeConfigurationTemplates

Use this operation to return the valid and default values that are used when creating delivery sources, delivery destinations, and deliveries.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeConfigurationTemplates
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: efb2f726-0e3d-45bc-a259-ad8537d03027
content-length: 64698
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "configurationTemplates": [
    {
      "service": "aidevops",
      "logType": "APPLICATION_LOGS",
      "resourceType": "agent-space",
      "deliveryDestinationType": "S3",
      "defaultDeliveryConfigValues": {
        "recordFields": [
          "resource_arn",
          "event_timestamp",
          "log_level",
          "operation",
          "request_id",
          "message"
        ],
        "fieldDelimiter": "",
        "s3DeliveryConfiguration": {
          "suffixPath": "{region}/{resource_id}/{yyyy}/{MM}/{dd}/{HH}/",
          "enableHiveCompatiblePath": false
… (5368 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDeliveries

Retrieves a list of the deliveries that have been created in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeDeliveries
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d6a4fd38-4d98-430a-862c-c123f548b174
content-length: 17
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "deliveries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDeliveryDestinations

Retrieves a list of the delivery destinations that have been created in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeDeliveryDestinations
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 05587dc9-c78e-4d6b-b30c-2caccd24fe87
content-length: 27
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "deliveryDestinations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDeliverySources

Retrieves a list of the delivery sources that have been created in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeDeliverySources
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d438ca35-bb37-4336-bea3-fd7a56012ae7
content-length: 22
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "deliverySources": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDestinations

Lists all your destinations.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeDestinations
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 04ec2244-0f6f-4e1e-ab6d-1fc1c861ac78
content-length: 19
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "destinations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeExportTasks

Lists the specified export tasks.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeExportTasks
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5fb2ba27-8755-4655-97f7-8fdc4feb2587
content-length: 18
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "exportTasks": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeFieldIndexes

Returns a list of field indexes discovered in log data.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeFieldIndexes
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7c572720-699d-4235-bfb8-52885150629e
content-length: 77
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Log group cannot be found."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeImportTaskBatches

Gets detailed information about the individual batches within an import task, including their status and any error messages.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeImportTaskBatches
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "importId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ae5de420-d252-4bfe-bd24-d540ede463f8
content-length: 87
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "ImportId must be a valid UUID format"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeImportTasks

Lists and describes import tasks, with optional filtering by import status and source ARN.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeImportTasks
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: b546dbad-15b2-43e5-9949-85f3d5bf0111
content-length: 14
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "imports": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIndexPolicies

Returns the field index policies of the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeIndexPolicies
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1656b220-b112-4892-95fa-4cccaa5f218c
content-length: 77
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Log group cannot be found."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeLogGroups

Returns information about log groups, including data sources that ingest into each log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeLogGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 261e7cfa-b0fc-492e-9d40-0f1314952808
content-length: 16
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "logGroups": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLogStreams

Lists the log streams for the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeLogStreams
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 29c6aeb9-27cd-4ddf-87ab-e2918e6c3840
content-length: 97
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "Either LogGroupName or LogGroupArn must be provided."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeLookupTables

Retrieves metadata about lookup tables in your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeLookupTables
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 109a97ab-73cf-4797-a397-25faee3657e9
content-length: 19
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "lookupTables": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeMetricFilters

Lists the specified metric filters.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeMetricFilters
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1c99a0e6-dc87-41be-8bb4-d220e62d94a7
content-length: 20
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "metricFilters": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeQueries

Returns a list of CloudWatch Logs Insights queries that are scheduled, running, or have been run recently in this account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeQueries
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4b6ac0ea-8b0f-4d29-a60e-9f2546276304
content-length: 14
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "queries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeQueryDefinitions

This operation returns a paginated list of your saved CloudWatch Logs Insights query definitions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeQueryDefinitions
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 228d7476-37df-4820-9fd3-4e48ed529c7e
content-length: 23
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "queryDefinitions": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeResourcePolicies

Lists the resource policies in this account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeResourcePolicies
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 68f540d6-07b4-49b7-a3fb-02a6f44ee168
content-length: 23
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "resourcePolicies": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSubscriptionFilters

Lists the subscription filters for the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeSubscriptionFilters
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e755e391-235a-47ea-bd1e-29e099a78c23
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisassociateKmsKey

Disassociates the specified KMS key from the specified log group or from all CloudWatch Logs Insights query results in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DisassociateKmsKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e5daa225-f376-453a-8d18-fbfb4c22a698
content-length: 104
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "Either logGroupName or resourceIdentifier must be provided."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DisassociateSourceFromS3TableIntegration

Disassociates a data source from an S3 Table Integration, removing query access and deleting all associated data from the integration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DisassociateSourceFromS3TableIntegration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ddfcfa99-0a85-4c31-b45d-259db392e7e7
content-length: 96
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Association not found for identifier: example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### FilterLogEvents

Lists log events from the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.FilterLogEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3b2597f4-115d-4917-a490-6349c65b8b3d
content-length: 97
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "Either LogGroupName or LogGroupArn must be provided."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-filterlogevents) for a successful call.

### GetDataProtectionPolicy

Returns information about a log group data protection policy.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetDataProtectionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6afa060a-d53a-441c-96c4-31b3de4e2c70
content-length: 111
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Log group 'example' for owner '000000000000' cannot be found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDelivery

Returns complete information about one logical delivery.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetDelivery
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4bd77c89-bfc9-4e27-af32-76776be14142
content-length: 101
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Requested Delivery does not exist in this account."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDeliveryDestination

Retrieves complete information about one delivery destination.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetDeliveryDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d883d751-7abd-4517-b951-f48902fc20b4
content-length: 113
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Requested Delivery Destination does not exist in this account."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDeliveryDestinationPolicy

Retrieves the delivery destination policy assigned to the delivery destination that you specify.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetDeliveryDestinationPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "deliveryDestinationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3983d2d4-19d8-4c49-b137-27c02783a9af
content-length: 113
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Requested Delivery Destination does not exist in this account."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDeliverySource

Retrieves complete information about one delivery source.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetDeliverySource
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8834b7d1-3096-48db-aaef-805888601693
content-length: 108
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Requested Delivery Source does not exist in this account."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetIntegration

Returns information about one integration between CloudWatch Logs and OpenSearch Service.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetIntegration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "integrationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 998e9877-451f-485d-8071-47dfd074a9a5
content-length: 96
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Integration with name example does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetLogAnomalyDetector

Retrieves information about the log anomaly detector that you specify.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetLogAnomalyDetector
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "anomalyDetectorArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3ac45b96-b7fc-4af1-adcf-655a2f616c9a
content-length: 156
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified ARN does not exist or already deleted : arn:aws:logs:us-east-1:000000000000:example/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetLogEvents

Lists log events from the specified log stream.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetLogEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logStreamName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 84649bc1-fd2d-442c-8fee-d75f7b24b6b8
content-length: 97
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "Either LogGroupName or LogGroupArn must be provided."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-getlogevents) for a successful call.

### GetLogFields

Discovers available fields for a specific data source and type.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetLogFields
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "dataSourceName": "example",
  "dataSourceType": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1959e920-f49b-4c69-aa9c-37ab4e0542b9
content-length: 859
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "logFields": [
    {
      "logFieldName": "@aws.account",
      "logFieldType": {
        "type": "string"
      }
    },
    {
      "logFieldName": "@aws.region",
      "logFieldType": {
        "type": "string"
      }
    },
    {
      "logFieldName": "@data_format",
      "logFieldType": {
        "type": "string"
      }
    },
… (62 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetLogGroupFields

Returns a list of the fields that are included in log events in the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetLogGroupFields
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c441d25b-01cf-47c9-83d6-62f519544b81
content-length: 97
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "Either LogGroupName or LogGroupArn must be provided."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetLogObject

Retrieves a large logging object (LLO) and streams it back.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetLogObject
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logObjectPointer": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1a1f6c9b-1c29-4718-adf1-7bdd7ae4ae77
content-length: 85
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid log object pointer format."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetLogRecord

Retrieves all of the fields and values of a single log event.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetLogRecord
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logRecordPointer": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c38144ae-2c4f-4b86-82ac-f30db102c154
content-length: 95
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "InvalidParameter Unable to deserialize token"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetLookupTable

Retrieves the full content of a lookup table, including the CSV data.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetLookupTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "lookupTableArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 22755c34-6953-443a-9a5b-5778627042a9
content-length: 93
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified lookup table does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetQueryResults

Returns the results from the specified query.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetQueryResults
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "queryId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 459db069-2a03-472a-84e3-ccfc9d2952bd
content-length: 93
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "The provided queryId = example is invalid "
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetScheduledQuery

Retrieves details about a specific scheduled query, including its configuration, execution status, and metadata.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetScheduledQuery
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 75dceab4-52af-415d-9630-e52355b411fd
content-length: 100
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Scheduled query with identifier example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetScheduledQueryHistory

Retrieves the execution history of a scheduled query within a specified time range, including query results and destination processing status.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetScheduledQueryHistory
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example",
  "startTime": 1,
  "endTime": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cdbb257f-d634-4703-a693-42cb2d4f2324
content-length: 100
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Scheduled query with identifier example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetStorageTierPolicy

Returns the storage tier policy for the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetStorageTierPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9fcec679-6481-4277-86aa-3b2d490695c6
content-length: 26
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "storageTier": "STANDARD"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetTransformer

Returns the information about the log transformer associated with this log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetTransformer
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6ab7261c-89f5-4a4f-8a78-d1de648bda09
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListAggregateLogGroupSummaries

Returns an aggregate summary of all log groups in the Region grouped by specified data source characteristics.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.ListAggregateLogGroupSummaries
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "groupBy": "DATA_SOURCE_NAME_TYPE_AND_FORMAT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3d9eb585-f4f8-40c6-96b6-54a15dc4f430
content-length: 33
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "aggregateLogGroupSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListAnomalies

Returns a list of anomalies that log anomaly detectors have found.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.ListAnomalies
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: dec8ebe0-ac86-4e9c-b04a-97e3fc4bb38d
content-length: 16
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "anomalies": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListIntegrations

Returns a list of integrations between CloudWatch Logs and other services in this account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.ListIntegrations
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: e06bd7cb-a2e6-4ffd-9511-9f763bbcd516
content-length: 45
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "integrationSummaries": [],
  "integrations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListLogAnomalyDetectors

Retrieves a list of the log anomaly detectors in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.ListLogAnomalyDetectors
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 03ba5ceb-e3c9-4407-82fb-505fe5826f10
content-length: 23
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "anomalyDetectors": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListLogGroups

Returns a list of log groups in the Region in your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.ListLogGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: df01235c-30da-4cfd-80af-5302740d4cfb
content-length: 16
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "logGroups": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListLogGroupsForQuery

Returns a list of the log groups that were analyzed during a single CloudWatch Logs Insights query.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.ListLogGroupsForQuery
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "queryId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: de9cd9e2-ed1c-423c-a22d-29f350618b55
content-length: 34
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "AccessDeniedException"
}
```

`400` `AccessDeniedException`: the request was refused by authorization.

### ListScheduledQueries

Lists all scheduled queries in your account and region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.ListScheduledQueries
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 772be826-c37b-4fea-8a6f-818c5a1d7615
content-length: 23
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "scheduledQueries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListSourcesForS3TableIntegration

Returns a list of data source associations for a specified S3 Table Integration, showing which data sources are currently associated for query access.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.ListSourcesForS3TableIntegration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "integrationArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 177a2f33-8bbb-4356-8440-abf056f828ce
content-length: 184
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "Invalid S3 table integration ARN format. Expected: s3tableintegration/{integration-id}: arn:aws:logs:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListSyslogConfigurations

Returns a list of syslog configurations.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.ListSyslogConfigurations
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: f4769281-4cd3-46f6-b456-74bc2955525b
content-length: 27
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "syslogConfigurations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Displays the tags associated with a CloudWatch Logs resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "resourceArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1260808e-9e27-4316-b5dd-80d2e7a5f2f1
content-length: 204
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "resourceArn must name a resource that supports tagging. Currently, the only CloudWatch Logs resources that can be tagged are log groups and destinations."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ListTagsLogGroup

The ListTagsLogGroup operation is on the path to deprecation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.ListTagsLogGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 876c1920-5e61-471b-ae9a-6bd9ff19f030
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutAccountPolicy

Creates an account-level data protection policy, subscription filter policy, field index policy, transformer policy, metric extraction policy, or retention policy that applies to all log groups, a subset of log groups, or a data source name and type combination in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutAccountPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "policyName": "example",
  "policyDocument": "example",
  "policyType": "DATA_PROTECTION_POLICY"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 26ed9f31-6f84-42e2-ac96-b034f942973d
content-length: 289
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid policy JSON: Unrecognized token 'example': was expecting (JSON String, Number, Array, Object or token 'null', 'true' or 'false')\n at [Source: REDACTED (`StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION` disabled); line: 1, column: 1]"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutBearerTokenAuthentication

Enables or disables bearer token authentication for the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutBearerTokenAuthentication
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "bearerTokenAuthenticationEnabled": false
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c1f8f1af-718f-4fd5-9b19-187478151cd6
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutDataProtectionPolicy

Creates a data protection policy for the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutDataProtectionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "policyDocument": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 602584cf-b562-4815-9d36-1b4d6133ce1b
content-length: 289
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid policy JSON: Unrecognized token 'example': was expecting (JSON String, Number, Array, Object or token 'null', 'true' or 'false')\n at [Source: REDACTED (`StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION` disabled); line: 1, column: 1]"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutDeliveryDestination

Creates or updates a logical delivery destination.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutDeliveryDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4fe7d52a-36b5-4226-8a0c-b36a72cb1356
content-length: 160
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "deliveryDestinationConfiguration is required for CloudWatch Logs, Amazon S3, and Firehose log delivery destinations"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutDeliveryDestinationPolicy

Creates and assigns an IAM policy that grants permissions to CloudWatch Logs to deliver logs cross-account to a specified destination in this account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutDeliveryDestinationPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "deliveryDestinationName": "example",
  "deliveryDestinationPolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 447f5609-2823-4b4b-8417-028d7ed6ad24
content-length: 102
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "Invalid Delivery Destination resource Policy is provided."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutDeliverySource

Creates or updates a logical delivery source.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutDeliverySource
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example",
  "resourceArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "logType": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 97ce6779-70ba-4d98-a42d-268713f56947
content-length: 120
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "Provided LogType is not valid. Supported options are [INSIGHTS_QUERY_LOGS]."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutDestination

Creates or updates a destination.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "destinationName": "example",
  "targetArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "roleArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c2d458ad-2483-42ea-b237-b95fb44f9883
content-length: 98
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid destination. Vendor logs not supported."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutDestinationPolicy

Creates or updates an access policy associated with an existing destination.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutDestinationPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "destinationName": "example",
  "accessPolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e2558a5d-f822-454d-95a8-b77270c4e8c0
content-length: 176
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "Error occurred while parsing accessPolicy. Please check if the accessPolicy has been constructed correctly using IAM grammar."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutIndexPolicy

Creates or updates a field index policy for the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutIndexPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "policyDocument": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 014c25a7-ab94-4aaf-bac2-15cef4ae61e3
content-length: 96
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "Policy document contains invalid JSON format."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutIntegration

Creates an integration between CloudWatch Logs and another service in this account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutIntegration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 240
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "integrationName": "example",
  "resourceConfig": {
    "openSearchResourceConfig": {
      "dataSourceRoleArn": "arn:aws:logs:us-east-1:000000000000:example/example",
      "dashboardViewerPrincipals": [
        "example"
      ],
      "retentionDays": 1
    }
  },
  "integrationType": "OPENSEARCH"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c0da85e8-1b14-4dc2-b94a-ca0c2eac48c8
content-length: 393
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value at 'resourceConfig.openSearchResourceConfig.dashboardViewerPrincipals' failed to satisfy constraint: Member must satisfy constraint: [Member must have length less than or equal to 2048, Member must have length greater than or equal to 20, Member must satisfy regular expression pattern: [\\w#+=/:,.@-]*\\*?]"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutLogEvents

Uploads a batch of log events to the specified log stream.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutLogEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "logStreamName": "example",
  "logEvents": [
    {
      "timestamp": 1,
      "message": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3176b61f-79c1-47d0-9e33-e60902581c8a
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-putlogevents) for a successful call.

### PutLogGroupDeletionProtection

Enables or disables deletion protection for the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutLogGroupDeletionProtection
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "deletionProtectionEnabled": false
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4cf74be0-55fd-4920-b140-4568d1ff126a
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutMetricFilter

Creates or updates a metric filter and associates it with the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutMetricFilter
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 178
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "filterName": "example",
  "filterPattern": "example",
  "metricTransformations": [
    {
      "metricName": "example",
      "metricNamespace": "example",
      "metricValue": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c5c5600a-5885-4252-8a3f-29f188ee9234
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-putmetricfilter) for a successful call.

### PutQueryDefinition

Creates or updates a query definition for CloudWatch Logs Insights.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutQueryDefinition
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example",
  "queryString": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 62520a52-d2d9-4a17-a0a5-2bef81df4928
content-length: 60
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "queryDefinitionId": "00000000-0000-4000-8000-000000000001"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutResourcePolicy

Creates or updates a resource policy allowing other Amazon Web Services services to put log events to this account, such as Amazon Route 53.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutResourcePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 53e3bc3c-3c8a-4fcc-a314-f168296488b1
content-length: 77
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "policyDocument is required"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutRetentionPolicy

Sets the retention of the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutRetentionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "retentionInDays": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d3d834a2-45ff-4657-85eb-7ffa877c0f80
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#2-putretentionpolicy) for a successful call.

### PutStorageTierPolicy

Sets the storage tier policy for the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutStorageTierPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "storageTier": "STANDARD"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c1aeeb0e-7727-49f6-8fa6-f116426686c1
content-length: 58
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "storageTier": "STANDARD",
  "lastUpdatedTime": 1796317327477
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutSubscriptionFilter

Creates or updates a subscription filter and associates it with the specified log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutSubscriptionFilter
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "filterName": "example",
  "filterPattern": "example",
  "destinationArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9de64065-1470-49cd-bc7a-aa0d27f7819a
content-length: 112
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "destinationArn for vendor logs cannot be used without roleArn"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutSyslogConfiguration

Creates or updates a syslog configuration for a log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutSyslogConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 556730f3-7a7e-4b5d-94a2-0a7f69d6e8d0
content-length: 76
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "vpcEndpointId is required"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutTransformer

Creates or updates a log transformer for a single log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutTransformer
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "transformerConfig": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ec0ef34e-2139-48a3-81f4-8cc8839232a7
content-length: 115
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "transformerConfig[0] must name exactly one processor, named none"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### StartLiveTail

Starts a Live Tail streaming session for one or more log groups.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.StartLiveTail
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: df47e66c-43ae-43d5-ae30-787c7ec1eca9
content-length: 83
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Provided LogGroup doesn't exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StartQuery

Starts a query of one or more log groups or data sources using CloudWatch Logs Insights.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.StartQuery
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "startTime": 1,
  "endTime": 1,
  "queryString": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1cbdfb7d-c485-457a-9da6-018d64ed52d1
content-length: 377
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "MalformedQueryException",
  "queryCompileError": {
    "location": {
      "startCharOffset": 0,
      "endCharOffset": 7
    },
    "message": "The command example is not a valid query command."
  },
  "message": "unexpected symbol found example at line 1 and position 0 (Service: AWSLogs; Status Code: 400; Error Code: MalformedQueryException; Request ID: 1cbdfb7d-c485-457a-9da6-018d64ed52d1; Proxy: null)"
}
```

`400` `MalformedQueryException`: the placeholder values failed the operation's input validation.

### StopQuery

Stops a CloudWatch Logs Insights query that is in progress.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.StopQuery
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "queryId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d9973804-0a6e-4f90-8a24-bc5308fd6746
content-length: 91
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The provided queryId=example is invalid."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagLogGroup

The TagLogGroup operation is on the path to deprecation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.TagLogGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a34d351b-124a-4395-8861-c26deb054243
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagResource

Assigns one or more tags (key-value pairs) to the specified CloudWatch Logs resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "resourceArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5e835b6e-c5fa-4fcd-842f-86ef4bd112af
content-length: 204
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "resourceArn must name a resource that supports tagging. Currently, the only CloudWatch Logs resources that can be tagged are log groups and destinations."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### TestMetricFilter

Tests the filter pattern of a metric filter against a sample of log event messages.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.TestMetricFilter
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "filterPattern": "example",
  "logEventMessages": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d084cea8-dcac-43cc-8fa4-2cd8d700d944
content-length: 77
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "matches": [
    {
      "eventNumber": 1,
      "eventMessage": "example",
      "extractedValues": {}
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### TestTransformer

Use this operation to test a log transformer.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.TestTransformer
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "transformerConfig": [
    {}
  ],
  "logEventMessages": [
    "example"
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9a62f533-7837-4392-a6c0-249d017da402
content-length: 116
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "NotImplemented",
  "message": "operation TestTransformer is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UntagLogGroup

The UntagLogGroup operation is on the path to deprecation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.UntagLogGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "tags": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1b05e323-e000-48ba-a018-c0b203cecc73
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified log group does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagResource

Removes one or more tags from the specified resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "resourceArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "tagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 293a2331-1ae2-4f97-b4a6-c1095ada2a57
content-length: 204
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "resourceArn must name a resource that supports tagging. Currently, the only CloudWatch Logs resources that can be tagged are log groups and destinations."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateAnomaly

Use this operation to suppress anomaly detection for a specified anomaly or pattern.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.UpdateAnomaly
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "anomalyDetectorArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f8bfed6b-c7be-4527-9238-51794cd398a1
content-length: 159
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "InvalidParameterException",
  "message": "You must specify either anomalyId or patternId, but you can't specify both parameters in the same operation."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateDeliveryConfiguration

Use this operation to update the configuration of a delivery to change either the S3 path pattern or the format of the delivered logs.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.UpdateDeliveryConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6f6bdc61-4a1d-4ef5-abf2-e6462863e354
content-length: 101
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Requested Delivery does not exist in this account."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateLogAnomalyDetector

Updates an existing log anomaly detector.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.UpdateLogAnomalyDetector
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "anomalyDetectorArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "enabled": false
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: da98ac1b-0004-464a-94de-b6dc49a5f760
content-length: 156
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "The specified ARN does not exist or already deleted : arn:aws:logs:us-east-1:000000000000:example/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateLookupTable

Updates an existing lookup table by replacing all of its content with new CSV data or CloudWatch Logs query results.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.UpdateLookupTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "lookupTableArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9b337d9e-3ec4-4e19-bb53-cdfe9b06f63f
content-length: 90
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "Either tableBody or queryId must be provided."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateScheduledQuery

Updates an existing scheduled query with new configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.UpdateScheduledQuery
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 175
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example",
  "queryLanguage": "CWLI",
  "queryString": "example",
  "scheduleExpression": "example",
  "executionRoleArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 06ff6cb5-c0f6-44ec-ab0b-7dc0e6762682
content-length: 262
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'executionRoleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(?:aws|aws-cn|aws-us-gov|aws-iso-{0,1}[a-z]{0,1}):iam::([0-9]{12}):role\\/(.+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.
