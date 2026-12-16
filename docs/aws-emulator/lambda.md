# AWS Lambda

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Lambda`
- **sigv4 signing name:** `lambda`
- **Endpoint prefix:** `lambda`
- **ARN namespace:** `lambda`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `lambda`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261216T095805Z
Content-Length: 294
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Wed, 16 Dec 2026 09:58:05 GMT

<CreateRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateRoleResult>
    <Role xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <RoleName>docs-demo-lambda</RoleName>
      <RoleId>AROAAAY76WG3FFZ2LJP6Z</RoleId>
      <Arn>arn:aws:iam::000000000000:role/docs-demo-lambda</Arn>
      <CreateDate>2026-12-16T09:58:05.969Z</CreateDate>
      <AssumeRolePolicyDocument>%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22lambda.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D</AssumeRolePolicyDocument>
      <MaxSessionDuration>3600</MaxSessionDuration>
      <Tags></Tags>
      <RoleLastUsed></RoleLastUsed>
    </Role>
  </CreateRoleResult>
  <ResponseMetadata>
    <RequestId>df8f34ea-d611-477c-afeb-a901cdaa08ae</RequestId>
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
X-Amz-Date: 20261216T095806Z
Content-Length: 493
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 9f07d53d-e097-4f36-bd2a-ba2888262949
content-length: 998
date: Wed, 16 Dec 2026 09:58:06 GMT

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
  "LastModified": "2026-12-16T09:58:06.171+0000",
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
  "RevisionId": "c4b2644c-a12d-45d5-ab3e-e782bf2d42c9",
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
X-Amz-Date: 20261216T095806Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 02d1f619-1f7d-4d9e-9779-5553f553b97c
content-length: 1455
date: Wed, 16 Dec 2026 09:58:06 GMT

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
    "LastModified": "2026-12-16T09:58:06.171+0000",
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
    "RevisionId": "c4b2644c-a12d-45d5-ab3e-e782bf2d42c9",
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
    "Location": "https://127.0.0.1:9297/awslambda-us-east-1-tasks/snapshots/000000000000/docs-demo-hello-c4b2644c-a12d-45d5-ab3e-e782bf2d42c9?X-Amz-Algorithm=AWS4-HMAC-SHA256&X-Amz-Credential=<access-key-id>%2F20261216%2Fus-east-1%2Flambda%2Faws4_request&X-Amz-Date=20261216T095806Z&X-Amz-Expires=600&X-Amz-SignedHeaders=host&X-Amz-Signature=d4f1bec6a1b8e23bf0f763e156c0516b8cdded177c6dca73fb8c1075c3f153da"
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
X-Amz-Date: 20261216T095806Z
Content-Length: 15
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "docs"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amz-executed-version: $LATEST
x-amzn-requestid: 7d70461f-9b54-47d8-ac46-b9edd84aff43
content-length: 17
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Description": "first release"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 6942f3d6-b665-4626-9999-1389802b33f2
content-length: 962
date: Wed, 16 Dec 2026 09:58:06 GMT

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
  "LastModified": "2026-12-16T09:58:06.171+0000",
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
  "RevisionId": "a768e48f-ac43-4f54-a754-49b282cd1540",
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
X-Amz-Date: 20261216T095806Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Name": "live",
  "FunctionVersion": "1"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: f59ad94e-7a6e-425e-abed-67e358f39178
content-length: 187
date: Wed, 16 Dec 2026 09:58:06 GMT

{
  "AliasArn": "arn:aws:lambda:us-east-1:000000000000:function:docs-demo-hello:live",
  "Name": "live",
  "FunctionVersion": "1",
  "Description": "",
  "RevisionId": "0cbfb320-75c7-4fc6-acff-2ee67ca5893a"
}
```

### 7. ListFunctions

**Request**

```http
GET /2015-03-31/functions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095806Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 988a96a0-9c23-483b-b610-71d4621560eb
content-length: 774
date: Wed, 16 Dec 2026 09:58:06 GMT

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
      "LastModified": "2026-12-16T09:58:06.171+0000",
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
      "RevisionId": "4812ddea-3ea5-4d1e-b1c0-e260595b6251",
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
X-Amz-Date: 20261216T095806Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
content-type: application/json
x-amzn-requestid: e90889f7-e9f1-4afb-9b49-9db8842baf08
content-length: 2
date: Wed, 16 Dec 2026 09:58:06 GMT
```

### 9. AWS Identity and Access Management: DeleteRole

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095806Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRole
&Version=2010-05-08
&RoleName=docs-demo-lambda
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Wed, 16 Dec 2026 09:58:06 GMT

<DeleteRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteRoleResult></DeleteRoleResult>
  <ResponseMetadata>
    <RequestId>a71b46f8-bf4b-4748-b16a-9a12a7882f96</RequestId>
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
X-Amz-Date: 20261216T095806Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: e657bceb-97aa-44f8-9784-72263e4a4d5a
content-length: 377
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 4a37a1a3-eabc-47bd-b8e3-8bb5f96a24bb
content-length: 227
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "CheckpointToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: bf7dba61-6f8c-45d2-98da-37f4021c69f1
content-length: 419
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Name": "example",
  "FunctionVersion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 52ae6be2-dfc8-4e93-8e49-609a24ee688e
