# AWS Lambda

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Lambda`
- **sigv4 signing name:** `lambda`
- **Endpoint prefix:** `lambda`
- **ARN namespace:** `lambda`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `lambda`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListFunctions`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:lambda" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/2015-03-31/functions'
```

## End-to-end walkthrough

Create a role and a Python function from a zip, invoke it, publish a version, alias it, then delete the function and the role. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. AWS Identity and Access Management: CreateRole

The execution role Lambda assumes to run the function.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 294
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRole
&Version=2010-05-08
&RoleName=docs-demo-lambda
&AssumeRolePolicyDocument=%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22lambda.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 828
date: Thu, 03 Dec 2026 17:02:07 GMT

<CreateRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateRoleResult>
    <Role xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <RoleName>docs-demo-lambda</RoleName>
      <RoleId>AROABGXEQES5NRCCJJWAN</RoleId>
      <Arn>arn:aws:iam::000000000000:role/docs-demo-lambda</Arn>
      <CreateDate>2026-12-03T17:02:07.88Z</CreateDate>
      <AssumeRolePolicyDocument>%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22lambda.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D</AssumeRolePolicyDocument>
      <MaxSessionDuration>3600</MaxSessionDuration>
      <Tags></Tags>
      <RoleLastUsed></RoleLastUsed>
    </Role>
  </CreateRoleResult>
  <ResponseMetadata>
    <RequestId>a795392b-4e63-4837-a71b-e1d5e0303f29</RequestId>
  </ResponseMetadata>
</CreateRoleResponse>
```

### 2. CreateFunction

`ZipFile` is the deployment package, base64: one `index.py` with a `handler` function.

**Request**

```http
POST /2015-03-31/functions HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Content-Length: 493
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "FunctionName": "docs-demo-hello",
  "Runtime": "python3.13",
  "Handler": "index.handler",
  "Role": "arn:aws:iam::000000000000:role/docs-demo-lambda",
  "Code": {
    "ZipFile": "UEsDBBQAAAAAAAAAIVw4cK+VTgAAAE4AAAAIAAAAaW5kZXgucHlkZWYgaGFuZGxlcihldmVudCwgY29udGV4dCk6CiAgICByZXR1cm4geydoZWxsbyc6IGV2ZW50LmdldCgnbmFtZScsICd3b3JsZCcpfQpQSwECFAMUAAAAAAAAACFcOHCvlU4AAABOAAAACAAAAAAAAAAAAAAAgAEAAAAAaW5kZXgucHlQSwUGAAAAAAEAAQA2AAAAdAAAAAAA"
  },
  "Timeout": 10,
  "MemorySize": 256,
  "Environment": {
    "Variables": {
      "STAGE": "docs"
    }
  }
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: aab14c69-5cf4-4987-9a59-27847096f3df
content-length: 998
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "FunctionName": "docs-demo-hello",
  "FunctionArn": "arn:aws:lambda:us-east-1:000000000000:function:docs-demo-hello",
  "Runtime": "python3.13",
  "Role": "arn:aws:iam::000000000000:role/docs-demo-lambda",
  "Handler": "index.handler",
  "CodeSize": 192,
  "Description": "",
  "Timeout": 10,
  "MemorySize": 256,
  "LastModified": "2026-12-03T17:02:07.903+0000",
  "CodeSha256": "0oNZ3Fy5ryRRRb+bplwSz/ECtV7F+HKGPt7wNPzBOvM=",
  "Version": "$LATEST",
  "Environment": {
    "Variables": {
      "STAGE": "docs"
    }
  },
  "TracingConfig": {
    "Mode": "PassThrough"
  },
  "RevisionId": "332a577a-c07d-4e53-8d42-70cff4d3b659",
  "State": "Pending",
  "StateReason": "The function is being created.",
  "StateReasonCode": "Creating",
  "PackageType": "Zip",
  "Architectures": [
    "x86_64"
  ],
  "EphemeralStorage": {
    "Size": 512
  },
  "SnapStart": {
    "ApplyOn": "None",
    "OptimizationStatus": "Off"
  },
  "RuntimeVersionConfig": {
    "RuntimeVersionArn": "arn:aws:lambda:us-east-1::runtime:edb69ff3853fc9bc9dc8046ce3f2997441abac0939cd4629dbaad5f30f62f33b"
  },
  "LoggingConfig": {
    "LogFormat": "Text",
    "LogGroup": "/aws/lambda/docs-demo-hello"
  }
}
```

### 3. GetFunction

The configuration, and a presigned link to the code.

**Request**

