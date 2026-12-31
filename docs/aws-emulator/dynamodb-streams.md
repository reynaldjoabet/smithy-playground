# Amazon DynamoDB Streams

## Wire protocol

- **Protocol:** `awsJson1_0`
- **SDK id:** `DynamoDB Streams`
- **sigv4 signing name:** `dynamodb`
- **Endpoint prefix:** `streams.dynamodb`
- **ARN namespace:** `dynamodb`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `dynamodb`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261231T201410Z
Content-Length: 279
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: VDUWPEAA44KNOFBG6R8J1DUH7RNZGTCF7YHCR1DKX7YBYPURJNLF
x-amz-crc32: 3769403543
content-length: 1096
date: Thu, 31 Dec 2026 20:14:10 GMT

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
    "CreationDateTime": 1798748050.954,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders",
    "TableId": "b0a09e35-daad-4636-8cc8-11c639a02770",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1798748050.954
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1798748050.954
    },
    "StreamSpecification": {
      "StreamEnabled": true,
      "StreamViewType": "NEW_AND_OLD_IMAGES"
    },
    "LatestStreamLabel": "2026-12-31T20:14:10.954",
    "LatestStreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-31T20:14:10.954",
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
X-Amz-Date: 20261231T201413Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: IV4WW0H073H7S4BOWD8ALQS61FN9LJ8UDPBPAIFOZTUB060G9LG0
x-amz-crc32: 2745614147
content-length: 2
date: Thu, 31 Dec 2026 20:14:13 GMT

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
X-Amz-Date: 20261231T201413Z
Content-Length: 186
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: Q3KVV59KVL9D5TOEXDADSWDPRHB1N2BIIY2SVTSIBBU2F1N21WDX
x-amz-crc32: 2745614147
content-length: 2
date: Thu, 31 Dec 2026 20:14:13 GMT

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
X-Amz-Date: 20261231T201413Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "docs-demo-orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 194
date: Thu, 31 Dec 2026 20:14:13 GMT

