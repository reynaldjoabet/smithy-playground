# Amazon S3 Tables

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `S3Tables`
- **sigv4 signing name:** `s3tables`
- **Endpoint prefix:** `None`
- **ARN namespace:** `s3tables`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `s3tables`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListTableBuckets`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:s3tables" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/buckets'
```

## End-to-end walkthrough

Create a table bucket, a namespace and an Apache Iceberg table with a schema, find where its metadata lives, then delete them. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateTableBucket

A bucket that holds only tables.

**Request**

```http
PUT /buckets HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "docs-demo-tables"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 73
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "arn": "arn:aws:s3tables:us-east-1:000000000000:bucket/docs-demo-tables"
}
```

### 2. CreateNamespace

Like a database: a group of tables.

**Request**

```http
PUT /namespaces/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Abucket%2Fdocs-demo-tables HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "namespace": [
    "sales"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 106
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "tableBucketARN": "arn:aws:s3tables:us-east-1:000000000000:bucket/docs-demo-tables",
  "namespace": [
    "sales"
  ]
}
```

### 3. CreateTable

**Request**

```http
PUT /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Abucket%2Fdocs-demo-tables/sales HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 217
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "orders",
  "format": "ICEBERG",
  "metadata": {
    "iceberg": {
      "schema": {
        "fields": [
          {
            "name": "order_id",
            "type": "string",
            "required": true
          },
          {
            "name": "amount",
            "type": "decimal(10,2)"
          },
          {
            "name": "ordered_at",
            "type": "timestamp"
          }
        ]
      }
    }
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 159
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "tableARN": "arn:aws:s3tables:us-east-1:000000000000:bucket/docs-demo-tables/table/6f4e1297-f374-48ac-8864-165d08b14bb9",
  "versionToken": "6fb6d03e49492946f17f"
}
```

### 4. GetTable

**Request**

```http
GET /get-table?tableBucketARN=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Abucket%2Fdocs-demo-tables&namespace=sales&name=orders HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 699
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "name": "orders",
  "type": "customer",
  "tableARN": "arn:aws:s3tables:us-east-1:000000000000:bucket/docs-demo-tables/table/6f4e1297-f374-48ac-8864-165d08b14bb9",
  "namespace": [
    "sales"
  ],
  "namespaceId": "8b4237ff-b73e-46b1-9762-38ed585f19fe",
  "versionToken": "6fb6d03e49492946f17f",
  "metadataLocation": "s3://6f4e1297-f374-48ac-8864-165d08b14bb9--table-s3/metadata/00000-ba698ccb-52e0-40e7-8920-8ed32a4ce2c3.metadata.json",
  "warehouseLocation": "s3://6f4e1297-f374-48ac-8864-165d08b14bb9--table-s3",
  "createdAt": "2026-12-31T20:14:58.799833Z",
  "createdBy": "000000000000",
  "modifiedAt": "2026-12-31T20:14:58.799833Z",
  "ownerAccountId": "000000000000",
  "format": "ICEBERG",
  "tableBucketId": "6aaf1b10-6218-439c-9599-2de9b19afeb7"
}
```

### 5. GetTableMetadataLocation

Query engines such as Athena or Spark read the table from here.

**Request**

```http
GET /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Abucket%2Fdocs-demo-tables/sales/orders/metadata-location HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 252
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "versionToken": "6fb6d03e49492946f17f",
  "metadataLocation": "s3://6f4e1297-f374-48ac-8864-165d08b14bb9--table-s3/metadata/00000-ba698ccb-52e0-40e7-8920-8ed32a4ce2c3.metadata.json",
  "warehouseLocation": "s3://6f4e1297-f374-48ac-8864-165d08b14bb9--table-s3"
}
```

### 6. ListTables

**Request**

```http
GET /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Abucket%2Fdocs-demo-tables HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 275
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "tables": [
    {
      "namespace": [
        "sales"
      ],
      "name": "orders",
      "type": "customer",
      "tableARN": "arn:aws:s3tables:us-east-1:000000000000:bucket/docs-demo-tables/table/6f4e1297-f374-48ac-8864-165d08b14bb9",
      "createdAt": "2026-12-31T20:14:58.799833Z",
      "modifiedAt": "2026-12-31T20:14:58.799833Z"
    }
  ]
}
```

### 7. DeleteTable

**Request**

```http
DELETE /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Abucket%2Fdocs-demo-tables/sales/orders HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
content-type: application/json
date: Thu, 31 Dec 2026 20:14:58 GMT
```

### 8. DeleteNamespace

**Request**

