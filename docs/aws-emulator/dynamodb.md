# Amazon DynamoDB

## Wire protocol

- **Protocol:** `awsJson1_0`
- **Request routing:** `POST /` with header `X-Amz-Target: DynamoDB_20120810.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `DynamoDB`
- **sigv4 signing name:** `dynamodb`
- **Endpoint prefix:** `dynamodb`
- **ARN namespace:** `dynamodb`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `dynamodb`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261203T155638Z
Content-Length: 286
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: N186O5NRW553RONL665YN6BKHEKQNCLN6D1UBDBBYNHP9ZUZH3YT
x-amz-crc32: 4037330010
content-length: 933
date: Thu, 03 Dec 2026 15:56:38 GMT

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
    "CreationDateTime": 1796313398.108,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/Orders",
    "TableId": "f8382bc1-eeaa-4974-9a15-d788f1085363",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1796313398.108
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1796313398.108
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
X-Amz-Date: 20261203T155638Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "Orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 43WUWJYNFZT1JMBJLHO6QUFUDAV3IV9M1QCY4RAN65V1Y20P9HM3
x-amz-crc32: 895738030
content-length: 920
date: Thu, 03 Dec 2026 15:56:41 GMT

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
    "CreationDateTime": 1796313398.108,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/Orders",
    "TableId": "f8382bc1-eeaa-4974-9a15-d788f1085363",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1796313398.108
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1796313398.108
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
X-Amz-Date: 20261203T155641Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: JGI4CX3KCB8IATH9PNMVG5KW4BYXR1ROJPSX3KDY8N0I81W6EWFK
x-amz-crc32: 2745614147
content-length: 2
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 081L6J0VYG8U9K19KQGN2HHVQSOPXLYOQZYT7D9XBGD9FJLX9EQT
x-amz-crc32: 1824211045
content-length: 99
date: Thu, 03 Dec 2026 15:56:41 GMT

{
  "Item": {
    "Total": {
      "N": "42.5"
    },
    "OrderId": {
      "S": "o-1"
    },
    "CustomerId": {
      "S": "c-1"
    },
    "Status": {
      "S": "NEW"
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
X-Amz-Date: 20261203T155641Z
Content-Length: 229
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: KXQM4IVK99KN1R63FU5ZO1NT9RWMTK35X5HNFLNHLMFS573U3UTR
x-amz-crc32: 195084835
content-length: 109
date: Thu, 03 Dec 2026 15:56:41 GMT

{
  "Attributes": {
    "Total": {
      "N": "42.5"
    },
    "OrderId": {
      "S": "o-1"
    },
    "CustomerId": {
      "S": "c-1"
    },
    "Status": {
      "S": "SHIPPED"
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
X-Amz-Date: 20261203T155641Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: E5AKJHTAO09GMFHQ7G5RNMS4PCK132UCTBCZQSMTQXMZIB4NUIE2
x-amz-crc32: 703513277
content-length: 133
date: Thu, 03 Dec 2026 15:56:41 GMT

{
  "Items": [
    {
      "Total": {
        "N": "42.5"
      },
      "OrderId": {
        "S": "o-1"
      },
      "CustomerId": {
        "S": "c-1"
      },
      "Status": {
        "S": "SHIPPED"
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
X-Amz-Date: 20261203T155641Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 8OY64DA8TIZ38GQIEWTMB53RK1H03TVID8WJA4BZUOPNHVYX3XKG
x-amz-crc32: 396270901
content-length: 120
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "Orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: J0THD6MJCPSDM2G3V8YKG990ARIFFPTNGF5EWUYPTKYCCO699R2L
x-amz-crc32: 1598259386
content-length: 933
date: Thu, 03 Dec 2026 15:56:41 GMT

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
    "CreationDateTime": 1796313398.108,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/Orders",
    "TableId": "f8382bc1-eeaa-4974-9a15-d788f1085363",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1796313398.108
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1796313398.108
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
X-Amz-Date: 20261203T155641Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: QSXV8SZT1BX076R6MQD910GN7GLOFN3C0QLBHCL3PZBMDLK6IGPG
x-amz-crc32: 2050133913
content-length: 141
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: XKP9VNW9IEVDQ9I2KCD4YSEAQ822633917AJO7Y6A7RBBPPG7GX0
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 8PGXBZRYFKL7SZ2EI3DFSIJ960JVAFFYR7KH6J7HNTS5M96D556X
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 03 Dec 2026 15:56:41 GMT

{
  "__type": "com.amazonaws.dynamodb.v20120810#ResourceNotFoundException",
  "message": "Requested resource not found"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateBackup

Creates a backup for an existing table.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.CreateBackup
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155641Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "BackupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: D8LJR0XII4H6KI5GBVS31ORA17AKHJH2BYDMTLSKL7KLS62MWK5W
x-amz-crc32: 79288739
content-length: 105
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 0FROWI4X126O58AJ4H3LSF44AIEQ115JUJGRS2DVLYHN12VWNXV5
x-amz-crc32: 3046658788
content-length: 275
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 0HFIG0VBRY24R2DSV0N852ETIS7668G1OL3ONWPFARVLPUETHM15
x-amz-crc32: 4251507980
content-length: 209
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "BackupArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: FJ6ZCEWE0TY048R397BQCA78ZBV7GYW87QJC4C3P5H6K4KX7Z1Q7
x-amz-crc32: 2621702438
content-length: 89
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: QZ5JOND4CH14Z7GIGKAWKEYU811YWMU6DDTR2PVHDXZUEL16IV23
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 56LWEH3BF6L7RELA1XRXUIZ48JJHNE7O6EO92W09GEWGFR4HKQ4W
x-amz-crc32: 1287011363
content-length: 214
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: GKMGR417TY4LV2MELNO2CWGWIU8OJNJ1YXD1YPLM5CAFQ7TT15RD
x-amz-crc32: 203954860
content-length: 138
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "BackupArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 9INYE1PUUKGLXBD4VSNNDFJME9ITU6N6D07ITC29X7IMQGEHTVRW
x-amz-crc32: 2621702438
content-length: 89
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: B3FHWPSNGM4VJGLNJO7P5VZEHEJNYD4NIDSCHUHJIKGRV2JK9CW6
x-amz-crc32: 79288739
content-length: 105
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: IGYBPOZ6J0YZR4W90RAXMS7PTFDVARA1MK72DF1Z6OV1VV4JEBUB
x-amz-crc32: 203954860
content-length: 138
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 658CH9I2YCO0M25JKBCOTRG8BNJ0MGWCIH17N9CA8ZZQ5DG902ET
x-amz-crc32: 338333978
content-length: 72
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ExportArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: R1H2UGAA7D7RS3PKUW8MGL0KYDQXATZP6NFH8DD0RIV843LC0D4H
x-amz-crc32: 3214887545
content-length: 181
date: Thu, 03 Dec 2026 15:56:41 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Invalid ExportArn: Invalid ExportArn provided as input arn:aws:dynamodb:us-east-1:000000000000:example/example"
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
X-Amz-Date: 20261203T155641Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GlobalTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: V1ALOKJH49IVB1GBOO7IVTPUZQJCEFRIHI5Z5NKE99LO1PJV5GL7
x-amz-crc32: 1707832236
content-length: 160
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GlobalTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: WFHYGUVEO789F0B2NIUB0SZR9E6YOYEU5P3UYQGTWFYK3U7K1X8T
x-amz-crc32: 2610105866
content-length: 136
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ImportArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: W5TT85AKY08F8XD1TFORGZJVEO8QGEPHIU7LOOCWS9IWBDFL9GZ7
x-amz-crc32: 1971534971
content-length: 181
date: Thu, 03 Dec 2026 15:56:41 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Invalid ImportArn: Invalid ImportArn provided as input arn:aws:dynamodb:us-east-1:000000000000:example/example"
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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: CZMYAZNXS7ABIG83TP007G8VMIU7A2JEEHIBUJG9QO7IEWO3DQEY
x-amz-crc32: 203954860
content-length: 138
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: HEFICCAG3FECWZOOOQG94VXDQ8QZTOQY8SUI748S3Y5ILJK191MA
x-amz-crc32: 3062975651
content-length: 143
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 46UUBQ1AT8XH6T04QJN22CSMEAMV8YOC19JXKAWO4SYAND4B5EW8
x-amz-crc32: 203954860
content-length: 138
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: JYJYM9K2U95O47JCMLYU3CCWN28D84WUG6YM240N0D9E99MVPOSU
x-amz-crc32: 312258189
content-length: 133
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: JTBWWXORCEDAXIIT8L6YWYGTO28CR0SLML717ICLAD7NKSWY64J9
x-amz-crc32: 203954860
content-length: 138
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 8025T2KXD2OMDXTU7QDKJ6V5WR345RO4KHAH7TTV3UPR83PCL0CR
x-amz-crc32: 203954860
content-length: 138
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: Z3GVF4PR1HFGKCL0JC2TVOD9CKYUTK8ZUDK85XD5FIF0D3I22MW6
x-amz-crc32: 203954860
content-length: 138
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Statement": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: ZJ25PKDCB2WB6DWUGQ15PBJWRUCKEO44JOE6NI617E8MLX6N4SGB
x-amz-crc32: 4234718714
content-length: 147
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: C7C0VJDCML6N4OGMNODMUE1CR0FAW9T29Q9L4O30C7Z2EYABGUD7
x-amz-crc32: 3727717423
content-length: 191
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example",
  "ClientToken": "7fce3ed0-7599-42b3-be6f-04dce385c640",
  "S3Bucket": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: OMPJPSH4FFAXLCPVB3R739QUO0YPSCB2OK8B68Z9Q55Q5T6YP8SE
x-amz-crc32: 4217040713
content-length: 179
date: Thu, 03 Dec 2026 15:56:41 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Invalid TableArn: Invalid TableArn provided as input arn:aws:dynamodb:us-east-1:000000000000:example/example"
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
X-Amz-Date: 20261203T155641Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: LW1KTCJMXHSK32O4OK9AD8OHEZQUJD0N4RN6Y7TPJMYYCKHFW0MJ
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: XM224RD1CJRAKF57KJCY09BQGGGXKDM8C4K2S0RASQ53GYIXMPXB
x-amz-crc32: 1287011363
content-length: 214
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 444
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
… (1 more lines)
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: G8T5JL1HZR3DM24VHYIIBN59JBSEIPAM070PHKHHHPEFLZZN25A2
x-amz-crc32: 3948637019
content-length: 60
date: Thu, 03 Dec 2026 15:56:41 GMT

{
  "__type": "com.amazon.coral.service#SerializationException"
}
```

