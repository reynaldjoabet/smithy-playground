# Amazon MSK Connect

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `KafkaConnect`
- **sigv4 signing name:** `kafkaconnect`
- **Endpoint prefix:** `kafkaconnect`
- **ARN namespace:** `kafkaconnect`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `kafkaconnect`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListConnectors`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:kafkaconnect" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/v1/connectors'
```

## End-to-end walkthrough

Upload a connector plugin to S3 and register it, create a worker configuration and a connector that reads from a Kafka cluster, then delete them. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. AWS Identity and Access Management: CreateRole

The connector runs with this role.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 301
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRole
&Version=2010-05-08
&RoleName=docs-demo-connect
&AssumeRolePolicyDocument=%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22kafkaconnect.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 837
date: Thu, 31 Dec 2026 20:14:43 GMT

<CreateRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateRoleResult>
    <Role xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <RoleName>docs-demo-connect</RoleName>
      <RoleId>AROA22QTYRSB3ZAGGIIFA</RoleId>
      <Arn>arn:aws:iam::000000000000:role/docs-demo-connect</Arn>
      <CreateDate>2026-12-31T20:14:43.183Z</CreateDate>
      <AssumeRolePolicyDocument>%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22kafkaconnect.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D</AssumeRolePolicyDocument>
      <MaxSessionDuration>3600</MaxSessionDuration>
      <Tags></Tags>
      <RoleLastUsed></RoleLastUsed>
    </Role>
  </CreateRoleResult>
  <ResponseMetadata>
    <RequestId>4c6e1a3e-b9c7-4978-b7ca-cf0fdd256da2</RequestId>
  </ResponseMetadata>
</CreateRoleResponse>
```

### 2. Amazon Simple Storage Service: CreateBucket

**Request**

```http
PUT /docs-demo-plugins HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
x-amz-bucket-arn: arn:aws:s3:::docs-demo-plugins
location: /docs-demo-plugins
x-amz-request-id: 0001TRK49D972J16
x-amz-id-2: 8Q0Q25AE+O4T91Wa/FNc5T7/et3nVlyMxTHC4GFSi0bu0p4VkowE0w5e7d5YWxqE
server: AmazonS3
content-length: 0
date: Thu, 31 Dec 2026 20:14:43 GMT
```

### 3. Amazon Simple Storage Service: PutObject

The plugin's jars, zipped. This text stands in for them.

**Request**

```http
PUT /docs-demo-plugins/s3-sink.zip?x-id=PutObject HTTP/1.1
Content-Type: application/octet-stream
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
x-amz-content-sha256: 18742f87e0943f53f8beedd9e307c13118c082c45f2a63ee25c1d4fc93170946
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-content-sha256;x-amz-date, Signature=<signature>