```http
GET /2015-03-31/functions/docs-demo-hello HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170207Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 0d4648fc-bd14-41b3-9b4d-8e56249ffbd8
content-length: 1455
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "Configuration": {
    "FunctionName": "docs-demo-hello",
    "FunctionArn": "arn:aws:lambda:us-east-1:000000000000:function:docs-demo-hello",
    "Runtime": "python3.13",
    "Role": "arn:aws:iam::000000000000:role/docs-demo-lambda",
    "Handler": "index.handler",
    "CodeSize": 192,
    "Description": "",
    "Timeout": 10,
    "MemorySize": 256,
    "LastModified": "2026-12-03T17:02:07.903+0000",
    "CodeSha256": "0oNZ3Fy5ryRRRb+bplwSz/ECtV7F+HKGPt7wNPzBOvM=",
    "Version": "$LATEST",
    "Environment": {
      "Variables": {
        "STAGE": "docs"
      }
    },
    "TracingConfig": {
      "Mode": "PassThrough"
    },
    "RevisionId": "332a577a-c07d-4e53-8d42-70cff4d3b659",
    "State": "Pending",
    "StateReason": "The function is being created.",
    "StateReasonCode": "Creating",
    "PackageType": "Zip",
    "Architectures": [
      "x86_64"
    ],
    "EphemeralStorage": {
      "Size": 512
    },
    "SnapStart": {
      "ApplyOn": "None",
      "OptimizationStatus": "Off"
    },
    "RuntimeVersionConfig": {
      "RuntimeVersionArn": "arn:aws:lambda:us-east-1::runtime:edb69ff3853fc9bc9dc8046ce3f2997441abac0939cd4629dbaad5f30f62f33b"
    },
    "LoggingConfig": {
      "LogFormat": "Text",
      "LogGroup": "/aws/lambda/docs-demo-hello"
    }
  },
  "Code": {
    "RepositoryType": "S3",
    "Location": "https://127.0.0.1:9297/awslambda-us-east-1-tasks/snapshots/000000000000/docs-demo-hello-332a577a-c07d-4e53-8d42-70cff4d3b659?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Credential=<access-key-id>%2F20261203%2Fus-east-1%2Flambda%2Faws4_request&X-Amz-Date=20261203T170207Z&X-Amz-Expires=600&X-Amz-SignedHeaders=host&X-Amz-Signature=6aeb3010b508576e48fe1f4046d123d5e5bcd0740ea7ece054c28587c0b8eb4d"
  }
}
```

### 4. Invoke

A synchronous call; the payload is the event.

**Request**

```http
POST /2015-03-31/functions/docs-demo-hello/invocations HTTP/1.1
Content-Type: application/octet-stream
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 15
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "docs"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amz-executed-version: $LATEST
x-amzn-requestid: 9743b41e-17e9-468c-a1fd-a92fd98caf1a
content-length: 17
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "hello": "docs"
}
```

### 5. PublishVersion

An immutable snapshot of the code and configuration.

**Request**

```http
POST /2015-03-31/functions/docs-demo-hello/versions HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Description": "first release"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 717cb7c7-22f9-49a3-9560-c720bd8534f0
content-length: 962
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "FunctionName": "docs-demo-hello",
  "FunctionArn": "arn:aws:lambda:us-east-1:000000000000:function:docs-demo-hello:1",
  "Runtime": "python3.13",
  "Role": "arn:aws:iam::000000000000:role/docs-demo-lambda",
  "Handler": "index.handler",
  "CodeSize": 192,
  "Description": "first release",
  "Timeout": 10,
  "MemorySize": 256,
  "LastModified": "2026-12-03T17:02:07.903+0000",
  "CodeSha256": "0oNZ3Fy5ryRRRb+bplwSz/ECtV7F+HKGPt7wNPzBOvM=",
  "Version": "1",
  "Environment": {
    "Variables": {
      "STAGE": "docs"
    }
  },
  "TracingConfig": {
    "Mode": "PassThrough"
  },
  "RevisionId": "7b2ebf70-12a1-4a68-8cc2-1aad0209c2cb",
  "State": "Active",
  "LastUpdateStatus": "Successful",
  "PackageType": "Zip",
  "Architectures": [
    "x86_64"
  ],
  "EphemeralStorage": {
    "Size": 512
  },
  "SnapStart": {
    "ApplyOn": "None",
    "OptimizationStatus": "Off"
  },
  "RuntimeVersionConfig": {
    "RuntimeVersionArn": "arn:aws:lambda:us-east-1::runtime:edb69ff3853fc9bc9dc8046ce3f2997441abac0939cd4629dbaad5f30f62f33b"
  },
  "LoggingConfig": {
    "LogFormat": "Text",
    "LogGroup": "/aws/lambda/docs-demo-hello"
  }
}
```

### 6. CreateAlias

A stable name that points at a version, for callers and deployments.

**Request**

```http
POST /2015-03-31/functions/docs-demo-hello/aliases HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Name": "live",
  "FunctionVersion": "1"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: eee574f9-bc04-4f33-bf4f-0cfbdb85c9b0
content-length: 187
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "AliasArn": "arn:aws:lambda:us-east-1:000000000000:function:docs-demo-hello:live",
  "Name": "live",
  "FunctionVersion": "1",
  "Description": "",
  "RevisionId": "89fda536-1a5f-497c-8aa0-660696c32bd9"
}
```

### 7. ListFunctions

**Request**

```http
GET /2015-03-31/functions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 3bc0ca3e-cbf9-4e11-a2c1-12aa5225e1c0
content-length: 774
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "Functions": [
    {
      "FunctionName": "docs-demo-hello",
      "FunctionArn": "arn:aws:lambda:us-east-1:000000000000:function:docs-demo-hello",
      "Runtime": "python3.13",
      "Role": "arn:aws:iam::000000000000:role/docs-demo-lambda",
      "Handler": "index.handler",
      "CodeSize": 192,
      "Description": "",
      "Timeout": 10,
      "MemorySize": 256,
      "LastModified": "2026-12-03T17:02:07.903+0000",
      "CodeSha256": "0oNZ3Fy5ryRRRb+bplwSz/ECtV7F+HKGPt7wNPzBOvM=",
      "Version": "$LATEST",
      "Environment": {
        "Variables": {
          "STAGE": "docs"
        }
      },
      "TracingConfig": {
        "Mode": "PassThrough"
      },
      "RevisionId": "88d8941c-3399-42ca-ae5a-bf6842e053fa",
      "PackageType": "Zip",
      "Architectures": [
        "x86_64"
      ],
      "EphemeralStorage": {
        "Size": 512
      },
      "SnapStart": {
        "ApplyOn": "None",
        "OptimizationStatus": "Off"
      },
      "LoggingConfig": {
        "LogFormat": "Text",
        "LogGroup": "/aws/lambda/docs-demo-hello"
      }
    }
  ]
}
```

