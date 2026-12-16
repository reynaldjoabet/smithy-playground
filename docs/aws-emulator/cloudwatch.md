# Amazon CloudWatch

## Wire protocol

- **Protocol:** `awsJson1_0`
- **SDK id:** `CloudWatch`
- **sigv4 signing name:** `monitoring`
- **Endpoint prefix:** `monitoring`
- **ARN namespace:** `monitoring`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `monitoring`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListMetrics`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:monitoring" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.0' \
  -H 'X-Amz-Target: GraniteServiceVersion20100801.ListMetrics' \
  --data-binary '{"Namespace":"AWS/SQS"}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Publish a custom metric, read it back, create an alarm on it, force the alarm's state to see its history, then delete the alarm. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. PutMetricData

A metric exists once it has a data point; no create call is needed.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutMetricData
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 243
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Namespace": "DocsDemo",
  "MetricData": [
    {
      "MetricName": "Orders",
      "Dimensions": [
        {
          "Name": "Service",
          "Value": "checkout"
        }
      ],
      "Value": 3,
      "Unit": "Count"
    },
    {
      "MetricName": "Orders",
      "Dimensions": [
        {
          "Name": "Service",
          "Value": "checkout"
        }
      ],
      "Value": 5,
      "Unit": "Count"
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 937af6ec-3b9f-4db2-a10f-2cf27c0126c1
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

### 2. ListMetrics

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.ListMetrics
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Namespace": "DocsDemo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 40c09c9c-c23a-417d-bed2-6f5c3c991fb6
content-length: 113
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "Metrics": [
    {
      "Namespace": "DocsDemo",
      "MetricName": "Orders",
      "Dimensions": [
        {
          "Name": "Service",
          "Value": "checkout"
        }
      ]
    }
  ]
}
```

### 3. GetMetricData

