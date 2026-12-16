# Amazon Aurora DSQL

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `DSQL`
- **sigv4 signing name:** `dsql`
- **Endpoint prefix:** `dsql`
- **ARN namespace:** `dsql`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `dsql`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListClusters`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:dsql" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/cluster'
```

## End-to-end walkthrough

Create an Aurora DSQL cluster, look it up, find the VPC endpoint service to reach it privately, turn off its deletion protection, then delete it. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateCluster

A single-Region cluster. Deletion protection is on unless you turn it off.

**Request**

```http
POST /cluster HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095656Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "deletionProtectionEnabled": true,
  "tags": {
    "app": "docs-demo"
  },
  "clientToken": "docs-demo-1"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 385
date: Wed, 16 Dec 2026 09:56:56 GMT

{
  "identifier": "01m9z4h6ean9sm1jjdgwjkscw1",
  "arn": "arn:aws:dsql:us-east-1:000000000000:cluster/01m9z4h6ean9sm1jjdgwjkscw1",
  "status": "CREATING",
  "creationTime": 1797415016.9051933,
  "encryptionDetails": {
    "encryptionType": "AWS_OWNED_KMS_KEY",
    "encryptionStatus": "ENABLED"
  },
  "deletionProtectionEnabled": true,
  "endpoint": "127.0.0.1",
  "recoveryDetails": {
    "recoveryPeriodInDays": 0
  },
  "metricGroups": []
}
```

### 2. GetCluster

**Request**

```http
GET /cluster/01m9z4h6ean9sm1jjdgwjkscw1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095656Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 412
date: Wed, 16 Dec 2026 09:56:56 GMT

{
  "identifier": "01m9z4h6ean9sm1jjdgwjkscw1",
  "arn": "arn:aws:dsql:us-east-1:000000000000:cluster/01m9z4h6ean9sm1jjdgwjkscw1",
  "status": "CREATING",
  "creationTime": 1797415016.9051933,
  "deletionProtectionEnabled": true,
  "tags": {
    "app": "docs-demo"
  },
  "encryptionDetails": {
    "encryptionType": "AWS_OWNED_KMS_KEY",
    "encryptionStatus": "ENABLED"
  },
  "endpoint": "127.0.0.1",
  "recoveryDetails": {
    "recoveryPeriodInDays": 0
  },
  "metricGroups": []
}
```

### 3. GetVpcEndpointServiceName

The PrivateLink service to create an interface endpoint for.

**Request**

```http
GET /clusters/01m9z4h6ean9sm1jjdgwjkscw1/vpc-endpoint-service-name HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095656Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 131
date: Wed, 16 Dec 2026 09:56:56 GMT

{
  "serviceName": "com.amazonaws.us-east-1.dsql-as3s",
  "clusterVpcEndpoint": "01m9z4h6ean9sm1jjdgwjkscw1.dsql-as3s.us-east-1.localhost"
}
```

### 4. ListClusters

**Request**

```http
GET /cluster HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095656Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 137
date: Wed, 16 Dec 2026 09:56:56 GMT

{
  "clusters": [
    {
      "identifier": "01m9z4h6ean9sm1jjdgwjkscw1",
      "arn": "arn:aws:dsql:us-east-1:000000000000:cluster/01m9z4h6ean9sm1jjdgwjkscw1"
    }
  ]
}
```

### 5. DeleteCluster

Refused while deletion protection is on.

**Request**

```http
DELETE /cluster/01m9z4h6ean9sm1jjdgwjkscw1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095656Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 190
date: Wed, 16 Dec 2026 09:56:56 GMT

{
  "__type": "ValidationException",
  "message": "Can't delete cluster: Deletion protection is enabled. To proceed, disable deletion protection and try again.",
  "reason": "deletionProtectionEnabled"
}
```

### 6. UpdateCluster

**Request**

```http
POST /cluster/01m9z4h6ean9sm1jjdgwjkscw1 HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095657Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "deletionProtectionEnabled": false
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 178
date: Wed, 16 Dec 2026 09:56:57 GMT

{
  "identifier": "01m9z4h6ean9sm1jjdgwjkscw1",
  "arn": "arn:aws:dsql:us-east-1:000000000000:cluster/01m9z4h6ean9sm1jjdgwjkscw1",
  "status": "UPDATING",
  "creationTime": 1797415016.9051933
}
```

### 7. DeleteCluster

**Request**

```http
DELETE /cluster/01m9z4h6ean9sm1jjdgwjkscw1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095658Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 178
date: Wed, 16 Dec 2026 09:56:58 GMT

{
  "identifier": "01m9z4h6ean9sm1jjdgwjkscw1",
  "arn": "arn:aws:dsql:us-east-1:000000000000:cluster/01m9z4h6ean9sm1jjdgwjkscw1",
  "status": "DELETING",
  "creationTime": 1797415016.9051933
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 16 operations, 2 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CreateCluster

The CreateCluster API allows you to create both single-Region clusters and multi-Region clusters.

```http
POST /cluster HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 385
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "identifier": "01m9z4h8fttkygatwftzwjh5cz",
  "arn": "arn:aws:dsql:us-east-1:000000000000:cluster/01m9z4h8fttkygatwftzwjh5cz",
  "status": "CREATING",
  "creationTime": 1797415019.002547,
  "encryptionDetails": {
    "encryptionType": "AWS_OWNED_KMS_KEY",
    "encryptionStatus": "ENABLED"
  },
  "deletionProtectionEnabled": true,
  "endpoint": "127.0.0.1",
  "recoveryDetails": {
    "recoveryPeriodInDays": 0
  },
  "metricGroups": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateStream

