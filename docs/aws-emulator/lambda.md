# AWS Lambda

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Lambda`
- **sigv4 signing name:** `lambda`
- **Endpoint prefix:** `lambda`
- **ARN namespace:** `lambda`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `lambda`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261231T201446Z
Content-Length: 294
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRole
&Version=2010-05-08
&RoleName=docs-demo-lambda
&AssumeRolePolicyDocument=%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22lambda.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 829
date: Thu, 31 Dec 2026 20:14:46 GMT

<CreateRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateRoleResult>
    <Role xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <RoleName>docs-demo-lambda</RoleName>
      <RoleId>AROAAAY76WG3FFZ2LJP6Z</RoleId>
      <Arn>arn:aws:iam::000000000000:role/docs-demo-lambda</Arn>
      <CreateDate>2026-12-31T20:14:46.121Z</CreateDate>
      <AssumeRolePolicyDocument>%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22lambda.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D</AssumeRolePolicyDocument>
      <MaxSessionDuration>3600</MaxSessionDuration>
      <Tags></Tags>
      <RoleLastUsed></RoleLastUsed>
    </Role>
  </CreateRoleResult>
  <ResponseMetadata>
    <RequestId>b4b4efe4-f595-4a64-b775-3cca5f0c3e37</RequestId>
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
X-Amz-Date: 20261231T201446Z
Content-Length: 493
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: f6f1de45-c3eb-4bdf-880c-a44518ba15f2
content-length: 998
date: Thu, 31 Dec 2026 20:14:46 GMT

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
  "LastModified": "2026-12-31T20:14:46.177+0000",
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
  "RevisionId": "8e06dfc5-3756-4400-948b-20926e8cc017",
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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: ba0f6dc2-9ce3-45d8-9df5-3d6f7ae1f322
content-length: 1455
date: Thu, 31 Dec 2026 20:14:46 GMT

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
    "LastModified": "2026-12-31T20:14:46.177+0000",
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
    "RevisionId": "8e06dfc5-3756-4400-948b-20926e8cc017",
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
    "Location": "https://127.0.0.1:9297/awslambda-us-east-1-tasks/snapshots/000000000000/docs-demo-hello-8e06dfc5-3756-4400-948b-20926e8cc017?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Credential=<access-key-id>%2F20261231%2Fus-east-1%2Flambda%2Faws4_request&X-Amz-Date=20261231T201446Z&X-Amz-Expires=600&X-Amz-SignedHeaders=host&X-Amz-Signature=f15b285a7fbe1658a1f3778c5fc6e6bed0a56eb0a6d81aa510fee1a9b43bce05"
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
X-Amz-Date: 20261231T201446Z
Content-Length: 15
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "docs"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amz-executed-version: $LATEST
x-amzn-requestid: 788bf6a7-af32-4e01-93e2-ac1ae61affd7
content-length: 17
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Description": "first release"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: ad39b6e5-5048-4cdb-b5ad-11083ed51e0f
content-length: 962
date: Thu, 31 Dec 2026 20:14:46 GMT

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
  "LastModified": "2026-12-31T20:14:46.177+0000",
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
  "RevisionId": "e8901af0-c137-49d4-8cf6-c42f2c65d26e",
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
X-Amz-Date: 20261231T201446Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Name": "live",
  "FunctionVersion": "1"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: f8dcb686-9313-40e6-933b-3d21907c0f8a
content-length: 187
date: Thu, 31 Dec 2026 20:14:46 GMT

{
  "AliasArn": "arn:aws:lambda:us-east-1:000000000000:function:docs-demo-hello:live",
  "Name": "live",
  "FunctionVersion": "1",
  "Description": "",
  "RevisionId": "17697d1a-5f11-4143-b79e-2bbaa11703b0"
}
```

### 7. ListFunctions

**Request**

```http
GET /2015-03-31/functions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: e1c1ca63-5966-4cb9-89a1-a8763178dd78
content-length: 774
date: Thu, 31 Dec 2026 20:14:46 GMT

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
      "LastModified": "2026-12-31T20:14:46.177+0000",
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
      "RevisionId": "d398331f-5c70-434d-86a7-43b7e032777a",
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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
content-type: application/json
x-amzn-requestid: 11e12199-da75-4271-a23e-53956c93ad4e
content-length: 2
date: Thu, 31 Dec 2026 20:14:46 GMT
```