The sum per 5 minutes over the last hour.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.GetMetricData
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 233
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StartTime": 1797410220,
  "EndTime": 1797414120,
  "MetricDataQueries": [
    {
      "Id": "orders",
      "MetricStat": {
        "Metric": {
          "Namespace": "DocsDemo",
          "MetricName": "Orders",
          "Dimensions": [
            {
              "Name": "Service",
              "Value": "checkout"
            }
          ]
        },
        "Period": 300,
        "Stat": "Sum"
      }
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: a582977b-536c-42bc-b3c1-9847e23e8698
content-length: 136
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "MetricDataResults": [
    {
      "Id": "orders",
      "Label": "Orders",
      "Timestamps": [],
      "Values": [],
      "StatusCode": "Complete",
      "Messages": []
    }
  ],
  "Messages": []
}
```

### 4. PutMetricAlarm

In alarm when more than 100 orders arrive in 5 minutes.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutMetricAlarm
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 282
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "docs-demo-order-spike",
  "Namespace": "DocsDemo",
  "MetricName": "Orders",
  "Dimensions": [
    {
      "Name": "Service",
      "Value": "checkout"
    }
  ],
  "Statistic": "Sum",
  "Period": 300,
  "EvaluationPeriods": 1,
  "Threshold": 100,
  "ComparisonOperator": "GreaterThanThreshold",
  "TreatMissingData": "notBreaching"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 5ddf5bf1-73c2-4ebf-b669-e5955880f78f
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

### 5. SetAlarmState

For testing actions: the next evaluation sets the real state again.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.SetAlarmState
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "docs-demo-order-spike",
  "StateValue": "ALARM",
  "StateReason": "docs demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: ff1a073b-5da1-45b4-a810-3fc97cc6d1e9
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

### 6. DescribeAlarms

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DescribeAlarms
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmNames": [
    "docs-demo-order-spike"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: e050b26c-64ff-42c0-b222-c8b0d7feb1e5
content-length: 754
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "CompositeAlarms": [],
  "MetricAlarms": [
    {
      "AlarmName": "docs-demo-order-spike",
      "AlarmArn": "arn:aws:cloudwatch:us-east-1:000000000000:alarm:docs-demo-order-spike",
      "AlarmConfigurationUpdatedTimestamp": 1797415002.448,
      "ActionsEnabled": true,
      "OKActions": [],
      "AlarmActions": [],
      "InsufficientDataActions": [],
      "StateValue": "ALARM",
      "StateReason": "docs demo",
      "StateUpdatedTimestamp": 1797415002.451,
      "MetricName": "Orders",
      "Namespace": "DocsDemo",
      "Statistic": "Sum",
      "Dimensions": [
        {
          "Name": "Service",
          "Value": "checkout"
        }
      ],
      "Period": 300,
      "EvaluationPeriods": 1,
      "Threshold": 100.0,
      "ComparisonOperator": "GreaterThanThreshold",
      "TreatMissingData": "notBreaching",
      "StateTransitionedTimestamp": 1797415002.451,
      "CreationId": "45489624-b7f5-4ad6-af3a-f90408b299f8/1797415002448"
    }
  ],
  "LogAlarms": []
}
```

### 7. DescribeAlarmHistory

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DescribeAlarmHistory
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "docs-demo-order-spike",
  "HistoryItemType": "StateUpdate"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 3e22949e-0db2-4cf1-b4bb-c0e27c6194a3
content-length: 425
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "AlarmHistoryItems": [
    {
      "AlarmName": "docs-demo-order-spike",
      "AlarmType": "MetricAlarm",
      "Timestamp": 1797415002.451,
      "HistoryItemType": "StateUpdate",
      "HistorySummary": "Alarm updated from INSUFFICIENT_DATA to ALARM",
      "HistoryData": "{\"version\":\"1.0\",\"oldState\":{\"stateValue\":\"INSUFFICIENT_DATA\",\"stateReason\":\"Unchecked: Initial alarm creation\"},\"newState\":{\"stateValue\":\"ALARM\",\"stateReason\":\"docs demo\"}}"
    }
  ]
}
```

### 8. DeleteAlarms

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DeleteAlarms
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmNames": [
    "docs-demo-order-spike"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 081e007f-a040-46a8-89a0-4655b7954b59
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 59 operations, 28 accepted the placeholder call, 3 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AssociateDatasetKmsKey

Associates an Amazon Web Services Key Management Service (Amazon Web Services KMS) customer managed key with the specified dataset.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.AssociateDatasetKmsKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DatasetIdentifier": "example",
  "KmsKeyArn": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 62972561-fafa-4cfe-8bec-ba3f6bc7c436
content-length: 513
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'datasetIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (default|arn:[a-zA-Z0-9-]+:cloudwatch:[a-zA-Z0-9-]*:\\d{12}:dataset/default); Value 'arn:aws:monitoring:us-east-1:000000000000:example/example' at 'kmsKeyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[a-zA-Z0-9-]+:kms:[a-zA-Z0-9-]+:\\d{12}:key/[a-f0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateResourceMetricsConfiguration

Creates a resource metrics configuration for an Amazon Web Services resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.CreateResourceMetricsConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.0
x-amzn-requestid: ade1e2f8-307d-4043-83d2-f7b995314b0c
content-length: 135
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateResourceMetricsConfiguration is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteAlarmMuteRule

Deletes a specific alarm mute rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DeleteAlarmMuteRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmMuteRuleName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: b6a6a136-f86a-4431-a6d8-d6d49c4a5cd2
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteAlarms

Deletes the specified alarms.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DeleteAlarms
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 307bda63-a50d-4f8a-a9f8-e80b7f2c84a5
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteAnomalyDetector

Deletes the specified anomaly detection model from your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DeleteAnomalyDetector
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: e6c6b7db-dbb5-4f6e-8994-8f623b3efd7c
content-length: 195
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.service#MissingRequiredParameterException",
  "message": "Either an AnomalyDetectorId or a metric definition must be provided to identify the anomaly detector to delete."
}
```

`400` `MissingRequiredParameterException`: the placeholder values failed the operation's input validation.

### DeleteDashboards

Deletes all dashboards that you specify.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DeleteDashboards
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DashboardNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: c5f232f2-af8f-44c3-bdab-af361e01de8e
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteInsightRules

