# Amazon DynamoDB

## Wire protocol

- **Protocol:** `awsJson1_0`
- **Request routing:** `POST /` with header `X-Amz-Target: DynamoDB_20120810.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `DynamoDB`
- **sigv4 signing name:** `dynamodb`
- **Endpoint prefix:** `dynamodb`
- **ARN namespace:** `dynamodb`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `dynamodb`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListTables`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:dynamodb" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.0' \
  -H 'X-Amz-Target: DynamoDB_20120810.ListTables' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a table, write, read, query and update an item, then delete the table. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateTable

The table starts in `CREATING`; only its key attributes are declared up front, every other attribute is schemaless.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.CreateTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 286
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AttributeDefinitions": [
    {
      "AttributeName": "CustomerId",
      "AttributeType": "S"
    },
    {
      "AttributeName": "OrderId",
      "AttributeType": "S"
    }
  ],
  "TableName": "Orders",
  "KeySchema": [
    {
      "AttributeName": "CustomerId",
      "KeyType": "HASH"
    },
    {
      "AttributeName": "OrderId",
      "KeyType": "RANGE"
    }
  ],
  "BillingMode": "PAY_PER_REQUEST"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: IRR59KKGYH6RXSX6QMMFA6R2GCG7UXINL5Y2NOX225MI31AU218Y
x-amz-crc32: 890152433
content-length: 930
date: Wed, 16 Dec 2026 09:57:01 GMT

{
  "TableDescription": {
    "AttributeDefinitions": [
      {
        "AttributeName": "CustomerId",
        "AttributeType": "S"
      },
      {
        "AttributeName": "OrderId",
        "AttributeType": "S"
      }
    ],
    "TableName": "Orders",
    "KeySchema": [
      {
        "AttributeName": "CustomerId",
        "KeyType": "HASH"
      },
      {
        "AttributeName": "OrderId",
        "KeyType": "RANGE"
      }
    ],
    "TableStatus": "CREATING",
    "CreationDateTime": 1797415021.43,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/Orders",
    "TableId": "a72d2e47-0fde-411d-93c0-81663bf4bc7f",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1797415021.43
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1797415021.43
    },
    "DeletionProtectionEnabled": false,
    "WarmThroughput": {
      "ReadUnitsPerSecond": 12000,
      "WriteUnitsPerSecond": 4000,
      "Status": "ACTIVE"
    }
  }
}
```

### 2. DescribeTable

Poll until the table reports `ACTIVE` before writing to it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095701Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "Orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: OAVJP9HN5V6NVMKF39ZQY6MHWMHG1IDLE6HNHTPYQI8U1LLF9R2E
x-amz-crc32: 1447058726
content-length: 917
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "Table": {
    "AttributeDefinitions": [
      {
        "AttributeName": "CustomerId",
        "AttributeType": "S"
      },
      {
        "AttributeName": "OrderId",
        "AttributeType": "S"
      }
    ],
    "TableName": "Orders",
    "KeySchema": [
      {
        "AttributeName": "CustomerId",
        "KeyType": "HASH"
      },
      {
        "AttributeName": "OrderId",
        "KeyType": "RANGE"
      }
    ],
    "TableStatus": "ACTIVE",
    "CreationDateTime": 1797415021.43,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/Orders",
    "TableId": "a72d2e47-0fde-411d-93c0-81663bf4bc7f",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1797415021.43
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1797415021.43
    },
    "DeletionProtectionEnabled": false,
    "WarmThroughput": {
      "ReadUnitsPerSecond": 12000,
      "WriteUnitsPerSecond": 4000,
      "Status": "ACTIVE"
    }
  }
}
```

### 3. PutItem