### 9. AWS Identity and Access Management: DeleteRole

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201446Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRole
&Version=2010-05-08
&RoleName=docs-demo-lambda
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Thu, 31 Dec 2026 20:14:46 GMT

<DeleteRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteRoleResult></DeleteRoleResult>
  <ResponseMetadata>
    <RequestId>37f1b655-94c5-49fd-9735-b386a1c1774c</RequestId>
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
X-Amz-Date: 20261231T201446Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 0847d2b6-f743-4ec5-9b14-d4ea2d024766
content-length: 377
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: daa16804-f2ab-4172-b464-4e429af5d1df
content-length: 227
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "CheckpointToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 89a19ff5-ab9f-4a60-9d0c-e80b4e7dfbc8
content-length: 419
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Name": "example",
  "FunctionVersion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 46e1bdfe-bdce-4811-b7a5-29c398990f4a
content-length: 236
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 215
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: d06fde7f-e183-4d4f-bba0-4c02cc4fc75b
content-length: 957
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 127757af-06ee-4405-a39e-a0d5a5abf8c5
content-length: 511
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "FunctionName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: InvalidParameterValueException
x-amzn-requestid: 7882052e-cba7-4cf8-8644-91f28104f1bd
content-length: 96
date: Thu, 31 Dec 2026 20:14:46 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "Unrecognized event source.",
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
X-Amz-Date: 20261231T201446Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: d0552e0d-ed51-4404-8615-9e3d7a28402c
content-length: 255
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "AuthType": "NONE"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 22d9d1b1-b851-4570-a3b2-923f27880c4c
content-length: 88
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: ffcb9560-380e-4fca-946c-46263f89ef38
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 2a167c1a-7ea9-4184-afd6-bed91305f8bc
content-length: 181
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a64c1b4f-89c0-4eee-8fec-e8f9b745ba2a
content-length: 381
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 90d6784b-3500-49f5-8f32-6157acf45f9a
content-length: 419
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 460be8fe-58b1-442f-aeaa-6ed5bdd85d3d
content-length: 107
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: b569abc5-a82b-4709-945d-c2fb16a44ca6
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 05de4c33-503e-432e-ac7e-b5652eee041e
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: f2cea948-b938-4a9e-86a5-fe7ce9749766
content-length: 147
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 2cb8cccc-aca4-45a7-81ab-1c07d0eaa590
content-length: 174
date: Thu, 31 Dec 2026 20:14:46 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The function arn:aws:lambda:us-east-1:000000000000:function:example:$LATEST doesn't have an EventInvokeConfig",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFunctionUrlConfig

Deletes a Lambda function URL.

```http
DELETE /2021-10-31/functions/example/url HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 1443a3e0-0d67-47d1-b955-366301aa7049
content-length: 107
date: Thu, 31 Dec 2026 20:14:46 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The resource you requested does not exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteLayerVersion

Deletes a version of an Lambda layer.

```http
DELETE /2018-10-31/layers/example/versions/1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 204 No Content
content-type: application/json
x-amzn-requestid: b4c58a34-0fc4-4f5b-8422-7b1d81dcc64c
date: Thu, 31 Dec 2026 20:14:46 GMT
```

Accepted: the emulator answered `204 No Content` even with placeholder values.

### DeleteProvisionedConcurrencyConfig

Deletes the provisioned concurrency configuration for a function.

```http
DELETE /2019-09-30/functions/example/provisioned-concurrency?Qualifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 66cf2453-616e-4190-a188-fb6f6c670615
content-length: 147
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d1cda731-8424-4e17-a88a-14292b107749
content-length: 431
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 9c010de9-b287-4c33-b886-9daa13a700a8
content-length: 261
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: a9753248-5c2c-4168-8f38-88269f6c2acf
content-length: 150
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 8a894efa-9a50-4afb-9b8b-43b142a887d7
content-length: 237
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e8283576-0ee7-44a7-b6fc-41c89bfe1fb1
content-length: 381
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0dadfcec-e4f8-4a2b-ac11-9c20252930c5
content-length: 419
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 7ec9d6c2-3bdd-4eb6-b4f0-867dfa15a6e5
content-length: 419
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 7983ce02-a065-4c8a-8e2e-a68eb4228620
content-length: 419
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 8b901afd-8246-4246-af40-08cb9fa95976
content-length: 107
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: babcc1b8-cdc9-4756-a833-4ef849892b5e
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: ee30da0c-5615-490a-b09f-0a9d2031991c
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: c9af481a-30a1-447e-8a38-e0b1c128c4fa
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 4b9dce4e-3ca7-4d49-b7d9-35ed6c120cce
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: a50d557a-2b47-4e3f-be83-05edda8e4c95
content-length: 174
date: Thu, 31 Dec 2026 20:14:46 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The function arn:aws:lambda:us-east-1:000000000000:function:example:$LATEST doesn't have an EventInvokeConfig",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFunctionRecursionConfig

