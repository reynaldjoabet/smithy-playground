# Amazon CloudWatch Logs

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `CloudWatch Logs`
- **sigv4 signing name:** `logs`
- **Endpoint prefix:** `logs`
- **ARN namespace:** `logs`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `logs`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261216T095641Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 7e3d3b28-bee9-4af2-b657-5b0d8ea035ea
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "retentionInDays": 14
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6e4ca8a2-e837-43db-95fe-da9d6f83aced
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "logStreamName": "task-1"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c805e3c7-e69c-4d80-99cc-9996ac00ca55
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 371
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 82f0ea64-62bd-4f05-b9b2-1c73ec8427b3
content-length: 80
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 5f402c13-e74f-4832-820a-6aa09032e8b9
content-length: 773
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "events": [
    {
      "timestamp": 1796317266845,
      "message": "{\"level\":\"INFO\",\"msg\":\"started\"}",
      "ingestionTime": 1797415001895,
      "eventId": "00000000000000000000000179741500189500000000000000000000"
    },
    {
      "timestamp": 1796317267845,
      "message": "{\"level\":\"ERROR\",\"msg\":\"payment failed\",\"orderId\":\"o-42\"}",
      "ingestionTime": 1797415001895,
      "eventId": "00000000000000000000000179741500189500000000000000000001"
    },
    {
      "timestamp": 1796317268845,
      "message": "{\"level\":\"INFO\",\"msg\":\"order shipped\",\"orderId\":\"o-41\"}",
      "ingestionTime": 1797415001895,
      "eventId": "00000000000000000000000179741500189500000000000000000002"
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
X-Amz-Date: 20261216T095641Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "filterPattern": "{ $.level = \"ERROR\" }"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 18da62ac-ba19-4a66-848c-66e938af0279
content-length: 821
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "events": [
    {
      "logStreamName": "task-1",
      "timestamp": 1796317267845,
      "message": "{\"level\":\"ERROR\",\"msg\":\"payment failed\",\"orderId\":\"o-42\"}",
      "ingestionTime": 1797415001895,
      "eventId": "00000000000000000000000179741500189500000000000000000001"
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
X-Amz-Date: 20261216T095641Z
Content-Length: 194
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: b0dc26bb-2bc3-4d99-a207-2df00f04179e
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

{}
```

### 8. DescribeLogGroups

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeLogGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupNamePrefix": "/docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a8d06637-e8c3-4565-90d7-a3cf732aeb72
content-length: 387
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "logGroups": [
    {
      "logGroupName": "/docs-demo/api",
      "creationTime": 1797415001885,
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
X-Amz-Date: 20261216T095641Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9797b2fe-e15b-4e9b-ab82-dee3d403f7cf
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 118 operations, 29 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.1285* answered `501` in 1.0.1031.

### AssociateKmsKey

Associates the specified KMS key with either one log group in the account, or with all stored CloudWatch Logs query insights results in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.AssociateKmsKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "kmsKeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d6cbff9f-6195-4c9d-80c4-d038ec59beb8
content-length: 95
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 891baa94-b1a2-469f-a0a2-be90ac4c16ea
content-length: 154
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "taskId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5ef2efee-905f-447e-84d0-19892bf74185
content-length: 92
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "importId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4d9c8f70-d4d5-42b1-aece-8b3a7b6481a2
content-length: 87
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "deliverySourceName": "example",
  "deliveryDestinationArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a0c0f002-c3bd-47d2-8c76-21d0b392a150
content-length: 113
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 1bb756aa-6ef4-4585-8f7f-503ecc509753
content-length: 90
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "importSourceArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "importRoleArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f52adf00-67d4-4ea0-975b-a1f25fcbbf68
content-length: 132
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupArnList": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 591d82c5-4231-4764-aaf0-3531a3eab8be
content-length: 119
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3619f63e-1b63-44fb-b5fe-17c37b81d5d8
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "logStreamName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3ebf69b6-eb1a-45a0-8967-121e4a03f292
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "lookupTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1aba5dd2-de75-4783-a683-44337ae63a72
content-length: 90
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 169
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: c97bbb30-209e-460c-a7c2-1598f9adef30
content-length: 262
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "policyName": "example",
  "policyType": "DATA_PROTECTION_POLICY"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 730a593c-796d-4bcf-b139-a172d87b0907
content-length: 86
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 40bab6fe-6bc5-40ad-ac56-35a83ad4d468
content-length: 179
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cd59d78e-a46d-41cc-aceb-ead32c1c352f
content-length: 101
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a0bfc29a-7e5f-47a2-87a6-6a66725f28a2
content-length: 113
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "deliveryDestinationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8e20bf25-0ed1-4f2f-b657-2b25ad4605d8
content-length: 113
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d5674f6b-952e-4a57-a6c5-13bdd92dcb1d
content-length: 108
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "destinationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c12cb37c-7f3b-48a7-a196-7d18ff965394
content-length: 92
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cb427741-ba43-4d58-82cd-d0c3cbe115a6
content-length: 85
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "integrationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1573e2d7-b0ce-4497-bb51-8820a748fcba
content-length: 96
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "anomalyDetectorArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 35a14fa7-0588-460d-829f-fc1718b4d49b
content-length: 251
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value at 'anomalyDetectorArn' failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws:logs:[a-z0-9-]+:\\d{12}:anomaly-detector:[a-zA-Z0-9-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteLogGroup

Deletes the specified log group and permanently deletes all the archived log events associated with the log group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DeleteLogGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5bc60afe-1cdd-4120-b25d-2342d9a538ff
content-length: 2
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "logStreamName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 84fadead-644b-48a4-8e33-805e9b454227
content-length: 90
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "lookupTableArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 60983e89-a2eb-4909-b1f9-54e792555c77
content-length: 93
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "filterName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 867d253f-b059-4066-a506-9dc496ee1b9e
content-length: 90
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "queryDefinitionId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ef3b0b97-50f9-48c8-88f1-a961149537ad
content-length: 221
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Query definition id is invalid. (Service: AWSLogs; Status Code: 400; Error Code: ResourceNotFoundException; Request ID: ef3b0b97-50f9-48c8-88f1-a961149537ad; Proxy: null)"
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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: faf100a9-5800-437b-9a6d-abc1049ba292
content-length: 73
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9e1e3c8b-f6bf-4f78-a2b0-b1df446b0ccb
content-length: 90
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3a46daee-81f3-419d-b0f4-20715f751802
content-length: 100
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "filterName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 063d6206-496e-44ae-b6e7-bb54a3e58938
content-length: 90
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4adb716f-d785-4c7f-be57-b02d297f3e1c
content-length: 76
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 883fef99-9c91-4b3c-b6be-879dc53651bc
content-length: 90
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "policyType": "DATA_PROTECTION_POLICY"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a80eb2ce-dc3e-4d65-8e83-62a556c99cb8
content-length: 22
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: e70470eb-f069-489f-b9cb-6009b95ffebe
content-length: 63049
date: Wed, 16 Dec 2026 09:56:41 GMT

{
  "configurationTemplates": [
    {
      "service": "aidevops",
      "logType": "APPLICATION_LOGS",
      "resourceType": "subscription",
      "deliveryDestinationType": "S3",
      "defaultDeliveryConfigValues": {
        "recordFields": [
          "resource_arn",
          "event_timestamp",
          "optional_account_id",
          "optional_agent_space_id",
          "optional_level",
          "optional_association_id",
          "optional_status",
          "optional_webhook_id",
          "optional_mcp_endpoint_url",
          "optional_service_type",
          "optional_service_endpoint_url",
… (4999 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDeliveries

Retrieves a list of the deliveries that have been created in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeDeliveries
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7a34142f-39ec-4227-99ad-8223624a41a9
content-length: 17
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6efd644d-ba19-4b74-8e88-68a01e1811e9
content-length: 27
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: af590ae4-8c1e-4782-a121-e6b94faf306f
content-length: 22
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c38407fc-7492-4a61-9f18-476e17b8e4b4
content-length: 19
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d1998e9e-2a67-421a-8b80-a5af847ce8b7
content-length: 18
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 48ca2326-5444-4f6c-be56-1611c57fe314
content-length: 77
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "importId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e0b416c9-7f96-488e-b45a-db9618af698a
content-length: 87
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 44776f33-79f1-4600-8e6c-e17da10c5f3d
content-length: 14
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7b8808dc-0e1e-4ba7-a039-3cc24237131a
content-length: 77
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6e030315-a9a2-4d21-9a97-fbe17a8e745a
content-length: 16
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 406b11d7-4a6b-4d2f-8a63-d1182bbcb185
content-length: 97
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 43bf9582-5140-4f86-a161-a976acabdfb0
content-length: 19
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: f94fdf57-78ad-41ee-832b-d382e7314be7
content-length: 20
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 61e6f07e-95e5-4294-ac1c-eebc46bca6f2
content-length: 14
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7b4b549a-cb7c-4512-9b81-24e2081fa679
content-length: 23
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 27a4a9a6-51ce-4122-983a-1de1a24b1c76
content-length: 23
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5ab4a04f-bb9c-492b-a335-7f3e5da152d7
content-length: 90
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 553e3869-c3ee-4725-b035-faf2e257c8be
content-length: 104
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: dd19aff4-96a2-48a9-b88b-e749ee2d5a36
content-length: 96
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6a6e4783-ad00-47f1-9ff6-09595f03ef8b
content-length: 97
date: Wed, 16 Dec 2026 09:56:41 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fcda16b8-8525-47b4-989a-e53432713349
content-length: 111
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4e06782e-d03f-46e4-9b3a-7b049b681ec7
content-length: 101
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d355e549-4a2e-4954-b4f5-43f553669022
content-length: 113
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "deliveryDestinationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1ceb42a6-a49c-459f-b35c-f6a45482d0fc
content-length: 113
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0f17a48f-f0e4-4b55-b8db-b541906ae4c0
content-length: 108
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "integrationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 07d674fa-22fa-4f59-b3e2-a3fedad53c15
content-length: 96
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "anomalyDetectorArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: aea35905-2a19-4328-a4eb-f218208ea532
content-length: 251
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value at 'anomalyDetectorArn' failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws:logs:[a-z0-9-]+:\\d{12}:anomaly-detector:[a-zA-Z0-9-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetLogEvents

Lists log events from the specified log stream.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.GetLogEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logStreamName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: aa81599d-b461-45ee-b92e-4f2757fc7a96
content-length: 97
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "dataSourceName": "example",
  "dataSourceType": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 76ec68f1-f018-459a-aa77-d02b5171d4d7
content-length: 859
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f10dfb79-8c53-497c-83d4-1c480895256a
content-length: 97
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logObjectPointer": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1c71b719-dcad-414f-bc8a-7b5af5a21575
content-length: 85
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logRecordPointer": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 254faa96-4c12-44cb-ae05-62a318ced3cc
content-length: 95
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "lookupTableArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 130a0745-6712-491e-b214-6c6ca12acb93
content-length: 93
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "queryId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 48fad261-7d02-4c43-af69-9668d76148d5
content-length: 93
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 54dbcdc6-4482-464b-a0bb-55c21be53131
content-length: 100
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example",
  "startTime": 1,
  "endTime": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e97e8d72-75fb-4d65-9697-9256d37febe0
content-length: 100
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5e941d37-a91b-4baf-9e5b-4e28e0de0858
content-length: 26
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4439312e-4d7c-457b-ba65-048a3e28f0bd
content-length: 90
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "groupBy": "DATA_SOURCE_NAME_TYPE_AND_FORMAT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 17744dc9-6715-4a39-b4ac-9cf3f6aa6910
content-length: 33
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: faf1a807-5951-41d3-a733-9a5ddfb2d580
content-length: 16
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 412f97e8-8255-49ba-ab03-80ae3fa047e5
content-length: 45
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d7996339-2df8-409c-a856-18545e4c6118
content-length: 23
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0e1e4782-b45d-4dee-90fa-7d9587bde95c
content-length: 16
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "queryId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9b13670f-fca6-4c1c-acf0-91b53f6842e5
content-length: 34
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d99cd58f-b121-43f5-ad20-209d41ed1e77
content-length: 23
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "integrationArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3e218257-eac6-4688-8170-6cc54cd478f7
content-length: 184
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7f7fe17a-fbe1-4b4b-9ea3-b571a918433f
content-length: 27
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "resourceArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0a5f60de-4186-4afd-82b9-5af3e41f2c4f
content-length: 204
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9228e512-4c4b-475a-a8a9-b5196d90a4fd
content-length: 90
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "policyName": "example",
  "policyDocument": "example",
  "policyType": "DATA_PROTECTION_POLICY"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 91acc7e0-d1f8-4d5a-aafd-9e77ff173120
content-length: 289
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "bearerTokenAuthenticationEnabled": false
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: aad05dce-c5b2-49f8-bfe1-b511923b58b7
content-length: 90
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "policyDocument": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 068da265-6b52-469b-ba88-62c3d54dced0
content-length: 289
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 67fecde5-c484-4ec5-84e5-6ee5dc37dba1
content-length: 160
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "deliveryDestinationName": "example",
  "deliveryDestinationPolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c6ce3930-0107-4a9e-9081-dc4a8cdc5792
content-length: 102
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example",
  "resourceArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "logType": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5cd8dda8-5871-4f05-9eaa-723fe25caf07
content-length: 120
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "destinationName": "example",
  "targetArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "roleArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d739f6be-6b54-47fb-bf54-dc34f9736049
content-length: 98
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "destinationName": "example",
  "accessPolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9b1bccc9-ccf3-4be5-ac84-995e16cf0515
content-length: 176
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "policyDocument": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: be41f4d1-92d1-4c4d-a33c-6aec2b027ef4
content-length: 96
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 240
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 0dfd7a57-baa3-4bcd-8a7f-514168cbe960
content-length: 393
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 54cc2c23-1afe-4e2b-a8e4-1ad16fe0fe6c
content-length: 90
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "deletionProtectionEnabled": false
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 25c41a40-a66d-429b-8d25-2d0e9bb49a7a
content-length: 90
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 178
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 4fd10f41-df7b-4da9-8234-c50f85ef5aa6
content-length: 90
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example",
  "queryString": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: dce08e8d-0aec-4e8d-b7d1-25d4ee0a6585
content-length: 60
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5b7041c2-5b85-4a75-8ff2-e3218f5b15ed
content-length: 77
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "retentionInDays": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 34207e63-f7b3-47f5-ba95-42f803e598df
content-length: 90
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "storageTier": "STANDARD"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2d438df1-9f0d-48a0-a5fb-27124ded830d
content-length: 58
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "storageTier": "STANDARD",
  "lastUpdatedTime": 1797415002051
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
X-Amz-Date: 20261216T095642Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 90c161b7-114c-49cb-a683-0901b94b02d4
content-length: 112
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fd8d027b-8bb3-475d-9dc0-6c100ea80bfb
content-length: 76
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: be89cf32-9967-4ba1-8050-818efce09a47
content-length: 115
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 100b2ab4-d306-4433-8584-05590cb4a429
content-length: 83
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "startTime": 1,
  "endTime": 1,
  "queryString": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7ead8b83-8197-4569-87cf-cd3d0f576bc4
content-length: 377
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "MalformedQueryException",
  "queryCompileError": {
    "location": {
      "startCharOffset": 0,
      "endCharOffset": 7
    },
    "message": "The command example is not a valid query command."
  },
  "message": "unexpected symbol found example at line 1 and position 0 (Service: AWSLogs; Status Code: 400; Error Code: MalformedQueryException; Request ID: 7ead8b83-8197-4569-87cf-cd3d0f576bc4; Proxy: null)"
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
X-Amz-Date: 20261216T095642Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "queryId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1c51e06a-aed1-48b2-8fcc-78b54ac09ab1
content-length: 91
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: af7c4fd2-2aa9-4c89-8649-34c8cc0ae27d
content-length: 90
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 72ee2462-a94a-4c22-80aa-1c5be3411c4b
content-length: 204
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 6b1acea1-ba55-48d6-8b04-7f201039004d
content-length: 77
date: Wed, 16 Dec 2026 09:56:42 GMT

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

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.TestTransformer
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2263913d-57b4-457d-b2ba-a88dd8fa2cd0
content-length: 115
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "InvalidParameterException",
  "message": "transformerConfig[0] must name exactly one processor, named none"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UntagLogGroup

The UntagLogGroup operation is on the path to deprecation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.UntagLogGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 1b65d54a-ee6f-4330-b60d-7c4727f7a182
content-length: 90
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: d2ca416a-50d4-4b1d-ba31-787a3bdfcc20
content-length: 204
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "anomalyDetectorArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 99afb19b-48bd-4d7d-9047-e3ee6d88055f
content-length: 251
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value at 'anomalyDetectorArn' failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws:logs:[a-z0-9-]+:\\d{12}:anomaly-detector:[a-zA-Z0-9-]+"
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
X-Amz-Date: 20261216T095642Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f30eec50-6ac6-4291-acf1-dae971916a9e
content-length: 101
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "anomalyDetectorArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "enabled": false
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fae3c687-4e20-4af9-95ab-df55a2a6832d
content-length: 251
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "InvalidParameterException",
  "message": "1 validation error detected: Value at 'anomalyDetectorArn' failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws:logs:[a-z0-9-]+:\\d{12}:anomaly-detector:[a-zA-Z0-9-]+"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateLookupTable

Updates an existing lookup table by replacing all of its content with new CSV data or CloudWatch Logs query results.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.UpdateLookupTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "lookupTableArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f0b526c6-df86-4962-8c17-697bc5111eb9
content-length: 90
date: Wed, 16 Dec 2026 09:56:42 GMT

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
X-Amz-Date: 20261216T095642Z
Content-Length: 175
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 107ee69b-1306-4825-a56e-21b02daf6c9e
content-length: 262
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'executionRoleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(?:aws|aws-cn|aws-us-gov|aws-iso-{0,1}[a-z]{0,1}):iam::([0-9]{12}):role\\/(.+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.