### 8. DeleteFunction

Deletes every version and alias.

**Request**

```http
DELETE /2015-03-31/functions/docs-demo-hello HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
content-type: application/json
x-amzn-requestid: 44835d63-bb64-4257-ac3e-22ba1187ee56
content-length: 2
date: Thu, 03 Dec 2026 17:02:08 GMT
```

### 9. AWS Identity and Access Management: DeleteRole

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRole
&Version=2010-05-08
&RoleName=docs-demo-lambda
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Thu, 03 Dec 2026 17:02:08 GMT

<DeleteRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteRoleResult></DeleteRoleResult>
  <ResponseMetadata>
    <RequestId>8414b3a3-e3ce-4174-b7a6-3b9b005cdcd7</RequestId>
  </ResponseMetadata>
</DeleteRoleResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 91 operations, 8 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AddLayerVersionPermission

Adds permissions to the resource-based policy of a version of an Lambda layer.

```http
POST /2018-10-31/layers/example/versions/1/policy HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "StatementId": "example",
  "Action": "example",
  "Principal": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0f0f2695-8d05-471a-9ce8-a16ad1efc9d0
content-length: 377
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'action' failed to satisfy constraint: Member must satisfy regular expression pattern: lambda:GetLayerVersion; Value 'example' at 'principal' failed to satisfy constraint: Member must satisfy regular expression pattern: \\d{12}|\\*|arn:(aws[a-zA-Z-]*):iam::\\d{12}:root",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### AddPermission

Grants a principal permission to use a function.

```http
POST /2015-03-31/functions/example/policy HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "StatementId": "example",
  "Action": "example",
  "Principal": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a100d924-3fa2-476b-8d19-15a51ddae592
content-length: 227
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'action' failed to satisfy constraint: Member must satisfy regular expression pattern: (lambda:[*]|lambda:[a-zA-Z]+|[*])",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CheckpointDurableExecution

Saves the progress of a durable function execution during runtime.

```http
POST /2025-12-01/durable-executions/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample/checkpoint HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "CheckpointToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 6705fe3a-a906-436c-a80c-d3351ea6535e
content-length: 419
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'durableExecutionArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:([a-zA-Z0-9-]+):lambda:([a-zA-Z0-9-]+):(\\d{12}):function:([a-zA-Z0-9_-]+):(\\$LATEST(?:\\.PUBLISHED)?|[0-9]+)/durable-execution/([a-zA-Z0-9_-]+)/([a-zA-Z0-9_-]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateAlias

Creates an alias for a Lambda Event Function version.

```http
POST /2015-03-31/functions/example/aliases HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Name": "example",
  "FunctionVersion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: decea59e-4b37-4370-b7de-b9f2b7e6ff97
content-length: 236
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'functionVersion' failed to satisfy constraint: Member must satisfy regular expression pattern: (\\$LATEST(\\.PUBLISHED)?|[0-9]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-createalias) for a successful call.

### CreateCapacityProvider

Creates a capacity provider that manages compute resources for Lambda Event Functions

```http
POST /2025-11-30/capacity-providers HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 215
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "CapacityProviderName": "example",
  "VpcConfig": {
    "SubnetIds": [
      "example"
    ],
    "SecurityGroupIds": [
      "example"
    ]
  },
  "PermissionsConfig": {
    "CapacityProviderOperatorRoleArn": "arn:aws:lambda:us-east-1:000000000000:example/example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d5e2b907-e743-4214-a0a6-569103b08d2f
content-length: 957
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value '[example]' at 'vpcConfig.subnetIds' failed to satisfy constraint: Member must satisfy constraint: [Member must have length less than or equal to 1024, Member must have length greater than or equal to 0, Member must satisfy regular expression pattern: subnet-[0-9a-z]*, Member must not be null]; Value '[example]' at 'vpcConfig.securityGroupIds' failed to satisfy constraint: Member must satisfy constraint: [Member must have length less than or equal to 1024, Member must have length greater than or equal to 0, Member must satisfy regular expression pattern: sg-[0-9a-zA-Z]*, Member must not be null]; Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'permissionsConfig.capacityProviderOperatorRoleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*)?:iam::\\d{12}:role/?[a-zA-Z_0-9+=,.@\\-_/]+",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateCodeSigningConfig

Creates a code signing configuration.

```http
POST /2020-04-22/code-signing-configs HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "AllowedPublishers": {
    "SigningProfileVersionArns": [
      "example"
    ]
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 597ea065-418c-43d8-be10-97321416ed3a
content-length: 511
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value '[example]' at 'allowedPublishers.signingProfileVersionArns' failed to satisfy constraint: Member must satisfy constraint: [Member must have length less than or equal to 10000, Member must have length greater than or equal to 0, Member must satisfy regular expression pattern: arn:(aws[a-zA-Z0-9-]*):([a-zA-Z0-9\\-])+:((eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1})?:(\\d{12})?:(.*), Member must not be null]",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateEventSourceMapping

Creates a mapping between an event source and an Lambda Event Function.

```http
POST /2015-03-31/event-source-mappings HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "FunctionName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: InvalidParameterValueException
x-amzn-requestid: ee7c3bf6-bf8b-4212-9ffd-18e8ffe0d224
content-length: 184
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "Exactly one of EventSourceArn and SelfManagedEventSource must be specified to name the event source of the mapping",
  "Type": "User"
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### CreateFunction

Creates a Lambda Event Function.

```http
POST /2015-03-31/functions HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "FunctionName": "example",
  "Role": "example",
  "Code": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 8253593b-46cd-4abe-8801-b8fae34eb600
content-length: 255
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'role' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*)?:iam::\\d{12}:role/?[a-zA-Z_0-9+=,.@\\-_/]+",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createfunction) for a successful call.

