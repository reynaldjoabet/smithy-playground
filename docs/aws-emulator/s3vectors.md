# Amazon S3 Vectors

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `S3Vectors`
- **sigv4 signing name:** `s3vectors`
- **Endpoint prefix:** `s3vectors`
- **ARN namespace:** `s3vectors`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `s3vectors`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListVectorBuckets`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:s3vectors" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  --data-binary '{}' \
  'https://127.0.0.1:9297/ListVectorBuckets'
```

## End-to-end walkthrough

Create a vector bucket and a three-dimensional index, store embeddings with metadata, find the nearest ones to a query vector, then delete them. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateVectorBucket

**Request**

```http
POST /CreateVectorBucket HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "vectorBucketName": "docs-demo-vectors"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 87
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "vectorBucketArn": "arn:aws:s3vectors:us-east-1:000000000000:bucket/docs-demo-vectors"
}
```

### 2. CreateIndex

Real embeddings have hundreds of dimensions; three keep the page short.

**Request**

```http
POST /CreateIndex HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "vectorBucketName": "docs-demo-vectors",
  "indexName": "articles",
  "dataType": "float32",
  "dimension": 3,
  "distanceMetric": "cosine"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 95
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "indexArn": "arn:aws:s3vectors:us-east-1:000000000000:bucket/docs-demo-vectors/index/articles"
}
```

### 3. PutVectors

Each vector has a key, its numbers and metadata to filter on.

**Request**

```http
POST /PutVectors HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 327
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "vectorBucketName": "docs-demo-vectors",
  "indexName": "articles",
  "vectors": [
    {
      "key": "sqs-intro",
      "data": {
        "float32": [
          0.9,
          0.1,
          0.0
        ]
      },
      "metadata": {
        "topic": "queues"
      }
    },
    {
      "key": "sns-intro",
      "data": {
        "float32": [
          0.7,
          0.3,
          0.1
        ]
      },
      "metadata": {
        "topic": "messaging"
      }
    },
    {
      "key": "s3-intro",
      "data": {
        "float32": [
          0.0,
          0.2,
          0.9
        ]
      },
      "metadata": {
        "topic": "storage"
      }
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 2
date: Wed, 16 Dec 2026 09:58:31 GMT

{}
```

### 4. QueryVectors

The two vectors closest to the query, with their distances.

**Request**

```http
POST /QueryVectors HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 156
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "vectorBucketName": "docs-demo-vectors",
  "indexName": "articles",
  "topK": 2,
  "queryVector": {
    "float32": [
      0.8,
      0.2,
      0.0
    ]
  },
  "returnDistance": true,
  "returnMetadata": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 206
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "vectors": [
    {
      "distance": 0.009007692337036133,
      "key": "sqs-intro",
      "metadata": {
        "topic": "queues"
      }
    },
    {
      "distance": 0.021161139011383057,
      "key": "sns-intro",
      "metadata": {
        "topic": "messaging"
      }
    }
  ],
  "distanceMetric": "cosine"
}
```

### 5. GetVectors

**Request**

```http
POST /GetVectors HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "vectorBucketName": "docs-demo-vectors",
  "indexName": "articles",
  "keys": [
    "s3-intro"
  ],
  "returnData": true,
  "returnMetadata": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 127
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "vectors": [
    {
      "key": "s3-intro",
      "data": {
        "float32": [
          0.0,
          0.20000000298023224,
          0.8999999761581421
        ]
      },
      "metadata": {
        "topic": "storage"
      }
    }
  ]
}
```

### 6. DeleteVectors

**Request**

```http
POST /DeleteVectors HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "vectorBucketName": "docs-demo-vectors",
  "indexName": "articles",
  "keys": [
    "sqs-intro",
    "sns-intro",
    "s3-intro"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 2
date: Wed, 16 Dec 2026 09:58:31 GMT

{}
```

### 7. DeleteIndex

**Request**

```http
POST /DeleteIndex HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "vectorBucketName": "docs-demo-vectors",
  "indexName": "articles"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 2
date: Wed, 16 Dec 2026 09:58:31 GMT

{}
```

### 8. DeleteVectorBucket

**Request**

```http
POST /DeleteVectorBucket HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "vectorBucketName": "docs-demo-vectors"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 2
date: Wed, 16 Dec 2026 09:58:31 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 22 operations, 2 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CreateIndex

Creates a vector index within a vector bucket.

```http
POST /CreateIndex HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "indexName": "example",
  "dataType": "float32",
  "dimension": 1,
  "distanceMetric": "euclidean"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 113
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either vectorBucketName or vectorBucketArn but not both"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createindex) for a successful call.

### CreateVectorBucket

Creates a vector bucket in the Amazon Web Services Region that you want your bucket to be in.

```http
POST /CreateVectorBucket HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "vectorBucketName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 77
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "vectorBucketArn": "arn:aws:s3vectors:us-east-1:000000000000:bucket/example"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteIndex

Deletes a vector index.

```http
POST /DeleteIndex HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 112
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either indexArn or both vectorBucketName and indexName"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deleteindex) for a successful call.