```http
DELETE /namespaces/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Abucket%2Fdocs-demo-tables/sales HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
content-type: application/json
date: Thu, 31 Dec 2026 20:14:58 GMT
```

### 9. DeleteTableBucket

**Request**

```http
DELETE /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Abucket%2Fdocs-demo-tables HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
content-type: application/json
date: Thu, 31 Dec 2026 20:14:58 GMT
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 64 operations, 5 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CompleteTableMigration

Completes the migration of a table.

```http
POST /complete-table-migration?tableARN=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 273
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'tableARN' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}/table/[a-zA-Z0-9-_]{1,255})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateNamespace

Creates a namespace.

```http
PUT /namespaces/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "namespace": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createnamespace) for a successful call.

### CreateTable

Creates a new table associated with the given namespace in a table bucket.

```http
PUT /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "format": "ICEBERG"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-createtable) for a successful call.

### CreateTableBucket

Creates a table bucket.

```http
PUT /buckets HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 64
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "arn": "arn:aws:s3tables:us-east-1:000000000000:bucket/example"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteNamespace

Deletes a namespace.

```http
DELETE /namespaces/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#8-deletenamespace) for a successful call.

### DeleteStorageLensConfiguration

Deletes an Amazon S3 Storage Lens for Tables configuration.

```http
DELETE /storagelens/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 99
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "NotFoundException",
  "message": "The specified Storage Lens configuration does not exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTable

Deletes a table.

```http
DELETE /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deletetable) for a successful call.

### DeleteTableBucket

Deletes a table bucket.

```http
DELETE /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#9-deletetablebucket) for a successful call.

### DeleteTableBucketEncryption

Deletes the encryption configuration for a table bucket.

```http
DELETE /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/encryption HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteTableBucketMetricsConfiguration

Deletes the metrics configuration for a table bucket.

```http
DELETE /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/metrics HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteTableBucketPolicy

Deletes a table bucket policy.

```http
DELETE /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteTableBucketReplication

Deletes the replication configuration for a table bucket.

```http
DELETE /table-bucket-replication?tableBucketARN=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteTablePolicy

Deletes a table policy.

```http
DELETE /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example/example/policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteTableReplication

Deletes the replication configuration for a specific table.

```http
DELETE /table-replication?tableArn=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample&versionToken=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 273
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'tableArn' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}/table/[a-zA-Z0-9-_]{1,255})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DisassociateTableReplication

Disassociates a replica table from replication, making it a standalone writable table.

```http
PUT /table-replication/disassociate?tableArn=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 273
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'tableArn' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}/table/[a-zA-Z0-9-_]{1,255})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetChannel

Gets the current state of a table's channel in Amazon S3 Tables.

```http
GET /tables/channel?tableArn=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 273
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'tableARN' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}/table/[a-zA-Z0-9-_]{1,255})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetNamespace

Gets details about a namespace.

```http
GET /namespaces/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetStorageLensConfiguration

Gets an Amazon S3 Storage Lens for Tables configuration.

```http
GET /storagelens/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 99
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "NotFoundException",
  "message": "The specified Storage Lens configuration does not exist."
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetTable

Gets details about a table.

```http
GET /get-table HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 156
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid input: Must provide either table arn alone OR all of (table bucket arn, namespace, table name) together"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-gettable) for a successful call.

### GetTableBucket

Gets details on a table bucket.

```http
GET /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTableBucketEncryption

Gets the encryption configuration for a table bucket.

```http
GET /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/encryption HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTableBucketLogging

Gets the server access logging configuration for a table bucket.

```http
GET /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/logging HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTableBucketMaintenanceConfiguration

Gets details about a maintenance configuration for a given table bucket.

```http
GET /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/maintenance HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTableBucketMetricsConfiguration

Gets the metrics configuration for a table bucket.

```http
GET /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/metrics HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTableBucketPolicy

Gets details about a table bucket policy.

```http
GET /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTableBucketReplication

Retrieves the replication configuration for a table bucket.This operation returns the IAM role, versionToken, and replication rules that define how tables in this bucket are replicated to other buckets.

```http
GET /table-bucket-replication?tableBucketARN=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTableBucketStorageClass

Retrieves the storage class configuration for a specific table.

```http
GET /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/storage-class HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTableEncryption

Gets the encryption configuration for a table.

```http
GET /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example/example/encryption HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTableMaintenanceConfiguration

Gets details about the maintenance configuration of a table.

```http
GET /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example/example/maintenance HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTableMaintenanceJobStatus

Gets the status of a maintenance job for a table.