### CreateFunctionUrlConfig

Creates a Lambda function URL with the specified configuration parameters.

```http
POST /2021-10-31/functions/example/url HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "AuthType": "NONE"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 381724d0-01c3-42fb-b1d7-582cc0ce3c0a
content-length: 88
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function does not exist",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteAlias

Deletes a Lambda Event Function alias.

```http
DELETE /2015-03-31/functions/example/aliases/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 5db80ca2-a883-4c5b-870d-7888f8d8e842
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteCapacityProvider

Deletes a capacity provider.

```http
DELETE /2025-11-30/capacity-providers/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: db33e262-d7c6-4903-bc43-51fac1aec155
content-length: 181
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Capacity provider not found: example. Check that the ARN is correct and the capacity provider exists in this Region.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteCodeSigningConfig

Deletes the code signing configuration.

```http
DELETE /2020-04-22/code-signing-configs/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b0673770-371a-457b-8dff-c5bd74574ac2
content-length: 381
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'codeSigningConfigArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*)?:lambda:(eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1}:\\d{12}:code-signing-config:csc-[a-z0-9]{17}",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteDurableExecution

Deletes a completed Lambda durable execution and its data.

```http
DELETE /2025-12-01/durable-executions/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: f42e58dc-6294-42d9-acf6-d7797e980a84
content-length: 419
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'durableExecutionArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:([a-zA-Z0-9-]+):lambda:([a-zA-Z0-9-]+):(\\d{12}):function:([a-zA-Z0-9_-]+):(\\$LATEST(?:\\.PUBLISHED)?|[0-9]+)/durable-execution/([a-zA-Z0-9_-]+)/([a-zA-Z0-9_-]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteEventSourceMapping

Deletes an event source mapping.

```http
DELETE /2015-03-31/event-source-mappings/examplexxxxxxxxxxxxxxxxxxxxxxxxxxxxx HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 2611fd8d-119b-428e-9efb-e59417363151
content-length: 107
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The resource you requested does not exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFunction

Deletes a Lambda Event Function.

```http
DELETE /2015-03-31/functions/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: fd0d9691-ddf9-4d7f-9b47-9aba67971956
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#8-deletefunction) for a successful call.

### DeleteFunctionCodeSigningConfig

Removes the code signing configuration from the function.

```http
DELETE /2020-06-30/functions/example/code-signing-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 5f1eeb02-99ed-41ce-a319-293e0faaa55d
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFunctionConcurrency

Removes a concurrent execution limit from a Lambda Event Function.

```http
DELETE /2017-10-31/functions/example/concurrency HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 798428a0-f9e3-4708-b655-a0e4af5ff7cf
content-length: 147
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example:$LATEST",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFunctionEventInvokeConfig

Deletes the configuration for asynchronous invocation for a function, version, or alias.

```http
DELETE /2019-09-25/functions/example/event-invoke-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 33bd59d2-a40f-4a03-9239-295900de74ef
content-length: 92
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The function doesn't exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFunctionUrlConfig

Deletes a Lambda function URL.

```http
DELETE /2021-10-31/functions/example/url HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: e0870c73-35cc-401c-aab6-51b1ac2afba7
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteLayerVersion

Deletes a version of an Lambda layer.

```http
DELETE /2018-10-31/layers/example/versions/1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 204 No Content
content-type: application/json
x-amzn-requestid: 71fb4a27-905d-4bf7-b5c4-b7cdae810597
date: Thu, 03 Dec 2026 17:02:08 GMT
```

Accepted: the emulator answered `204 No Content` even with placeholder values.

### DeleteProvisionedConcurrencyConfig

Deletes the provisioned concurrency configuration for a function.

```http
DELETE /2019-09-30/functions/example/provisioned-concurrency?Qualifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 3899a059-411e-4a50-9e51-692dab41ef51
content-length: 147
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteResourcePolicy

Deletes a resource-based policy from a Lambda resource.

```http
DELETE /2026-07-09/resource-policy/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1508c143-e11a-4c22-a36c-d73b8b9ca084
content-length: 431
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'resourceArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*)?:lambda:(eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1}:\\d{12}:(function:[a-zA-Z0-9-_]+(:(\\$LATEST(\\.PUBLISHED)?|[a-zA-Z0-9-_])+)?|runtime/[a-zA-Z0-9-_./]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetAccountSettings

Retrieves details about your account's limits and usage in an Amazon Web Services Region.

```http
GET /2016-08-19/account-settings HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: b41fdae2-789e-49c9-9174-6e78c8d7d214
content-length: 261
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "AccountLimit": {
    "TotalCodeSize": 80530636800,
    "CodeSizeUnzipped": 262144000,
    "CodeSizeZipped": 52428800,
    "ConcurrentExecutions": 1000,
    "UnreservedConcurrentExecutions": 1000
  },
  "AccountUsage": {
    "TotalCodeSize": 0,
    "FunctionCount": 0
  },
  "HasFunctionWithDeprecatedRuntime": false
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetAlias

Returns details about a Lambda Event Function alias.