### DeleteVectorBucket

Deletes a vector bucket.

```http
POST /DeleteVectorBucket HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 113
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either vectorBucketName or vectorBucketArn but not both"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#8-deletevectorbucket) for a successful call.

### DeleteVectorBucketPolicy

Deletes a vector bucket policy.

```http
POST /DeleteVectorBucketPolicy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 113
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either vectorBucketName or vectorBucketArn but not both"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteVectors

Deletes one or more vectors in a vector index.

```http
POST /DeleteVectors HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "keys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 112
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either indexArn or both vectorBucketName and indexName"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-deletevectors) for a successful call.

### GetIndex

Returns vector index attributes.

```http
POST /GetIndex HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 112
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either indexArn or both vectorBucketName and indexName"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetVectorBucket

Returns vector bucket attributes.

```http
POST /GetVectorBucket HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 113
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either vectorBucketName or vectorBucketArn but not both"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetVectorBucketPolicy

Gets details about a vector bucket policy.

```http
POST /GetVectorBucketPolicy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 113
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either vectorBucketName or vectorBucketArn but not both"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetVectors

Returns vector attributes.

```http
POST /GetVectors HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "keys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 112
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either indexArn or both vectorBucketName and indexName"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-getvectors) for a successful call.

### ListIndexes

Returns a list of all the vector indexes within the specified vector bucket.

```http
POST /ListIndexes HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 113
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either vectorBucketName or vectorBucketArn but not both"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListTagsForResource

Lists all of the tags applied to a specified Amazon S3 Vectors resource.

```http
GET /tags/arn%3Aaws%3As3vectors%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 291
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "`resourceArn` is not a vector bucket ARN: arn:aws:s3vectors:us-east-1:000000000000:example/example",
  "fieldList": [
    {
      "path": "resourceArn",
      "message": "`resourceArn` is not a vector bucket ARN: arn:aws:s3vectors:us-east-1:000000000000:example/example"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListVectorBuckets

Returns a list of all the vector buckets that are owned by the authenticated sender of the request.

```http
POST /ListVectorBuckets HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 162
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "vectorBuckets": [
    {
      "vectorBucketName": "example",
      "vectorBucketArn": "arn:aws:s3vectors:us-east-1:000000000000:bucket/example",
      "creationTime": 1797415111.6400838
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListVectors

List vectors in the specified vector index.

```http
POST /ListVectors HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 112
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either indexArn or both vectorBucketName and indexName"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutVectorBucketDefaultIndexMode

Updates the default index mode for a vector bucket.

```http
POST /PutVectorBucketDefaultIndexMode HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "defaultIndexMode": "CLASSIC"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 113
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either vectorBucketName or vectorBucketArn but not both"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutVectorBucketPolicy

Creates a bucket policy for a vector bucket.

```http
POST /PutVectorBucketPolicy HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 113
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either vectorBucketName or vectorBucketArn but not both"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutVectors

Adds one or more vectors to a vector index.

```http
POST /PutVectors HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "vectors": [
    {
      "key": "example",
      "data": {
        "float32": [
          1
        ]
      }
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 112
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either indexArn or both vectorBucketName and indexName"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-putvectors) for a successful call.

### QueryVectors

Returns matching vector keys from a vector index ranked by vector similarity, full-text relevance, or both.

```http
POST /QueryVectors HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 10
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "topK": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 112
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either indexArn or both vectorBucketName and indexName"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-queryvectors) for a successful call.

### TagResource

Applies one or more user-defined tags to an Amazon S3 Vectors resource or updates existing tags.

```http
POST /tags/arn%3Aaws%3As3vectors%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 291
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "`resourceArn` is not a vector bucket ARN: arn:aws:s3vectors:us-east-1:000000000000:example/example",
  "fieldList": [
    {
      "path": "resourceArn",
      "message": "`resourceArn` is not a vector bucket ARN: arn:aws:s3vectors:us-east-1:000000000000:example/example"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UntagResource

Removes the specified user-defined tags from an Amazon S3 Vectors resource.

```http
DELETE /tags/arn%3Aaws%3As3vectors%3Aus-east-1%3A000000000000%3Aexample%2Fexample?tagKeys=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 291
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "`resourceArn` is not a vector bucket ARN: arn:aws:s3vectors:us-east-1:000000000000:example/example",
  "fieldList": [
    {
      "path": "resourceArn",
      "message": "`resourceArn` is not a vector bucket ARN: arn:aws:s3vectors:us-east-1:000000000000:example/example"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateIndexMode

Updates the mode for an existing vector index.

```http
POST /UpdateIndexMode HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "indexMode": "CLASSIC"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 112
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either indexArn or both vectorBucketName and indexName"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateMetadataConfiguration

Adds or deletes text search configurations on a vector index.

```http
POST /UpdateMetadataConfiguration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3vectors/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 112
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "__type": "ValidationException",
  "message": "Must specify either indexArn or both vectorBucketName and indexName"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.