content-length: 236
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Content-Length: 215
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 762fc989-2f28-46db-be73-4d5663f4dd02
content-length: 957
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 2e4c5791-613a-4948-b22b-6f97fd74234f
content-length: 511
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "FunctionName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: InvalidParameterValueException
x-amzn-requestid: ef7a699e-5d3a-4c02-9744-1b05cc42a8f1
content-length: 184
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 7fbe7989-3524-4ed7-b75f-a307c59a4794
content-length: 255
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "AuthType": "NONE"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: e4dc5ce2-017b-450a-b946-72032cd1e296
content-length: 88
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 50a0fa17-e7e7-42f4-b095-844e81e92682
content-length: 139
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 6e018cf3-cbab-4c17-a3ab-9b274154a366
content-length: 181
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a8704e7a-b28b-454e-95cc-e9350b480e1b
content-length: 381
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0e616c76-d266-4c92-b0e2-99aa824a7c1a
content-length: 419
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 3690820e-52e6-49d2-b938-c8eb952c09b3
content-length: 107
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: ca885ae2-6c82-46a8-939f-f9ec6ff5951d
content-length: 139
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095806Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: b8b50c1e-40b8-4a31-8fa0-051b7d682bb7
content-length: 139
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 5bf70ac0-04e7-46ff-9bf8-acde68dd9a1f
content-length: 147
date: Wed, 16 Dec 2026 09:58:06 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 3e91d5ee-5bcd-4f72-b43f-aaca5b0b0b2a
content-length: 174
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 2d8df51b-b3cd-47de-afdd-d1fecbd0a378
content-length: 107
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 204 No Content
content-type: application/json
x-amzn-requestid: 50ee13d4-56a7-42fd-8a6a-87d2bb00b127
date: Wed, 16 Dec 2026 09:58:07 GMT
```

Accepted: the emulator answered `204 No Content` even with placeholder values.

### DeleteProvisionedConcurrencyConfig

Deletes the provisioned concurrency configuration for a function.

```http
DELETE /2019-09-30/functions/example/provisioned-concurrency?Qualifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: c726d7cf-4c9f-440a-9735-57416b48c4dd
content-length: 147
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 72619ef2-4c77-4a1c-ad8a-2c6d04affb8b
content-length: 431
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: b5b08b0b-f57c-4703-bd3a-d53b0fd5f6e0
content-length: 261
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 9501108d-fd93-4acb-9eec-dc53c643ae61
content-length: 150
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: f4c10659-3f11-49a1-b932-3b69605d7558
content-length: 237
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 4d55d978-d04e-4fec-808f-2b595c5cabd5
content-length: 381
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 6c163195-f4e8-47df-9cb8-98cf039abf72
content-length: 419
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: b929285f-b87e-4299-ad2a-6f942cdfbaf5
content-length: 419
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1eabccb3-30c7-4ffe-9d3d-5aa0779d772f
content-length: 419
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 13a4adcc-0765-4cd3-89d1-2ac10f0b2da9
content-length: 107
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: f1183788-4cf1-4e69-a848-9a7a884cce52
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 013ef998-a1b3-4c45-bf70-a9ab2562fa55
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: b2a0945e-fe5b-4a7d-973d-8b506aac0d37
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: f93ac733-0083-40d0-b086-57d634fe0e1a
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: fa104ca7-950e-47b8-8350-dc5abfce042b
content-length: 174
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 7eecbf0e-abe9-4f82-a08e-b95da931186a
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c1d80f6c-b03f-42cc-a974-4a0f375b5992
content-length: 227
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: ceed9a35-01e8-49b9-ac4a-cdb6b1a8ff7c
content-length: 107
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 0858ae2e-3585-462c-8868-39e483ee2658
content-length: 107
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: ef374f4e-447a-4ab8-9e46-110c9c4473c9
content-length: 412
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 11d8dac7-6eb9-4c1e-be02-1ab90cbd4390
content-length: 148
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: f4ab4fef-72e0-4c65-948e-1daaf879ead6
content-length: 107
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 419b99eb-9e40-4775-b2d8-e6134a38de68
content-length: 147
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: de61ecb9-a62e-4b88-8b7d-a8212498dc2d
content-length: 431
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: f5dddc3f-ea2f-4d4c-b5fa-90fdc70da8c7
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: e15d0e07-df55-4e4c-aeae-5c342a43a897
content-length: 147
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

