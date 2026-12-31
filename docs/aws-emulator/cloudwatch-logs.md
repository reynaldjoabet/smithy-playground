# Amazon CloudWatch Logs

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `CloudWatch Logs`
- **sigv4 signing name:** `logs`
- **Endpoint prefix:** `logs`
- **ARN namespace:** `logs`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `logs`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261231T201357Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: fe7069a0-f7e5-401f-a2f0-7b4ddf6c06ee
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "retentionInDays": 14
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1ed7289d-e1c5-4cd8-8325-04fc155d6e96
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "logStreamName": "task-1"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 073ece09-5fce-4f5c-adf7-7c435a727a19
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 371
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 1e8c11a0-4cc2-437d-8594-fcaabafe4f13
content-length: 133
date: Thu, 31 Dec 2026 20:13:57 GMT

{
  "nextSequenceToken": "00000000000000000000000000000000000000000000000000000000",
  "rejectedLogEventsInfo": {
    "tooOldLogEventEndIndex": 3
  }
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
X-Amz-Date: 20261231T201357Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 1aca3075-ad66-4644-93a4-350521bc9181
content-length: 178
date: Thu, 31 Dec 2026 20:13:57 GMT

{
  "events": [],
  "nextForwardToken": "f/00000000000000000000000000000000000000000000000000000000/s",
  "nextBackwardToken": "b/00000000000000000000000000000000000000000000000000000000/s"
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
X-Amz-Date: 20261231T201357Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api",
  "filterPattern": "{ $.level = \"ERROR\" }"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d9b3f02a-70f8-4c6e-8b63-221358f7a09a
content-length: 121
date: Thu, 31 Dec 2026 20:13:57 GMT

{
  "events": [],
  "searchedLogStreams": [],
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
X-Amz-Date: 20261231T201357Z
Content-Length: 194
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: cfedd5d1-e719-4df8-b757-78440d5255bb
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

{}
```

### 8. DescribeLogGroups

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeLogGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201357Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupNamePrefix": "/docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: e5dc8f51-079e-4b73-9adf-8e261ca133bb
content-length: 387
date: Thu, 31 Dec 2026 20:13:57 GMT

{
  "logGroups": [
    {
      "logGroupName": "/docs-demo/api",
      "creationTime": 1798748037860,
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
X-Amz-Date: 20261231T201357Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "/docs-demo/api"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d36103f9-4d92-405f-ad97-9b18288de296
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "kmsKeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4cf273b1-7eab-4d70-b3de-d008f758b4ba
content-length: 95
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 8f2e3de0-aa7e-44de-a5cb-96faa80e741a
content-length: 154
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "taskId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6c2f159d-0179-44fe-b763-1a2aee8d1e03
content-length: 92
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "importId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1798210d-8427-4e03-9bc4-1b1e3c2ceec8
content-length: 87
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "deliverySourceName": "example",
  "deliveryDestinationArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b7de38c3-1e99-4ac1-a42b-8ff2257f58fe
content-length: 113
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 1aa2459e-acaf-4246-a300-3277b9b4f49b
content-length: 90
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "importSourceArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "importRoleArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 94f4bd53-b830-41fb-b46b-81846670c057
content-length: 132
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupArnList": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d890fa93-06de-4d75-86fa-2a8ccd4b6e55
content-length: 119
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 03f989fd-19e8-4070-91fb-a232d2233fce
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "logStreamName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2185136d-4f08-4e48-8a1c-fa6fee3bfb25
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "lookupTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ee18e399-60bb-4180-ac32-e00bc2f1bcb9
content-length: 117
date: Thu, 31 Dec 2026 20:13:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "Exactly one of tableBody or queryId must be provided, but not both"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateScheduledQuery

Creates a scheduled query that runs CloudWatch Logs Insights queries at regular intervals.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.CreateScheduledQuery
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201357Z
Content-Length: 169
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 24357fe0-39c8-4fd4-b89f-04f6f4d60151
content-length: 262
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "policyName": "example",
  "policyType": "DATA_PROTECTION_POLICY"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 62c6070b-2e65-4967-a966-e1e898a4eed0
content-length: 86
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0f832889-8e6c-497c-a3ba-0bd25413bf8c
content-length: 179
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6ef3e0f4-b18d-4f9a-8b2f-adc32f18dee3
content-length: 101
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2da601a4-a273-4f14-8200-d7035f775853
content-length: 113
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "deliveryDestinationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ac755ee6-b792-4d9e-a302-feae65fabc59
content-length: 113
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 881cda77-9af0-4161-96cd-9fe26f6f5831
content-length: 108
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "destinationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ea67ea2b-fcb1-4cb1-9cf7-2bd7a8c3617a
content-length: 92
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d7605c6a-1c71-4753-a078-f33a071af7ff
content-length: 85
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "integrationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4c7ea42d-6f11-4300-a838-0a6e1404b7b2
content-length: 96
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "anomalyDetectorArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6a09dd07-106c-4fb4-8793-8ecb7e258373
content-length: 251
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8fdf19ff-eda5-43fb-b004-7120e5f91358
content-length: 2
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "logStreamName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fa577be1-96d5-4c68-9184-bb8dbbb6b637
content-length: 90
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "lookupTableArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0505f4da-fc6e-40de-8a3e-5cb1814217b8
content-length: 93
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "filterName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 87dc2e3c-949f-4873-b5e6-12cfeb379cde
content-length: 90
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "queryDefinitionId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2fc80f39-9779-4a1a-bf2f-d91316aa872f
content-length: 221
date: Thu, 31 Dec 2026 20:13:57 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Query definition id is invalid. (Service: AWSLogs; Status Code: 400; Error Code: ResourceNotFoundException; Request ID: 2fc80f39-9779-4a1a-bf2f-d91316aa872f; Proxy: null)"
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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cc1f8118-a02d-4a44-bcd2-274ebd1ab713
content-length: 73
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 100e69b6-1d66-45df-9c2f-943d80ea42bc
content-length: 90
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8dbe2e62-ae0f-4221-9091-1df1617040ce
content-length: 100
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "filterName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5fd8b20f-cd54-413e-96f6-0c615d6bdd35
content-length: 90
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b608a021-77b9-48c4-b7c0-c33e9e5f8c90
content-length: 76
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 04120069-8ead-48c0-87b1-19e83a441e0c
content-length: 90
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "policyType": "DATA_PROTECTION_POLICY"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4acc3fd3-742f-43e0-b928-d82ed8d701ef
content-length: 22
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 480756bf-50b0-4c94-a9b4-0e001f96e582
content-length: 64785
date: Thu, 31 Dec 2026 20:13:57 GMT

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
          "optional_account_id",
          "optional_agent_space_id",
          "optional_level",
          "optional_association_id",
          "optional_status",
          "optional_webhook_id",
          "optional_mcp_endpoint_url",
          "optional_service_type",
          "optional_service_endpoint_url",
… (5158 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDeliveries

Retrieves a list of the deliveries that have been created in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.DescribeDeliveries
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: ee433aca-aaea-4646-b71f-c2d09a0400ea
content-length: 17
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 55aa131c-43d9-497c-82f3-ace508127a37
content-length: 27
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 82343276-a460-4448-8fef-e9b5be9afe06
content-length: 22
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 613237b6-b10c-4f42-b430-615f8d4f643d
content-length: 19
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5595a946-9721-4fab-bf0d-2fd0c986fc4c
content-length: 18
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 150ce4de-2ccd-49dc-90c9-bf733dcd1c58
content-length: 77
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "importId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ef5c10de-de59-4913-82fd-c7a5b3d4ebef
content-length: 87
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: bc9965a8-79e9-4f14-b949-f602e01a6b1f
content-length: 14
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5b08a070-bd30-4b87-af92-006da917e6da
content-length: 77
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5546f72b-00ee-4be9-af49-0ad99aa8e3b6
content-length: 16
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201357Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4c82f15f-9639-4ba2-adc6-528d26edaf1d
content-length: 97
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3e1d91d1-77dc-4be6-9b9e-e21f201750a5
content-length: 19
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 47dd8fef-fb8c-4bdb-b2e5-9c841019ff9e
content-length: 20
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1da39e46-489d-4541-9df6-7b5d699f3a49
content-length: 14
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2e8e5670-571f-43c7-8684-c4884d27121a
content-length: 23
date: Thu, 31 Dec 2026 20:13:57 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 138aca48-f857-435b-92b0-72fc6d15cc41
content-length: 23
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 05c39e4d-76a5-49af-af9b-8b533119fcf0
content-length: 90
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f8d1f523-5a4e-4bd7-b000-3a92f37d35f9
content-length: 104
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 660df603-f463-4e5e-999c-c28a96b56e16
content-length: 96
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2f8deebc-b240-402a-9c51-f084d7c408c7
content-length: 97
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a643b3c7-5432-4a30-99bc-67e1df30bc30
content-length: 111
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d79fccdd-6dcc-45a4-9b85-4adc30f30431
content-length: 101
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a5ef1667-ceef-4636-9304-0f9a5c4a4c9a
content-length: 113
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "deliveryDestinationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c8ecdfed-d323-43e8-bd93-2b156f07c7c1
content-length: 113
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a58b9ab7-9f72-4c76-bc91-6322d436d6c9
content-length: 108
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "integrationName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 36c6c6f2-4cb2-495f-8c72-3946c3a5cfdd
content-length: 96
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "anomalyDetectorArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6ed404d2-95af-43af-b405-33ab9efd7070
content-length: 251
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logStreamName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 643e14b2-bf37-42e9-865e-cd5154f84f5d
content-length: 97
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "dataSourceName": "example",
  "dataSourceType": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 134bcc0e-e564-486e-b429-3db564120688
content-length: 859
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a2762db9-ba91-46cf-a702-f5607da37441
content-length: 97
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logObjectPointer": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 130e536c-ea2c-4ee9-898a-e242719b9be9
content-length: 85
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logRecordPointer": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6333b786-94f9-4803-b202-f1b18a2dcc9d
content-length: 95
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "lookupTableArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1568ffc7-d5e4-474a-b570-05c00b58c551
content-length: 93
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "queryId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cc244ab7-d3da-458d-bfa0-2e959d198361
content-length: 93
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4807e1ca-4b39-4128-a386-8d44204485f0
content-length: 100
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "identifier": "example",
  "startTime": 1,
  "endTime": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f8de1f81-62b5-42d4-8494-2292f689e715
content-length: 100
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 568dfd40-3668-4726-b09e-544c0a3cdf76
content-length: 26
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c351ccbb-01b1-4c32-a2f1-0beb83369dcc
content-length: 90
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "groupBy": "DATA_SOURCE_NAME_TYPE_AND_FORMAT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 44f4175e-b835-4769-8902-7de230ec0222
content-length: 33
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 733a924f-0067-4002-aa02-2894b7fb2e34
content-length: 16
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: b08ed3b6-1d9f-432f-9b39-282832dc48d2
content-length: 45
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: e2706209-0aa5-4be5-824e-751734e12112
content-length: 23
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2555f529-5825-428b-82dd-8c56bef2f42f
content-length: 16
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "queryId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f61012ca-bf1c-4af6-b1c7-eedc3a8e86cc
content-length: 34
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5abacb18-3739-4bf6-aeb8-a57b9f0ac55b
content-length: 23
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "integrationArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 92d8b8ca-7d70-4627-a150-fc5e83743973
content-length: 184
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: fb266765-b0df-443e-ae4d-76295eef5b66
content-length: 27
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "resourceArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 47134337-3e2e-46e5-9f9d-983f21ee4d62
content-length: 204
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 47f9a319-cc32-48f7-9fb4-bb1c2290d8d7
content-length: 90
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "policyName": "example",
  "policyDocument": "example",
  "policyType": "DATA_PROTECTION_POLICY"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 01afa753-42be-43b2-ae03-914ad3837410
content-length: 289
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "bearerTokenAuthenticationEnabled": false
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 84d9236a-9867-4834-a8b2-27fc035ec6c7
content-length: 90
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "policyDocument": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 30d7f476-4d46-4dd6-8bd5-02c620c00787
content-length: 289
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fed971d4-f874-49b9-8ffa-d309324afb82
content-length: 160
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "deliveryDestinationName": "example",
  "deliveryDestinationPolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d064d970-005c-4e92-b508-fe545903770e
content-length: 102
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example",
  "resourceArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "logType": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cab0540a-a738-419f-b186-bdf18729b475
content-length: 120
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "destinationName": "example",
  "targetArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "roleArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0f6d8022-bdae-403c-994e-d26136725a7b
content-length: 98
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "destinationName": "example",
  "accessPolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 347f708c-4e18-4b7d-aebe-ea355caf0677
content-length: 176
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "policyDocument": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 18c3034f-21c2-455c-8d9e-bea9b9ad214f
content-length: 96
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 240
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: d3f17df2-0a88-40b6-a3cf-e29c64390135
content-length: 393
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 5a2388fd-6830-4180-9596-8c0b00a6c727
content-length: 90
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example",
  "deletionProtectionEnabled": false
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8a43a23c-ec1c-43e0-976f-0fa9538354b0
content-length: 90
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 178
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: d616ff29-e00c-4836-9430-aeb6174cdaad
content-length: 123
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "__type": "InvalidParameterException",
  "message": "The specified filter pattern requires metric values to be static numbers"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-putmetricfilter) for a successful call.

### PutQueryDefinition

Creates or updates a query definition for CloudWatch Logs Insights.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.PutQueryDefinition
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201358Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example",
  "queryString": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 02b781c0-7f4b-44cd-8b37-a70d6838b871
content-length: 60
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 18ec7585-17bb-4715-9022-0648c0ad7d50
content-length: 77
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupName": "example",
  "retentionInDays": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 49d2d853-de1b-47f8-a408-f6b9f55db8f0
content-length: 90
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "storageTier": "STANDARD"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1f84aefa-b1ff-4189-b422-104ed9841f13
content-length: 58
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "storageTier": "STANDARD",
  "lastUpdatedTime": 1798748038050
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
X-Amz-Date: 20261231T201358Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: e56d5dab-6444-4326-858f-ef9271800b7d
content-length: 112
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 82a104bf-be32-4790-bf67-25331a5d3a64
content-length: 76
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 2fd80628-b905-478c-8481-3df60e8e8b0b
content-length: 115
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "logGroupIdentifiers": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7f0b1f2d-177e-42ac-ab7f-220d57faafeb
content-length: 91
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "__type": "InvalidParameterException",
  "message": "Could not parse LogGroup as a valid ARN."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### StartQuery

Starts a query of one or more log groups or data sources using CloudWatch Logs Insights.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.StartQuery
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201358Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "startTime": 1,
  "endTime": 1,
  "queryString": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cd138a55-825c-460a-808c-5848c541478a
content-length: 377
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "__type": "MalformedQueryException",
  "queryCompileError": {
    "location": {
      "startCharOffset": 0,
      "endCharOffset": 7
    },
    "message": "The command example is not a valid query command."
  },
  "message": "unexpected symbol found example at line 1 and position 0 (Service: AWSLogs; Status Code: 400; Error Code: MalformedQueryException; Request ID: cd138a55-825c-460a-808c-5848c541478a; Proxy: null)"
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
X-Amz-Date: 20261231T201358Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "queryId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 90dc0860-dc80-44f3-8f1f-f2ea41c29173
content-length: 91
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: e65ad01d-ac11-4292-9b63-e1b8b78fcc21
content-length: 90
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 7e6bc0ed-bf5f-48e4-8190-507fd104a03c
content-length: 204
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 2ec3c765-7039-4cac-bc0b-d7e8098ba554
content-length: 77
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: b825e809-0a49-49ab-bde3-8f2d25332905
content-length: 115
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 44105ec1-371f-4518-aea9-2085460c60ec
content-length: 90
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 99e040af-5bd4-4e36-bc9f-28ba6fa2e9c1
content-length: 204
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "anomalyDetectorArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ae53584a-b0fc-44eb-bc52-2ca02e875781
content-length: 251
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f0ff9ed6-f772-473c-81c3-062be2c0c737
content-length: 101
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "anomalyDetectorArn": "arn:aws:logs:us-east-1:000000000000:example/example",
  "enabled": false
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2e4467ea-5c95-4372-bbf6-49ce70e424c4
content-length: 251
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "lookupTableArn": "arn:aws:logs:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: be24746f-6ed3-4f56-9664-068b53fef437
content-length: 117
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "__type": "InvalidParameterException",
  "message": "Exactly one of tableBody or queryId must be provided, but not both"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateScheduledQuery

Updates an existing scheduled query with new configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Logs_20140328.UpdateScheduledQuery
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201358Z
Content-Length: 175
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/logs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: b590649f-4938-4f8d-9cc5-30473ea9ed41
content-length: 262
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'executionRoleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(?:aws|aws-cn|aws-us-gov|aws-iso-{0,1}[a-z]{0,1}):iam::([0-9]{12}):role\\/(.+)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.