Permanently deletes the specified Contributor Insights rules.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DeleteInsightRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 07dbe332-b74f-4472-87d5-9acf0035bb7b
content-length: 15
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "Failures": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteMetricDataQueryDefinition

Deletes a metric data query definition.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DeleteMetricDataQueryDefinition
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Id": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 2dd3a929-fec1-47a7-9478-6f24e72eb40d
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteMetricStream

Permanently deletes the metric stream that you specify.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DeleteMetricStream
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 992de64d-29b9-4171-918b-5bcdb743d9a8
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteResourceMetricsConfiguration

Deletes the resource metrics configuration for an Amazon Web Services resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DeleteResourceMetricsConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.0
x-amzn-requestid: c76da50e-73f2-4df1-9ca9-b5527319a114
content-length: 135
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteResourceMetricsConfiguration is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeAlarmContributors

Returns the information of the current alarm contributors that are in ALARM state.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DescribeAlarmContributors
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: 9e972485-8d1a-483f-b2ca-40037c39d7d5
content-length: 123
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazonaws.cloudwatch.v2010_08_01#ResourceNotFoundException",
  "Message": "No alarm for name example was found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeAlarmHistory

Retrieves the history for the specified alarm.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DescribeAlarmHistory
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 778fe16e-a54d-44e5-9e46-25dd1db1d760
content-length: 1370
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "AlarmHistoryItems": [
    {
      "AlarmName": "docs-demo-order-spike",
      "AlarmType": "MetricAlarm",
      "Timestamp": 1797415002.451,
      "HistoryItemType": "StateUpdate",
      "HistorySummary": "Alarm updated from INSUFFICIENT_DATA to ALARM",
      "HistoryData": "{\"version\":\"1.0\",\"oldState\":{\"stateValue\":\"INSUFFICIENT_DATA\",\"stateReason\":\"Unchecked: Initial alarm creation\"},\"newState\":{\"stateValue\":\"ALARM\",\"stateReason\":\"docs demo\"}}"
    },
    {
      "AlarmName": "docs-demo-order-spike",
      "AlarmType": "MetricAlarm",
      "Timestamp": 1797415002.448,
      "HistoryItemType": "ConfigurationUpdate",
      "HistorySummary": "Alarm \"docs-demo-order-spike\" created",
      "HistoryData": "{\"version\":\"1.0\",\"type\":\"Create\",\"createdAlarm\":{\"alarmName\":\"docs-demo-order-spike\",\"alarmArn\":\"arn:aws:cloudwatch:us-east-1:000000000000:alarm:docs-demo-order-spike\",\"alarmConfigurationUpdatedTimestamp\":\"2026-12-16T09:56:42.448+0000\",\"namespace\":\"DocsDemo\",\"metricName\":\"Orders\",\"extendedStatistic\":\"SUM\",\"period\":300,\"dimensions\":[{\"value\":\"checkout\",\"name\":\"Service\"}],\"threshold\":100.0,\"comparisonOperator\":\"GreaterThanThreshold\",\"evaluationPeriods\":1,\"treatMissingData\":\"notBreaching\",\"stateValue\":\"INSUFFICIENT_DATA\",\"stateUpdatedTimestamp\":\"2026-12-16T09:56:42.448+0000\",\"actionsEnabled\":true,\"alarmActions\":[],\"insufficientDataActions\":[],\"okactions\":[]}}"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAlarms

Retrieves the specified alarms.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DescribeAlarms
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 334a0193-7aa1-4c2c-af1a-ef51c9610893
content-length: 55
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "CompositeAlarms": [],
  "MetricAlarms": [],
  "LogAlarms": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAlarmsForMetric

Retrieves the alarms for the specified metric.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DescribeAlarmsForMetric
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MetricName": "example",
  "Namespace": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 71aeaa01-ef9b-46c5-9e50-75fde4a56955
content-length: 19
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "MetricAlarms": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAnomalyDetectors

Lists the anomaly detection models that you have created in your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DescribeAnomalyDetectors
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: fbec2939-06ee-4186-a3b6-3f0f92180d90
content-length: 23
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "AnomalyDetectors": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInsightRules

Returns a list of all the Contributor Insights rules in your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DescribeInsightRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1585a511-9605-41fe-a1bc-c8d3cd5c16c2
content-length: 19
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "InsightRules": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisableAlarmActions

Disables the actions for the specified alarms.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DisableAlarmActions
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 6230bd88-2c5b-41be-91c0-f2c4e3af24bf
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisableInsightRules

Disables the specified Contributor Insights rules.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DisableInsightRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: d8cecb98-9086-4230-a3ea-a3ba0ff84b60
content-length: 166
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "Failures": [
    {
      "FailureResource": "example",
      "ExceptionType": "ResourceNotFoundException",
      "FailureCode": "RULE_NAME",
      "FailureDescription": "Rule example does not exist."
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisassociateDatasetKmsKey

Removes the customer managed Amazon Web Services Key Management Service (Amazon Web Services KMS) key association from the specified dataset.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DisassociateDatasetKmsKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DatasetIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 83e8d1ea-28f9-48c8-8122-da2734dd49c2
content-length: 293
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "1 validation error detected: Value 'example' at 'datasetIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (default|arn:[a-zA-Z0-9-]+:cloudwatch:[a-zA-Z0-9-]*:\\d{12}:dataset/default)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### EnableAlarmActions

Enables the actions for the specified alarms.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.EnableAlarmActions
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 3450c01a-a9d5-4590-b1b8-58bd598bfaac
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### EnableInsightRules

Enables the specified Contributor Insights rules.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.EnableInsightRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 0c549078-3fc8-44b9-88a9-7828af71964a
content-length: 166
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "Failures": [
    {
      "FailureResource": "example",
      "ExceptionType": "ResourceNotFoundException",
      "FailureCode": "RULE_NAME",
      "FailureDescription": "Rule example does not exist."
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetAlarmMuteRule

Retrieves details for a specific alarm mute rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.GetAlarmMuteRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmMuteRuleName": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: 74464ae9-5925-4b04-b551-80ed4b1be0eb
content-length: 129
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazonaws.cloudwatch.v2010_08_01#ResourceNotFoundException",
  "ResourceType": "AlarmMuteRule",
  "ResourceId": "example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDashboard

Displays the details of the dashboard that you specify.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.GetDashboard
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DashboardName": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: bd6d3e1b-841e-44b9-8d9b-cc7feca1a301
content-length: 117
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazonaws.cloudwatch.v2010_08_01#DashboardNotFoundError",
  "message": "Dashboard example does not exist"
}
```

`404` `DashboardNotFoundError`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDataset

Returns information about the specified dataset.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.GetDataset
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DatasetIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: e371d153-1fb9-460a-a089-abed2be0a894
content-length: 293
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "1 validation error detected: Value 'example' at 'datasetIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (default|arn:[a-zA-Z0-9-]+:cloudwatch:[a-zA-Z0-9-]*:\\d{12}:dataset/default)"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetInsightRuleReport

This operation returns the time series data collected by a Contributor Insights rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.GetInsightRuleReport
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleName": "example",
  "StartTime": 1767225600,
  "EndTime": 1767225600,
  "Period": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: d0d22535-c855-467c-971a-065d3568f096
content-length: 157
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.service#InvalidParameterValueException",
  "message": "INVALID_PERIOD: A Period must be a multiple of 60 seconds, from 60 to 86400."
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### GetMetricData

You can use the GetMetricData API to retrieve CloudWatch metric values.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.GetMetricData
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MetricDataQueries": [
    {
      "Id": "example"
    }
  ],
  "StartTime": 1767225600,
  "EndTime": 1767225600
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 143a191f-7781-4805-a0df-faf3ae0bcddd
content-length: 137
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "The parameter MetricDataQueries.member.1.MetricStat is required.\n"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-getmetricdata) for a successful call.

### GetMetricDataQueryDefinition

Returns a metric data query definition, including its expression.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.GetMetricDataQueryDefinition
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Id": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: 278024a5-5be3-4cf2-9daa-3d25b97845ee
content-length: 141
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazonaws.cloudwatch.v2010_08_01#ResourceNotFoundException",
  "ResourceType": "MetricDataQueryDefinition",
  "ResourceId": "example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetMetricStatistics

Gets statistics for the specified metric.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.GetMetricStatistics
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Namespace": "example",
  "MetricName": "example",
  "StartTime": 1767225600,
  "EndTime": 1767225600,
  "Period": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1a0e4e14-0a3f-4d92-874f-4fc436af8d61
content-length: 182
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazonaws.cloudwatch.v2010_08_01#InvalidParameterCombinationException",
  "message": "At least one of the parameters Statistics and ExtendedStatistics must be specified."
}
```

`400` `InvalidParameterCombinationException`: the placeholder values failed the operation's input validation.

### GetMetricStream

Returns information about the metric stream that you specify.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.GetMetricStream
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: 27caea9b-85b1-4f60-a030-8abb1ee10d1a
content-length: 128
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazonaws.cloudwatch.v2010_08_01#ResourceNotFoundException",
  "ResourceType": "MetricStream",
  "ResourceId": "example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetMetricWidgetImage

You can use the GetMetricWidgetImage API to retrieve a snapshot graph of one or more Amazon CloudWatch metrics as a bitmap image.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.GetMetricWidgetImage
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MetricWidget": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: dd0c58ec-0ae8-47ac-97c9-7f19f46dc5ca
content-length: 130
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "MetricWidget property 'metricWidget' has a bad JSON content"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetOTelEnrichment

Returns the current status of vended metric enrichment for the account, including whether CloudWatch vended metrics are enriched with resource ARN and resource tag labels and queryable using PromQL.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.GetOTelEnrichment
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 52e236d9-bc9a-42be-8831-4e5464df202d
content-length: 20
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "Status": "Stopped"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetResourceMetricsConfiguration

Retrieves the current resource metrics configuration for an Amazon Web Services resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.GetResourceMetricsConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 0fd4b189-6be4-437e-bf43-1421dc1db6c0
content-length: 96
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Unsupported resource type"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListAlarmMuteRules

Lists alarm mute rules in your Amazon Web Services account and region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.ListAlarmMuteRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: e74c2fbd-c0ee-4af5-950b-13dbc936b793
content-length: 29
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "AlarmMuteRuleSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListDashboards

Returns a list of the dashboards for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.ListDashboards
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1dc5ae8b-30b0-4cbd-b8b1-6bee74d87e01
content-length: 23
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "DashboardEntries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListManagedInsightRules

Returns a list that contains the number of managed Contributor Insights rules in your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.ListManagedInsightRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 7a235c99-0816-47c7-beb8-2254150b62ba
content-length: 19
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "ManagedRules": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListMetricDataQueryDefinitions

Lists the metric data query definitions in your account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.ListMetricDataQueryDefinitions
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 2ddca623-3d71-4abc-8b92-743ead055db6
content-length: 12
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "Items": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListMetricStreams

Returns a list of metric streams in this account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.ListMetricStreams
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 4e2a3498-d778-4972-b093-641c91923cd5
content-length: 14
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "Entries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListMetrics

List the specified metrics.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.ListMetrics
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: d7181a4b-ef0a-4d75-bca9-af87268cf854
content-length: 84656
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "Metrics": [
    {
      "Namespace": "AWS/Bedrock",
      "MetricName": "InputTokenCount",
      "Dimensions": [
        {
          "Name": "ModelId",
          "Value": "amazon.nova-micro-v1:0"
        }
      ]
    },
    {
      "Namespace": "AWS/Bedrock",
      "MetricName": "InvocationLatency",
      "Dimensions": [
        {
          "Name": "ModelId",
          "Value": "amazon.nova-micro-v1:0"
        }
… (8559 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Displays the tags associated with a CloudWatch resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 0ef1c65f-44d0-4a74-a9aa-87c34c287f96
content-length: 201
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.service#InvalidParameterValueException",
  "message": "ResourceARN must be valid and belong to a CloudWatch resource: arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### PutAlarmMuteRule

Creates or updates an alarm mute rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutAlarmMuteRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Rule": {
    "Schedule": {
      "Expression": "example",
      "Duration": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: ba62ef5e-e96e-415f-a84b-add09525cbfd
content-length: 93
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Schedule is malformed."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutAnomalyDetector

Creates an anomaly detection model for a CloudWatch metric.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutAnomalyDetector
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 6d97d3a0-2bff-48dc-b534-f8afd837a09b
content-length: 117
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.service#MissingRequiredParameterException",
  "message": "Input missing required parameter."
}
```

`400` `MissingRequiredParameterException`: the placeholder values failed the operation's input validation.

### PutCompositeAlarm

Creates or updates a composite alarm.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutCompositeAlarm
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "example",
  "AlarmRule": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 6edc2136-2d7b-4028-a320-567fd7c06691
content-length: 208
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Error in AlarmRule [Unsupported token 'example' at char 0, must be: '(', 'NOT', AT_LEAST, TRUE or FALSE, ALARM, OK, or INSUFFICIENT_DATA]"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutDashboard

Creates a dashboard if it does not already exist, or updates an existing dashboard.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutDashboard
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DashboardName": "example",
  "DashboardBody": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: b8ef659e-519d-4706-819d-a81e7300b9a8
content-length: 140
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazonaws.cloudwatch.v2010_08_01#DashboardInvalidInputError",
  "message": "The field DashboardBody must be a valid JSON object"
}
```

`400` `DashboardInvalidInputError`: the placeholder values failed the operation's input validation.

### PutInsightRule

Creates a Contributor Insights rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutInsightRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleName": "example",
  "RuleDefinition": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: a9fca84e-0ffe-46ca-84d3-08daf0676ba6
content-length: 133
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.service#InvalidParameterValueException",
  "message": "INVALID_RULE_BODY: The RuleBody could not be parsed."
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### PutLogAlarm

Creates or updates a log alarm.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutLogAlarm
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 392
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "example",
  "ScheduledQueryConfiguration": {
    "QueryString": "example",
    "ScheduledQueryRoleARN": "arn:aws:monitoring:us-east-1:000000000000:example/example",
    "ScheduleConfiguration": {
      "ScheduleExpression": "example",
      "StartTimeOffset": 1
    },
    "AggregationExpression": "example"
  },
  "QueryResultsToEvaluate": 1,
  "QueryResultsToAlarm": 1,
  "Threshold": 1,
  "ComparisonOperator": "GreaterThanOrEqualToThreshold"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 22c9f37a-7794-43d4-80e7-f94232c2e4e7
content-length: 181
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "ScheduledQueryRoleARN is not the ARN of an IAM role: arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutManagedInsightRules

Creates a managed Contributor Insights rule for a specified Amazon Web Services resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutManagedInsightRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ManagedRules": [
    {
      "TemplateName": "example",
      "ResourceARN": "arn:aws:monitoring:us-east-1:000000000000:example/example"
    }
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 108d802c-4a98-455d-93de-3c610b15d061
content-length: 198
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "Failures": [
    {
      "FailureResource": "example",
      "ExceptionType": "ResourceNotFoundException",
      "FailureCode": "TEMPLATE_NAME",
      "FailureDescription": "Could not find template with the specified templateName."
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutMetricAlarm

Creates or updates an alarm and associates it with the specified metric, metric math expression, anomaly detection model, Metrics Insights query, or PromQL query.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutMetricAlarm
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: db3697b8-5d87-492c-b07a-a4bd0644c5c5
content-length: 99
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "MetricName must not be blank"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-putmetricalarm) for a successful call.

### PutMetricData

Publishes metric data to Amazon CloudWatch.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutMetricData
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Namespace": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 5f840bde-cd86-4379-b97d-d9a4e6f996a3
content-length: 147
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.service#MissingRequiredParameterException",
  "message": "At least one MetricDatum object must be present in the request."
}
```

`400` `MissingRequiredParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-putmetricdata) for a successful call.

### PutMetricDataQueryDefinition

Creates or updates a metric data query definition.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutMetricDataQueryDefinition
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Path": "example",
  "Expression": "example",
  "Type": "PROMQL"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: b82c8e26-f197-495a-9a34-15c567ba858b
content-length: 266
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "Id": "6d6d670c-87f7-44af-8810-1ae165db7389",
  "Arn": "arn:aws:cloudwatch:us-east-1:000000000000:metric-query-definition/6d6d670c-87f7-44af-8810-1ae165db7389",
  "Path": "example",
  "Expression": "example",
  "Type": "PROMQL",
  "CreatedAt": 1797415002.539,
  "UpdatedAt": 1797415002.539
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutMetricStream

Creates or updates a metric stream.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.PutMetricStream
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 184
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "FirehoseArn": "arn:aws:monitoring:us-east-1:000000000000:example/example",
  "RoleArn": "arn:aws:monitoring:us-east-1:000000000000:example/example",
  "OutputFormat": "json"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 732b5021-665a-4596-a76f-69f20f1b7ab1
content-length: 97
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.service#InvalidParameterValueException",
  "message": "Invalid Role ARN"
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### SetAlarmState

Temporarily sets the state of an alarm for testing purposes.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.SetAlarmState
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "example",
  "StateValue": "OK",
  "StateReason": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: 33eb7b26-71b2-49ed-8823-521c7ed940f5
content-length: 66
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazonaws.cloudwatch.v2010_08_01#ResourceNotFound"
}
```

`404` `ResourceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-setalarmstate) for a successful call.

### StartMetricStreams

Starts the streaming of metrics for one or more of your metric streams.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.StartMetricStreams
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Names": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: c7163af4-c046-43d7-9d00-2829dcd7658a
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### StartOTelEnrichment

Enables enrichment and PromQL access for CloudWatch vended metrics for supported Amazon Web Services resources in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.StartOTelEnrichment
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 03599f79-a0d4-4a3a-be2a-79088a69dbc4
content-length: 82
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "CreatedAt": 1797415002.544,
  "UpdatedAt": 1797415002.544,
  "EnableTagEnrichment": true
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### StopMetricStreams

Stops the streaming of metrics for one or more of your metric streams.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.StopMetricStreams
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Names": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: c3a0430d-44e7-4d4a-8147-a9bff66060c8
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### StopOTelEnrichment

Disables enrichment and PromQL access for CloudWatch vended metrics for supported Amazon Web Services resources in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.StopOTelEnrichment
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 82726869-c5f0-4f05-8fe4-84cf21ad1840
content-length: 2
date: Wed, 16 Dec 2026 09:56:42 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### TagResource

Assigns one or more tags (key-value pairs) to the specified CloudWatch resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:monitoring:us-east-1:000000000000:example/example",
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
content-type: application/x-amz-json-1.0
x-amzn-requestid: fcd216dd-bc2c-4243-96a0-fad21580426d
content-length: 201
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.service#InvalidParameterValueException",
  "message": "ResourceARN must be valid and belong to a CloudWatch resource: arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### UntagResource

Removes one or more tags from the specified resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:monitoring:us-east-1:000000000000:example/example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: ed593e4d-d941-4b4f-b9af-207801847831
content-length: 201
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazon.coral.service#InvalidParameterValueException",
  "message": "ResourceARN must be valid and belong to a CloudWatch resource: arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### UpdateOTelEnrichment

Replaces the filters that determine which CloudWatch vended metrics are enriched with resource ARN and resource tag labels for the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.UpdateOTelEnrichment
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: f892c067-0bbe-4de6-aedf-4c9d348df64c
content-length: 135
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "com.amazonaws.cloudwatch.v2010_08_01#ResourceNotFoundException",
  "Message": "OTel enrichment is not enabled for this account"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateResourceMetricsConfiguration

Updates the resource metrics configuration for an Amazon Web Services resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.UpdateResourceMetricsConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095642Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.0
x-amzn-requestid: f4bd682c-fa85-4ded-b408-4dcb75f90c60
content-length: 135
date: Wed, 16 Dec 2026 09:56:42 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateResourceMetricsConfiguration is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.