Every value is tagged with its type (`S` string, `N` number). A successful put answers `{}`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.PutItem
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "Orders",
  "Item": {
    "CustomerId": {
      "S": "c-1"
    },
    "OrderId": {
      "S": "o-1"
    },
    "Total": {
      "N": "42.50"
    },
    "Status": {
      "S": "NEW"
    }
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: AU3YVKY3HUMYBS7GTWVEL0EGZ2RJ7JPQST4WB6XREGBWEV6QCZFQ
x-amz-crc32: 2745614147
content-length: 2
date: Wed, 16 Dec 2026 09:57:03 GMT

{}
```

### 4. GetItem

Reads the item back by its full primary key.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.GetItem
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "Orders",
  "Key": {
    "CustomerId": {
      "S": "c-1"
    },
    "OrderId": {
      "S": "o-1"
    }
  },
  "ConsistentRead": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 504GKBSL21EIX1WQ9WD8ALCRPW4RW3FBRK26AF6134JOEMCFDA1W
x-amz-crc32: 2739397207
content-length: 99
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "Item": {
    "Status": {
      "S": "NEW"
    },
    "Total": {
      "N": "42.5"
    },
    "CustomerId": {
      "S": "c-1"
    },
    "OrderId": {
      "S": "o-1"
    }
  }
}
```

### 5. UpdateItem

`Status` is a reserved word, so the expression names it through `#s`; `ALL_NEW` returns the item as it is after the update.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.UpdateItem
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 229
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "Orders",
  "Key": {
    "CustomerId": {
      "S": "c-1"
    },
    "OrderId": {
      "S": "o-1"
    }
  },
  "ReturnValues": "ALL_NEW",
  "UpdateExpression": "SET #s = :s",
  "ExpressionAttributeNames": {
    "#s": "Status"
  },
  "ExpressionAttributeValues": {
    ":s": {
      "S": "SHIPPED"
    }
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: SLUW2RNE7Z0PZ4EQQVHZZCSX8O4T833G4K3FJECCNRZY26A5PJBR
x-amz-crc32: 1571112686
content-length: 109
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "Attributes": {
    "Status": {
      "S": "SHIPPED"
    },
    "Total": {
      "N": "42.5"
    },
    "CustomerId": {
      "S": "c-1"
    },
    "OrderId": {
      "S": "o-1"
    }
  }
}
```

### 6. Query

Query reads every item under one partition key, ordered by the sort key.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.Query
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "Orders",
  "KeyConditionExpression": "CustomerId = :c",
  "ExpressionAttributeValues": {
    ":c": {
      "S": "c-1"
    }
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: PEGQZ73LKIKAP84E85Q9X91V845KIGYANALSLEDRC7F4IDQKKE1X
x-amz-crc32: 784150954
content-length: 133
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "Items": [
    {
      "Status": {
        "S": "SHIPPED"
      },
      "Total": {
        "N": "42.5"
      },
      "CustomerId": {
        "S": "c-1"
      },
      "OrderId": {
        "S": "o-1"
      }
    }
  ],
  "Count": 1,
  "ScannedCount": 1
}
```

### 7. PutItem

A conditional put that must not overwrite an existing item fails with `ConditionalCheckFailedException`, because o-1 exists.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.PutItem
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "Orders",
  "Item": {
    "CustomerId": {
      "S": "c-1"
    },
    "OrderId": {
      "S": "o-1"
    }
  },
  "ConditionExpression": "attribute_not_exists(OrderId)"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: LH2VC9YLOPCJB37BAHD4J0KIP26TIU833LUBD6LZNAT5JYH6V80E
x-amz-crc32: 396270901
content-length: 120
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ConditionalCheckFailedException",
  "message": "The conditional request failed"
}
```

### 8. DeleteTable

The table moves to `DELETING` and then disappears.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DeleteTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "Orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: JNMM1TCJ9XDTJOIFISGN3X27ISFJ0A1DODAM7810KPUMWYKQJVNY
x-amz-crc32: 2729059071
content-length: 930
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "TableDescription": {
    "AttributeDefinitions": [
      {
        "AttributeName": "CustomerId",
        "AttributeType": "S"
      },
      {
        "AttributeName": "OrderId",
        "AttributeType": "S"
      }
    ],
    "TableName": "Orders",
    "KeySchema": [
      {
        "AttributeName": "CustomerId",
        "KeyType": "HASH"
      },
      {
        "AttributeName": "OrderId",
        "KeyType": "RANGE"
      }
    ],
    "TableStatus": "DELETING",
    "CreationDateTime": 1797415021.43,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/Orders",
    "TableId": "a72d2e47-0fde-411d-93c0-81663bf4bc7f",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1797415021.43
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1797415021.43
    },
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

Of 60 operations, 10 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error. `ListBulkOperations` and `StartBulkPutItems` are new in the service model as of emulator 1.0.595 and were captured on 2026-11-24.

### BatchExecuteStatement

This operation allows you to perform batch reads or writes on data stored in DynamoDB, using PartiQL.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.BatchExecuteStatement
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Statements": [
    {
      "Statement": "example"
    }
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: CXY88VTIA427HNG9M1HTU9CBIVKS2U1GTTZ7VIAYC3UGCCXMRK53
x-amz-crc32: 2050133913
content-length: 141
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "Responses": [
    {
      "Error": {
        "Code": "ValidationError",
        "Message": "Statement wasn't well formed, can't be processed: Expected data manipulation"
      }
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### BatchGetItem

The BatchGetItem operation returns the attributes of one or more items from one or more tables.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.BatchGetItem
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RequestItems": {
    "key": {
      "Keys": [
        {
          "key": {
            "S": "example"
          }
        }
      ]
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: QHEXATAR571B3P5HT31VXF52KLTKT5SWWIRRM9XMNF5OZLO7HFIB
x-amz-crc32: 3737639027
content-length: 112
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### BatchWriteItem

The BatchWriteItem operation puts or deletes multiple items in one or more tables.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.BatchWriteItem
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RequestItems": {
    "key": [
      {}
    ]
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: F3JIHLHN3VN6TTRGQ9CEG3XC49ZYH2ZZYPDBI5ZWZO8MXCW811NP
x-amz-crc32: 3101795386
content-length: 179
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Supplied AttributeValue has more than one datatypes set, must contain exactly one of the supported datatypes"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateBackup

Creates a backup for an existing table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.CreateBackup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "BackupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: ZRQMZ1ZGY0OLMVG8044DUEO9SGOXBZJDT6P744LWC5I6DKFH3BP3
x-amz-crc32: 79288739
content-length: 105
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#TableNotFoundException",
  "message": "Table not found: example"
}
```

