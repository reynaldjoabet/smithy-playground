# Amazon Managed Streaming for Apache Kafka

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Kafka`
- **sigv4 signing name:** `kafka`
- **Endpoint prefix:** `kafka`
- **ARN namespace:** `kafka`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `kafka`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListClustersV2`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:kafka" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/api/v2/clusters'
```

## End-to-end walkthrough

Create an MSK configuration and a provisioned cluster, inspect them and delete them. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateConfiguration

Server properties are sent as base64 in the JSON body.

**Request**

```http
POST /v1/configurations HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "kafkaVersions": [
    "3.9.x"
  ],
  "name": "docs-demo",
  "serverProperties": "YXV0by5jcmVhdGUudG9waWNzLmVuYWJsZT10cnVlCmxvZy5yZXRlbnRpb24uaG91cnM9MjQK"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 234c9894-81fe-4901-a1eb-60d8ef7d4995
content-length: 261
date: Thu, 31 Dec 2026 20:14:36 GMT

{
  "arn": "arn:aws:kafka:us-east-1:000000000000:configuration/docs-demo/981502e4-1d54-46e4-8769-25c093886117-1",
  "creationTime": "2026-12-31T20:14:36.656Z",
  "latestRevision": {
    "creationTime": "2026-12-31T20:14:36.656Z",
    "revision": 1
  },
  "name": "docs-demo",
  "state": "ACTIVE"
}
```

### 2. CreateCluster

The broker count must be a multiple of the number of subnets.

**Request**

```http
POST /v1/clusters HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 345
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "brokerNodeGroupInfo": {
    "clientSubnets": [
      "subnet-0000002cf1aed32e1",
      "subnet-0000002cf1b098ac3"
    ],
    "instanceType": "kafka.t3.small"
  },
  "clusterName": "docs-demo",
  "configurationInfo": {
    "arn": "arn:aws:kafka:us-east-1:000000000000:configuration/docs-demo/981502e4-1d54-46e4-8769-25c093886117-1",
    "revision": 1
  },
  "kafkaVersion": "3.9.x",
  "numberOfBrokerNodes": 2
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 8d34a15d-fd5c-47e5-9255-bcd591f7c825
content-length: 155
date: Thu, 31 Dec 2026 20:14:36 GMT

{
  "clusterArn": "arn:aws:kafka:us-east-1:000000000000:cluster/docs-demo/811b4fb5-6c23-45b1-af78-82334e27ae03-1",
  "clusterName": "docs-demo",
  "state": "CREATING"
}
```

### 3. DescribeCluster

Poll until `ACTIVE`.

*The emulator was asked 2 times, about two seconds apart; the last exchange is shown.*

**Request**

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Acluster%2Fdocs-demo%2F811b4fb5-6c23-45b1-af78-82334e27ae03-1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 0c03da9e-92fc-4ed4-92aa-0e7e1b2e8ee2
content-length: 1288
date: Thu, 31 Dec 2026 20:14:36 GMT

{
  "clusterInfo": {
    "brokerNodeGroupInfo": {
      "brokerAZDistribution": "DEFAULT",
      "clientSubnets": [
        "subnet-0000002cf1aed32e1",
        "subnet-0000002cf1b098ac3"
      ],
      "instanceType": "kafka.t3.small",
      "securityGroups": [
        "sg-0000002cf1ba94f64"
      ],
      "connectivityInfo": {
        "publicAccess": {
          "type": "DISABLED"
        },
        "vpcConnectivity": {
          "clientAuthentication": {
            "sasl": {
              "scram": {
                "enabled": false
              },
              "iam": {
                "enabled": false
              }
            },
            "tls": {
              "enabled": false
            }
          }
        },
        "networkType": "IPV4"
      }
    },
    "clusterArn": "arn:aws:kafka:us-east-1:000000000000:cluster/docs-demo/811b4fb5-6c23-45b1-af78-82334e27ae03-1",
    "clusterName": "docs-demo",
    "creationTime": "2026-12-31T20:14:36.707Z",
    "currentBrokerSoftwareInfo": {
      "configurationArn": "arn:aws:kafka:us-east-1:000000000000:configuration/docs-demo/981502e4-1d54-46e4-8769-25c093886117-1",
      "configurationRevision": 1,
      "kafkaVersion": "3.9.x"
    },
    "currentVersion": "KXKVZQKAT51QKE",
    "encryptionInfo": {
      "encryptionAtRest": {
        "dataVolumeKMSKeyId": "arn:aws:kms:us-east-1:000000000000:key/b4887068-c73a-4b59-bce3-dc3360ced13a"
      },
      "encryptionInTransit": {
        "clientBroker": "TLS",
        "inCluster": true
      }
    },
    "enhancedMonitoring": "DEFAULT",
    "openMonitoring": {
      "prometheus": {
        "jmxExporter": {
          "enabledInBroker": false
        },
        "nodeExporter": {
          "enabledInBroker": false
… (10 more lines)
```