```http
GET /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example/example/maintenance-job-status HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTableMetadataLocation

Gets the location of the table metadata.

```http
GET /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example/example/metadata-location HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-gettablemetadatalocation) for a successful call.

### GetTableMigration

Gets the details of a migration, including its state, the reason it failed, its statistics and the location of its reports.

```http
GET /get-table-migration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 115
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid input: Must provide either migrationId alone OR tableARN alone"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTablePolicy

Gets details about a table policy.

```http
GET /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example/example/policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTableRecordExpirationConfiguration

Retrieves the expiration configuration settings for records in a table, and the status of the configuration.

```http
GET /table-record-expiration?tableArn=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 273
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'tableArn' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}/table/[a-zA-Z0-9-_]{1,255})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetTableRecordExpirationJobStatus

Retrieves the status, metrics, and details of the latest record expiration job for a table.

```http
GET /table-record-expiration-job-status?tableArn=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 273
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'tableArn' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}/table/[a-zA-Z0-9-_]{1,255})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetTableReplication

Retrieves the replication configuration for a specific table.

```http
GET /table-replication?tableArn=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 273
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'tableArn' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}/table/[a-zA-Z0-9-_]{1,255})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetTableReplicationStatus

Retrieves the replication status for a table, including the status of replication to each destination.

```http
GET /replication-status?tableArn=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 273
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'tableArn' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}/table/[a-zA-Z0-9-_]{1,255})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetTableStorageClass

Retrieves the storage class configuration for a specific table.

```http
GET /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example/example/storage-class HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ListNamespaces

Lists the namespaces within a table bucket.

```http
GET /namespaces/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ListStorageLensConfigurations

Lists the Amazon S3 Storage Lens for Tables configurations in your account whose home Region is the Region that you send the request to.

```http
GET /storagelens HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 32
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "storageLensConfigurations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTableBuckets

Lists table buckets for your account.

```http
GET /buckets HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 247
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "tableBuckets": [
    {
      "arn": "arn:aws:s3tables:us-east-1:000000000000:bucket/example",
      "name": "example",
      "ownerAccountId": "000000000000",
      "createdAt": "2026-12-31T20:14:58.813644Z",
      "tableBucketId": "9e63b3c2-dfbe-441d-8b23-926df404971c",
      "type": "customer"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTableMigrations

Lists the migrations whose destination is in a table bucket, a namespace or a table.

```http
GET /list-table-migrations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 17
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "migrations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTables

List tables in the given table bucket.

```http
GET /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-listtables) for a successful call.

### ListTagsForResource

Lists all of the tags applied to a specified Amazon S3 Tables resource.

```http
GET /tag/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 84
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified resourceArn is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### PutRows

The PutRows operation writes rows to a channel of a table in Amazon S3 Tables, so that you can stream data into the table.

```http
POST /tables/rows?tableArn=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/octet-stream
x-amz-payload-format: JSON
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-payload-format, Signature=<signature>

example
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 273
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'tableARN' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}/table/[a-zA-Z0-9-_]{1,255})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutStorageLensConfiguration

Creates a new Amazon S3 Storage Lens for Tables configuration, or replaces an existing configuration that has the same ID.