example
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: InvalidRequestContentException
x-amzn-requestid: 62352bc8-2477-4ebb-aee5-79a3dada91a7
content-length: 362
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: af7d7c55-f2aa-44a2-9f77-d1d5278c811b
content-length: 147
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 0a9862d9-9083-4508-817e-7ca95681464f
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 8a59db99-42d7-4e9d-9165-6950e969969d
content-length: 24
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 34258bb0-14f2-423b-86b5-70f1b19205bc
content-length: 25
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 279b1ded-d1d5-4095-bc55-032e39a40d15
content-length: 83
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 89d90861-ca7f-447e-9664-f5855ce9e937
content-length: 26
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: c272a88b-fbcb-4e2e-a20d-939079629e10
content-length: 92
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 0798e7a3-fcf2-43a5-b79e-b33c576911bf
content-length: 88
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 80d7bd1c-fe60-4bc0-82f4-76182ac5d60d
content-length: 181
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 10ddf4f1-26d9-4059-b960-ede4e061f6f7
content-length: 16
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 5f8d841a-3197-4815-a584-bd705bd6c52e
content-length: 381
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 5e688636-9483-4c72-87b3-b2d4fb7c5185
content-length: 20
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: a46c3953-2a3d-4da9-bf72-8e78caeaa406
content-length: 13
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 71860704-2e17-4ce0-8d4f-f641bce0e434
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: f31944b2-b980-48fe-9d77-998d639f5d7b
content-length: 556
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 303d852f-8ca2-4b34-a4e2-36a66300ca75
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: f2f7c0c5-bb25-4031-b3c0-be5e3f4555bc
content-length: 419
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Content-Length: 14
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Content": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: InvalidParameterValueException
x-amzn-requestid: f07e42c6-b114-400c-b3c1-74f3b393459d
content-length: 151
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: d00720cd-4d3c-4ff7-b080-923b480e1271
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "CodeSigningConfigArn": "arn:aws:lambda:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 476caf9b-3bc4-4fa7-937e-c16d4ea3386b
content-length: 381
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ReservedConcurrentExecutions": 1
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 23dc35ea-6011-4ef0-a115-6eecc42728f6
content-length: 147
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 7a62d953-1835-48cc-87fd-3436870ca537
content-length: 92
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "RecursiveLoop": "Allow"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 1bd71c30-6aff-42b6-a411-dde9efa833c8
content-length: 107
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 41410f85-aeac-4e2b-803b-0739ea713be5
content-length: 227
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ProvisionedConcurrentExecutions": 1
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 86f5981e-4c1b-4a79-a4ef-6470528ebcf4
content-length: 147
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 9c64dc35-6fb2-46cd-b224-14314af4a986
content-length: 431
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "UpdateRuntimeOn": "Auto"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: d6c2ecee-e60b-424c-9675-1592a7f92b32
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 261b5d3e-b98a-4cb7-8107-46d3933d44b2
content-length: 148
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: d81e100e-a812-45aa-ac32-6ed4bb4e0fd9
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 80b50245-f8dd-4d3a-b2ab-6495c5416d89
content-length: 419
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: db219fe1-1150-4b0d-bfff-89e37594d1df
content-length: 87
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: InvalidParameterValueException
x-amzn-requestid: 2e79b04c-7e5d-4737-a95c-937ac96a2796
content-length: 89
date: Wed, 16 Dec 2026 09:58:07 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "Invalid callback id",
  "Type": "User"
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### SendDurableExecutionCallbackSuccess

Sends a successful completion response for a callback operation in a durable execution.

```http
POST /2025-12-01/durable-execution-callbacks/example/succeed HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: InvalidParameterValueException
x-amzn-requestid: 3ca96db3-9b3d-40ec-957d-54740847f67c
content-length: 89
date: Wed, 16 Dec 2026 09:58:07 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "Invalid callback id",
  "Type": "User"
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### StopDurableExecution

Stops a running or paused durable execution.

```http
POST /2025-12-01/durable-executions/arn%3Aaws%3Alambda%3Aus-east-1%3A000000000000%3Aexample%2Fexample/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 1d1e701b-6c1b-4946-aa1b-9ba626a40a6d
content-length: 87
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 40637387-23d0-42ef-a7d8-5a0fa92f281c
content-length: 556
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 467f152c-c5e4-4e77-9512-19e19c0b31bb
content-length: 556
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 033883b2-9445-459d-9056-865594a1f017
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: cc434c43-0d08-4ceb-a242-5f437f20f256
content-length: 237
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: f82422e1-aacb-402f-a0c1-bb440b2f2fac
content-length: 381
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 7e0a6790-070a-44ad-b4e7-2aba42e5a907
content-length: 107
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 31669411-0ede-412c-b1c5-6d19e62de17f
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 880db75e-2e3a-4794-9993-432c36cbc896
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 4394539f-c01d-44f3-bca5-2eaa91d4ee3a
content-length: 92
date: Wed, 16 Dec 2026 09:58:07 GMT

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
X-Amz-Date: 20261216T095807Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/lambda/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
x-amzn-requestid: 939a727f-764d-4de4-be7b-d28d827f5dd9
content-length: 139
date: Wed, 16 Dec 2026 09:58:07 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Function not found: arn:aws:lambda:us-east-1:000000000000:function:example",
  "Type": "User"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