Returns your function's recursive loop detection configuration.

```http
GET /2024-08-31/functions/example/recursion-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 7d0f7c21-fa04-46a6-9607-70bf5b627cf7
content-length: 107
date: Thu, 31 Dec 2026 20:14:46 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The resource you requested does not exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFunctionScalingConfig

Retrieves the scaling configuration for a Lambda Managed Instances function.

```http
GET /2025-11-30/functions/example/function-scaling-config?Qualifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 2472a836-1cd1-4906-b824-20be27ebbc03
content-length: 227
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 7758a83f-0a45-4a5e-ab87-946d98b04dc4
content-length: 107
date: Thu, 31 Dec 2026 20:14:46 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The resource you requested does not exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetLayerVersion

Returns information about a version of an Lambda layer, with a link to download the layer archive that's valid for 10 minutes.

```http
GET /2018-10-31/layers/example/versions/1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 11c77de6-65ec-4feb-aed1-0174d7266e19
content-length: 107
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d325e080-81f2-469c-9f4b-8ded66e2fcf8
content-length: 412
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 656d33aa-133f-484f-aa41-e2e078af95c8
content-length: 148
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 5df681ef-9dca-45ea-995c-62e498066fcc
content-length: 107
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 224e523e-c499-4bb9-875e-4416afeeabf8
content-length: 147
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a579731b-4aca-4526-a101-7d82407ac256
content-length: 431
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 6ad5443d-7db6-4dc2-81dd-d6cb6b8b146e
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: e78659a1-1966-4edd-a484-aa339dddee70
content-length: 147
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

example
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: InvalidRequestContentException
x-amzn-requestid: 46d67f63-4755-443c-9f6f-92da7f120c39
content-length: 362
date: Thu, 31 Dec 2026 20:14:46 GMT

{
  "__type": "InvalidRequestContentException",
  "message": "Could not parse request body into json: Could not parse payload into json: Unrecognized token 'example': was expecting (JSON String, Number, Array, Object or token 'null', 'true' or 'false')\n at [Source: REDACTED (`StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION` disabled); line: 1, column: 1]",
  "Type": "User"
}
```

`400` `InvalidRequestContentException`: the placeholder values failed the operation's input validation.

### InvokeWithResponseStream

Configure your Lambda Event Functions to stream response payloads back to clients.

