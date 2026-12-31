# Amazon DynamoDB

## Wire protocol

- **Protocol:** `awsJson1_0`
- **Request routing:** `POST /` with header `X-Amz-Target: DynamoDB_20120810.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `DynamoDB`
- **sigv4 signing name:** `dynamodb`
- **Endpoint prefix:** `dynamodb`
- **ARN namespace:** `dynamodb`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `dynamodb`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261231T201413Z
Content-Length: 286
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: VSFLQL1DQPIM87VR74N8Q65Z14NEZQP5YINIZKMK3IR9F0UAQNWP
x-amz-crc32: 339720724
content-length: 933
date: Thu, 31 Dec 2026 20:14:13 GMT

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
    "CreationDateTime": 1798748053.202,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/Orders",
    "TableId": "f99697a5-fc06-4df0-ae09-382689c03e3a",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1798748053.202
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1798748053.202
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
X-Amz-Date: 20261231T201413Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "Orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: NV8C4H32F2B1RKCH1S56ZR61MF7IK8686OG9Y05B1T4ITY0SIR91
x-amz-crc32: 3522731744
content-length: 920
date: Thu, 31 Dec 2026 20:14:15 GMT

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
    "CreationDateTime": 1798748053.202,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/Orders",
    "TableId": "f99697a5-fc06-4df0-ae09-382689c03e3a",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1798748053.202
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1798748053.202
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
X-Amz-Date: 20261231T201415Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: HIY05YNZT8KQHQAPITXCQD754KF41SWI7ZA96234BOVWQB28SX5Q
x-amz-crc32: 2745614147
content-length: 2
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: ON465Q8SHFMLU0UQNQTUBS7AGQOJ68Z93SGEKQT7SL8EL3TBTA96
x-amz-crc32: 80314722
content-length: 99
date: Thu, 31 Dec 2026 20:14:15 GMT

{
  "Item": {
    "OrderId": {
      "S": "o-1"
    },
    "Status": {
      "S": "NEW"
    },
    "CustomerId": {
      "S": "c-1"
    },
    "Total": {
      "N": "42.5"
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
X-Amz-Date: 20261231T201415Z
Content-Length: 229
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: L3LHCGLYNP6AIADNH5Z0XHFKCD1M49X38OSEMS6WE1V44706K1UM
x-amz-crc32: 2958391383
content-length: 109
date: Thu, 31 Dec 2026 20:14:15 GMT

{
  "Attributes": {
    "OrderId": {
      "S": "o-1"
    },
    "Status": {
      "S": "SHIPPED"
    },
    "CustomerId": {
      "S": "c-1"
    },
    "Total": {
      "N": "42.5"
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
X-Amz-Date: 20261231T201415Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 4RM3E7M4US8TZBZD24QUG6DIP59Z674HYYQOYKF5CUBCAQMF50HQ
x-amz-crc32: 779306788
content-length: 133
date: Thu, 31 Dec 2026 20:14:15 GMT

{
  "Items": [
    {
      "OrderId": {
        "S": "o-1"
      },
      "Status": {
        "S": "SHIPPED"
      },
      "CustomerId": {
        "S": "c-1"
      },
      "Total": {
        "N": "42.5"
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
X-Amz-Date: 20261231T201415Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: Y6HYFPMI9KYOQWMTYX5RHCHT632UT5A2O2ZLNRMPVIRIJHTP4KJ4
x-amz-crc32: 396270901
content-length: 120
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "Orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: KU9ZT2Z07X1SAS41822S5AQWONQ9ON17HNOPBVDYUZHFE9N1LKHV
x-amz-crc32: 3151560436
content-length: 933
date: Thu, 31 Dec 2026 20:14:15 GMT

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
    "CreationDateTime": 1798748053.202,
    "ProvisionedThroughput": {
      "NumberOfDecreasesToday": 0,
      "ReadCapacityUnits": 0,
      "WriteCapacityUnits": 0
    },
    "TableSizeBytes": 0,
    "ItemCount": 0,
    "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:table/Orders",
    "TableId": "f99697a5-fc06-4df0-ae09-382689c03e3a",
    "BillingModeSummary": {
      "BillingMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1798748053.202
    },
    "TableThroughputModeSummary": {
      "TableThroughputMode": "PAY_PER_REQUEST",
      "LastUpdateToPayPerRequestDateTime": 1798748053.202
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
X-Amz-Date: 20261231T201415Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: P6RB9046E0ID2EEO65F4VF5Z0PIOSAQ77MOVVCYOCB2M5NR32EKZ
x-amz-crc32: 2050133913
content-length: 141
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: RJE0ZS8YLGNCQJ231SRCLSC14SA2SU9JOFHS2WZ8N4L684NGXQXP
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: XEE4RGSA3EGXK37C1ECKNT5R3CLIUB4RVR8PKDPG855CIAQ1HFFJ
x-amz-crc32: 3101795386
content-length: 179
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "BackupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: UBMJ6EMR7H5UYXFGE432QGLEDWIQLYGMIBGD3U5Y2NC6OUSTKJKR
x-amz-crc32: 79288739
content-length: 105
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: NXS0Q2G9CGCDL1FSDSG3ZCVJ6YBI9FFA4RHRXOT0NUGZYO5NY0MA
x-amz-crc32: 3046658788
content-length: 275
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: D4USP7M2FMMIBJWHA2TRJW00DFZHSVSTC3PJHSSQEBVQCWNOH87L
x-amz-crc32: 4251507980
content-length: 209
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "BackupArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: NZK1IT0I328XMU00HB9GBKKE2LV8F1C4FO8IJG45VKR93OGDJR3P
x-amz-crc32: 2621702438
content-length: 89
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: DPD4ZF23CT28L0OQNGZ2JZL3MQSSW5S13DAO9WOSQYGWRC1QWHB7
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: GK3UALAYLQDUH6ZEJPHO1AQP8PUPXK5ME9SDVK2YNHCM47AHGK5G
x-amz-crc32: 1287011363
content-length: 214
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: IJ03CGK7HDJKWFAP16BM0EKPTOZ6FRTNMUBYOX0XIY4R0MPNX159
x-amz-crc32: 203954860
content-length: 138
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "BackupArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 9H8AIIV96FDNQXU81Z2KC1CBL99ABV6NU3INFQMWA50MHVOSOTNZ
x-amz-crc32: 2621702438
content-length: 89
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: DE36P56JP31L9EPLPEVR51XREHSIV80BBBKLRLGU3OL0UHO5Z9OG
x-amz-crc32: 79288739
content-length: 105
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: VL2QF48EW00RR5SIY2NCG43SSLTN40Y13023ULGA9HX45XUZ1PRX
x-amz-crc32: 203954860
content-length: 138
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: CSC6WOK5A49I53401CSBSPNO47KYACV4I5KUZGHIXBKIHWRYQUAL
x-amz-crc32: 338333978
content-length: 72
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ExportArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: EDOMY4O4Z0X6J567E858AS39APW9042CU0IYSIAYG8A4HXJ0U9V3
x-amz-crc32: 1385714698
content-length: 89
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GlobalTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: V29QEU3TG7ZQSXZYTYSAZNV7L9VODHY9P15WUDBAJYW976BKP90U
x-amz-crc32: 1707832236
content-length: 160
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GlobalTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: NHRIGQMOPEDFZREN6EYQYDQEMQGVE3JFVXRC0CXD49B6FL7P17U7
x-amz-crc32: 2610105866
content-length: 136
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ImportArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: R0YWHPIGWPRLYMDGGDKD4JHLU73PGZIWQST9QR1DPI2H7YT9BGET
x-amz-crc32: 2285072642
content-length: 89
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 6468HM7TNX4QR5FKJBXYSODBLLD9ADX7TOEXJ4367UOK3DY9C4S3
x-amz-crc32: 203954860
content-length: 138
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: NO9ZZ3B4L3F5KQMNCSKCURD4ROA05NVY1APM07VV1WBMUAHWGIB5
x-amz-crc32: 3062975651
content-length: 143
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: HUGQTQBBG5JWTW3G73DT0FOIR7PIKOKT3B2ESGFGAKW9AQE4AEIA
x-amz-crc32: 203954860
content-length: 138
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: XGA9XX5YJMYQAFNSNNGDW51O7J4J6YF3TEMW2E41H4N0EH8BQEW2
x-amz-crc32: 312258189
content-length: 133
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 2PYCQVJ91INZVSMHEM0K73VXID1JX1IMHYQBK5LRZ9EHMT6Y83Q9
x-amz-crc32: 203954860
content-length: 138
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: J0J65J2WCYVL48G1TQ7WP4OG6HUFLFNWYZS8KH308UMHBGU7SIF6
x-amz-crc32: 203954860
content-length: 138
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 43809LR5BNLQK750ZH9OA10WB6AENJFCBBODJ09UJECE76KIKICC
x-amz-crc32: 203954860
content-length: 138
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Statement": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: ZRDHKYTZDHFTJVGYL31AC40M1CZPPCZM55LFWXV2IJ8R1HOGZWRK
x-amz-crc32: 4234718714
content-length: 147
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: WRA1FLMPFGJIY7CSLGB25UDKMWPLJEGUU6L9TO4S9F9U9LTA0BIA
x-amz-crc32: 3727717423
content-length: 191
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example",
  "ClientToken": "7fce3ed0-7599-42b3-be6f-04dce385c640",
  "S3Bucket": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: AGGED97MQ3S1RE3XF7HJK3CGSX7PCKA70010OV02AS1D6AWYRXY4
x-amz-crc32: 3710824205
content-length: 106
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 3Q8TRGO0ET2VDCD9FOOP9U051UE1HUZKZ5R3QSBM59HCDIWWTBRM
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: Z27EX2B2U9SMRMFSAOKLOM8HBLCPK606I27AQN49WYA0VNVWJQ1J
x-amz-crc32: 1287011363
content-length: 214
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 306
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: DBFN8SCLOHS8OJHUS11RE15092BU2BHRD8R1XEYAGCC6SXL7QG7U
x-amz-crc32: 4251507980
content-length: 209
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: IYL3W8GTFZ4L6GSJOMK3E25TBVYXQWIQ1OZ785BZC809UKL6Z0EL
x-amz-crc32: 1411314939
content-length: 22
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: XH3RAZRP0B4643KJSDN3HHFO1BT16MMALL4LDA0HSFGWZ4MHKKLT
x-amz-crc32: 3356066316
content-length: 32
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: DRN9Q6TV66UH7GWZKOSENBL1J5BS4A4ET3EURCZD1GREXF4JCTZX
x-amz-crc32: 2686160312
content-length: 35
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 3ATFOO25OWC5CUWAC3I94T2MBM4OEPZJE9H3K25YRWWLI96A8WVO
x-amz-crc32: 3102986012
content-length: 22
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: WY6P2POH0Z5X5AC2FXXHXEK9C17L8LZSROBXLCXBNRI8I5HXWML4
x-amz-crc32: 72925925
content-length: 19
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: LAN9AS3BTRJIO5BS84TKFPAZ5V7X5TKIM1WAEDATVZRN73RZJGQS
x-amz-crc32: 2490712219
content-length: 24
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: MQEARRM0LIJWMKLS19IMUFFHO1UG0GWQEGKSYCU05T9BPNOGQI5V
x-amz-crc32: 1848568431
content-length: 25
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: XHE0CYMGHVTLU1MQOXVN94SEIJS7F8I4ODC2S3C86T67K3Q2J1KS
x-amz-crc32: 1287011363
content-length: 214
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 15XE7GTENMZLWW68R63IZUJI1VVUWY04525Q4IKDYLH9QWR7QSV0
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example",
  "Policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: N3VK8OWXTLA0ODRQH95C1V9BLOZJ4C0VAAVR1Q0PACDRRTNJ09NA
x-amz-crc32: 1287011363
content-length: 214
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 9U0KOST7ULREIH8X830QG4NGM82D1QKIWYXIBUQQJB1VK7K7VAT7
x-amz-crc32: 2570445832
content-length: 165
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TargetTableName": "example",
  "BackupArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: NGAF7MSX5EGEF3LZ0KHD2YQGEJHYDAV0G06THKZKG15QHO7CZVAQ
x-amz-crc32: 2621702438
content-length: 89
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TargetTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: VVW6TRSFLX7AUJ1EA92FLQC2MS8ZILAQMVDONMPV5NZVJCY5WAG3
x-amz-crc32: 2258547525
content-length: 172
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: AMRMTACOE2VZ3ZAFY267E4U2TO6QJCNB77MOVQ2FZBRMTLQ6BR4U
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 8N58FDMJBRLCZSEWC6AV669DA4X21EL2DITJP96598ZJ7EARC88P
x-amz-crc32: 1514290548
content-length: 190
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 9D7D5WQ98BS445VO1H3V59492ORI2191I83XAU1X3QINLRIM66ZF
x-amz-crc32: 34597615
content-length: 296
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: G2FGOVG8XG0YXIJ7FL1MCYMATUPOA9BCD3U3RY99CECPFDJ5JI7D
x-amz-crc32: 1287011363
content-length: 214
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 05OKVPEQK4OIKJKGYR3KGYIKNR9A06F0XOG70P7IG8QEKK2LUB55
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: UJ26USS0PIEXS2F4JU0WUFVKLILMSOQQNOA2Q5SLPFM4JNI8538U
x-amz-crc32: 3962908076
content-length: 235
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: RNNIX5F28H9LUF192ESQLBYTTV2L1SMEF9NBTRIJOF03NX4YKC1Y
x-amz-crc32: 1287011363
content-length: 214
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: SZ869GXQ9GJBJQYZEP4OZCIAHFR1BIIJ8K2NYX8IAKNXCBMWB4SR
x-amz-crc32: 79288739
content-length: 105
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "ContributorInsightsAction": "ENABLE"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: SD0PA40YQEJHYQWCC7E8TL4RM5NTF58MVALNHDM1HSSJOUJBZPI1
x-amz-crc32: 203954860
content-length: 138
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: X9IPG9G9BFFVLODW6UXJGZQV251SJFM0IIFWCDEHKWEMKSUBG74L
x-amz-crc32: 1707832236
content-length: 160
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GlobalTableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: 6B02MC6836C7F2AC9A69WCR6LGN107Z7R4ZLATGE0EFUAFB67DL1
x-amz-crc32: 2610105866
content-length: 136
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 51L7ONXVH279MFRZ0PTI59WYB5HXX4WC0FVN2CR749SLPVIU61U3
x-amz-crc32: 3737639027
content-length: 112
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example",
  "StreamArn": "arn:aws:dynamodb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: SH7C62ASMMAUUACFXDVZOXKVKYR73GCUPRJLE9K6J8G5SK1RW4G0
x-amz-crc32: 203954860
content-length: 138
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: XFMZRUSRH1PT2Y0PKUK3NC99KO4UJOH7NWUELA7RAPVDEXHV6U13
x-amz-crc32: 1658647735
content-length: 367
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TableName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
x-amzn-requestid: DL82ZRPSN635QC5QRH19G8WCURO1W3D71T3VKMDIN165UEGAEZNM
x-amz-crc32: 312258189
content-length: 133
date: Thu, 31 Dec 2026 20:14:15 GMT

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
X-Amz-Date: 20261231T201415Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dynamodb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: AVZEWK25M8ORBAWXOW9O1NW7M73IDX11R3CPFPLTGJJ934EQW5ZA
x-amz-crc32: 203954860
content-length: 138
date: Thu, 31 Dec 2026 20:14:15 GMT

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