```http
GET /2015-03-31/functions/example/aliases/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 07144dcc-5a19-428c-bd0a-1646ac4eda95
content-length: 150
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Cannot find alias arn: arn:aws:lambda:us-east-1:000000000000:function:example:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCapacityProvider

Retrieves information about a specific capacity provider, including its configuration, state, and associated resources.

```http
GET /2025-11-30/capacity-providers/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 2c1317b1-0350-4484-8a00-e95a52b5d2c9
content-length: 237
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Capacity provider not found: arn:aws:lambda:us-east-1:000000000000:capacity-provider:example. Check that the ARN is correct and the capacity provider exists in this Region.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCodeSigningConfig

Returns information about the specified code signing configuration.

```http
GET /2020-04-22/code-signing-configs/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0ea5f957-303b-4c68-8a8f-4f71676f164f
content-length: 381
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'codeSigningConfigArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*)?:lambda:(eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1}:\\d{12}:code-signing-config:csc-[a-z0-9]{17}",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetDurableExecution

Retrieves detailed information about a specific durable execution, including its current status, input payload, result or error information, and execution metadata such as start time and usage statistics.

```http
GET /2025-12-01/durable-executions/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 721bd2e9-0ee8-45a6-8018-01bb454036a5
content-length: 419
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'durableExecutionArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:([a-zA-Z0-9-]+):lambda:([a-zA-Z0-9-]+):(\\d{12}):function:([a-zA-Z0-9_-]+):(\\$LATEST(?:\\.PUBLISHED)?|[0-9]+)/durable-execution/([a-zA-Z0-9_-]+)/([a-zA-Z0-9_-]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetDurableExecutionHistory

Retrieves the execution history for a durable execution, showing all the steps, callbacks, and events that occurred during the execution.

```http
GET /2025-12-01/durable-executions/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample/history HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 69b7613c-9fe7-4d52-9560-8859125b688f
content-length: 419
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'durableExecutionArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:([a-zA-Z0-9-]+):lambda:([a-zA-Z0-9-]+):(\\d{12}):function:([a-zA-Z0-9_-]+):(\\$LATEST(?:\\.PUBLISHED)?|[0-9]+)/durable-execution/([a-zA-Z0-9_-]+)/([a-zA-Z0-9_-]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetDurableExecutionState

Retrieves the current execution state required for the replay process during durable function execution.

```http
GET /2025-12-01/durable-executions/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample/state?CheckpointToken=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: ac9fc3ee-43e0-4e0b-a764-75ae1ed06483
content-length: 419
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'durableExecutionArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:([a-zA-Z0-9-]+):lambda:([a-zA-Z0-9-]+):(\\d{12}):function:([a-zA-Z0-9_-]+):(\\$LATEST(?:\\.PUBLISHED)?|[0-9]+)/durable-execution/([a-zA-Z0-9_-]+)/([a-zA-Z0-9_-]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetEventSourceMapping

Returns details about an event source mapping.

```http
GET /2015-03-31/event-source-mappings/examplexxxxxxxxxxxxxxxxxxxxxxxxxxxxx HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 401bb69a-778b-4313-bcc3-6118c623a70f
content-length: 107
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The resource you requested does not exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFunction

Returns information about a Lambda Event Function or function version, with a link to download the deployment package that's valid for 10 minutes.

```http
GET /2015-03-31/functions/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: e77b940c-167b-4248-9bc7-3fafb2dd4122
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-getfunction) for a successful call.

### GetFunctionCodeSigningConfig

Returns the code signing configuration for the specified function.

```http
GET /2020-06-30/functions/example/code-signing-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 5e621489-0044-4fd4-9e4a-7a1fccf647df
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFunctionConcurrency

Returns details about the reserved concurrency configuration for a function.

```http
GET /2019-09-30/functions/example/concurrency HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 43c26c66-4a13-4a1e-bd94-3b5713542053
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFunctionConfiguration

Returns the version-specific settings of a Lambda Event Function or version.

```http
GET /2015-03-31/functions/example/configuration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: b6d1e9f3-c552-4ae4-9bef-217758579b87
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFunctionEventInvokeConfig

Retrieves the configuration for asynchronous invocation for a function, version, or alias.

```http
GET /2019-09-25/functions/example/event-invoke-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: c26d8f52-cc96-4946-83d8-3419e8be7fd8
content-length: 92
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The function doesn't exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFunctionRecursionConfig

Returns your function's recursive loop detection configuration.

```http
GET /2024-08-31/functions/example/recursion-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 22344ce0-86da-432a-a040-054832fd1452
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFunctionScalingConfig

Retrieves the scaling configuration for a Lambda Managed Instances function.

```http
GET /2025-11-30/functions/example/function-scaling-config?Qualifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5802eacb-93b6-4fe8-a6f5-887310c05b90
content-length: 227
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'qualifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (\\$LATEST\\.PUBLISHED|[0-9]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetFunctionUrlConfig

Returns details about a Lambda function URL.

```http
GET /2021-10-31/functions/example/url HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: b8f3e043-1c3c-4b2d-82ce-0ec3bb57d8f7
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetLayerVersion

Returns information about a version of an Lambda layer, with a link to download the layer archive that's valid for 10 minutes.

```http
GET /2018-10-31/layers/example/versions/1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 848bd579-7d68-4552-9044-cc2074c24f91
content-length: 107
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The resource you requested does not exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetLayerVersionByArn

Returns information about a version of an Lambda layer, with a link to download the layer archive that's valid for 10 minutes.