{
  "Streams": [
    {
      "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-31T20:14:10.954",
      "TableName": "docs-demo-orders",
      "StreamLabel": "2026-12-31T20:14:10.954"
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
X-Amz-Date: 20261231T201413Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-31T20:14:10.954"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 501
date: Thu, 31 Dec 2026 20:14:13 GMT

{
  "StreamDescription": {
    "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-31T20:14:10.954",
    "StreamLabel": "2026-12-31T20:14:10.954",
    "StreamStatus": "ENABLED",
    "StreamViewType": "NEW_AND_OLD_IMAGES",
    "CreationRequestDateTime": 1798748050.954,
    "TableName": "docs-demo-orders",
    "KeySchema": [
      {
        "AttributeName": "orderId",
        "KeyType": "HASH"
      }
    ],
    "Shards": [
      {
        "ShardId": "shardId-00000001798748050954-472f6258",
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
X-Amz-Date: 20261231T201413Z
Content-Length: 194
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-31T20:14:10.954",
  "ShardId": "shardId-00000001798748050954-472f6258",
  "ShardIteratorType": "TRIM_HORIZON"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 1064
date: Thu, 31 Dec 2026 20:14:13 GMT

{
  "ShardIterator": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-31T20:14:10.954|1|AAAAAAAAAAHAAry54z8zILVvpP/YN51uxGGAO4xnrohooEJHyofNydvDSV3EWPfEcbcw4o31u/4gUJa6CzyQ9FTo8YcRqVM/XWN/kpFewdn4cJwkWRtDWdPpst2NT6D+xlfANvCzoiqzw0mynBgpn9U8IAMQVldJkvxAnnevk5hkP2W/Tb2ye46I0S267p1thNEsSHK67MEv3APsknwJ5dABJPIv35N+UamHXIeTKnrOM0swAPT8kOy/uYavL4/p3cy0+4ndZcMJ9J5j8v9A5bL9gUzWCsnqN0ENPKPiUT/DgTY2zQJgxhn8P+uMCD3ODm/z+ob/i/Vetvmif+lDo3zZ8zlQhIDHzJ4jM/8ZmMxKTjIvLRlVzkraYHIIcP026y/h0Qww/WjrI1ElVfET+NWtOQ8SqN80Shu3BilObFzdi8KEYyz5eKddxEEheMVYS1hsGviutoZEi+sV5gudKMmyox8XDH9/iOAjRtZZIQ+i6ZkAViSpRNBSiOQ37KGkIzu/roatDOuaZ4YhAkb7asAur5afIPGAZsepnY8QC7siClMowbDJJuxVcHF7ixe/hyXe+HLUc+avUQ/DKCVk08mEPcaSYHl4Bcm9EEC7wkb98SH0efsAR2gkRHTQ8U2n0mR9Q7nuxkaYC5MWDiNtKJSWlATZ8MGZas+rx7MNmicehebLTyNdZBVCt5l2nydEUdHG/diQKi0dzniWy8aIN2PxlMc1tsHfMaHZpwBbnGedhuyGBFqLO9raoFCgH9WtFEnD3Ry5nT2+egcHNlgxpBwv2K1J0Du59bnG/PVsX3tr16g9067r3+YRV2YRj/PIRioLqjWc0QYz4nlP/nlhRRUf9l5zIrT0cn+PUqXxFEry8MLDKxJhOq+knEbyisxQRaQEW7rJN9kH9l53hC904gFQ9p8WcqN7QWsg3yCac/AjOH4UTbSe"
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
X-Amz-Date: 20261231T201413Z
Content-Length: 1064
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ShardIterator": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-31T20:14:10.954|1|AAAAAAAAAAHAAry54z8zILVvpP/YN51uxGGAO4xnrohooEJHyofNydvDSV3EWPfEcbcw4o31u/4gUJa6CzyQ9FTo8YcRqVM/XWN/kpFewdn4cJwkWRtDWdPpst2NT6D+xlfANvCzoiqzw0mynBgpn9U8IAMQVldJkvxAnnevk5hkP2W/Tb2ye46I0S267p1thNEsSHK67MEv3APsknwJ5dABJPIv35N+UamHXIeTKnrOM0swAPT8kOy/uYavL4/p3cy0+4ndZcMJ9J5j8v9A5bL9gUzWCsnqN0ENPKPiUT/DgTY2zQJgxhn8P+uMCD3ODm/z+ob/i/Vetvmif+lDo3zZ8zlQhIDHzJ4jM/8ZmMxKTjIvLRlVzkraYHIIcP026y/h0Qww/WjrI1ElVfET+NWtOQ8SqN80Shu3BilObFzdi8KEYyz5eKddxEEheMVYS1hsGviutoZEi+sV5gudKMmyox8XDH9/iOAjRtZZIQ+i6ZkAViSpRNBSiOQ37KGkIzu/roatDOuaZ4YhAkb7asAur5afIPGAZsepnY8QC7siClMowbDJJuxVcHF7ixe/hyXe+HLUc+avUQ/DKCVk08mEPcaSYHl4Bcm9EEC7wkb98SH0efsAR2gkRHTQ8U2n0mR9Q7nuxkaYC5MWDiNtKJSWlATZ8MGZas+rx7MNmicehebLTyNdZBVCt5l2nydEUdHG/diQKi0dzniWy8aIN2PxlMc1tsHfMaHZpwBbnGedhuyGBFqLO9raoFCgH9WtFEnD3Ry5nT2+egcHNlgxpBwv2K1J0Du59bnG/PVsX3tr16g9067r3+YRV2YRj/PIRioLqjWc0QYz4nlP/nlhRRUf9l5zIrT0cn+PUqXxFEry8MLDKxJhOq+knEbyisxQRaQEW7rJN9kH9l53hC904gFQ9p8WcqN7QWsg3yCac/AjOH4UTbSe"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 1891
date: Thu, 31 Dec 2026 20:14:13 GMT

{
  "Records": [
    {
      "eventID": "fbf673e8c24fac9b54f798f494eea988",
      "eventName": "INSERT",
      "eventVersion": "1.1",
      "eventSource": "aws:dynamodb",
      "awsRegion": "us-east-1",
      "dynamodb": {
        "ApproximateCreationDateTime": 1798748053,
        "Keys": {
          "orderId": {
            "S": "o-1"
          }
        },
        "NewImage": {
          "orderId": {
            "S": "o-1"
          },
          "status": {
            "S": "NEW"
          }
        },
        "SequenceNumber": "100000000001000000001",
        "SizeBytes": 29,
        "StreamViewType": "NEW_AND_OLD_IMAGES"
      }
    },
    {
      "eventID": "eea85d6be4f9bfdd0edb3a9baa899ddf",
      "eventName": "MODIFY",
      "eventVersion": "1.1",
      "eventSource": "aws:dynamodb",
      "awsRegion": "us-east-1",
      "dynamodb": {
        "ApproximateCreationDateTime": 1798748053,
        "Keys": {
          "orderId": {
            "S": "o-1"
          }
        },
        "NewImage": {
          "orderId": {
            "S": "o-1"
          },
          "status": {
            "S": "PAID"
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
X-Amz-Date: 20261231T201413Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "docs-demo-orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1MOPBQAS6FDS1OLZYEXJJ4RECLKQG9U5N530RPT1SCR4NAJPMJLO
x-amz-crc32: 3581258944
content-length: 1096
date: Thu, 31 Dec 2026 20:14:13 GMT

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
    "CreationDateTime": 1798748050.954,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders",
    "TableId": "b0a09e35-daad-4636-8cc8-11c639a02770",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1798748050.954
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1798748050.954
    },
    "StreamSpecification": {
      "StreamEnabled": true,
      "StreamViewType": "NEW_AND_OLD_IMAGES"
    },
    "LatestStreamLabel": "2026-12-31T20:14:10.954",
    "LatestStreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-31T20:14:10.954",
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
X-Amz-Date: 20261231T201413Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 62
date: Thu, 31 Dec 2026 20:14:13 GMT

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
X-Amz-Date: 20261231T201413Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ShardIterator": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 66
date: Thu, 31 Dec 2026 20:14:13 GMT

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
X-Amz-Date: 20261231T201413Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
date: Thu, 31 Dec 2026 20:14:13 GMT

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
X-Amz-Date: 20261231T201413Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 194
date: Thu, 31 Dec 2026 20:14:13 GMT

{
  "Streams": [
    {
      "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-31T20:14:10.954",
      "TableName": "docs-demo-orders",
      "StreamLabel": "2026-12-31T20:14:10.954"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.
