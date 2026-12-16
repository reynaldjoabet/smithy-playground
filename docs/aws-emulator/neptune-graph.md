# Amazon Neptune Graph

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Neptune Graph`
- **sigv4 signing name:** `neptune-graph`
- **Endpoint prefix:** `None`
- **ARN namespace:** `neptune-graph`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `neptune-graph`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListGraphs`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:neptune-graph" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/graphs'
```

## End-to-end walkthrough

Create a Neptune Analytics graph, run an openCypher query on it, take a snapshot, then delete them. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateGraph

Memory is set in m-NCUs (16 is the smallest); there is no instance to pick.

**Request**

```http
POST /graphs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095809Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "graphName": "docs-demo",
  "provisionedMemory": 16,
  "publicConnectivity": false,
  "replicaCount": 0,
  "deletionProtection": false,
  "tags": {
    "app": "docs-demo"
  }
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
content-length: 403
date: Wed, 16 Dec 2026 09:58:09 GMT

{
  "id": "g-54t2qk16z6",
  "name": "docs-demo",
  "arn": "arn:aws:neptune-graph:us-east-1:000000000000:graph/g-54t2qk16z6",
  "status": "CREATING",
  "createTime": 1797415089.0950541,
  "provisionedMemory": 16,
  "computeConfiguration": {
    "provisionedGraph": {
      "memory": 16
    }
  },
  "endpoint": "g-54t2qk16z6.us-east-1.neptune-graph.amazonaws.com",
  "publicConnectivity": false,
  "replicaCount": 0,
  "deletionProtection": false,
  "buildNumber": "0.1.0"
}
```

### 2. GetGraph

**Request**

```http
GET /graphs/g-54t2qk16z6 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095809Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 403
date: Wed, 16 Dec 2026 09:58:09 GMT

{
  "id": "g-54t2qk16z6",
  "name": "docs-demo",
  "arn": "arn:aws:neptune-graph:us-east-1:000000000000:graph/g-54t2qk16z6",
  "status": "CREATING",
  "createTime": 1797415089.0950541,
  "provisionedMemory": 16,
  "computeConfiguration": {
    "provisionedGraph": {
      "memory": 16
    }
  },
  "endpoint": "g-54t2qk16z6.us-east-1.neptune-graph.amazonaws.com",
  "publicConnectivity": false,
  "replicaCount": 0,
  "deletionProtection": false,
  "buildNumber": "0.1.0"
}
```

### 3. ExecuteQuery

**Request**

```http
POST /queries HTTP/1.1
Content-Type: application/json
graphIdentifier: g-54t2qk16z6
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095809Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=content-length;content-type;graphidentifier;host;x-amz-date, Signature=<signature>

{
  "language": "OPEN_CYPHER",
  "query": "MATCH (n) RETURN count(n) AS nodes"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/octet-stream
content-length: 25
date: Wed, 16 Dec 2026 09:58:09 GMT

{
  "results": [
    {
      "nodes": 0
    }
  ]
}
```

### 4. CreateGraphSnapshot

**Request**

```http
POST /snapshots HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095809Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "graphIdentifier": "g-54t2qk16z6",
  "snapshotName": "docs-demo-snap"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
content-length: 221
date: Wed, 16 Dec 2026 09:58:09 GMT

{
  "id": "gs-54t2qk16z6",
  "name": "docs-demo-snap",
  "arn": "arn:aws:neptune-graph:us-east-1:000000000000:graph-snapshot/gs-54t2qk16z6",
  "sourceGraphId": "g-54t2qk16z6",
  "snapshotCreateTime": 1797415089.6501217,
  "status": "CREATING"
}
```

### 5. GetGraphSnapshot

**Request**

```http
GET /snapshots/gs-54t2qk16z6 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095809Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 221
date: Wed, 16 Dec 2026 09:58:09 GMT

{
  "id": "gs-54t2qk16z6",
  "name": "docs-demo-snap",
  "arn": "arn:aws:neptune-graph:us-east-1:000000000000:graph-snapshot/gs-54t2qk16z6",
  "sourceGraphId": "g-54t2qk16z6",
  "snapshotCreateTime": 1797415089.6501217,
  "status": "CREATING"
}
```

### 6. DeleteGraphSnapshot

**Request**

```http
DELETE /snapshots/gs-54t2qk16z6 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 221
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "id": "gs-54t2qk16z6",
  "name": "docs-demo-snap",
  "arn": "arn:aws:neptune-graph:us-east-1:000000000000:graph-snapshot/gs-54t2qk16z6",
  "sourceGraphId": "g-54t2qk16z6",
  "snapshotCreateTime": 1797415089.6501217,
  "status": "DELETING"
}
```

### 7. DeleteGraph

**Request**

```http
DELETE /graphs/g-54t2qk16z6?skipSnapshot=true HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 403
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "id": "g-54t2qk16z6",
  "name": "docs-demo",
  "arn": "arn:aws:neptune-graph:us-east-1:000000000000:graph/g-54t2qk16z6",
  "status": "DELETING",
  "createTime": 1797415089.0950541,
  "provisionedMemory": 16,
  "computeConfiguration": {
    "provisionedGraph": {
      "memory": 16
    }
  },
  "endpoint": "g-54t2qk16z6.us-east-1.neptune-graph.amazonaws.com",
  "publicConnectivity": false,
  "replicaCount": 0,
  "deletionProtection": false,
  "buildNumber": "0.1.0"
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 34 operations, 4 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CancelExportTask