`400` `TableNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateGlobalTable

Creates a global table from an existing table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.CreateGlobalTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GlobalTableName": "example",
  "ReplicationGroup": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1SFOAMWS0ZXUW9CT9I291Y7XFJP6J84C05XV258XZN4E5Q5CMVYI
x-amz-crc32: 3046658788
content-length: 275
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "One or more parameter values were invalid: DynamoDB global tables version 2017.11.29 is not supported. We recommend using DynamoDB global tables version 2019.11.21, instead of version 2017.11.29 (Legacy)."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateTable

The CreateTable operation adds a new table to your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.CreateTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: MO27N5JBWS77JA2X2J5QE9RXDSWVG4V28J69D1N1KLN736S0PZ2W
x-amz-crc32: 4251507980
content-length: 209
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "One or more parameter values were invalid: ReadCapacityUnits and WriteCapacityUnits must both be specified when BillingMode is PROVISIONED"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-createtable) for a successful call.

### DeleteBackup

Deletes an existing backup of a table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DeleteBackup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "BackupArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: LPMTDWQVU1GM7ZRFSFKTH2CZT3ZZZCN74R4VY3IU7VXKX6QE8C7T
x-amz-crc32: 2621702438
content-length: 89
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Invalid Backup ARN"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteItem

Deletes a single item in a table by primary key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DeleteItem
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "Key": {
    "key": {
      "S": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: VF2IQSJNXIIVX77HMINWYB716CFTLFBVDIRKBSISFV0STJ4IQRW3
x-amz-crc32: 3737639027
content-length: 112
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteResourcePolicy

Deletes the resource-based policy attached to the resource, which can be a table or stream.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DeleteResourcePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: M5FXU1WKL89GYILP2WSFYTVLLNQVKDZ745K7WQNP3VRZTPP7MV3G
x-amz-crc32: 1287011363
content-length: 214
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "One or more parameter values were invalid: Provided Arn is not a DynamoDB resource arn: arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteTable

The DeleteTable operation deletes a table and all of its items.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DeleteTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: DGZKUMH5YO7UWYNP25TOFSBAE3K7G894W62LWK0P7ESQLMNZ8KLK
x-amz-crc32: 203954860
content-length: 138
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found: Table: example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#8-deletetable) for a successful call.

### DescribeBackup

Describes an existing backup of a table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeBackup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "BackupArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: ZR26IORLWTR7Y0FPY2J0X4IGO47P99B28ALATXDMGH9A6GRM26AS
x-amz-crc32: 2621702438
content-length: 89
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Invalid Backup ARN"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeContinuousBackups

Checks the status of continuous backups and point in time recovery on the specified table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeContinuousBackups
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: GSEZJTDYJ1D2P9BTEC53PQJRPH0TXVIVS9Y9WUUWFH7R0L906TBA
x-amz-crc32: 79288739
content-length: 105
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#TableNotFoundException",
  "message": "Table not found: example"
}
```