`400` `SerializationException`.

### ListBackups

List DynamoDB backups that are associated with an Amazon Web Services account and weren't made with Amazon Web Services Backup.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: DynamoDB_20120810.ListBackups
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: OX9763JO6WQOU7DVDVPBRGP8XLM5J9CKO7J7EF5UMQ78JKLI3EUH
x-amz-crc32: 1411314939
content-length: 22
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 8DGMVPD3G475CFF84D9QM8P4BX3UR6C3BUCWRZAPIYSJMZ5I5CDH
x-amz-crc32: 3356066316
content-length: 32
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: ZYA97VZM1I49SMEZBLZ1UVNGG2IHOE7HZOOTJVS6GRGTNRSU05ES
x-amz-crc32: 2686160312
content-length: 35
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 0QZ2ORBSO1LJZJQBUD6B83OXSG3U3FW38S0SYMD3QWEYOJKN1DRU
x-amz-crc32: 3102986012
content-length: 22
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: C8EA6XQQH5XK3TYE4QLCWS51HAOE5U45WWWC4HDM1OBOD4P5ALAO
x-amz-crc32: 72925925
content-length: 19
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: RLSOFQO69X1XLLT04B5FG3O33TAZ8BLGZYB1GDN0LTUGDS4XR4RW
x-amz-crc32: 2490712219
content-length: 24
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: OTNNOWFGAE2O6AIG3P7TSEI29M64VY2ZAVV84I981MHXAO2MGW4D
x-amz-crc32: 1848568431
content-length: 25
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: WGE1Q7A9UX11HHZBIQH5LMHVTPY8E1IZ5HJMC2IQAEK2SNQJMR1R
x-amz-crc32: 3530764421
content-length: 182
date: Thu, 03 Dec 2026 15:56:41 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Invalid TableArn: Invalid ResourceArn provided as input arn:aws:dynamodb:us-east-1:000000000000:example/example"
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
X-Amz-Date: 20261203T155641Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 569DL92DZSCOQBHSKDLIPFEU6S0KYTL436NZ0LYHK0PVMZYWM0XM
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example",
  "Policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: ICFKNTOLXBA27L4K19OA5JFCTU483WWDL6UKZ4U2GNLP9QPF8ET8