stand-in for the plugin's zip
```

**Response**

```http
HTTP/1.1 200 OK
x-amz-server-side-encryption: AES256
etag: "98b75a5ffd07c23ba57f22001a5fbac0"
x-amz-checksum-crc64nvme: NfPlAjdD6+4=
x-amz-checksum-type: FULL_OBJECT
x-amz-request-id: 00024Q5GYXGQ8Y7D
x-amz-id-2: ZcNM+SowpKRHaPZyi8T+duaagKUScSgU9Mf+Zp2cYZzYgAhf7cxdNoHmIbz6Um7q
server: AmazonS3
content-length: 0
date: Thu, 31 Dec 2026 20:14:43 GMT
```

### 4. CreateCustomPlugin

**Request**

```http
POST /v1/custom-plugins HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 145
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "docs-demo-s3-sink",
  "contentType": "ZIP",
  "location": {
    "s3Location": {
      "bucketArn": "arn:aws:s3:::docs-demo-plugins",
      "fileKey": "s3-sink.zip"
    }
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 205
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "customPluginArn": "arn:aws:kafkaconnect:us-east-1:000000000000:custom-plugin/docs-demo-s3-sink/9eedd15a-ea81-4b31-97e9-b658571b31b5",
  "customPluginState": "CREATING",
  "name": "docs-demo-s3-sink",
  "revision": 1
}
```

### 5. CreateWorkerConfiguration

Kafka Connect worker properties, base64-encoded.

**Request**

```http
POST /v1/worker-configurations HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 219
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "docs-demo",
  "propertiesFileContent": "a2V5LmNvbnZlcnRlcj1vcmcuYXBhY2hlLmthZmthLmNvbm5lY3Quc3RvcmFnZS5TdHJpbmdDb252ZXJ0ZXIKdmFsdWUuY29udmVydGVyPW9yZy5hcGFjaGUua2Fma2EuY29ubmVjdC5zdG9yYWdlLlN0cmluZ0NvbnZlcnRlcgo="
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 315
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "creationTime": "2026-12-31T20:14:43.23791Z",
  "latestRevision": {
    "creationTime": "2026-12-31T20:14:43.23791Z",
    "revision": 1
  },
  "name": "docs-demo",
  "workerConfigurationArn": "arn:aws:kafkaconnect:us-east-1:000000000000:worker-configuration/docs-demo/93847a91-6eaa-4040-a851-087337705d32",
  "workerConfigurationState": "ACTIVE"
}
```

### 6. DescribeCustomPlugin

**Request**

```http
GET /v1/custom-plugins/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Acustom-plugin%2Fdocs-demo-s3-sink%2F9eedd15a-ea81-4b31-97e9-b658571b31b5 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 510
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "creationTime": "2026-12-31T20:14:43.236388Z",
  "customPluginArn": "arn:aws:kafkaconnect:us-east-1:000000000000:custom-plugin/docs-demo-s3-sink/9eedd15a-ea81-4b31-97e9-b658571b31b5",
  "customPluginState": "CREATING",
  "latestRevision": {
    "contentType": "ZIP",
    "creationTime": "2026-12-31T20:14:43.236388Z",
    "fileDescription": {
      "fileMd5": "98b75a5ffd07c23ba57f22001a5fbac0",
      "fileSize": 29
    },
    "location": {
      "s3Location": {
        "bucketArn": "arn:aws:s3:::docs-demo-plugins",
        "fileKey": "s3-sink.zip"
      }
    },
    "revision": 1
  },
  "name": "docs-demo-s3-sink"
}
```

### 7. CreateConnector

One worker, reading the `orders` topic.

**Request**

```http
POST /v1/connectors HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 1017
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "connectorName": "docs-demo-orders-sink",
  "kafkaConnectVersion": "2.7.1",
  "capacity": {
    "provisionedCapacity": {
      "mcuCount": 1,
      "workerCount": 1
    }
  },
  "connectorConfiguration": {
    "connector.class": "io.confluent.connect.s3.S3SinkConnector",
    "tasks.max": "1",
    "topics": "orders"
  },
  "kafkaCluster": {
    "apacheKafkaCluster": {
      "bootstrapServers": "b-1.docs-demo.kafka.us-east-1.amazonaws.com:9098",
      "vpc": {
        "subnets": [
          "subnet-00000000000000001"
        ],
        "securityGroups": [
          "sg-00000000000000001"
        ]
      }
    }
  },
  "kafkaClusterClientAuthentication": {
    "authenticationType": "NONE"
  },
  "kafkaClusterEncryptionInTransit": {
    "encryptionType": "PLAINTEXT"
  },
  "plugins": [
    {
      "customPlugin": {
        "customPluginArn": "arn:aws:kafkaconnect:us-east-1:000000000000:custom-plugin/docs-demo-s3-sink/9eedd15a-ea81-4b31-97e9-b658571b31b5",
        "revision": 1
      }
    }
  ],
  "workerConfiguration": {
    "workerConfigurationArn": "arn:aws:kafkaconnect:us-east-1:000000000000:worker-configuration/docs-demo/93847a91-6eaa-4040-a851-087337705d32",
    "revision": 1
  },
  "serviceExecutionRoleArn": "arn:aws:iam::000000000000:role/docs-demo-connect"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 199
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "connectorArn": "arn:aws:kafkaconnect:us-east-1:000000000000:connector/docs-demo-orders-sink/b8c5a76b-1e0d-4edc-8242-c863b92619f1",
  "connectorName": "docs-demo-orders-sink",
  "connectorState": "CREATING"
}
```

### 8. DescribeConnector

**Request**

```http
GET /v1/connectors/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aconnector%2Fdocs-demo-orders-sink%2Fb8c5a76b-1e0d-4edc-8242-c863b92619f1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 1553
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "capacity": {
    "provisionedCapacity": {
      "mcuCount": 1,
      "workerCount": 1
    }
  },
  "connectorArn": "arn:aws:kafkaconnect:us-east-1:000000000000:connector/docs-demo-orders-sink/b8c5a76b-1e0d-4edc-8242-c863b92619f1",
  "connectorConfiguration": {
    "tasks.max": "1",
    "topics": "orders",
    "connector.class": "io.confluent.connect.s3.S3SinkConnector"
  },
  "connectorName": "docs-demo-orders-sink",
  "connectorState": "CREATING",
  "creationTime": "2026-12-31T20:14:43.746959Z",
  "currentVersion": "1",
  "kafkaCluster": {
    "apacheKafkaCluster": {
      "bootstrapServers": "b-1.docs-demo.kafka.us-east-1.amazonaws.com:9098",
      "vpc": {
        "securityGroups": [
          "sg-00000000000000001"
        ],
        "subnets": [
          "subnet-00000000000000001"
        ]
      }
    }
  },
  "kafkaClusterClientAuthentication": {
    "authenticationType": "NONE"
  },
  "kafkaClusterEncryptionInTransit": {
    "encryptionType": "PLAINTEXT"
  },
  "kafkaConnectVersion": "2.7.1",
  "networkType": "IPV4",
  "plugins": [
    {
      "customPlugin": {
        "customPluginArn": "arn:aws:kafkaconnect:us-east-1:000000000000:custom-plugin/docs-demo-s3-sink/9eedd15a-ea81-4b31-97e9-b658571b31b5",
        "revision": 1
      }
    }
  ],
  "serviceExecutionRoleArn": "arn:aws:iam::000000000000:role/docs-demo-connect",
  "workerConfiguration": {
    "revision": 1,
    "workerConfigurationArn": "arn:aws:kafkaconnect:us-east-1:000000000000:worker-configuration/docs-demo/93847a91-6eaa-4040-a851-087337705d32"
  },
  "stateDescription": {
    "code": "UNABLE_TO_CONNECT_TO_KAFKA_CLUSTER",
    "message": "The connector's workers could not connect to an Apache Kafka cluster at the bootstrap servers b-1.docs-demo.kafka.us-east-1.amazonaws.com:9098. No Apache Kafka cluster of this account is reachable at that address."
  }
}
```

### 9. DeleteConnector

**Request**

```http
DELETE /v1/connectors/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aconnector%2Fdocs-demo-orders-sink%2Fb8c5a76b-1e0d-4edc-8242-c863b92619f1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 159
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "connectorArn": "arn:aws:kafkaconnect:us-east-1:000000000000:connector/docs-demo-orders-sink/b8c5a76b-1e0d-4edc-8242-c863b92619f1",
  "connectorState": "DELETING"
}
```

### 10. DeleteWorkerConfiguration

**Request**

```http
DELETE /v1/worker-configurations/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aworker-configuration%2Fdocs-demo%2F93847a91-6eaa-4040-a851-087337705d32 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 178
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "workerConfigurationArn": "arn:aws:kafkaconnect:us-east-1:000000000000:worker-configuration/docs-demo/93847a91-6eaa-4040-a851-087337705d32",
  "workerConfigurationState": "DELETING"
}
```

### 11. DeleteCustomPlugin

**Request**

```http
DELETE /v1/custom-plugins/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Acustom-plugin%2Fdocs-demo-s3-sink%2F9eedd15a-ea81-4b31-97e9-b658571b31b5 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 165
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "customPluginArn": "arn:aws:kafkaconnect:us-east-1:000000000000:custom-plugin/docs-demo-s3-sink/9eedd15a-ea81-4b31-97e9-b658571b31b5",
  "customPluginState": "DELETING"
}
```

### 12. Amazon Simple Storage Service: DeleteObject

**Request**

```http
DELETE /docs-demo-plugins/s3-sink.zip?x-id=DeleteObject HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
x-amz-request-id: 0002QNC6E1VSLSJR
x-amz-id-2: WHnahGkVkwLH6TqaHkAjth3mu+F9VyKqC37mmsaA3my3SLlm+UBKgBsOTP1rnrbb
server: AmazonS3
date: Thu, 31 Dec 2026 20:14:44 GMT
```

### 13. Amazon Simple Storage Service: DeleteBucket

**Request**

```http
DELETE /docs-demo-plugins HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
x-amz-request-id: 00031LXJ3M3BS7PY
x-amz-id-2: N8V81o8pp+3mCLIlxcrq+Mn1g4rh7iZhQ1uDnJCgArcEsTnhRZr+tRK7Nd0PMBG3
server: AmazonS3
date: Thu, 31 Dec 2026 20:14:44 GMT
```

### 14. AWS Identity and Access Management: DeleteRole

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRole
&Version=2010-05-08
&RoleName=docs-demo-connect
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Thu, 31 Dec 2026 20:14:44 GMT

<DeleteRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteRoleResult></DeleteRoleResult>
  <ResponseMetadata>
    <RequestId>e3bea85b-3835-4bf4-97f4-a614ad051930</RequestId>
  </ResponseMetadata>
</DeleteRoleResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 21 operations, 3 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CreateConnector

Creates a connector using the specified properties.

```http
POST /v1/connectors HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Content-Length: 561
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "capacity": {},
  "connectorConfiguration": {
    "example": "example"
  },
  "connectorName": "example",
  "kafkaCluster": {
    "apacheKafkaCluster": {
      "bootstrapServers": "example",
      "vpc": {
        "subnets": [
          "example"
        ]
      }
    }
  },
  "kafkaClusterClientAuthentication": {
    "authenticationType": "NONE"
  },
  "kafkaClusterEncryptionInTransit": {
    "encryptionType": "PLAINTEXT"
  },
  "kafkaConnectVersion": "example",
  "plugins": [
    {
      "customPlugin": {
        "customPluginArn": "arn:aws:kafkaconnect:us-east-1:000000000000:example/example",
        "revision": 1
      }
    }
  ],
  "serviceExecutionRoleArn": "arn:aws:kafkaconnect:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 131
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid parameter capacity: Specify exactly one of autoScaling or provisionedCapacity."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-createconnector) for a successful call.

