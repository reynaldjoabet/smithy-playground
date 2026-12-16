# Amazon Keyspaces

## Wire protocol

- **Protocol:** `awsJson1_0`
- **SDK id:** `Keyspaces`
- **sigv4 signing name:** `cassandra`
- **Endpoint prefix:** `cassandra`
- **ARN namespace:** `cassandra`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `cassandra`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListKeyspaces`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:cassandra" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.0' \
  -H 'X-Amz-Target: KeyspacesService.ListKeyspaces' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a keyspace and a table with a partition key and a clustering column, add a column, then delete the table and the keyspace. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateKeyspace

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.CreateKeyspace
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095803Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "docs_demo",
  "tags": [
    {
      "key": "app",
      "value": "docs-demo"
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 79
date: Wed, 16 Dec 2026 09:58:03 GMT

{
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/docs_demo/"
}
```

### 2. CreateTable

Rows of one `user_id` live together, ordered newest first by `event_time`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.CreateTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095803Z
Content-Length: 345
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "docs_demo",
  "tableName": "events",
  "schemaDefinition": {
    "allColumns": [
      {
        "name": "user_id",
        "type": "text"
      },
      {
        "name": "event_time",
        "type": "timestamp"
      },
      {
        "name": "kind",
        "type": "text"
      }
    ],
    "partitionKeys": [
      {
        "name": "user_id"
      }
    ],
    "clusteringKeys": [
      {
        "name": "event_time",
        "orderBy": "DESC"
      }
    ]
  },
  "capacitySpecification": {
    "throughputMode": "PAY_PER_REQUEST"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 91
date: Wed, 16 Dec 2026 09:58:03 GMT

{
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/docs_demo/table/events"
}
```

### 3. GetTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.GetTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095803Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "docs_demo",
  "tableName": "events"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 853
date: Wed, 16 Dec 2026 09:58:03 GMT

{
  "keyspaceName": "docs_demo",
  "tableName": "events",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/docs_demo/table/events",
  "creationTimestamp": 1797415083.5041416,
  "status": "CREATING",
  "schemaDefinition": {
    "allColumns": [
      {
        "name": "user_id",
        "type": "text"
      },
      {
        "name": "event_time",
        "type": "timestamp"
      },
      {
        "name": "kind",
        "type": "text"
      }
    ],
    "partitionKeys": [
      {
        "name": "user_id"
      }
    ],
    "clusteringKeys": [
      {
        "name": "event_time",
        "orderBy": "DESC"
      }
    ],
    "staticColumns": []
  },
  "capacitySpecification": {
    "throughputMode": "PAY_PER_REQUEST",
    "lastUpdateToPayPerRequestTimestamp": 1797415083.5041416
  },
  "encryptionSpecification": {
    "type": "AWS_OWNED_KMS_KEY"
  },
  "pointInTimeRecovery": {
    "status": "DISABLED"
  },
  "defaultTimeToLive": 0,
  "comment": {
    "message": ""
  },
  "replicaSpecifications": [],
  "warmThroughputSpecification": {
    "readUnitsPerSecond": 12000,
    "writeUnitsPerSecond": 4000,
    "status": "AVAILABLE"
  }
}
```

### 4. UpdateTable

Columns can be added, never removed.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.UpdateTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "docs_demo",
  "tableName": "events",
  "addColumns": [
    {
      "name": "source",
      "type": "text"
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 91
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/docs_demo/table/events"
}
```

### 5. ListTables

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.ListTables
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "docs_demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 152
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "tables": [
    {
      "keyspaceName": "docs_demo",
      "tableName": "events",
      "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/docs_demo/table/events"
    }
  ]
}
```

### 6. DeleteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.DeleteTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "docs_demo",
  "tableName": "events"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 2
date: Wed, 16 Dec 2026 09:58:04 GMT

{}
```

### 7. DeleteKeyspace

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.DeleteKeyspace
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "docs_demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 2
date: Wed, 16 Dec 2026 09:58:04 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 19 operations, 5 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CreateKeyspace

The CreateKeyspace operation adds a new keyspace to your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.CreateKeyspace
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 77
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/example/"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateTable

The CreateTable operation adds a new table to the specified keyspace.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.CreateTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 157
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example",
  "tableName": "example",
  "schemaDefinition": {
    "allColumns": [
      {
        "name": "example",
        "type": "example"
      }
    ],
    "partitionKeys": [
      {
        "name": "example"
      }
    ]
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 165
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "UDT example does not exist",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/example/type/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#2-createtable) for a successful call.

### CreateType

The CreateType operation creates a new user-defined type in the specified keyspace.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.CreateType
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example",
  "typeName": "example",
  "fieldDefinitions": [
    {
      "name": "example",
      "type": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 165
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "UDT example does not exist",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/example/type/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteKeyspace

The DeleteKeyspace operation deletes a keyspace and all of its tables.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.DeleteKeyspace
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 125
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ConflictException",
  "message": "Keyspace 'example' is in status CREATING and cannot be deleted until it is ACTIVE."
}
```

`400` `ConflictException`. See [the walkthrough](#7-deletekeyspace) for a successful call.

### DeleteTable

The DeleteTable operation deletes a table and all of its data.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.DeleteTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example",
  "tableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 166
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "unconfigured table example",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/example/table/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-deletetable) for a successful call.

### DeleteType

The DeleteType operation deletes a user-defined type (UDT).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.DeleteType
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example",
  "typeName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 165
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "UDT example does not exist",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/example/type/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetKeyspace

Returns the name of the specified keyspace, the Amazon Resource Name (ARN), the replication strategy, the Amazon Web Services Regions of a multi-Region keyspace, and the status of newly added Regions after an UpdateKeyspace operation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.GetKeyspace
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 140
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "keyspaceName": "example",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/example/",
  "replicationStrategy": "SINGLE_REGION"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetTable

Returns information about the table, including the table's name and current status, the keyspace name, configuration settings, and metadata.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.GetTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example",
  "tableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 166
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "unconfigured table example",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/example/table/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-gettable) for a successful call.

### GetTableAutoScalingSettings

Returns auto scaling related settings of the specified table in JSON format.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.GetTableAutoScalingSettings
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example",
  "tableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 166
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "unconfigured table example",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/example/table/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetType

The GetType operation returns information about the type, for example the field definitions, the timestamp when the type was last modified, the level of nesting, the status, and details about if the type is used in other types and tables.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.GetType
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example",
  "typeName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 165
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "UDT example does not exist",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/example/type/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListKeyspaces

The ListKeyspaces operation returns a list of keyspaces.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.ListKeyspaces
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 927
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "keyspaces": [
    {
      "keyspaceName": "docs_demo",
      "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/docs_demo/",
      "replicationStrategy": "SINGLE_REGION"
    },
    {
      "keyspaceName": "example",
      "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/example/",
      "replicationStrategy": "SINGLE_REGION"
    },
    {
      "keyspaceName": "system",
      "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/system/",
      "replicationStrategy": "SINGLE_REGION"
    },
    {
      "keyspaceName": "system_multiregion_info",
      "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/system_multiregion_info/",
… (14 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTables

The ListTables operation returns a list of tables for a specified keyspace.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.ListTables
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 13
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "tables": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Returns a list of all tags associated with the specified Amazon Keyspaces resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 206
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource 'arn:aws:cassandra:us-east-1:000000000000:example/example' was not found.",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:example/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListTypes

The ListTypes operation returns a list of types for a specified keyspace.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.ListTypes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 12
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "types": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### RestoreTable

Restores the table to the specified point in time within the earliest_restorable_timestamp and the current time.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.RestoreTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "sourceKeyspaceName": "example",
  "sourceTableName": "example",
  "targetKeyspaceName": "example",
  "targetTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 166
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "unconfigured table example",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:/keyspace/example/table/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagResource

Associates a set of tags with a Amazon Keyspaces resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:example/example",
  "tags": [
    {
      "key": "example",
      "value": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 206
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource 'arn:aws:cassandra:us-east-1:000000000000:example/example' was not found.",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:example/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagResource

Removes the association of tags from a Amazon Keyspaces resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:example/example",
  "tags": [
    {
      "key": "example",
      "value": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 206
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource 'arn:aws:cassandra:us-east-1:000000000000:example/example' was not found.",
  "resourceArn": "arn:aws:cassandra:us-east-1:000000000000:example/example"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateKeyspace

Adds a new Amazon Web Services Region to the keyspace.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.UpdateKeyspace
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example",
  "replicationSpecification": {
    "replicationStrategy": "SINGLE_REGION"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 201
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ValidationException",
  "message": "UpdateKeyspace adds an Amazon Web Services Region to a keyspace, so replicationSpecification.replicationStrategy must be 'MULTI_REGION', not 'SINGLE_REGION'"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateTable

Adds new columns to the table or updates one of the table's settings, for example capacity mode, auto scaling, encryption, point-in-time recovery, or ttl settings.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: KeyspacesService.UpdateTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cassandra/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "keyspaceName": "example",
  "tableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 318
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ValidationException",
  "message": "UpdateTable requires one table setting to update: addColumns, capacitySpecification, autoScalingSpecification, replicaSpecifications, warmThroughputSpecification, encryptionSpecification, pointInTimeRecovery, ttl, defaultTimeToLive, clientSideTimestamps or cdcSpecification"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-updatetable) for a successful call.