`400` `TableNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeContributorInsights

Returns information about contributor insights for a given table or global secondary index.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeContributorInsights
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: JCZSKLE2JJS6PQ54V28BBWHBR8Z1RI82WZHU1GP89YLSKBPWHR4T
x-amz-crc32: 203954860
content-length: 138
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found: Table: example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeEndpoints

Returns the regional endpoint information.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeEndpoints
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: VQD17B87DHQZYM69NZ0MOQAXQP2KRH44OWLPLI8RXHL9BIHRSX98
x-amz-crc32: 338333978
content-length: 72
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "Endpoints": [
    {
      "Address": "127.0.0.1:9297",
      "CachePeriodInMinutes": 1440
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeExport

Describes an existing table export.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeExport
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ExportArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 7T5CUVT9MLZGLGWZKPVZAO5CLHCG66WYLNJ801IIGLZHN0OTMBOT
x-amz-crc32: 1385714698
content-length: 89
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Invalid Export ARN"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeGlobalTable

Returns information about the specified global table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeGlobalTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GlobalTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: U77AO85AETRTKE34TG30YAAORAC052TD0HCS0KV5374DN2D1ACL6
x-amz-crc32: 1707832236
content-length: 160
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#GlobalTableNotFoundException",
  "message": "Global table not found: Global table with name: 'example' does not exist."
}
```

`400` `GlobalTableNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeGlobalTableSettings

Describes Region-specific settings for a global table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeGlobalTableSettings
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GlobalTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: O77YLNE8L6VA8KRXGW90E3UFJZEVA0FDTANQ0GTYI0YZQAMSRO0Z
x-amz-crc32: 2610105866
content-length: 136
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#GlobalTableNotFoundException",
  "message": "Global table with name: 'example' does not exist."
}
```

