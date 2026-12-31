# Amazon CloudWatch

## Wire protocol

- **Protocol:** `awsJson1_0`
- **SDK id:** `CloudWatch`
- **sigv4 signing name:** `monitoring`
- **Endpoint prefix:** `monitoring`
- **ARN namespace:** `monitoring`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `monitoring`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261231T201358Z
Content-Length: 243
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 48223195-a32d-467f-b142-d59acd803331
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

{}
```

### 2. ListMetrics

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.ListMetrics
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201358Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Namespace": "DocsDemo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: af62eccb-e2d6-4e8b-aaf5-d5b5429c19c8
content-length: 113
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 233
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 7849dbe2-a04b-4754-afe6-60785108e514
content-length: 136
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 282
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 3bbe20c8-9321-41c0-b6a0-4fea8b7f1c1e
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: c47620a3-cdac-4e53-8726-e51181b7a303
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

{}
```

### 6. DescribeAlarms

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DescribeAlarms
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201358Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 7a223fcc-cbf7-47aa-a044-c82f596ecbbb
content-length: 753
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "CompositeAlarms": [],
  "MetricAlarms": [
    {
      "AlarmName": "docs-demo-order-spike",
      "AlarmArn": "arn:aws:cloudwatch:us-east-1:000000000000:alarm:docs-demo-order-spike",
      "AlarmConfigurationUpdatedTimestamp": 1798748038.43,
      "ActionsEnabled": true,
      "OKActions": [],
      "AlarmActions": [],
      "InsufficientDataActions": [],
      "StateValue": "ALARM",
      "StateReason": "docs demo",
      "StateUpdatedTimestamp": 1798748038.433,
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
      "StateTransitionedTimestamp": 1798748038.433,
      "CreationId": "299306ad-4cdb-42bd-baa0-54f2e2398a92/1798748038430"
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
X-Amz-Date: 20261231T201358Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "docs-demo-order-spike",
  "HistoryItemType": "StateUpdate"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 4b11d15a-72a2-4df3-8c16-e3a54b52e1c8
content-length: 425
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "AlarmHistoryItems": [
    {
      "AlarmName": "docs-demo-order-spike",
      "AlarmType": "MetricAlarm",
      "Timestamp": 1798748038.433,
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
X-Amz-Date: 20261231T201358Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 1edbe528-76b0-4547-a8f0-567ed8c564d1
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 59 operations, 28 accepted the placeholder call, 1 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.1528* answered `501` in 1.0.1285.

### AssociateDatasetKmsKey

Associates an Amazon Web Services Key Management Service (Amazon Web Services KMS) customer managed key with the specified dataset.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.AssociateDatasetKmsKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201358Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DatasetIdentifier": "example",
  "KmsKeyArn": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 25d9fef7-c073-4785-9923-120943525b04
content-length: 513
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'datasetIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (default|arn:[a-zA-Z0-9-]+:cloudwatch:[a-zA-Z0-9-]*:\\d{12}:dataset/default); Value 'arn:aws:monitoring:us-east-1:000000000000:example/example' at 'kmsKeyArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[a-zA-Z0-9-]+:kms:[a-zA-Z0-9-]+:\\d{12}:key/[a-f0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateResourceMetricsConfiguration

Creates a resource metrics configuration for an Amazon Web Services resource.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.CreateResourceMetricsConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201358Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: e71516c8-179a-4385-b114-a950712c4bd7
content-length: 96
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Unsupported resource type"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteAlarmMuteRule

Deletes a specific alarm mute rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DeleteAlarmMuteRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201358Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmMuteRuleName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1d4a921b-63e5-4489-8c6c-12cdb325526b
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: c7e1b6d4-3b37-47bf-931c-37e984235648
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: ef2cd186-056c-4fef-9ae0-b44919b0e89b
content-length: 195
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DashboardNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 6880f0ca-3438-445e-889c-d2bf6c8f9a0b
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 4c3ea9fc-47e0-4f30-852c-cfa6595832f3
content-length: 15
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Id": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 688d4543-683a-4bbc-9f4f-706deaa0fe0a
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1cf558af-15c1-4734-863e-584a27513154
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteResourceMetricsConfiguration

Deletes the resource metrics configuration for an Amazon Web Services resource.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DeleteResourceMetricsConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201358Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 09ed5aa1-71e0-4ef2-bd72-441f405b09c6
content-length: 96
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Unsupported resource type"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeAlarmContributors

Returns the information of the current alarm contributors that are in ALARM state.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.DescribeAlarmContributors
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201358Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: f63c8b5e-371b-423c-b994-c1a9cfdb2a0d
content-length: 123
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 45f3c6d5-0620-4b32-b2a1-7c1537455bb4
content-length: 1369
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "AlarmHistoryItems": [
    {
      "AlarmName": "docs-demo-order-spike",
      "AlarmType": "MetricAlarm",
      "Timestamp": 1798748038.433,
      "HistoryItemType": "StateUpdate",
      "HistorySummary": "Alarm updated from INSUFFICIENT_DATA to ALARM",
      "HistoryData": "{\"version\":\"1.0\",\"oldState\":{\"stateValue\":\"INSUFFICIENT_DATA\",\"stateReason\":\"Unchecked: Initial alarm creation\"},\"newState\":{\"stateValue\":\"ALARM\",\"stateReason\":\"docs demo\"}}"
    },
    {
      "AlarmName": "docs-demo-order-spike",
      "AlarmType": "MetricAlarm",
      "Timestamp": 1798748038.43,
      "HistoryItemType": "ConfigurationUpdate",
      "HistorySummary": "Alarm \"docs-demo-order-spike\" created",
      "HistoryData": "{\"version\":\"1.0\",\"type\":\"Create\",\"createdAlarm\":{\"alarmName\":\"docs-demo-order-spike\",\"alarmArn\":\"arn:aws:cloudwatch:us-east-1:000000000000:alarm:docs-demo-order-spike\",\"alarmConfigurationUpdatedTimestamp\":\"2026-12-31T20:13:58.430+0000\",\"namespace\":\"DocsDemo\",\"metricName\":\"Orders\",\"extendedStatistic\":\"SUM\",\"period\":300,\"dimensions\":[{\"value\":\"checkout\",\"name\":\"Service\"}],\"threshold\":100.0,\"comparisonOperator\":\"GreaterThanThreshold\",\"evaluationPeriods\":1,\"treatMissingData\":\"notBreaching\",\"stateValue\":\"INSUFFICIENT_DATA\",\"stateUpdatedTimestamp\":\"2026-12-31T20:13:58.430+0000\",\"actionsEnabled\":true,\"alarmActions\":[],\"insufficientDataActions\":[],\"okactions\":[]}}"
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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1a10f266-58a2-4443-bb7e-67e38710b435
content-length: 55
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MetricName": "example",
  "Namespace": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: bc67b5e7-0c20-4ff9-b58b-07513c63f0de
content-length: 19
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: ed06a354-46b1-481d-8cf7-9166dc22fa25
content-length: 23
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 31193964-b7d5-4967-aa49-935a4a7c3b27
content-length: 19
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 836a7181-5108-4371-90ac-7f4cf2abd674
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 7f4fb6a9-feb9-402d-810c-fc39ab71052f
content-length: 166
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DatasetIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 978b1335-06ef-4aaf-9a93-9c3817ce2e01
content-length: 293
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: dd5644eb-bea9-4f06-833e-585c48c6860a
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 8a58bb45-0e2a-421e-bbb1-922fba3883c4
content-length: 166
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmMuteRuleName": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: f86de86d-1d1b-418e-b3ed-8ee2fe1835be
content-length: 129
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DashboardName": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: 15f69a65-95ae-4ca1-83cd-e7c4d4b53a57
content-length: 117
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DatasetIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 9cdf5d2f-9ddf-4795-9655-2eed6ee96952
content-length: 293
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 20f4f5a1-f49c-4f2f-93b0-89b18963c757
content-length: 157
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: b5ac7197-cd0e-42b3-8262-bc0b13e09f0f
content-length: 137
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Id": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: b78818ec-677b-4270-ac57-18644380afff
content-length: 187
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "__type": "com.amazonaws.cloudwatch.v2010_08_01#ResourceNotFoundException",
  "ResourceType": "MetricDataQueryDefinition",
  "ResourceId": "example",
  "Message": "No query found with id 'example'."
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
X-Amz-Date: 20261231T201358Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: ad37bc95-252d-40c8-ab32-7a4ddf268bdc
content-length: 182
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: 3bb590f1-92a9-441e-9681-16abf87155f1
content-length: 128
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MetricWidget": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: e070f068-d7c6-47bc-b81a-8f57f61d374b
content-length: 130
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 2c8c67fe-62dc-43c6-b322-9ffa6fcd0932
content-length: 20
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: d0f04aaf-87d6-415c-87f1-cc9102e67cd9
content-length: 96
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 8c29227f-514e-4bb1-bcfb-df9214124430
content-length: 29
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: c3435aba-0504-47c6-90b6-0e84c5de4046
content-length: 23
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 57cf2f79-dbb5-48d5-9663-24fd93e67e39
content-length: 19
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 4bdf8acb-d316-4a4c-a155-b9b3af387563
content-length: 12
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1da28f31-2cb7-455e-baae-1f04eef4f7de
content-length: 14
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: d5876417-95f4-4d9d-98af-1f8818fe2e08
content-length: 84343
date: Thu, 31 Dec 2026 20:13:58 GMT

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
… (8534 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Displays the tags associated with a CloudWatch resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: GraniteServiceVersion20100801.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201358Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: dd3bbf4c-fd0c-4708-a75f-39aeb169f4d4
content-length: 201
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 9d81a6cc-92fa-44af-9309-29a285b0a411
content-length: 93
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: bb245317-6af8-463f-9dd5-0b97178b82fc
content-length: 117
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "example",
  "AlarmRule": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: cb7c5f60-f80d-4df7-a149-dd62dc856a14
content-length: 208
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DashboardName": "example",
  "DashboardBody": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: c9e714b4-ccb8-447f-baf3-1f54925e7241
content-length: 140
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleName": "example",
  "RuleDefinition": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 352d1cda-333b-49da-b966-07c024288753
content-length: 133
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 392
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: c6775430-c4a4-4695-a3e0-dffb9bd7a8d7
content-length: 181
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: d2c999d2-7bde-4c30-a860-ca9769724e9e
content-length: 198
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 8e42de06-e57a-48d4-85ee-9e8add268b67
content-length: 99
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Namespace": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 6853e5ea-918a-4af2-8d0b-c7492d34b9d9
content-length: 147
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Path": "example",
  "Expression": "example",
  "Type": "PROMQL"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 102fcc9f-c0d9-429a-b4e7-57534d097c50
content-length: 266
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "Id": "8fa1dc65-9683-416e-96bf-eb5bf38af424",
  "Arn": "arn:aws:cloudwatch:us-east-1:000000000000:metric-query-definition/8fa1dc65-9683-416e-96bf-eb5bf38af424",
  "Path": "example",
  "Expression": "example",
  "Type": "PROMQL",
  "CreatedAt": 1798748038.519,
  "UpdatedAt": 1798748038.519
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
X-Amz-Date: 20261231T201358Z
Content-Length: 184
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 9758e4ce-b222-4207-86e7-c84e8a8d1d52
content-length: 97
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AlarmName": "example",
  "StateValue": "OK",
  "StateReason": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: 143af467-35c3-4464-81e1-d9e6706dee56
content-length: 66
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Names": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: e6f4ffbe-2e2c-41a9-ad16-19af6eb28073
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: f90e7c6a-0287-4b5a-92d8-d447995082be
content-length: 82
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "CreatedAt": 1798748038.522,
  "UpdatedAt": 1798748038.522,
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
X-Amz-Date: 20261231T201358Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Names": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 279e4879-106b-4732-8d93-2247e6c22fc8
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 01c07888-7f9f-4b69-a4b1-88d6a38bd070
content-length: 2
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: d78f9507-da0d-487a-b71e-c0351d34472d
content-length: 201
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: da0b85aa-1279-4ffa-b69d-b78e1f0287fe
content-length: 201
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1a8a5f27-8aa2-4453-82ee-0850fece52ee
content-length: 135
date: Thu, 31 Dec 2026 20:13:58 GMT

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
X-Amz-Date: 20261231T201358Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/monitoring/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:monitoring:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.0
x-amzn-requestid: 19b8744c-8991-4270-8f68-a284b1b0bfad
content-length: 135
date: Thu, 31 Dec 2026 20:13:58 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateResourceMetricsConfiguration is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.
