# Amazon DynamoDB Streams

## Wire protocol

- **Protocol:** `awsJson1_0`
- **SDK id:** `DynamoDB Streams`
- **sigv4 signing name:** `dynamodb`
- **Endpoint prefix:** `streams.dynamodb`
- **ARN namespace:** `dynamodb`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `dynamodb`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261203T170209Z
Content-Length: 279
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: STLE46HPUHYO6F0PH5U110WILI0DA7OBNOBZ3N7L5PD7TM85MUKO
x-amz-crc32: 185616668
content-length: 1096
date: Thu, 03 Dec 2026 17:02:09 GMT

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
    "CreationDateTime": 1796317329.041,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders",
    "TableId": "a71f3304-a40b-45ec-9d43-274317270900",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1796317329.041
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1796317329.041
    },
    "StreamSpecification": {
      "StreamEnabled": true,
      "StreamViewType": "NEW_AND_OLD_IMAGES"
    },
    "LatestStreamLabel": "2026-12-03T17:02:09.041",
    "LatestStreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-03T17:02:09.041",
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
X-Amz-Date: 20261203T170212Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: TYHOZOCLS964U1UZKPCKL2NDRC7US0PCD2OWVB03L3YEXGLOXW63
x-amz-crc32: 2745614147
content-length: 2
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Content-Length: 186
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: FKQQ5B62EF9KDO4I6GV19FGBRZPO1U9ZRFYX5OR66U5OJ7H84KJ4
x-amz-crc32: 2745614147
content-length: 2
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "docs-demo-orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 194
date: Thu, 03 Dec 2026 17:02:12 GMT