`400` `GlobalTableNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeImport

Represents the properties of the import.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeImport
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ImportArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: M76U65ZFL0BXXL42EJOY24O3QOCFWSR4F5PZRML1N1Y872SV4072
x-amz-crc32: 2285072642
content-length: 89
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Invalid Import ARN"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeKinesisStreamingDestination

Returns information about the status of Kinesis streaming.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeKinesisStreamingDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: SH560APA2CFI59WECBYQ9S4V1RSC5098GE5C3H94HBZGH98CSWBU
x-amz-crc32: 203954860
content-length: 138
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found: Table: example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeLimits

Returns the current provisioned-capacity quotas for your Amazon Web Services account in a Region, both for the Region as a whole and for any one DynamoDB table that you create there.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeLimits
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1QT63Z2KBP7D3NVGU80GI63WJJ4M9GYQO98H1QQNJEV4MFLSZXEH
x-amz-crc32: 3062975651
content-length: 143
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "AccountMaxReadCapacityUnits": 80000,
  "AccountMaxWriteCapacityUnits": 80000,
  "TableMaxReadCapacityUnits": 40000,
  "TableMaxWriteCapacityUnits": 40000
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTable

Returns information about the table, including the current status of the table, when it was created, the primary key schema, and any indexes on the table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: LEARG1OZDFQE9H5RNRJ1I3CKCVABE3NH5W2OUKXT4EBB5AMWQRTT
x-amz-crc32: 203954860
content-length: 138
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found: Table: example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#2-describetable) for a successful call.

### DescribeTableReplicaAutoScaling

Describes auto scaling settings across replicas of the global table at once.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeTableReplicaAutoScaling
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: CYNHFLYRXDOX9BF9XHLOWRO4055W3KQV6U1GXPWAFJQ8BVUV8RHJ
x-amz-crc32: 312258189
content-length: 133
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Global table with name: 'example' does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeTimeToLive

Gives a description of the Time to Live (TTL) status on the specified table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DescribeTimeToLive
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: P0RRDZBR3GV2Q5MR8IWR2R8HQEA621UPBKXTDU6F3HB0DW3SD7YZ
x-amz-crc32: 203954860
content-length: 138
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found: Table: example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisableKinesisStreamingDestination

Stops replication from the DynamoDB table to the Kinesis data stream.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.DisableKinesisStreamingDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: XMZ00DRV1B9FBSJIW32G092YHGE46B5RLFFM9225EQMFYNNMEKOH
x-amz-crc32: 203954860
content-length: 138
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found: Table: example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableKinesisStreamingDestination

Starts table data replication to the specified Kinesis data stream at a timestamp chosen during the enable workflow.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.EnableKinesisStreamingDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: YTMMTQE53DOHHBI6VD8TV08JGRYINV77M4WDUXD80FLYKX953KY8
x-amz-crc32: 203954860
content-length: 138
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found: Table: example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ExecuteStatement

This operation allows you to perform reads and singleton writes on data stored in DynamoDB, using PartiQL.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ExecuteStatement
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Statement": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: HQNNGHL3332T2ENYERMAJOHT5UXT3RGMVLC5GHZ62BH931L6EHDL
x-amz-crc32: 4234718714
content-length: 147
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Statement wasn't well formed, can't be processed: Expected data manipulation"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ExecuteTransaction

This operation allows you to perform transactional reads or writes on data stored in DynamoDB, using PartiQL.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ExecuteTransaction
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TransactStatements": [
    {
      "Statement": "example"
    }
  ],
  "ClientRequestToken": "f5006e9f-84ac-4024-873c-85b6684991b5"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 4E06YH3BUZK0K5RBSSWXRI3OZFB9BYHUIW3Q3UMJ5T424AEWY4PK
x-amz-crc32: 3727717423
content-length: 191
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Validation failed in TransactStatements[0]: Statement wasn't well formed, can't be processed: Expected data manipulation"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ExportTableToPointInTime

Exports table data to an S3 bucket.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ExportTableToPointInTime
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example",
  "ClientToken": "7fce3ed0-7599-42b3-be6f-04dce385c640",
  "S3Bucket": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: BDG015PD84YVPWTSJJ6I85E962ALR10RHQHVHNRM53GHUKXAEOTQ
x-amz-crc32: 3710824205
content-length: 106
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Invalid TableArn: Invalid Table ARN"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetItem

The GetItem operation returns a set of attributes for the item with the given primary key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.GetItem
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "Key": {
    "key": {
      "S": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 3FXZKE7J2QG8ZX4RLTEC0T6BK3R3ETOEG760LA4GNTP9PALA8ZUZ
x-amz-crc32: 3737639027
content-length: 112
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-getitem) for a successful call.

### GetResourcePolicy

Returns the resource-based policy document attached to the resource, which can be a table or stream, in JSON format.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.GetResourcePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: AOI4T9A9WX7IOSJ3B0RJPOLYH0K9X38YIHOAK9LGVL5ULQOVH4H4
x-amz-crc32: 1287011363
content-length: 214
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "One or more parameter values were invalid: Provided Arn is not a DynamoDB resource arn: arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ImportTable

Imports table data from an S3 bucket.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ImportTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 306
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClientToken": "091dc31e-9ae9-4182-9fbb-a9f9933d37bd",
  "S3BucketSource": {
    "S3Bucket": "example"
  },
  "InputFormat": "DYNAMODB_JSON",
  "TableCreationParameters": {
    "TableName": "example",
    "AttributeDefinitions": [
      {
        "AttributeName": "example",
        "AttributeType": "S"
      }
    ],
    "KeySchema": [
      {
        "AttributeName": "example",
        "KeyType": "HASH"
      }
    ]
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: V4PK54WWM0Y2KSSSYX13YVWSAM8O58ZVJAZET40S9KL3FJVBY3WD
x-amz-crc32: 4251507980
content-length: 209
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "One or more parameter values were invalid: ReadCapacityUnits and WriteCapacityUnits must both be specified when BillingMode is PROVISIONED"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListBackups

List DynamoDB backups that are associated with an Amazon Web Services account and weren't made with Amazon Web Services Backup.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ListBackups
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 2T7S0RL28AE35ALDY1THYE9H4PWCW2Q52BP1POHSTHPHXK0F1I6X
x-amz-crc32: 1411314939
content-length: 22
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "BackupSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListBulkOperations

Returns summary information about the bulk operations of the account and Region, most recently started first.

*New in the service model as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ListBulkOperations
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: VVZ54HPALLZNG1P9X3ZP9CH3E3TVAZ18MD2YVOUJ2KB5K6HSUJRU
x-amz-crc32: 3356066316
content-length: 32
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "BulkOperationsSummaryList": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListContributorInsights

Returns a list of ContributorInsightsSummary for a table and all its global secondary indexes.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ListContributorInsights
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: QX7ZCDVUELOH3VF0VZGJUG70TM93PVVFLEOATF2SKPS2IU234BVT
x-amz-crc32: 2686160312
content-length: 35
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "ContributorInsightsSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListExports

Lists completed exports within the past 90 days, in reverse alphanumeric order of ExportArn .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ListExports
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: UYR4JWQP279U1X5A9AZWYDJ3YLYZ8AVWJ5EP7W9D9UK6N8ZYONJN
x-amz-crc32: 3102986012
content-length: 22
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "ExportSummaries": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListGlobalTables

Lists all global tables that have a replica in the specified Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ListGlobalTables
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: HGQRFFV2CG8J9ESF7KZ5D8FPFMP8NNC2HSRJ8SQY74WE2QSA2S3A
x-amz-crc32: 72925925
content-length: 19
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "GlobalTables": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListImports

Lists completed imports within the past 90 days.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ListImports
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: WDGFOD38DRS7LPRTW590762GKUELH2MDISZUEUMW9BIQ9HXNRIIG
x-amz-crc32: 2490712219
content-length: 24
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "ImportSummaryList": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTables

Returns an array of table names associated with the current account and endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ListTables
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: IHRDYOXQSQ2GMH5LPH6R7ZCA6AAMR5L618UP5ENSFZK2N0Z2B9CR
x-amz-crc32: 1848568431
content-length: 25
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "TableNames": [
    "Orders"
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsOfResource

List all tags on an Amazon DynamoDB resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ListTagsOfResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: KPEPLRNSKP4Q0QFAJI5K9VOPYMSW87RJLRWDZ9CQA0UOQ8JS1DCZ
x-amz-crc32: 1287011363
content-length: 214
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "One or more parameter values were invalid: Provided Arn is not a DynamoDB resource arn: arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutItem

Creates a new item, or replaces an old item with a new item.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.PutItem
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "Item": {
    "key": {
      "S": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: GGKTMPI4JL8VXT1XZ1XMU7FOJUAMNTS0LUER5063Z03X4KLNTJLJ
x-amz-crc32: 3737639027
content-length: 112
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-putitem) for a successful call.

### PutResourcePolicy

Attaches a resource-based policy document to the resource, which can be a table or stream.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.PutResourcePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example",
  "Policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 0R1WSPYFKO97XHABURDVRE38D0E8ALRCG0O660H8WIISLKIFI6UQ
x-amz-crc32: 1287011363
content-length: 214
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "One or more parameter values were invalid: Provided Arn is not a DynamoDB resource arn: arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### Query

You must provide the name of the partition key attribute and a single value for that attribute.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.Query
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 1WPV8OMF9XNW4UAFQA7KH7M6XAOXZOFWOK4W324O1TF12X1R2NE9
x-amz-crc32: 2570445832
content-length: 165
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Either the KeyConditions or KeyConditionExpression parameter must be specified in the request."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-query) for a successful call.

### RestoreTableFromBackup

Creates a new table from an existing backup.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.RestoreTableFromBackup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TargetTableName": "example",
  "BackupArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: S9TKP9YJLNOP8Z1CVNFK2X290TUUTSUNZLHKJ8DLJYJ26DGWRYV4
x-amz-crc32: 2621702438
content-length: 89
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Invalid Backup ARN"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RestoreTableToPointInTime

Restores the specified table to the specified point in time within EarliestRestorableDateTime and LatestRestorableDateTime .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.RestoreTableToPointInTime
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TargetTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: UG1ANWZLTBGMBOKXQHWKIF3AEZGZZYGJ5YWXGA5OF2O845S5TYU9
x-amz-crc32: 2258547525
content-length: 172
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "One or more parameter values were invalid: either SourceTableName or SourceTableArn must be specified"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### Scan

The Scan operation returns one or more items and item attributes by accessing every item in a table or a secondary index.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.Scan
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 3QYUBCPF0G5FP6NPB09MIDU72M3L9W2H9YSXC8X1OHELC7QSPE13
x-amz-crc32: 3737639027
content-length: 112
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SearchVectors

Performs a vector similarity search on a vector index associated with an Amazon DynamoDB table, and returns the most similar items sorted by similarity score based on the distance function configured for the index.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.SearchVectors
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "IndexName": "example",
  "SearchVector": [
    {
      "S": "example"
    }
  ],
  "TopK": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: DIKLMYNWUVBT4BIYKFAVDNZ55HJ6IS8CAIF4HV05R4Q6OJB645FN
x-amz-crc32: 1514290548
content-length: 190
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Search vector contains invalid values. All values in the search vector must be a 32-bit floating-point number attribute"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### StartBulkPutItems

Starts a bulk operation that writes the items of the request into an existing table.

*New in the service model as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.StartBulkPutItems
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "InputS3Configuration": {
    "S3Bucket": "example"
  },
  "ClientToken": "c126dac7-919d-4483-91ed-d80f5d24b7c6"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: EOIP2W0DH5SMFW3TUXIYKEXZMFSJ4AXYASTHM3ANW21CMC0YYTD2
x-amz-crc32: 34597615
content-length: 296
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "2 validation errors detected: Value null at 'inputS3Configuration.inputFormat' failed to satisfy constraint: Member must not be null; Value null at 'outputS3Configuration' failed to satisfy constraint: Member must not be null"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TagResource

Associate a set of tags with an Amazon DynamoDB resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example",
  "Tags": [
    {
      "Key": "example",
      "Value": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: UFDVQMG5Q1K4JMEPG0O7TJU60D29X2636D2SH1KAN5EPXVDEFXW1
x-amz-crc32: 1287011363
content-length: 214
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "One or more parameter values were invalid: Provided Arn is not a DynamoDB resource arn: arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TransactGetItems

TransactGetItems is a synchronous operation that atomically retrieves multiple items from one or more tables (but not from indexes) in a single account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.TransactGetItems
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TransactItems": [
    {
      "Get": {
        "Key": {
          "key": {
            "S": "example"
          }
        },
        "TableName": "example"
      }
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: DVGFVW326YPFQJJF9JQB88A7N8SXRTSZ1W684VVO2SYE1WY76C9C
x-amz-crc32: 3737639027
content-length: 112
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TransactWriteItems

TransactWriteItems is a synchronous write operation that groups up to 100 action requests.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.TransactWriteItems
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TransactItems": [
    {}
  ],
  "ClientRequestToken": "18a183e3-283b-4fda-a726-0281aa4a2c89"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 4H0FKWNB549L609XMTJQPVT4VJ6FR7U3L2BLNYTTWEINP823M4UG
x-amz-crc32: 3962908076
content-length: 235
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "1 validation error detected: Value '' at 'transactItems' failed to satisfy constraint: TransactWriteRequest should contain Delete or Put or Update or ConditionCheck"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UntagResource

Removes the association of tags from an Amazon DynamoDB resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 7FK2QFOLKVZBQZYO7JW8QCZFGEORZWYRJ62EPBK6V1XOH91FJ8TY
x-amz-crc32: 1287011363
content-length: 214
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "One or more parameter values were invalid: Provided Arn is not a DynamoDB resource arn: arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateContinuousBackups

UpdateContinuousBackups enables or disables point in time recovery for the specified table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.UpdateContinuousBackups
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "PointInTimeRecoverySpecification": {
    "PointInTimeRecoveryEnabled": false
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: PJS1U2PW71J85H0CN4LONAHXYUTTTPP9I0GM39TAJ70AOIZB59ST
x-amz-crc32: 79288739
content-length: 105
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#TableNotFoundException",
  "message": "Table not found: example"
}
```