### CreateCustomPlugin

Creates a custom plugin using the specified properties.

```http
POST /v1/custom-plugins HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Content-Length: 160
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "contentType": "JAR",
  "location": {
    "s3Location": {
      "bucketArn": "arn:aws:kafkaconnect:us-east-1:000000000000:example/example",
      "fileKey": "example"
    }
  },
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 86
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid parameter bucketArn: Invalid ARN."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-createcustomplugin) for a successful call.

### CreateWorkerConfiguration

Creates a worker configuration using the specified properties.

```http
POST /v1/worker-configurations HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "propertiesFileContent": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 112
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid parameter propertiesFileContent: It must be base64 encoded."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-createworkerconfiguration) for a successful call.

### DeleteConnector

Deletes the specified connector.

```http
DELETE /v1/connectors/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 114
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid parameter connectorArn: The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#9-deleteconnector) for a successful call.

### DeleteCustomPlugin

Deletes a custom plugin.

```http
DELETE /v1/custom-plugins/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 117
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid parameter customPluginArn: The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#11-deletecustomplugin) for a successful call.

### DeleteWorkerConfiguration

Deletes the specified worker configuration.

```http
DELETE /v1/worker-configurations/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 124
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid parameter workerConfigurationArn: The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#10-deleteworkerconfiguration) for a successful call.

### DescribeConnector

Returns summary information about the connector.

```http
GET /v1/connectors/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 114
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid parameter connectorArn: The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#8-describeconnector) for a successful call.