x-amz-crc32: 1287011363
content-length: 214
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: QEADZLCRU91EZMYO37VODVFHHSYYOLBTAKRJ9XDVHFXSCWL696K1
x-amz-crc32: 2570445832
content-length: 165
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TargetTableName": "example",
  "BackupArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: AKYA0HL18LHTGSJBUH3J9MTC2G5EYFR1GTD2NROU2BMLI6GP2GVX
x-amz-crc32: 2621702438
content-length: 89
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TargetTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: SN1YKVSG67TLGZWMK9LE71414FJNQ77W2E92ROGNCX3TW2C6YQ26
x-amz-crc32: 2258547525
content-length: 172
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: ZILY78XC978OSVKDZ82ARXYA7W6VE40YDU46ZAT7SNNZY68BX0QH
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: EBH1ZVKP60LE2CMZZHO3YKJ4O9VIYBG5XJH43ZGIMWMQV1PG9C64
x-amz-crc32: 1514290548
content-length: 190
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 66S73CI9G0WFNEH0NOD8KCD17XQI06HXCUEQUN33D5T5OUM5QTDN
x-amz-crc32: 34597615
content-length: 296
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 0HCMHTXZENABYKK4ACYDFY597M0U2SG3U8P3R39CQUT60JLC8DQ6
x-amz-crc32: 3530764421
content-length: 182
date: Thu, 03 Dec 2026 15:56:41 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Invalid TableArn: Invalid ResourceArn provided as input arn:aws:dynamodb:us-east-1:000000000000:example/example"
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
X-Amz-Date: 20261203T155641Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 3HI90GMOXWM513PWDHN1RKUL4FWKYXMKYDK0NC4XP06LF73SSU97
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 4T3TKUMAONT832WC5SLZ6TL8ZT8VQSGOQMNS7UUW24VOPH5Y6OK7
x-amz-crc32: 3962908076
content-length: 235
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: YTCXVZE2E8BW3HICSKCSF93NQFQW1D8WTW4ZLTEMVBUQ7MODRFIW
x-amz-crc32: 3530764421
content-length: 182
date: Thu, 03 Dec 2026 15:56:41 GMT