```http
PUT /storagelens/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "storageLensConfiguration": {
    "id": "example",
    "advancedMetricsCategories": [
      "ActivityMetrics"
    ],
    "isEnabled": false
  }
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 70
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "arn": "arn:aws:s3tables:us-east-1:000000000000:storage-lens/example"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutTableBucketEncryption

Sets the encryption configuration for a table bucket.

```http
PUT /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/encryption HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "encryptionConfiguration": {
    "sseAlgorithm": "AES256"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### PutTableBucketLogging

Sets, updates, or removes the server access logging configuration for a table bucket.

```http
PUT /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/logging HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "tableBucketLoggingStatus": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### PutTableBucketMaintenanceConfiguration

Creates a new maintenance configuration or replaces an existing maintenance configuration for a table bucket.

```http
PUT /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/maintenance/icebergUnreferencedFileRemoval HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 12
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "value": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### PutTableBucketMetricsConfiguration

Sets the metrics configuration for a table bucket.

```http
PUT /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/metrics HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### PutTableBucketPolicy

Creates a new table bucket policy or replaces an existing table bucket policy for a table bucket.

```http
PUT /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/policy HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourcePolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### PutTableBucketReplication

Creates or updates the replication configuration for a table bucket.

```http
PUT /table-bucket-replication?tableBucketARN=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "configuration": {
    "role": "examplexxxxxxxxxxxxx",
    "rules": [
      {
        "destinations": [
          {
            "destinationTableBucketARN": "arn:aws:s3tables:us-east-1:000000000000:example/example"
          }
        ]
      }
    ]
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### PutTableBucketStorageClass

Sets or updates the storage class configuration for a table bucket.

```http
PUT /buckets/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/storage-class HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "storageClassConfiguration": {
    "storageClass": "STANDARD"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### PutTableMaintenanceConfiguration

Creates a new maintenance configuration or replaces an existing maintenance configuration for a table.

```http
PUT /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example/example/maintenance/icebergCompaction HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 12
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "value": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### PutTablePolicy

Creates a new table policy or replaces an existing table policy for a table.

```http
PUT /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example/example/policy HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourcePolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### PutTableRecordExpirationConfiguration

Creates or updates the expiration configuration settings for records in a table, including the status of the configuration.

```http
PUT /table-record-expiration?tableArn=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 12
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "value": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 273
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value at 'tableArn' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}/table/[a-zA-Z0-9-_]{1,255})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutTableReplication

Creates or updates the replication configuration for a specific table.

```http
PUT /table-replication?tableArn=arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "configuration": {
    "role": "examplexxxxxxxxxxxxx",
    "rules": [
      {
        "destinations": [
          {
            "destinationTableBucketARN": "arn:aws:s3tables:us-east-1:000000000000:example/example"
          }
        ]
      }
    ]
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 655
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value at 'tableArn' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}/table/[a-zA-Z0-9-_]{1,255}); Value at 'configuration.role' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:.+:iam::[0-9]{12}:role/.+; Value at 'configuration.rules.1.member.destinations.1.member.destinationTableBucketARN' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63})"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RenameTable

Renames a table or a namespace.

```http
PUT /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example/example/rename HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### StartTableMigration

Starts migrating an Amazon Web Services Glue Data Catalog table into a new table in a table bucket.

```http
POST /start-table-migration HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 367
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "roleARN": "arn:aws:s3tables:us-east-1:000000000000:example/example",
  "destinationTable": {
    "tableBucketARN": "arn:aws:s3tables:us-east-1:000000000000:example/example",
    "namespace": "example",
    "name": "example"
  },
  "sourceType": "glueTable",
  "source": {
    "glueTable": {
      "catalogId": "example",
      "databaseName": "example",
      "tableName": "example"
    }
  },
  "migrationOutput": {
    "bucket": "examplexxxxx"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 576
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value at 'roleARN' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[-a-z0-9]*:iam::[0-9]{12}:role/.+; Value at 'destinationTable.tableBucketARN' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}); Value at 'migrationOutput.bucket' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[-a-z0-9]*:s3[a-z]*:[-a-z0-9]*:([0-9]{12})?:.+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### SyncTableMigration

Migrates the changes in the source table since the previous start or sync, such as added and deleted source objects, into the destination table.

```http
POST /sync-table-migration HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 182
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "roleARN": "arn:aws:s3tables:us-east-1:000000000000:example/example",
  "tableARN": "arn:aws:s3tables:us-east-1:000000000000:example/example",
  "migrationOutput": {
    "bucket": "examplexxxxx"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 580
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value at 'roleARN' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[-a-z0-9]*:iam::[0-9]{12}:role/.+; Value at 'tableARN' failed to satisfy constraint: Member must satisfy regular expression pattern: (arn:aws[-a-z0-9]*:[a-z0-9]+:[-a-z0-9]*:[0-9]{12}:bucket/[a-z0-9_-]{3,63}/table/[a-zA-Z0-9-_]{1,255}); Value at 'migrationOutput.bucket' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[-a-z0-9]*:s3[a-z]*:[-a-z0-9]*:([0-9]{12})?:.+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TagResource

Applies one or more user-defined tags to an Amazon S3 Tables resource or updates existing tags.

```http
POST /tag/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 84
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified resourceArn is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UntagResource

Removes the specified user-defined tags from an Amazon S3 Tables resource.

```http
DELETE /tag/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample?tagKeys=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 84
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified resourceArn is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateTableMetadataLocation

Updates the metadata location for a table.

```http
PUT /tables/arn%3Aaws%3As3tables%3Aus-east-1%3A000000000000%3Aexample%2Fexample/example/example/metadata-location HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "versionToken": "example",
  "metadataLocation": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 89
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "The specified table bucket ARN is not valid."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateTableMigration

Requests a state change for a migration.

```http
POST /update-table-migration HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201458Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3tables/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "requestedState": "queued"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 115
date: Thu, 31 Dec 2026 20:14:58 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid input: Must provide either migrationId alone OR tableARN alone"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.