```http
POST /2021-11-15/functions/example/response-streaming-invocations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: f9b4e518-4d49-476f-acd9-4254a5edfffb
content-length: 147
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 6b93c2ad-134b-4a15-b266-67e9cb09bafd
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: aa093a22-1fb4-4b7d-a4f2-ec1d23159a97
content-length: 24
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 395a1c18-bb6f-4615-aadf-ca27bd856c9b
content-length: 25
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 9366ced5-853d-42de-9661-4cf79ff4a51d
content-length: 83
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 52c958bb-1452-4761-afe5-70d91e4ae58b
content-length: 26
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 6d2937d8-fa1b-4f2b-bcc0-ab9fb16d9718
content-length: 92
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 2cadd7d0-683d-4fda-891e-480c5147813c
content-length: 88
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 50a556c8-99d1-4788-b428-ae79287f5783
content-length: 181
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: b1371f43-c7e8-4a02-a94a-33da8efbcd7c
content-length: 16
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 7df10f86-9a9a-43f6-96c0-84919516d403
content-length: 381
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 8d88b674-8666-4f64-ac3a-340906599a7b
content-length: 20
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: d0761417-a32b-4cad-ba06-3e946b31bc0d
content-length: 13
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 53451d80-4893-4ae9-ba40-6e273d8936b3
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 20df9fd1-c221-4c80-9bfa-be405e7b1a9d
content-length: 556
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 30e443f6-fa1a-4d65-890b-496250619a14
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b0849044-cfb1-4ad8-b9e0-b4170d9c525d
content-length: 419
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 14
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Content": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: InvalidParameterValueException
x-amzn-requestid: 827d1193-315a-437e-bedd-0233a3c7e703
content-length: 151
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: baee75a7-fd0c-47ec-9834-2310770f8823
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "CodeSigningConfigArn": "arn:aws:lambda:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 63f873a5-e919-4752-ac76-51177fdb4431
content-length: 381
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ReservedConcurrentExecutions": 1
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: b4cf48cd-2c48-4bab-b5a1-f60c862ec7cf
content-length: 147
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: a1988b2f-47d9-4c8f-8063-f6b22edec578
content-length: 92
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "RecursiveLoop": "Allow"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: ab769789-805d-4b64-a61a-2a385212cefb
content-length: 107
date: Thu, 31 Dec 2026 20:14:46 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The resource you requested does not exist.",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutFunctionScalingConfig

Sets the scaling configuration for a Lambda Managed Instances function.

```http
PUT /2025-11-30/functions/example/function-scaling-config?Qualifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4f9e11be-2ac6-4a89-9c14-ccbbdb706c64
content-length: 227
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ProvisionedConcurrentExecutions": 1
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: f9e2ada2-688f-4602-9988-7725e02483da
content-length: 147
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: de9e3be2-6ad9-4348-9c32-ed8889568329
content-length: 431
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "UpdateRuntimeOn": "Auto"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: faa0189b-4570-404e-9bbe-191dc949dc10
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 6f5224dd-3d57-43f0-93fb-091d89e936cf
content-length: 148
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 365043e4-4354-48d3-88a0-da69f9afbf9a
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4babab59-8408-48d3-848e-f5db386acfe3
content-length: 419
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 9d3adf06-cb6f-4f6e-b617-82d759c8e245
content-length: 87
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: InvalidParameterValueException
x-amzn-requestid: dfbe1e4a-2b28-4269-8970-d9f803bf50bd
content-length: 75
date: Thu, 31 Dec 2026 20:14:46 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "Invalid callback id"
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### SendDurableExecutionCallbackSuccess

Sends a successful completion response for a callback operation in a durable execution.

```http
POST /2025-12-01/durable-execution-callbacks/example/succeed HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: InvalidParameterValueException
x-amzn-requestid: b32c7d3a-7a13-458b-9b5d-d2d48f98c9dd
content-length: 75
date: Thu, 31 Dec 2026 20:14:46 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "Invalid callback id"
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### StopDurableExecution

Stops a running or paused durable execution.

```http
POST /2025-12-01/durable-executions/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 7eacbaaf-38a6-4c1f-aee4-66b0c8a727e4
content-length: 87
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 92838db5-5913-4c19-bf32-a0a3666c4cf8
content-length: 556
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4789b17d-9dd3-4800-9ad1-a766e85d317f
content-length: 556
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: d9cfcd4f-2741-4a15-a5e4-04f37b8d6a94
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 0aa0b28d-1b45-4b83-a7b3-2c62d3e4293d
content-length: 237
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: e1443e41-4d8d-4f09-95e4-718dfec2193e
content-length: 381
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: a9243086-2da5-4ca1-aad8-9cb31bd17e18
content-length: 107
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: ccbbc1aa-2e93-4fa4-a160-097978c32bc8
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: a49b5a4e-0c4f-45db-bbdc-f075605edb43
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: a9bd5a56-70b6-49c1-a536-c66feda3d597
content-length: 92
date: Thu, 31 Dec 2026 20:14:46 GMT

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
X-Amz-Date: 20261231T201446Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: a674b9a1-0d89-4e20-9281-c33cc17e0cb0
content-length: 139
date: Thu, 31 Dec 2026 20:14:46 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