### DescribeConnectorOperation

Returns information about the specified connector's operations.

```http
GET /v1/connectorOperations/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 123
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid parameter connectorOperationArn: The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeCustomPlugin

A summary description of the custom plugin.

```http
GET /v1/custom-plugins/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 117
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid parameter customPluginArn: The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-describecustomplugin) for a successful call.

### DescribeWorkerConfiguration

Returns information about a worker configuration.

```http
GET /v1/worker-configurations/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 124
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid parameter workerConfigurationArn: The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListConnectorOperations

Lists information about a connector's operation(s).

```http
GET /v1/connectors/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample/operations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 114
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid parameter connectorArn: The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListConnectors

Returns a list of all the connectors in this account and Region.

```http
GET /v1/connectors HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 17
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "connectors": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListCustomPlugins

Returns a list of all of the custom plugins in this account and Region.

```http
GET /v1/custom-plugins HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 530
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "customPlugins": [
    {
      "creationTime": "2026-12-31T20:14:43.236388Z",
      "customPluginArn": "arn:aws:kafkaconnect:us-east-1:000000000000:custom-plugin/docs-demo-s3-sink/9eedd15a-ea81-4b31-97e9-b658571b31b5",
      "customPluginState": "DELETING",
      "latestRevision": {
        "contentType": "ZIP",
        "creationTime": "2026-12-31T20:14:43.236388Z",
        "fileDescription": {
          "fileMd5": "98b75a5ffd07c23ba57f22001a5fbac0",
          "fileSize": 29
        },
        "location": {
          "s3Location": {
            "bucketArn": "arn:aws:s3:::docs-demo-plugins",
            "fileKey": "s3-sink.zip"
          }
        },
        "revision": 1
… (5 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Lists all the tags attached to the specified resource.

```http
GET /v1/tags/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 65
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Resource was not found"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListWorkerConfigurations

Returns a list of all of the worker configurations in this account and Region.

```http
GET /v1/worker-configurations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 344
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "workerConfigurations": [
    {
      "creationTime": "2026-12-31T20:14:43.23791Z",
      "latestRevision": {
        "creationTime": "2026-12-31T20:14:43.23791Z",
        "revision": 1
      },
      "name": "docs-demo",
      "workerConfigurationArn": "arn:aws:kafkaconnect:us-east-1:000000000000:worker-configuration/docs-demo/93847a91-6eaa-4040-a851-087337705d32",
      "workerConfigurationState": "DELETING"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PauseConnector

Pauses the specified connector.

```http
PUT /v1/connectors/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample/pause HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 114
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid parameter connectorArn: The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RestartConnector

Restarts the specified connector.

```http
POST /v1/connectors/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample/restart HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 114
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid parameter connectorArn: The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ResumeConnector

Resumes the specified paused connector.

```http
PUT /v1/connectors/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample/resume HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 114
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid parameter connectorArn: The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagResource

Attaches tags to the specified resource.

```http
POST /v1/tags/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 65
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Resource was not found"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagResource

Removes tags from the specified resource.

```http
DELETE /v1/tags/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample?tagKeys=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 65
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "NotFoundException",
  "message": "Resource was not found"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateConnector

Updates the specified connector.

```http
PUT /v1/connectors/arn%3Aaws%3Akafkaconnect%3Aus-east-1%3A000000000000%3Aexample%2Fexample?currentVersion=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201444Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafkaconnect/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 288
date: Thu, 31 Dec 2026 20:14:44 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid parameter connectorConfiguration: Specify either the connector's worker setting — one or more of capacity, plugins, workerConfiguration or useDefaultWorkerConfiguration — or connectorConfiguration, and not both in the same request."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.