Cancel the specified export task.

```http
DELETE /exporttasks/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 234
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'taskIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: t-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CancelImportTask

Deletes the specified import task.

```http
DELETE /importtasks/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 234
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'taskIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: t-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CancelQuery

Cancels a specified query.

```http
DELETE /queries/example HTTP/1.1
graphIdentifier: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=graphidentifier;host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateGraph

Creates a new Neptune Analytics graph.

```http
POST /graphs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "graphName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value null at 'computeConfiguration' failed to satisfy constraint: Member must be provided when provisionedMemory is not provided",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-creategraph) for a successful call.

### CreateGraphSnapshot

Creates a snapshot of the specific graph.

```http
POST /snapshots HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "graphIdentifier": "example",
  "snapshotName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-creategraphsnapshot) for a successful call.

### CreateGraphUsingImportTask

Creates a new Neptune Analytics graph and imports data into it, either from Amazon Simple Storage Service (S3) or from a Neptune database or a Neptune database snapshot.

```http
POST /importtasks HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "graphName": "example",
  "source": "example",
  "roleArn": "arn:aws:neptune-graph:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 403 Forbidden
content-type: application/json
x-amzn-errortype: AccessDeniedException
content-length: 127
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "AccessDeniedException",
  "message": "User: arn:aws:iam::000000000000:user/emulator is not authorized to perform: null"
}
```

`403` `AccessDeniedException`: the request was refused by authorization.

### CreatePrivateGraphEndpoint

Create a private graph endpoint to allow private access to the graph from within a VPC.

```http
POST /graphs/example/endpoints/ HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteGraph

Deletes the specified graph.

```http
DELETE /graphs/example?skipSnapshot=false HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deletegraph) for a successful call.

### DeleteGraphSnapshot

Deletes the specified graph snapshot.

```http
DELETE /snapshots/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 239
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'snapshotIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: gs-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-deletegraphsnapshot) for a successful call.

### DeletePrivateGraphEndpoint

Deletes a private graph endpoint.

```http
DELETE /graphs/example/endpoints/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 356
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}; Value 'example' at 'vpcId' failed to satisfy constraint: Member must satisfy regular expression pattern: vpc-[a-z0-9]+",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ExecuteQuery

Execute an openCypher query.

```http
POST /queries HTTP/1.1
Content-Type: application/json
graphIdentifier: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=content-length;content-type;graphidentifier;host;x-amz-date, Signature=<signature>

{
  "query": "example",
  "language": "OPEN_CYPHER"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-executequery) for a successful call.

### GetExportTask

Retrieves a specified export task.

```http
GET /exporttasks/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 234
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'taskIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: t-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetGraph

Gets information about a specified graph.

```http
GET /graphs/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-getgraph) for a successful call.

### GetGraphSnapshot

Retrieves a specified graph snapshot.

```http
GET /snapshots/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 239
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'snapshotIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: gs-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-getgraphsnapshot) for a successful call.

### GetGraphSummary

Gets a graph summary for a property graph.

```http
GET /summary HTTP/1.1
graphIdentifier: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=graphidentifier;host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetImportTask

Retrieves a specified import task.

```http
GET /importtasks/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 234
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'taskIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: t-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetPrivateGraphEndpoint

Retrieves information about a specified private endpoint.

```http
GET /graphs/example/endpoints/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 356
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}; Value 'example' at 'vpcId' failed to satisfy constraint: Member must satisfy regular expression pattern: vpc-[a-z0-9]+",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetQuery

Retrieves the status of a specified query.