{
  "__type": "com.amazon.coral.validate#ValidationException",
  "message": "Invalid TableArn: Invalid ResourceArn provided as input arn:aws:dynamodb:us-east-1:000000000000:example/example"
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
X-Amz-Date: 20261203T155641Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: U5WY04W9GU38MGUOWXHB08FBEQZB0IDZ80JRUK1I1CREEID7VGS0
x-amz-crc32: 79288739
content-length: 105
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "ContributorInsightsAction": "ENABLE"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: UBY5BH9C464ML79J3HY9BWDNHQWQ08T0I8RCWQM7T8FIYK1049QI
x-amz-crc32: 203954860
content-length: 138
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: IM2ZV9KTFPCQ0FQF0ANE2NPQR32W5IGUQ97KNX1KPGRBOBAO7MST
x-amz-crc32: 1707832236
content-length: 160
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GlobalTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: HG5ZZLNDGHCCM9U5COAZVQ0XO6IYO6PE1A11STH1KEL9PRF6INIB
x-amz-crc32: 2610105866
content-length: 136
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: FT1YWONVGZ3V7Z3ZWTRRC5WSUQ9GRL3DP4G77O7DRDCXIL797LL7
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: H1DHXVAPKOYVXPMXTPK4YA5HHFL6RJVB4X5PTTS1DV8M23F36OM1
x-amz-crc32: 203954860
content-length: 138
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: G0ATKVHREK17N4KF7QZIRD6HT8XN1ZPGGNVVVP3DTJHHXM0NE7KZ
x-amz-crc32: 1658647735
content-length: 367
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: RBLS4KDWVDEE2ZMKVSNACPE4TPLOK57FWFEYEPLKL61M8BGREO7F
x-amz-crc32: 312258189
content-length: 133
date: Thu, 03 Dec 2026 15:56:41 GMT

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
X-Amz-Date: 20261203T155641Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: RNVZUQZITQYU7RLNJ9Y734W1YYX6HGCEHNP3UC3FAUA249FE52SD
x-amz-crc32: 203954860
content-length: 138
date: Thu, 03 Dec 2026 15:56:41 GMT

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