`400` `TableNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateContributorInsights

Updates the status for contributor insights for a specific table or index.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.UpdateContributorInsights
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "ContributorInsightsAction": "ENABLE"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: GWZW734V31Q24YUDDL7BCH5TPJ077XGB71N4R7YXER2KK7OG11SK
x-amz-crc32: 203954860
content-length: 138
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found: Table: example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateGlobalTable

Adds or removes replicas in the specified global table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.UpdateGlobalTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GlobalTableName": "example",
  "ReplicaUpdates": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 5PJ8N726UA74GE5LGIDA8P2H8WLNM7IIT8JAOJB5DBFO62LX60MK
x-amz-crc32: 1707832236
content-length: 160
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#GlobalTableNotFoundException",
  "message": "Global table not found: Global table with name: 'example' does not exist."
}
```

`400` `GlobalTableNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateGlobalTableSettings

Updates settings for a global table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.UpdateGlobalTableSettings
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GlobalTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: MEO92C77V0X6QOBFIJI256RUN4NKSBS8H1BX3B5W5YIPSJGF322E
x-amz-crc32: 2610105866
content-length: 136
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#GlobalTableNotFoundException",
  "message": "Global table with name: 'example' does not exist."
}
```

`400` `GlobalTableNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateItem

Edits an existing item's attributes, or adds a new item to the table if it does not already exist.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.UpdateItem
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "Key": {
    "key": {
      "S": "example"
    }
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 6U01K3SUVQV0LL214KESM5SCQVR238X1C7V0VVOTLBBB04ST074I
x-amz-crc32: 3737639027
content-length: 112
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-updateitem) for a successful call.

### UpdateKinesisStreamingDestination

The command to update the Kinesis stream destination.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.UpdateKinesisStreamingDestination
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: LGN3NL34CJPJR6R6SE68PTP49J3Y3CZRE9MIPVN9NSRASSHI2KZ8
x-amz-crc32: 203954860
content-length: 138
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found: Table: example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateTable

Modifies the provisioned throughput settings, global secondary indexes, DynamoDB Streams settings, or global table replica settings for a given table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.UpdateTable
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: WLSD1MTTBUUGECH6CM0NSVMW5J4AA2PG48YX5ZELZAT5P97RNEBT
x-amz-crc32: 1658647735
content-length: 367
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "At least one of ProvisionedThroughput, BillingMode, UpdateStreamEnabled, GlobalSecondaryIndexUpdates, SSESpecification, ReplicaUpdates, MultiAccountReplicaReady, ReplicaTransitRoleArn, MultiRegionConsistency, DeletionProtectionEnabled, OnDemandThroughput, WarmThroughput or TableClass is required"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateTableReplicaAutoScaling

Updates auto scaling settings on your global tables at once.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.UpdateTableReplicaAutoScaling
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 25GI8DZX5QFTBAE6YLMGSLCJKP2AOCTC32WAYRY8HQV1RNXXLM49
x-amz-crc32: 312258189
content-length: 133
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Global table with name: 'example' does not exist."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateTimeToLive

The UpdateTimeToLive method enables or disables Time to Live (TTL) for the specified table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.UpdateTimeToLive
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095703Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "TimeToLiveSpecification": {
    "Enabled": false,
    "AttributeName": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 2XXLEKYDUNVD8YUV9SJ9MN1YC9J770OJVZREP7C1WCIM51SLISS1
x-amz-crc32: 203954860
content-length: 138
date: Wed, 16 Dec 2026 09:57:03 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found: Table: example not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/dynamodb/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with the operation named in the `X-Amz-Target` header and a JSON body of the input's member names.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon DynamoDB answers in AWS: a JSON body. Errors captured on this page are a JSON body with `__type`, `message`.
