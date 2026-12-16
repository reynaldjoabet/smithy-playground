# Amazon DynamoDB Streams

## Wire protocol

- **Protocol:** `awsJson1_0`
- **SDK id:** `DynamoDB Streams`
- **sigv4 signing name:** `dynamodb`
- **Endpoint prefix:** `streams.dynamodb`
- **ARN namespace:** `dynamodb`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `dynamodb`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListStreams`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:dynamodb" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.0' \
  -H 'X-Amz-Target: DynamoDBStreams_20120810.ListStreams' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a DynamoDB table with a stream, write and change an item, then read the changes from the stream: find the stream, its shard, an iterator, and the records. Finally delete the table. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. Amazon DynamoDB: CreateTable

`StreamSpecification` turns the stream on; `NEW_AND_OLD_IMAGES` records the item before and after each change.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.CreateTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095659Z
Content-Length: 279
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "docs-demo-orders",
  "BillingMode": "PAY_PER_REQUEST",
  "AttributeDefinitions": [
    {
      "AttributeName": "orderId",
      "AttributeType": "S"
    }
  ],
  "KeySchema": [
    {
      "AttributeName": "orderId",
      "KeyType": "HASH"
    }
  ],
  "StreamSpecification": {
    "StreamEnabled": true,
    "StreamViewType": "NEW_AND_OLD_IMAGES"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: WDCENKOE9HVDGGD1GN60UCXLD9WXSOYHX3662U6O78APP5U8M3O8
x-amz-crc32: 2258261949
content-length: 1096
date: Wed, 16 Dec 2026 09:56:59 GMT

{
  "TableDescription": {
    "AttributeDefinitions": [
      {
        "AttributeName": "orderId",
        "AttributeType": "S"
      }
    ],
    "TableName": "docs-demo-orders",
    "KeySchema": [
      {
        "AttributeName": "orderId",
        "KeyType": "HASH"
      }
    ],
    "TableStatus": "CREATING",
    "CreationDateTime": 1797415019.153,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders",
    "TableId": "00d2cb8b-935a-4668-8e97-057f89e770e1",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1797415019.153
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1797415019.153
    },
    "StreamSpecification": {
      "StreamEnabled": true,
      "StreamViewType": "NEW_AND_OLD_IMAGES"
    },
    "LatestStreamLabel": "2026-12-16T09:56:59.153",
    "LatestStreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-16T09:56:59.153",
    "DeletionProtectionEnabled": false,
    "WarmThroughput": {
      "ReadUnitsPerSecond": 12000,
      "WriteUnitsPerSecond": 4000,
      "Status": "ACTIVE"
    }
  }
}
```

### 2. Amazon DynamoDB: PutItem