```http
GET /2018-10-31/layers?find=LayerVersion&Arn=arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 62c4be4e-aeb1-4e8c-a98a-72ae8082863c
content-length: 412
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'arn' failed to satisfy constraint: Member must satisfy regular expression pattern: ((arn:(aws[a-zA-Z-]*)?:lambda:(eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1}:\\d{12}:layer:[a-zA-Z0-9-_]+:[0-9]+)|(arn:[a-zA-Z0-9-]+:lambda:::awslayer:[a-zA-Z0-9-_]+))",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetLayerVersionPolicy

Returns the permission policy for a version of an Lambda layer.

```http
GET /2018-10-31/layers/example/versions/1/policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 5467b807-b11b-4b92-ba99-83533c868d0d
content-length: 148
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Layer version arn:aws:lambda:us-east-1:000000000000:layer:example:1 does not exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetPolicy

Returns the resource-based IAM policy for a function, version, or alias.

```http
GET /2015-03-31/functions/example/policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 9f208f49-e151-4658-bc5e-1af8a636d977
content-length: 107
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The resource you requested does not exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetProvisionedConcurrencyConfig

Retrieves the provisioned concurrency configuration for a function's alias or version.

```http
GET /2019-09-30/functions/example/provisioned-concurrency?Qualifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 335e6659-ca66-4a07-9698-732d6f49cf72
content-length: 147
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResourcePolicy

Retrieves the resource-based policy attached to a Lambda resource.

```http
GET /2026-07-09/resource-policy/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4c71432f-f65c-443a-946d-60e7d60f462f
content-length: 431
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'resourceArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*)?:lambda:(eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1}:\\d{12}:(function:[a-zA-Z0-9-_]+(:(\\$LATEST(\\.PUBLISHED)?|[a-zA-Z0-9-_])+)?|runtime/[a-zA-Z0-9-_./]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetRuntimeManagementConfig

Retrieves the runtime management configuration for a function's version.

```http
GET /2021-07-20/functions/example/runtime-management-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 693774fd-f2ce-400f-a866-a4fb90a7dac0
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### Invoke

Invokes a Lambda Event Function.

```http
POST /2015-03-31/functions/example/invocations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: f37352a4-4f28-45cf-9c28-1d8b22dd3695
content-length: 147
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example:$LATEST",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-invoke) for a successful call.

### InvokeAsync

For asynchronous function invocation, use Invoke.

```http
POST /2014-11-13/functions/example/invoke-async HTTP/1.1
Content-Type: application/octet-stream
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

example
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 1da30476-b913-4717-bc45-4b631289bbce
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### InvokeWithResponseStream

Configure your Lambda Event Functions to stream response payloads back to clients.

```http
POST /2021-11-15/functions/example/response-streaming-invocations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 330192d6-251f-4e88-a8a5-8924e6553b66
content-length: 147
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example:$LATEST",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListAliases

Returns a list of aliases for a Lambda Event Function.

```http
GET /2015-03-31/functions/example/aliases HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 722013a0-2a37-4608-abd6-dc396925509f
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListCapacityProviders

Returns a list of capacity providers in your account.

```http
GET /2025-11-30/capacity-providers HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 8439885a-222e-4b16-9fc3-4963ecaf5576
content-length: 24
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "CapacityProviders": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListCodeSigningConfigs

Returns a list of code signing configurations.

```http
GET /2020-04-22/code-signing-configs HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: a0f0c2c0-511a-492e-8bb8-0fec49eef9f1
content-length: 25
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "CodeSigningConfigs": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListDurableExecutionsByFunction

Returns a list of durable executions for a specified Lambda function.

```http
GET /2025-12-01/functions/example/durable-executions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 6883a2cc-2b88-4fc1-a5a6-e56f396d6aae
content-length: 83
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListEventSourceMappings

Lists event source mappings.

```http
GET /2015-03-31/event-source-mappings HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 6da15503-83f3-4605-89b1-b5f4a2942862
content-length: 26
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "EventSourceMappings": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListFunctionEventInvokeConfigs

Retrieves a list of configurations for asynchronous invocation for a Lambda Event Function.

```http
GET /2019-09-25/functions/example/event-invoke-config/list HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 950b0b37-6462-4709-8313-bf349eaee7b2
content-length: 92
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The function doesn't exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListFunctionUrlConfigs

Returns a list of Lambda function URLs for the specified function.

```http
GET /2021-10-31/functions/example/urls HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 92e6e8c9-dc9e-4bfc-bf66-79b9d719aa04
content-length: 88
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function does not exist",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListFunctionVersionsByCapacityProvider

Returns a list of function versions that are configured to use a specific capacity provider.

```http
GET /2025-11-30/capacity-providers/example/function-versions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 78d491ea-c706-4098-aa95-63621a9fa9b9
content-length: 181
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Capacity provider not found: example. Check that the ARN is correct and the capacity provider exists in this Region.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListFunctions

Returns a list of Lambda Event Functions, with the version-specific configuration of each.

```http
GET /2015-03-31/functions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 84c76523-290e-49de-a598-22b52e5c9c32
content-length: 16
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "Functions": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListFunctionsByCodeSigningConfig

List the functions that use the specified code signing configuration.

```http
GET /2020-04-22/code-signing-configs/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample/functions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 46c7d0a5-3503-446f-b4b5-237257e1a00b
content-length: 381
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'codeSigningConfigArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*)?:lambda:(eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1}:\\d{12}:code-signing-config:csc-[a-z0-9]{17}",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListLayerVersions

Lists the versions of an Lambda layer.

```http
GET /2018-10-31/layers/example/versions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: b0475d07-004b-44ba-97d6-bfefd0062b4b
content-length: 20
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "LayerVersions": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListLayers

Lists Lambda layers and shows information about the latest version of each.