### 4. GetBootstrapBrokers

The broker addresses a Kafka client connects to, in MSK's hostname format.

**Request**

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Acluster%2Fdocs-demo%2F811b4fb5-6c23-45b1-af78-82334e27ae03-1/bootstrap-brokers HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201439Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: be32e212-325e-4f6b-9d91-08ae7b502592
content-length: 62
date: Thu, 31 Dec 2026 20:14:39 GMT

{
  "bootstrapBrokerStringTls": "127.0.0.1:39581,127.0.0.1:39581"
}
```

### 5. DeleteCluster

Deletion is asynchronous.

**Request**

```http
DELETE /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Acluster%2Fdocs-demo%2F811b4fb5-6c23-45b1-af78-82334e27ae03-1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201439Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: c445de1e-6a47-4ddc-812c-55a695815861
content-length: 129
date: Thu, 31 Dec 2026 20:14:39 GMT

{
  "clusterArn": "arn:aws:kafka:us-east-1:000000000000:cluster/docs-demo/811b4fb5-6c23-45b1-af78-82334e27ae03-1",
  "state": "DELETING"
}
```

### 6. DescribeCluster

Poll until it is gone.

**Request**

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Acluster%2Fdocs-demo%2F811b4fb5-6c23-45b1-af78-82334e27ae03-1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: f68773d4-f6d4-4cc7-95de-362b182184ee
content-length: 114
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "NotFoundException",
  "invalidParameter": "clusterArn",
  "message": "The requested resource doesn’t exist."
}
```

### 7. DeleteConfiguration

A configuration no cluster uses can be deleted.

**Request**

```http
DELETE /v1/configurations/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aconfiguration%2Fdocs-demo%2F981502e4-1d54-46e4-8769-25c093886117-1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 346d80b3-61ca-4e75-a5ce-9401e41c1232
content-length: 128
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "arn": "arn:aws:kafka:us-east-1:000000000000:configuration/docs-demo/981502e4-1d54-46e4-8769-25c093886117-1",
  "state": "DELETING"
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 64 operations, 7 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### BatchAssociateScramSecret

Associates one or more Scram Secrets with an Amazon MSK cluster.

```http
POST /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/scram-secrets HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "secretArnList": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: a755a15e-7679-4d05-a4bd-13abc9d44d34
content-length: 161
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "The specified cluster ARN isn’t valid. Specify a valid cluster ARN, and try again."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### BatchDisassociateScramSecret

Disassociates one or more Scram Secrets from an Amazon MSK cluster.