Creates a new change data capture (CDC) stream for a cluster.

```http
POST /stream/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Content-Length: 203
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "targetDefinition": {
    "kinesis": {
      "streamArn": "arn:aws:dsql:us-east-1:000000000000:example/example",
      "roleArn": "arn:aws:dsql:us-east-1:000000000000:example/example"
    }
  },
  "ordering": "UNORDERED",
  "format": "JSON"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 1075
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value at 'clusterIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}; Value at 'targetDefinition.kinesis.streamArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-zA-Z-]*:kinesis:[a-z0-9-]*:[0-9]{12}:stream/[a-zA-Z0-9+=,.@_/\\-]+; Value at 'targetDefinition.kinesis.roleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::[0-9]{12}:role(/[a-zA-Z0-9+=,.@_-]+)+",
  "reason": "fieldValidationFailed",
  "fieldList": [
    {
      "name": "clusterIdentifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    },
    {
      "name": "targetDefinition.kinesis.streamArn",
      "message": "Member must satisfy regular expression pattern: arn:aws[a-zA-Z-]*:kinesis:[a-z0-9-]*:[0-9]{12}:stream/[a-zA-Z0-9+=,.@_/\\-]+"
    },
    {
      "name": "targetDefinition.kinesis.roleArn",
      "message": "Member must satisfy regular expression pattern: arn:aws(-[^:]+)?:iam::[0-9]{12}:role(/[a-zA-Z0-9+=,.@_-]+)+"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteCluster

Deletes a cluster in Amazon Aurora DSQL.

```http
DELETE /cluster/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 328
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'identifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}",
  "reason": "fieldValidationFailed",
  "fieldList": [
    {
      "name": "identifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-deletecluster) for a successful call.

### DeleteClusterPolicy

Deletes the resource-based policy attached to a cluster.

```http
DELETE /cluster/example/policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 328
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'identifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}",
  "reason": "fieldValidationFailed",
  "fieldList": [
    {
      "name": "identifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteStream

Deletes a stream from a cluster.

```http
DELETE /stream/example/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 564
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value at 'clusterIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}; Value at 'streamIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}",
  "reason": "fieldValidationFailed",
  "fieldList": [
    {
      "name": "clusterIdentifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    },
    {
      "name": "streamIdentifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetCluster

Retrieves information about a cluster.

```http
GET /cluster/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 328
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'identifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}",
  "reason": "fieldValidationFailed",
  "fieldList": [
    {
      "name": "identifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-getcluster) for a successful call.

### GetClusterPolicy

Retrieves the resource-based policy document attached to a cluster.

```http
GET /cluster/example/policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 328
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'identifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}",
  "reason": "fieldValidationFailed",
  "fieldList": [
    {
      "name": "identifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetStream

Retrieves information about a stream.

```http
GET /stream/example/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 564
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value at 'clusterIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}; Value at 'streamIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}",
  "reason": "fieldValidationFailed",
  "fieldList": [
    {
      "name": "clusterIdentifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    },
    {
      "name": "streamIdentifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetVpcEndpointServiceName

Retrieves the VPC endpoint service name.

```http
GET /clusters/example/vpc-endpoint-service-name HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 328
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'identifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}",
  "reason": "fieldValidationFailed",
  "fieldList": [
    {
      "name": "identifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-getvpcendpointservicename) for a successful call.

### ListClusters

Retrieves information about a list of clusters.

```http
GET /cluster HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 260
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "clusters": [
    {
      "identifier": "01m9z4h6ean9sm1jjdgwjkscw1",
      "arn": "arn:aws:dsql:us-east-1:000000000000:cluster/01m9z4h6ean9sm1jjdgwjkscw1"
    },
    {
      "identifier": "01m9z4h8fttkygatwftzwjh5cz",
      "arn": "arn:aws:dsql:us-east-1:000000000000:cluster/01m9z4h8fttkygatwftzwjh5cz"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListStreams

Retrieves information about a list of streams for a cluster.

```http
GET /stream/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 342
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'clusterIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}",
  "reason": "fieldValidationFailed",
  "fieldList": [
    {
      "name": "clusterIdentifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListTagsForResource

Lists all of the tags for a resource.

```http
GET /tags/arn%3Aaws%3Adsql%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 65
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "NotFoundException",
  "message": "Resource was not found"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutClusterPolicy

Attaches a resource-based policy to a cluster.

```http
POST /cluster/example/policy HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 328
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'identifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}",
  "reason": "fieldValidationFailed",
  "fieldList": [
    {
      "name": "identifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TagResource

Tags a resource with a map of key and value pairs.

```http
POST /tags/arn%3Aaws%3Adsql%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "NotFoundException",
  "message": "Resource was not found"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagResource

Removes a tag from a resource.

```http
DELETE /tags/arn%3Aaws%3Adsql%3Aus-east-1%3A000000000000%3Aexample%2Fexample?tagKeys=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 65
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "NotFoundException",
  "message": "Resource was not found"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateCluster

The UpdateCluster API allows you to modify both single-Region and multi-Region cluster configurations.

```http
POST /cluster/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dsql/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 328
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'identifier' failed to satisfy constraint: Member must satisfy regular expression pattern: [a-z0-9]{26}",
  "reason": "fieldValidationFailed",
  "fieldList": [
    {
      "name": "identifier",
      "message": "Member must satisfy regular expression pattern: [a-z0-9]{26}"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-updatecluster) for a successful call.