```http
GET /2018-10-31/layers HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: cbc65ae3-a91b-4c28-96b1-267f7a20c1ef
content-length: 13
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "Layers": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListProvisionedConcurrencyConfigs

Retrieves a list of provisioned concurrency configurations for a function.

```http
GET /2019-09-30/functions/example/provisioned-concurrency?List=ALL HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 7a7cf45b-ee7b-4a03-a6c5-67c1cf7be1f9
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListTags

Returns a function, event source mapping, or code signing configuration's tags.

```http
GET /2017-03-31/tags/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5ae4330f-5b37-4466-9ab5-e6d81648051a
content-length: 556
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'resource' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*):lambda:(eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1}:\\d{12}:(function:[a-zA-Z0-9-_]+(:(\\$LATEST|[a-zA-Z0-9-_]+))?|layer:([a-zA-Z0-9-_]+)|code-signing-config:csc-[a-z0-9]{17}|event-source-mapping:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}|(capacity-provider|network-connector):[a-zA-Z0-9-_]{1,64})",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListVersionsByFunction

Returns a list of versions of a Lambda Event Function, with the version-specific configuration of each.

```http
GET /2015-03-31/functions/example/versions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: f1b4bce9-3f60-4bd6-a299-fecb20e54dec
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PauseDurableExecution

Pauses a running durable execution.

```http
POST /2025-12-01/durable-executions/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample/pause HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: ae2e337f-9e7f-4dae-8668-7b694b37897f
content-length: 419
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'durableExecutionArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:([a-zA-Z0-9-]+):lambda:([a-zA-Z0-9-]+):(\\d{12}):function:([a-zA-Z0-9_-]+):(\\$LATEST(?:\\.PUBLISHED)?|[0-9]+)/durable-execution/([a-zA-Z0-9_-]+)/([a-zA-Z0-9_-]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PublishLayerVersion

Creates an Lambda layer from a ZIP archive.

```http
POST /2018-10-31/layers/example/versions HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 14
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Content": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: InvalidParameterValueException
x-amzn-requestid: 11b74425-0403-4ab5-b758-b1338029d4fa
content-length: 151
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "Content must name an Amazon S3 location (S3Bucket and S3Key) or an inline ZipFile",
  "Type": "User"
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### PublishVersion

Creates a version from the current code and configuration of a Lambda Event Function.

```http
POST /2015-03-31/functions/example/versions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 80519533-e83a-4187-b676-0476d7ae5842
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-publishversion) for a successful call.

### PutFunctionCodeSigningConfig

Update the code signing configuration for the function.

```http
PUT /2020-06-30/functions/example/code-signing-config HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "CodeSigningConfigArn": "arn:aws:lambda:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 595098ff-2ccc-492d-9c4f-35ba99b7583d
content-length: 381
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'codeSigningConfigArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*)?:lambda:(eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1}:\\d{12}:code-signing-config:csc-[a-z0-9]{17}",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutFunctionConcurrency

Sets the maximum number of simultaneous executions for a Lambda Event Function, and reserves capacity for that concurrency level.

```http
PUT /2017-10-31/functions/example/concurrency HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ReservedConcurrentExecutions": 1
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: d6d606fe-b7c5-4a98-86d3-d12e6de8f3a3
content-length: 147
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example:$LATEST",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutFunctionEventInvokeConfig

Configures options for asynchronous invocation on a function, version, or alias.

```http
PUT /2019-09-25/functions/example/event-invoke-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: ddc633b1-3a27-4bbf-af56-1595d1cdafbf
content-length: 92
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The function doesn't exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutFunctionRecursionConfig

Sets the recursive loop detection configuration for a Lambda Event Function.