An insert: the stream gets an `INSERT` record.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.PutItem
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "docs-demo-orders",
  "Item": {
    "orderId": {
      "S": "o-1"
    },
    "status": {
      "S": "NEW"
    }
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: EKZJJUTFWP6IM44U18UE8RZTFM5WMIXULYG0RRSN5KPRJJ5J5FLN
x-amz-crc32: 2745614147
content-length: 2
date: Wed, 16 Dec 2026 09:57:01 GMT

{}
```

### 3. Amazon DynamoDB: UpdateItem

A change: a `MODIFY` record with both images.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.UpdateItem
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 186
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "docs-demo-orders",
  "Key": {
    "orderId": {
      "S": "o-1"
    }
  },
  "UpdateExpression": "SET #s = :s",
  "ExpressionAttributeNames": {
    "#s": "status"
  },
  "ExpressionAttributeValues": {
    ":s": {
      "S": "PAID"
    }
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 38GFCNXJ3N9CE4HO3U9GYDP477WYMUVB5J3ESI43DCY23SWM3C0Q
x-amz-crc32: 2745614147
content-length: 2
date: Wed, 16 Dec 2026 09:57:01 GMT

{}
```

### 4. ListStreams

The table's stream ARN.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDBStreams_20120810.ListStreams
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "docs-demo-orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 194
date: Wed, 16 Dec 2026 09:57:01 GMT

{
  "Streams": [
    {
      "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-16T09:56:59.153",
      "TableName": "docs-demo-orders",
      "StreamLabel": "2026-12-16T09:56:59.153"
    }
  ]
}
```

### 5. DescribeStream

The shards; a new table has one.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDBStreams_20120810.DescribeStream
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-16T09:56:59.153"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 501
date: Wed, 16 Dec 2026 09:57:01 GMT

{
  "StreamDescription": {
    "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-16T09:56:59.153",
    "StreamLabel": "2026-12-16T09:56:59.153",
    "StreamStatus": "ENABLED",
    "StreamViewType": "NEW_AND_OLD_IMAGES",
    "CreationRequestDateTime": 1797415019.153,
    "TableName": "docs-demo-orders",
    "KeySchema": [
      {
        "AttributeName": "orderId",
        "KeyType": "HASH"
      }
    ],
    "Shards": [
      {
        "ShardId": "shardId-00000001797415019153-cfe551dd",
        "SequenceNumberRange": {
          "StartingSequenceNumber": "100000000001000000000"
        }
      }
    ]
  }
}
```

### 6. GetShardIterator

`TRIM_HORIZON` starts at the oldest record still kept (24 hours).

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDBStreams_20120810.GetShardIterator
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 194
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-16T09:56:59.153",
  "ShardId": "shardId-00000001797415019153-cfe551dd",
  "ShardIteratorType": "TRIM_HORIZON"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 1064
date: Wed, 16 Dec 2026 09:57:01 GMT

{
  "ShardIterator": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-16T09:56:59.153|1|AAAAAAAAAAHAArzpW305C0eW4g3Krsr5kq3GSbsJj5o328OwL9ERK6qUcFRL/OZt6OnMkiofZkcvtWmUZ3GIt5T/22w9ksgITmEyB9+0EPcXgYc7ig1bBIwixMwC9r4MecJzp9JLAi5tJ5e+Tq6atNcKKsdyMm/U07eRll/sg+zO5JFzHkynYnIQE1JUNVsuwYsdMQbSAR+uA78lPJk+/OWvcU2QBBWY5NMlAFKWgcito/O60t7SC+iu+pmdINYRnPmK62SHoJATSi09vxevKDE7tyD9eUCO3TXU+MAYi8Bf7st0rRnNq0r7L44PiFJyxm9144zzmH+qwN1EVdFzomFJqbecuKkmVVs84LAzdI4oYxmj1o1LNVnQfEe5mWlfQnNTtn+9aVzUuFlPRsAXFoiDWTap+KhmGrx2UZgvMUkerLcVRskkt6/aA9cFA0hCOGCYlm1ZxmVLECJQaXv8PbP8dxmLA5v/7u1ugrzzO4F8K9yin13LTe6Ip73huhac7MwlDrfg+1CQK9FPGlB5J7n7479mWHbckjoEz0mAtgRmi3I4mgW6rCLgtHXtM04iRUv6ycJiksoBlrKKFk2byemYjX+nRGfhaBfo8WW8wnCLMKcPbOhagFPysHD4FkHHDnJl4lx6zQ/eq2MTgaPLxrmLmzO6r0/MiQb/15ifNYw0RaKP/xgGtF3/4t722utMhYK3YvzsQjLcwSExxhfVHYvibScCtXpAHA80KAp5HZSGh4PsUerNIFnev8ojqo8Xq8AbhnKcrGfBEkP11THg4YURV+X+4Mro+Anhr/ZLOciMmRvNJ4gK+ohOs1lIwwdV1KC86M8W3pQz4Lv/tMaPyjWtCwsW4obc7/ZdcWwI3qAOenBC3gEiurz7JTbZS7cMGJnO8+C539leDMkOgVQXoKpefqDn08w4KL2BqBe90yRf6C5A+U1M"
}
```

### 7. GetRecords

The changes, in order, and the iterator for the next call.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDBStreams_20120810.GetRecords
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 1064
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ShardIterator": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-16T09:56:59.153|1|AAAAAAAAAAHAArzpW305C0eW4g3Krsr5kq3GSbsJj5o328OwL9ERK6qUcFRL/OZt6OnMkiofZkcvtWmUZ3GIt5T/22w9ksgITmEyB9+0EPcXgYc7ig1bBIwixMwC9r4MecJzp9JLAi5tJ5e+Tq6atNcKKsdyMm/U07eRll/sg+zO5JFzHkynYnIQE1JUNVsuwYsdMQbSAR+uA78lPJk+/OWvcU2QBBWY5NMlAFKWgcito/O60t7SC+iu+pmdINYRnPmK62SHoJATSi09vxevKDE7tyD9eUCO3TXU+MAYi8Bf7st0rRnNq0r7L44PiFJyxm9144zzmH+qwN1EVdFzomFJqbecuKkmVVs84LAzdI4oYxmj1o1LNVnQfEe5mWlfQnNTtn+9aVzUuFlPRsAXFoiDWTap+KhmGrx2UZgvMUkerLcVRskkt6/aA9cFA0hCOGCYlm1ZxmVLECJQaXv8PbP8dxmLA5v/7u1ugrzzO4F8K9yin13LTe6Ip73huhac7MwlDrfg+1CQK9FPGlB5J7n7479mWHbckjoEz0mAtgRmi3I4mgW6rCLgtHXtM04iRUv6ycJiksoBlrKKFk2byemYjX+nRGfhaBfo8WW8wnCLMKcPbOhagFPysHD4FkHHDnJl4lx6zQ/eq2MTgaPLxrmLmzO6r0/MiQb/15ifNYw0RaKP/xgGtF3/4t722utMhYK3YvzsQjLcwSExxhfVHYvibScCtXpAHA80KAp5HZSGh4PsUerNIFnev8ojqo8Xq8AbhnKcrGfBEkP11THg4YURV+X+4Mro+Anhr/ZLOciMmRvNJ4gK+ohOs1lIwwdV1KC86M8W3pQz4Lv/tMaPyjWtCwsW4obc7/ZdcWwI3qAOenBC3gEiurz7JTbZS7cMGJnO8+C539leDMkOgVQXoKpefqDn08w4KL2BqBe90yRf6C5A+U1M"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 1891
date: Wed, 16 Dec 2026 09:57:01 GMT

{
  "Records": [
    {
      "eventID": "a344f588deed826c817b885447196adc",
      "eventName": "INSERT",
      "eventVersion": "1.1",
      "eventSource": "aws:dynamodb",
      "awsRegion": "us-east-1",
      "dynamodb": {
        "ApproximateCreationDateTime": 1797415021,
        "Keys": {
          "orderId": {
            "S": "o-1"
          }
        },
        "NewImage": {
          "status": {
            "S": "NEW"
          },
          "orderId": {
            "S": "o-1"
          }
        },
        "SequenceNumber": "100000000001000000001",
        "SizeBytes": 29,
        "StreamViewType": "NEW_AND_OLD_IMAGES"
      }
    },
    {
      "eventID": "fb94da6c912960ad6cd777ff2a0e0f38",
      "eventName": "MODIFY",
      "eventVersion": "1.1",
      "eventSource": "aws:dynamodb",
      "awsRegion": "us-east-1",
      "dynamodb": {
        "ApproximateCreationDateTime": 1797415021,
        "Keys": {
          "orderId": {
            "S": "o-1"
          }
        },
        "NewImage": {
          "status": {
            "S": "PAID"
          },
          "orderId": {
            "S": "o-1"
          }
        },
        "OldImage": {
          "status": {
            "S": "NEW"
          },
          "orderId": {
            "S": "o-1"
          }
        },
        "SequenceNumber": "100000000001000000002",
        "SizeBytes": 49,
        "StreamViewType": "NEW_AND_OLD_IMAGES"
… (5 more lines)
```

### 8. Amazon DynamoDB: DeleteTable

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DeleteTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "docs-demo-orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: FH0IK9AK6S3VBRK77HDA2UT2IJYTJOR560212Z4GPRE1AH34SDQB
x-amz-crc32: 3007542250
content-length: 1096
date: Wed, 16 Dec 2026 09:57:01 GMT

{
  "TableDescription": {
    "AttributeDefinitions": [
      {
        "AttributeName": "orderId",
        "AttributeType": "S"
      }
    ],
    "TableName": "docs-demo-orders",
    "KeySchema": [
      {
        "AttributeName": "orderId",
        "KeyType": "HASH"
      }
    ],
    "TableStatus": "DELETING",
    "CreationDateTime": 1797415019.153,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders",
    "TableId": "00d2cb8b-935a-4668-8e97-057f89e770e1",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1797415019.153
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1797415019.153
    },
    "StreamSpecification": {
      "StreamEnabled": true,
      "StreamViewType": "NEW_AND_OLD_IMAGES"
    },
    "LatestStreamLabel": "2026-12-16T09:56:59.153",
    "LatestStreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-16T09:56:59.153",
    "DeletionProtectionEnabled": false,
    "WarmThroughput": {
      "ReadUnitsPerSecond": 12000,
      "WriteUnitsPerSecond": 4000,
      "Status": "ACTIVE"
    }
  }
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 4 operations, 1 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### DescribeStream

Returns information about a stream, including the current status of the stream, its Amazon Resource Name (ARN), the composition of its shards, and its corresponding DynamoDB table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDBStreams_20120810.DescribeStream
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 62
date: Wed, 16 Dec 2026 09:57:01 GMT

{
  "__type": "ValidationException",
  "message": "Invalid StreamArn"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-describestream) for a successful call.

### GetRecords

Retrieves the stream records from a given shard.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDBStreams_20120810.GetRecords
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ShardIterator": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 66
date: Wed, 16 Dec 2026 09:57:01 GMT

{
  "__type": "ValidationException",
  "message": "Invalid ShardIterator"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-getrecords) for a successful call.

### GetShardIterator

Returns a shard iterator.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDBStreams_20120810.GetShardIterator
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example",
  "ShardId": "examplexxxxxxxxxxxxxxxxxxxxx",
  "ShardIteratorType": "TRIM_HORIZON"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 62
date: Wed, 16 Dec 2026 09:57:01 GMT

{
  "__type": "ValidationException",
  "message": "Invalid StreamArn"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-getsharditerator) for a successful call.

### ListStreams

Returns an array of stream ARNs associated with the current account and endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDBStreams_20120810.ListStreams
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 194
date: Wed, 16 Dec 2026 09:57:01 GMT

{
  "Streams": [
    {
      "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-16T09:56:59.153",
      "TableName": "docs-demo-orders",
      "StreamLabel": "2026-12-16T09:56:59.153"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.