{
  "Streams": [
    {
      "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-03T17:02:09.041",
      "TableName": "docs-demo-orders",
      "StreamLabel": "2026-12-03T17:02:09.041"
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
X-Amz-Date: 20261203T170212Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-03T17:02:09.041"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 501
date: Thu, 03 Dec 2026 17:02:12 GMT

{
  "StreamDescription": {
    "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-03T17:02:09.041",
    "StreamLabel": "2026-12-03T17:02:09.041",
    "StreamStatus": "ENABLED",
    "StreamViewType": "NEW_AND_OLD_IMAGES",
    "CreationRequestDateTime": 1796317329.041,
    "TableName": "docs-demo-orders",
    "KeySchema": [
      {
        "AttributeName": "orderId",
        "KeyType": "HASH"
      }
    ],
    "Shards": [
      {
        "ShardId": "shardId-00000001796317329041-59e0114b",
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
X-Amz-Date: 20261203T170212Z
Content-Length: 194
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-03T17:02:09.041",
  "ShardId": "shardId-00000001796317329041-59e0114b",
  "ShardIteratorType": "TRIM_HORIZON"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 1064
date: Thu, 03 Dec 2026 17:02:12 GMT

{
  "ShardIterator": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-03T17:02:09.041|1|AAAAAAAAAAHAAryaMnSH/P6raxWOf9rCkOuwU0HvZUwXiYMac1s0jeAb5DKbXH5wN2WbHVvzdqykCTrIPhL4CGEK0V7EIld57lCOOs2QV0HPDpFvsHC6/EzIyqlP+yFKHI5c800+SjAOeK9BL8U+zJsO8X0neLKqmzyERZdMKc54JPG85+tlfzXq96EEdw2ZaAwodJHtCb7fd/2Sq01vGSoi9XON3mue1sp+ZYWHmPvUrVS5dIGCR8ygooN973e5q2VxoM+dxvQ+sSxRadkr7EdQDyk40l3hwQeySEltRkDugsj9Brnz2Z7zyMXjcRPU37Wt/L2h+Jb2iIwzLtcD0CBaYuoOB85oxsshg8CheAFMGFFmCdKuFcNWissd+tHwkU5MHHN/TVpnpIYDnJX+NuaeeDuda1ptaO5fLLTzPS0H+9CnSsx0wPWhlB8fF/PEP+hGm1oEeTtoX0T74eCWOU9yW9z8chb/+FgU+lgFofBevH5RnCfx7dgW6yOvrcsG1w7n9oIgOHh0U59STqRtfJxkMgiaqr3uvC1qXizBwy5MSmhTBlogV+sZWFSLrwwj4tHwHKdO10Ba552KWp0r3LADPf1a1QXgGHAzKQQNYbA1Cy3X5HwH/SPjtdU5xq8j8wzaeEKncfwsQf0G1MZnCchaKlR+ava56Q0xc4WrbTXNuEnnoK19AEE2pCfTdnIXPIOiDkZnVgP4g9o+EEaLOQyEyBHdTSMLJORGMGih6ikZ1pfDiC5ESyiEemvNU2/4gWsEOHWtvaKHO3Hya0WqdQm9ws4FXyvai7YX4mripcME4M84ZUC9k/FBkh29Ru3qSHDZKtYDu18au8xXMvK8M0nkRDD0hhezOo41OaAmjJ6M+7U+i3AlWh+Fg7E0BTRtqgnGo4g38kZndV1BQBiQOPgY2VeTdgXS4DNBQkiQGz2IdEyeG++o"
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
X-Amz-Date: 20261203T170212Z
Content-Length: 1064
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ShardIterator": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-03T17:02:09.041|1|AAAAAAAAAAHAAryaMnSH/P6raxWOf9rCkOuwU0HvZUwXiYMac1s0jeAb5DKbXH5wN2WbHVvzdqykCTrIPhL4CGEK0V7EIld57lCOOs2QV0HPDpFvsHC6/EzIyqlP+yFKHI5c800+SjAOeK9BL8U+zJsO8X0neLKqmzyERZdMKc54JPG85+tlfzXq96EEdw2ZaAwodJHtCb7fd/2Sq01vGSoi9XON3mue1sp+ZYWHmPvUrVS5dIGCR8ygooN973e5q2VxoM+dxvQ+sSxRadkr7EdQDyk40l3hwQeySEltRkDugsj9Brnz2Z7zyMXjcRPU37Wt/L2h+Jb2iIwzLtcD0CBaYuoOB85oxsshg8CheAFMGFFmCdKuFcNWissd+tHwkU5MHHN/TVpnpIYDnJX+NuaeeDuda1ptaO5fLLTzPS0H+9CnSsx0wPWhlB8fF/PEP+hGm1oEeTtoX0T74eCWOU9yW9z8chb/+FgU+lgFofBevH5RnCfx7dgW6yOvrcsG1w7n9oIgOHh0U59STqRtfJxkMgiaqr3uvC1qXizBwy5MSmhTBlogV+sZWFSLrwwj4tHwHKdO10Ba552KWp0r3LADPf1a1QXgGHAzKQQNYbA1Cy3X5HwH/SPjtdU5xq8j8wzaeEKncfwsQf0G1MZnCchaKlR+ava56Q0xc4WrbTXNuEnnoK19AEE2pCfTdnIXPIOiDkZnVgP4g9o+EEaLOQyEyBHdTSMLJORGMGih6ikZ1pfDiC5ESyiEemvNU2/4gWsEOHWtvaKHO3Hya0WqdQm9ws4FXyvai7YX4mripcME4M84ZUC9k/FBkh29Ru3qSHDZKtYDu18au8xXMvK8M0nkRDD0hhezOo41OaAmjJ6M+7U+i3AlWh+Fg7E0BTRtqgnGo4g38kZndV1BQBiQOPgY2VeTdgXS4DNBQkiQGz2IdEyeG++o"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 1891
date: Thu, 03 Dec 2026 17:02:12 GMT

{
  "Records": [
    {
      "eventID": "d50fa8c570c11f15058587c3a26dc8d5",
      "eventName": "INSERT",
      "eventVersion": "1.1",
      "eventSource": "aws:dynamodb",
      "awsRegion": "us-east-1",
      "dynamodb": {
        "ApproximateCreationDateTime": 1796317332,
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
      "eventID": "a985ddf74567db4fa7f7e70c44dc867e",
      "eventName": "MODIFY",
      "eventVersion": "1.1",
      "eventSource": "aws:dynamodb",
      "awsRegion": "us-east-1",
      "dynamodb": {
        "ApproximateCreationDateTime": 1796317332,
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
          "orderId": {
            "S": "o-1"
          },
          "status": {
            "S": "NEW"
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
X-Amz-Date: 20261203T170212Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "docs-demo-orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: IPPC6WDVH6282OVBES06ZOE58ZM04LCFLWWHMFWOSNUASZUSZ62G
x-amz-crc32: 1053388107
content-length: 1096
date: Thu, 03 Dec 2026 17:02:12 GMT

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
    "CreationDateTime": 1796317329.041,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders",
    "TableId": "a71f3304-a40b-45ec-9d43-274317270900",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1796317329.041
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1796317329.041
    },
    "StreamSpecification": {
      "StreamEnabled": true,
      "StreamViewType": "NEW_AND_OLD_IMAGES"
    },
    "LatestStreamLabel": "2026-12-03T17:02:09.041",
    "LatestStreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-03T17:02:09.041",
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
X-Amz-Date: 20261203T170212Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 62
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ShardIterator": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 66
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 194
date: Thu, 03 Dec 2026 17:02:12 GMT

{
  "Streams": [
    {
      "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:table/docs-demo-orders/stream/2026-12-03T17:02:09.041",
      "TableName": "docs-demo-orders",
      "StreamLabel": "2026-12-03T17:02:09.041"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.