```http
PATCH /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/scram-secrets HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "secretArnList": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: d95e9cdc-a5f3-4072-a8b0-4c3f9864fc74
content-length: 161
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "The specified cluster ARN isn’t valid. Specify a valid cluster ARN, and try again."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateChannel

Creates a Channel that streams records from an Amazon MSK Express cluster topic to Amazon S3 or Apache Iceberg.

```http
POST /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/channels HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "channelName": "example",
  "topicConfigurationList": [
    {
      "recordConverter": {
        "valueConverter": "BYTE_ARRAY"
      },
      "topicArn": "arn:aws:kafka:us-east-1:000000000000:example/example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 01731aa6-ba1d-4efd-a963-0857a01699be
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateCluster

Creates a new MSK cluster.

```http
POST /v1/clusters HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "brokerNodeGroupInfo": {
    "clientSubnets": [
      "example"
    ],
    "instanceType": "example"
  },
  "clusterName": "example",
  "kafkaVersion": "example",
  "numberOfBrokerNodes": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: a52acb7c-529e-4bef-b139-d3c9ee970e62
content-length: 144
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "brokerNodeGroupInfo",
  "message": "One or more of the specified client subnets don’t exist."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createcluster) for a successful call.

### CreateClusterV2

Creates a new MSK cluster.

```http
POST /api/v2/clusters HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "clusterName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 0e40e094-6ad0-4a1a-9bf0-6de194b46862
content-length: 144
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterType",
  "message": "You must specify a cluster type, either provisioned or serverless."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateConfiguration

Creates a new MSK configuration.

```http
POST /v1/configurations HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "serverProperties": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 1a517a74-dd91-489a-b6f5-203e33b745b7
content-length: 384
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "serverProperties",
  "message": "[ {\n  \"name\" : \"example\",\n  \"value\" : \"\",\n  \"errorMessages\" : [ \"Key 'example' is not supported by at least one Apache Kafka version. Key checked against versions: [3.7.x.kraft, 4.1.x.kraft, 3.9.x, 3.6.0, 3.8.x.kraft, 3.9.x.kraft, 3.7.x, 3.8.x, 4.2.x, 3.8.x, 3.9.x, 4.0.x.kraft]\" ]\n} ]"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-createconfiguration) for a successful call.

### CreateReplicator

Creates the replicator.

```http
POST /replication/v1/replicators HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Content-Length: 309
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "kafkaClusters": [
    {}
  ],
  "replicationInfoList": [
    {
      "consumerGroupReplication": {
        "consumerGroupsToReplicate": [
          "example"
        ]
      },
      "targetCompressionType": "NONE",
      "topicReplication": {
        "topicsToReplicate": [
          "example"
        ]
      }
    }
  ],
  "replicatorName": "example",
  "serviceExecutionRoleArn": "arn:aws:kafka:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 403 Forbidden
content-type: application/json
x-amzn-errortype: AccessDeniedException
x-amzn-requestid: e0f397a4-00c3-4d23-9564-a6e50ec48419
content-length: 86
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "AccessDeniedException",
  "message": "Cross-account pass role is not allowed."
}
```

`403` `AccessDeniedException`: the request was refused by authorization.

### CreateTopic

Creates a topic in the specified MSK cluster.

```http
POST /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/topics HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "topicName": "example",
  "partitionCount": 1,
  "replicationFactor": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 1bd155e6-5890-4e37-8829-04f1b003d1bc
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateVpcConnection

Creates a new MSK VPC connection.

```http
POST /v1/vpc-connection HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Content-Length: 177
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "targetClusterArn": "arn:aws:kafka:us-east-1:000000000000:example/example",
  "authentication": "example",
  "vpcId": "example",
  "clientSubnets": [
    "example"
  ],
  "securityGroups": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: e3d26696-38cf-406e-8a51-45f59cd4cc0d
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteChannel

Deletes the channel specified by channelArn from the cluster specified by clusterArn.

```http
DELETE /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/channels/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 15ac7856-cad3-4bfe-b284-2b94bb34f569
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteCluster

Deletes the MSK cluster specified by the Amazon Resource Name (ARN) in the request.

```http
DELETE /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: f2ce4089-1fdf-41a8-a112-88c234d23794
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-deletecluster) for a successful call.

### DeleteClusterPolicy

Deletes the MSK cluster policy specified by the Amazon Resource Name (ARN) in the request.

```http
DELETE /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: aab6591f-2483-435e-be44-dba5826d9903
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteConfiguration

Deletes an MSK Configuration.

```http
DELETE /v1/configurations/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: cead1a9e-360e-4798-9700-804641aff927
content-length: 103
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "arn",
  "message": "Configuration ARN does not exist."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deleteconfiguration) for a successful call.

### DeleteReplicator

Deletes a replicator.

```http
DELETE /replication/v1/replicators/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 9c771da3-bdf6-4ef0-a2cd-2531a0e1401b
content-length: 112
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "replicatorArn",
  "message": "The provided value is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteTopic

Deletes a topic in the specified MSK cluster.

```http
DELETE /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/topics/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: a5b9061d-55c1-4304-bda1-67bd8e4602ce
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteVpcConnection

Deletes a MSK VPC connection.

```http
DELETE /v1/vpc-connection/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 20ab16d4-b041-4ade-9174-91c137d859f5
content-length: 127
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "vpcConnectionArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DescribeChannel

Returns the current configuration and state of a channel.

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/channels/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 0fbe59e4-6bc3-4f3b-8cbd-9a3da6d93266
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DescribeCluster

Returns a description of the MSK cluster whose Amazon Resource Name (ARN) is specified in the request.

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 910ac831-f495-4af6-a401-43127db5902b
content-length: 114
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "NotFoundException",
  "invalidParameter": "clusterArn",
  "message": "The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-describecluster) for a successful call.

### DescribeClusterOperation

Returns a description of the cluster operation specified by the ARN.

```http
GET /v1/operations/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 29e1f47e-17a1-4cad-aad0-8a0d334c2512
content-length: 130
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterOperationArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DescribeClusterOperationV2

Returns a description of the cluster operation specified by the ARN.

```http
GET /api/v2/operations/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: b92d8f4c-d397-4270-adce-c40d379ba860
content-length: 130
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterOperationArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DescribeClusterV2

Returns a description of the MSK cluster whose Amazon Resource Name (ARN) is specified in the request.

```http
GET /api/v2/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: d3882ece-a12a-4012-8d30-c5340638290f
content-length: 114
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "NotFoundException",
  "invalidParameter": "clusterArn",
  "message": "The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeConfiguration

Returns a description of this MSK configuration.

```http
GET /v1/configurations/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: fd7751c9-f2f3-4b5d-a8db-76bed0b513ca
content-length: 103
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "arn",
  "message": "Configuration ARN does not exist."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DescribeConfigurationRevision

Returns a description of this revision of the configuration.

```http
GET /v1/configurations/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/revisions/1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 364fac52-af08-4642-a9fc-423c244bf148
content-length: 103
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "arn",
  "message": "Configuration ARN does not exist."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DescribeReplicator

Describes a replicator.

```http
GET /replication/v1/replicators/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: f084cbe8-4964-463e-a57f-72db611f84a5
content-length: 112
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "replicatorArn",
  "message": "The provided value is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DescribeTopic

Returns topic details of this topic on a MSK cluster.

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/topics/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 5515ca8d-7883-4cff-a635-1a3a934b1a64
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DescribeTopicPartitions

Returns partition details of this topic on a MSK cluster.

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/topics/example/partitions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 26cc0216-51d3-49b4-9d31-259d3e269c00
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DescribeVpcConnection

Returns a description of this MSK VPC connection.

```http
GET /v1/vpc-connection/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 62aa68eb-ab70-4dd3-a6c6-4f84d2c99799
content-length: 127
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "vpcConnectionArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetBootstrapBrokers

A list of brokers that a client application can use to bootstrap.

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/bootstrap-brokers HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 0546ae03-8d96-4dbc-b780-769806fc2301
content-length: 114
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "NotFoundException",
  "invalidParameter": "clusterArn",
  "message": "The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-getbootstrapbrokers) for a successful call.

### GetClusterPolicy

Get the MSK cluster policy specified by the Amazon Resource Name (ARN) in the request.

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: eb6492b3-f914-404c-9b42-d4dac13f9004
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetCompatibleKafkaVersions

Gets the Apache Kafka versions to which you can update the MSK cluster.

```http
GET /v1/compatible-kafka-versions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 2702d864-0d30-4088-9354-5f5c7a8a9035
content-length: 2177
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "compatibleKafkaVersions": [
    {
      "sourceVersion": "3.9.x",
      "targetVersions": [
        "3.9.x.kraft"
      ]
    },
    {
      "sourceVersion": "3.9.x.kraft",
      "targetVersions": [
        "4.1.x.kraft",
        "4.2.x.kraft",
        "4.0.x.kraft"
      ]
    },
    {
      "sourceVersion": "3.8.x",
      "targetVersions": [
        "3.9.x"
… (212 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListChannels

Returns the list of channels in a cluster.

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/channels HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 88fc31f9-5cb7-4a55-9c83-a4525ebc4428
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ListClientVpcConnections

Returns a list of all the VPC connections in this Region.

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/client-vpc-connections HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 28343b3a-a26a-47eb-a1e6-c65726753e2b
content-length: 161
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "The specified cluster ARN isn’t valid. Specify a valid cluster ARN, and try again."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ListClusterOperations

Returns a list of all the operations that have been performed on the specified MSK cluster.

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/operations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 33484dda-bf98-4f5c-ab08-5aed1483800d
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ListClusterOperationsV2

Returns a list of all the operations that have been performed on the specified MSK cluster.

```http
GET /api/v2/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/operations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: d4fe7b1b-c84d-423d-a236-c391bccb2f41
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ListClusters

Returns a list of all the MSK clusters in the current Region.

```http
GET /v1/clusters HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: aacfbfbf-d28f-4b8d-9b3a-f5c358935647
content-length: 22
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "clusterInfoList": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListClustersV2

Returns a list of all the MSK clusters in the current Region.

```http
GET /api/v2/clusters HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 9810fa70-36d6-4ad6-8520-537e2db94a20
content-length: 22
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "clusterInfoList": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListConfigurationRevisions

Returns a list of all the MSK configurations in this Region.

```http
GET /v1/configurations/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/revisions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: c0d324e6-50c1-403b-9feb-813b1ed13953
content-length: 107
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "NotFoundException",
  "invalidParameter": "arn",
  "message": "The requested resource doesn’t exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListConfigurations

Returns a list of all the MSK configurations in this Region.

```http
GET /v1/configurations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 8d4cae59-d636-45c9-a32c-92971082926c
content-length: 327
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "configurations": [
    {
      "arn": "arn:aws:kafka:us-east-1:000000000000:configuration/docs-demo/981502e4-1d54-46e4-8769-25c093886117-1",
      "creationTime": "2026-12-31T20:14:36.656Z",
      "description": "",
      "kafkaVersions": [
        "3.9.x"
      ],
      "latestRevision": {
        "creationTime": "2026-12-31T20:14:36.656Z",
        "revision": 1
      },
      "name": "docs-demo",
      "state": "DELETING"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListKafkaVersions

Returns a list of Apache Kafka versions.

```http
GET /v1/kafka-versions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 1532809c-3f0c-4981-aba0-427560aa9183
content-length: 1466
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "kafkaVersions": [
    {
      "version": "1.1.1",
      "status": "DEPRECATED"
    },
    {
      "version": "2.1.0",
      "status": "DEPRECATED"
    },
    {
      "version": "2.2.1",
      "status": "DEPRECATED"
    },
    {
      "version": "2.3.1",
      "status": "DEPRECATED"
    },
    {
      "version": "2.4.1",
… (120 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListNodes

Returns a list of the broker nodes in the cluster.

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/nodes HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 3a5de706-87bb-41ac-b3a2-7016b92af828
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ListReplicators

Lists the replicators.

```http
GET /replication/v1/replicators HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: beba47a7-f0bc-48d1-abec-0d4a6c7a16c4
content-length: 18
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "replicators": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListScramSecrets

Returns a list of the Scram Secrets associated with an Amazon MSK cluster.

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/scram-secrets HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 40e4501b-2d9f-498e-bcac-5a08ed5c558b
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ListTagsForResource

Returns a list of the tags associated with the specified resource.

```http
GET /v1/tags/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201442Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: b719749e-14e0-4407-9a8e-ae45bebe471e
content-length: 71
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid input resource arn"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ListTopics

List topics in a MSK cluster.

```http
GET /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/topics HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 22fb04fc-8c92-4b38-9d42-d3c9ccd7a6b6
content-length: 121
date: Thu, 31 Dec 2026 20:14:42 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ListVpcConnections

Returns a list of all the VPC connections in this Region.

```http
GET /v1/vpc-connections HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 82083827-9dac-4a40-9df8-9b6eb7279bec
content-length: 21
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "vpcConnections": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutClusterPolicy

Creates or updates the MSK cluster policy specified by the cluster Amazon Resource Name (ARN) in the request.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/policy HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: d55a31d8-2f28-4e4c-9d05-addb8771d786
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### RebootBroker

Reboots brokers.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/reboot-broker HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "brokerIds": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 2eb71195-c51a-4363-b0e5-f84d9d3e5621
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### RejectClientVpcConnection

Returns empty response.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/client-vpc-connection HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "vpcConnectionArn": "arn:aws:kafka:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 1712406f-4d09-42f7-afe3-671128e18fa6
content-length: 161
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "The specified cluster ARN isn’t valid. Specify a valid cluster ARN, and try again."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### TagResource

Adds tags to the specified MSK resource.

```http
POST /v1/tags/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "tags": {
    "key": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: dce9cf14-1d1e-4b58-b7de-a92a7605fe41
content-length: 71
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid input resource arn"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UntagResource

Removes the tags associated with the keys that are provided in the query.

```http
DELETE /v1/tags/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample?tagKeys=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 2a3b90e8-a3f9-4c91-9c4f-d42841f8aebe
content-length: 71
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid input resource arn"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateBrokerCount

Updates the number of broker nodes in the cluster.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/nodes/count HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "currentVersion": "example",
  "targetNumberOfBrokerNodes": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: df460a31-eb98-40ea-bfd9-1a359d34f521
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateBrokerStorage

Updates the EBS storage associated with MSK brokers.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/nodes/storage HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "currentVersion": "example",
  "targetBrokerEBSVolumeInfo": [
    {
      "kafkaBrokerNodeId": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: bd3e6de5-2e68-4db8-afc6-0f8a86b8b618
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateBrokerType

Updates EC2 instance type.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/nodes/type HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "currentVersion": "example",
  "targetInstanceType": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 8a147c66-a78a-44b8-93b1-4136fabaaf32
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateChannel

Updates the destination configuration of an existing channel.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/channels/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 9c32457f-4295-4098-9593-b9a4b2cfe007
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateClusterConfiguration

Updates the cluster with the configuration that is specified in the request body.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/configuration HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "configurationInfo": {
    "arn": "arn:aws:kafka:us-east-1:000000000000:example/example",
    "revision": 1
  },
  "currentVersion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 452a8059-f477-4789-8d81-cf37ca8d220e
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateClusterKafkaVersion

Updates the Apache Kafka version for the cluster.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/version HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "currentVersion": "example",
  "targetKafkaVersion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 1331a1f3-eaae-4de8-8619-4c2f36a503a0
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateConfiguration

Updates an MSK configuration.

```http
PUT /v1/configurations/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "serverProperties": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 89e07700-71c7-4745-a9c6-2cad2787267a
content-length: 103
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "arn",
  "message": "Configuration ARN does not exist."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateConnectivity

Updates the cluster's connectivity configuration.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/connectivity HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "currentVersion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 87e70454-cdc7-4d5a-832a-20daab966a7b
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateMonitoring

Updates the monitoring settings for the cluster.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/monitoring HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "currentVersion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 17b8e4e8-ec70-4a46-ac85-b542e70da671
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateRebalancing

Use this resource to update the intelligent rebalancing status of an Amazon MSK Provisioned cluster with Express brokers.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/rebalancing HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "currentVersion": "example",
  "rebalancing": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: d35312fb-3e02-46ba-bd4e-5d7b6d1701bc
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateReplicationInfo

Updates replication info of a replicator.

```http
PUT /replication/v1/replicators/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/replication-info HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "currentVersion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 00c5bdc7-c8a9-4f66-be18-e0c7f681484e
content-length: 112
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "replicatorArn",
  "message": "The provided value is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateSecurity

Updates the security settings for the cluster.

```http
PATCH /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/security HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "currentVersion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 1d734f6c-d2b6-44d9-9e67-3457be6309bd
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateStorage

Updates cluster broker volume size (or) sets cluster storage mode to TIERED.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/storage HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "currentVersion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 1420d629-5838-4385-a5ad-fbb76600384f
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateTopic

Updates the configuration of the specified topic.

```http
PUT /v1/clusters/arn%3Aaws%3Akafka%3Aus-east-1%3A000000000000%3Aexample%2Fexample/topics/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201443Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kafka/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 7137d79b-e0ad-4026-9908-05bafa8ba69e
content-length: 121
date: Thu, 31 Dec 2026 20:14:43 GMT

{
  "__type": "BadRequestException",
  "invalidParameter": "clusterArn",
  "message": "One or more of the parameters are not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/kafka/aws4_request` in the `Authorization` header) and the operation from the request itself: an HTTP method and path per operation (the `HTTP binding`), with identifiers in the path, options in the query string or headers, and the rest of the input as a JSON body.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon Managed Streaming for Apache Kafka answers in AWS: a JSON body and an HTTP status chosen per operation. Errors captured on this page are a JSON body with `__type`, `message`, plus the `x-amzn-errortype` header.