```http
GET /queries/example HTTP/1.1
graphIdentifier: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=graphidentifier;host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListExportTasks

Retrieves a list of export tasks.

```http
GET /exporttasks HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 12
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "tasks": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListGraphSnapshots

Lists available snapshots of a specified Neptune Analytics graph.

```http
GET /snapshots HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 242
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "graphSnapshots": [
    {
      "id": "gs-54t2qk16z6",
      "name": "docs-demo-snap",
      "arn": "arn:aws:neptune-graph:us-east-1:000000000000:graph-snapshot/gs-54t2qk16z6",
      "sourceGraphId": "g-54t2qk16z6",
      "snapshotCreateTime": 1797415089.6501217,
      "status": "DELETING"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListGraphs

Lists available Neptune Analytics graphs.

```http
GET /graphs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 361
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "graphs": [
    {
      "id": "g-54t2qk16z6",
      "name": "docs-demo",
      "arn": "arn:aws:neptune-graph:us-east-1:000000000000:graph/g-54t2qk16z6",
      "status": "DELETING",
      "provisionedMemory": 16,
      "publicConnectivity": false,
      "endpoint": "g-54t2qk16z6.us-east-1.neptune-graph.amazonaws.com",
      "replicaCount": 0,
      "deletionProtection": false,
      "computeConfiguration": {
        "provisionedGraph": {
          "memory": 16
        }
      }
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListImportTasks

Lists import tasks.

```http
GET /importtasks HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 12
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "tasks": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListPrivateGraphEndpoints

Lists private endpoints for a specified Neptune Analytics graph.

```http
GET /graphs/example/endpoints/ HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListQueries

Lists active openCypher queries.

```http
GET /queries?maxResults=1 HTTP/1.1
graphIdentifier: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=graphidentifier;host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListTagsForResource

Lists tags associated with a specified resource.

```http
GET /tags/arn%3Aaws%3Aneptune-graph%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 177
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "No resource found for customer [000000000000] with resource arn [arn:aws:neptune-graph:us-east-1:000000000000:example/example]"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ResetGraph

Empties the data from a specified Neptune Analytics graph.

```http
PUT /graphs/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "skipSnapshot": false
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RestoreGraphFromSnapshot

Restores a graph from a snapshot.

```http
POST /snapshots/example/restore HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "graphName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 239
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'snapshotIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: gs-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartExportTask

Export data from an existing Neptune Analytics graph to Amazon S3.

```http
POST /exporttasks HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "graphIdentifier": "example",
  "roleArn": "arn:aws:neptune-graph:us-east-1:000000000000:example/example",
  "format": "PARQUET",
  "destination": "example",
  "kmsKeyIdentifier": "example"
}
```

```http
HTTP/1.1 403 Forbidden
content-type: application/json
x-amzn-errortype: AccessDeniedException
content-length: 127
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "AccessDeniedException",
  "message": "User: arn:aws:iam::000000000000:user/emulator is not authorized to perform: null"
}
```

`403` `AccessDeniedException`: the request was refused by authorization.

### StartGraph

Starts the specific graph.

```http
POST /graphs/example/start HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartImportTask

Import data into existing Neptune Analytics graph from Amazon Simple Storage Service (S3).

```http
POST /graphs/example/importtasks HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "source": "example",
  "roleArn": "arn:aws:neptune-graph:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 403 Forbidden
content-type: application/json
x-amzn-errortype: AccessDeniedException
content-length: 127
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "AccessDeniedException",
  "message": "User: arn:aws:iam::000000000000:user/emulator is not authorized to perform: null"
}
```

`403` `AccessDeniedException`: the request was refused by authorization.

### StopGraph

Stops the specific graph.

```http
POST /graphs/example/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TagResource

Adds tags to the specified resource.

```http
POST /tags/arn%3Aaws%3Aneptune-graph%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 177
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "No resource found for customer [000000000000] with resource arn [arn:aws:neptune-graph:us-east-1:000000000000:example/example]"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagResource

Removes the specified tags from the specified resource.

```http
DELETE /tags/arn%3Aaws%3Aneptune-graph%3Aus-east-1%3A000000000000%3Aexample%2Fexample?tagKeys=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 177
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "No resource found for customer [000000000000] with resource arn [arn:aws:neptune-graph:us-east-1:000000000000:example/example]"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateGraph

Updates the configuration of a specified Neptune Analytics graph

```http
PATCH /graphs/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/neptune-graph/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:10 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'graphIdentifier' failed to satisfy constraint: Member must satisfy regular expression pattern: g-[a-z0-9]{10}",
  "reason": "CONSTRAINT_VIOLATION"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.