```http
PUT /2024-08-31/functions/example/recursion-config HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "RecursiveLoop": "Allow"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: a870f869-d94e-4912-b132-abe0319537c9
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutFunctionScalingConfig

Sets the scaling configuration for a Lambda Managed Instances function.

```http
PUT /2025-11-30/functions/example/function-scaling-config?Qualifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 6a510282-4e52-44d4-bdcf-0454071284a8
content-length: 227
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'qualifier' failed to satisfy constraint: Member must satisfy regular expression pattern: (\\$LATEST\\.PUBLISHED|[0-9]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutProvisionedConcurrencyConfig

Adds a provisioned concurrency configuration to a function's alias or version.

```http
PUT /2019-09-30/functions/example/provisioned-concurrency?Qualifier=example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ProvisionedConcurrentExecutions": 1
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 094085ac-1687-4ca9-a8fd-30fa0e3954a3
content-length: 147
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutResourcePolicy

Adds a resource-based policy to a Lambda resource.

```http
PUT /2026-07-09/resource-policy/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 22d2f634-ea3c-47e9-92a5-acb2ff96c6be
content-length: 431
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'resourceArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*)?:lambda:(eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1}:\\d{12}:(function:[a-zA-Z0-9-_]+(:(\\$LATEST(\\.PUBLISHED)?|[a-zA-Z0-9-_])+)?|runtime/[a-zA-Z0-9-_./]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutRuntimeManagementConfig

Sets the runtime management configuration for a function's version.

```http
PUT /2021-07-20/functions/example/runtime-management-config HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "UpdateRuntimeOn": "Auto"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 39f85e6b-e5e5-4fce-9bba-665528a2442d
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveLayerVersionPermission

Removes a statement from the permissions policy for a version of an Lambda layer.

```http
DELETE /2018-10-31/layers/example/versions/1/policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 9bef4ad0-c887-4c60-aedf-02e25c2e233a
content-length: 148
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Layer version arn:aws:lambda:us-east-1:000000000000:layer:example:1 does not exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemovePermission

Revokes function-use permission from an Amazon Web Services service or another Amazon Web Services account.

```http
DELETE /2015-03-31/functions/example/policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: c4c2d3bf-3534-4f25-9d52-aa21c13cfbd1
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ResumeDurableExecution

Resumes a paused durable execution.

```http
POST /2025-12-01/durable-executions/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample/resume HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 92e54c79-11c0-4976-b02e-abd000c3894b
content-length: 419
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'durableExecutionArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:([a-zA-Z0-9-]+):lambda:([a-zA-Z0-9-]+):(\\d{12}):function:([a-zA-Z0-9_-]+):(\\$LATEST(?:\\.PUBLISHED)?|[0-9]+)/durable-execution/([a-zA-Z0-9_-]+)/([a-zA-Z0-9_-]+)",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### SendDurableExecutionCallbackFailure

Sends a failure response for a callback operation in a durable execution.

```http
POST /2025-12-01/durable-execution-callbacks/example/fail HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e455172c-5361-412c-ab5f-4c5f589eb5ad
content-length: 87
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "unexpected end of JSON input",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### SendDurableExecutionCallbackHeartbeat

Sends a heartbeat signal for a long-running callback operation to prevent timeout.

```http
POST /2025-12-01/durable-execution-callbacks/example/heartbeat HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 1626f439-d0dd-4793-86a5-b52c78c12a6f
content-length: 92
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Callback not found: example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SendDurableExecutionCallbackSuccess

Sends a successful completion response for a callback operation in a durable execution.

```http
POST /2025-12-01/durable-execution-callbacks/example/succeed HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: e5fed408-c595-45c9-8ff1-34317a3f277d
content-length: 92
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Callback not found: example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StopDurableExecution

Stops a running or paused durable execution.

```http
POST /2025-12-01/durable-executions/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: be1d9c2c-71d6-43ce-bc99-3909e33481c4
content-length: 87
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "unexpected end of JSON input",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TagResource

Adds tags to a function, event source mapping, or code signing configuration.

```http
POST /2017-03-31/tags/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 70dfb115-e231-454e-9476-8c01faefef61
content-length: 556
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'resource' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*):lambda:(eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1}:\\d{12}:(function:[a-zA-Z0-9-_]+(:(\\$LATEST|[a-zA-Z0-9-_]+))?|layer:([a-zA-Z0-9-_]+)|code-signing-config:csc-[a-z0-9]{17}|event-source-mapping:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}|(capacity-provider|network-connector):[a-zA-Z0-9-_]{1,64})",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UntagResource

Removes tags from a function, event source mapping, or code signing configuration.

```http
DELETE /2017-03-31/tags/example?tagKeys=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d096a09d-3c13-432d-b263-1b81757f02b9
content-length: 556
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'resource' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*):lambda:(eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1}:\\d{12}:(function:[a-zA-Z0-9-_]+(:(\\$LATEST|[a-zA-Z0-9-_]+))?|layer:([a-zA-Z0-9-_]+)|code-signing-config:csc-[a-z0-9]{17}|event-source-mapping:[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}|(capacity-provider|network-connector):[a-zA-Z0-9-_]{1,64})",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateAlias

Updates the configuration of a Lambda Event Function alias.

```http
PUT /2015-03-31/functions/example/aliases/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: d0334d81-49f9-41c8-996e-941db36712e9
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateCapacityProvider

Updates the configuration of an existing capacity provider.

```http
PUT /2025-11-30/capacity-providers/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: e7d5e810-fcbc-43da-b357-02317c5d73a9
content-length: 237
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Capacity provider not found: arn:aws:lambda:us-east-1:000000000000:capacity-provider:example. Check that the ARN is correct and the capacity provider exists in this Region.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateCodeSigningConfig

Update the code signing configuration.

```http
PUT /2020-04-22/code-signing-configs/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0a6f79c6-3036-403f-ae66-ed8ee045118d
content-length: 381
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:lambda:us-east-1:000000000000:example/example' at 'codeSigningConfigArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*)?:lambda:(eusc-)?[a-z]{2}((-gov)|(-iso([a-z]?)))?-[a-z]+-\\d{1}:\\d{12}:code-signing-config:csc-[a-z0-9]{17}",
  "Type": "User"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateEventSourceMapping

Updates an event source mapping.

```http
PUT /2015-03-31/event-source-mappings/examplexxxxxxxxxxxxxxxxxxxxxxxxxxxxx HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 80a74c5f-c4a1-4c3c-9a27-e011b9f658b0
content-length: 107
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The resource you requested does not exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateFunctionCode

Updates a Lambda Event Function's code.

```http
PUT /2015-03-31/functions/example/code HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: d67f97cd-c9e7-4cd4-96ed-4570131f0a44
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateFunctionConfiguration

Modifies the version-specific settings of a Lambda Event Function.

```http
PUT /2015-03-31/functions/example/configuration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 9da1f6ae-65a6-43ed-b701-638ae6db847a
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateFunctionEventInvokeConfig

Updates the configuration for asynchronous invocation for a function, version, or alias.

```http
POST /2019-09-25/functions/example/event-invoke-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 9d22262d-76aa-4014-99a6-236fe96e50cd
content-length: 92
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The function doesn't exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateFunctionUrlConfig

Updates the configuration for a function URL of a Lambda Event Function.

```http
PUT /2021-10-31/functions/example/url HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170208Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: c945b03a-e214-466c-948c-5e7aed185c42
content-length: 139
date: Thu, 03 Dec 2026 17:02:08 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
