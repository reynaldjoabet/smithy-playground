# Route 53 Application Recovery Controller (readiness check)

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Route53 Recovery Readiness`
- **sigv4 signing name:** `route53-recovery-readiness`
- **Endpoint prefix:** `route53-recovery-readiness`
- **ARN namespace:** `route53-recovery-readiness`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `route53-recovery-readiness`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListRecoveryGroups`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:route53-recovery-readiness" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/recoverygroups'
```

## End-to-end walkthrough

Readiness check is closed to new AWS accounts, and the emulator's account is a new one: creating anything is refused, as it is in AWS. Reading still works, and finds nothing. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateCell

A cell would be one independent copy of the application, such as one Region. Names allow only letters, digits and underscores.

**Request**

```http
POST /cells HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "cellName": "us_east_1"
}
```

**Response**

```http
HTTP/1.1 403 Forbidden
content-type: application/json
x-amzn-errortype: AccessDeniedException
content-length: 104
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "AccessDeniedException",
  "message": "This operation is currently unavailable for new accounts."
}
```

### 2. ListCells

**Request**

```http
GET /cells HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 12
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "cells": []
}
```

### 3. ListRecoveryGroups

**Request**

```http
GET /recoverygroups HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 21
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "recoveryGroups": []
}
```

### 4. ListRules

The checks that readiness would run, per resource type.

**Request**

```http
GET /rules?resourceType=AWS%3A%3ADynamoDB%3A%3ATable HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 1672
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "rules": [
    {
      "resourceType": "AWS::DynamoDB::Table",
      "ruleDescription": "Inspects all DynamoDB tables to ensure that they have the same auto scaling configuration.",
      "ruleId": "DynamoAutoScalingConfiguration"
    },
    {
      "resourceType": "AWS::DynamoDB::Table",
      "ruleDescription": "Inspects all DynamoDB tables to ensure that they have the same provisioned read and write capacity.",
      "ruleId": "DynamoCapacity"
    },
    {
      "resourceType": "AWS::DynamoDB::Table",
      "ruleDescription": "Inspects all DynamoDB tables to ensure that they have the same table configuration.",
      "ruleId": "DynamoConfiguration"
    },
    {
      "resourceType": "AWS::DynamoDB::Table",
      "ruleDescription": "Inspects all DynamoDB tables to ensure that their global secondary indexes have the same provisioned capacity.",
      "ruleId": "DynamoGsiCapacity"
    },
    {
      "resourceType": "AWS::DynamoDB::Table",
      "ruleDescription": "Inspects all DynamoDB tables to ensure that their global secondary indexes have the same configuration.",
      "ruleId": "DynamoGsiConfig"
    },
    {
      "resourceType": "AWS::DynamoDB::Table",
      "ruleDescription": "Inspects all DynamoDB tables to ensure that their global secondary indexes have the same status.",
      "ruleId": "DynamoGsiStatus"
    },
    {
      "resourceType": "AWS::DynamoDB::Table",
      "ruleDescription": "Inspects all DynamoDB tables to ensure that they have the same normalized capacity.",
      "ruleId": "DynamoNormalizedCapacity"
    },
    {
      "resourceType": "AWS::DynamoDB::Table",
      "ruleDescription": "Inspects all DynamoDB tables to ensure that the DynamoDB service quotas are not close to being exceeded.",
      "ruleId": "DynamoQuotas"
    },
    {
      "resourceType": "AWS::DynamoDB::Table",
      "ruleDescription": "Inspects all DynamoDB tables to ensure that each is in the ACTIVE status.",
      "ruleId": "DynamoTableStatus"
    }
  ]
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 32 operations, 7 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CreateCell

Creates a cell in an account.

```http
POST /cells HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "cellName": "example"
}
```

```http
HTTP/1.1 403 Forbidden
content-type: application/json
x-amzn-errortype: AccessDeniedException
content-length: 104
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "AccessDeniedException",
  "message": "This operation is currently unavailable for new accounts."
}
```

`403` `AccessDeniedException`: the request was refused by authorization. See [the walkthrough](#1-createcell) for a successful call.

### CreateCrossAccountAuthorization

Creates a cross-account readiness authorization.

```http
POST /crossaccountauthorizations HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "crossAccountAuthorization": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: Validation
content-length: 71
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "Validation",
  "message": "Invalid cross account authorization"
}
```

`400` `Validation`: the placeholder values failed the operation's input validation.

### CreateReadinessCheck

Creates a readiness check in an account.

```http
POST /readinesschecks HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "readinessCheckName": "example",
  "resourceSetName": "example"
}
```

```http
HTTP/1.1 403 Forbidden
content-type: application/json
x-amzn-errortype: AccessDenied
content-length: 95
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "AccessDenied",
  "message": "This operation is currently unavailable for new accounts."
}
```

`403` `AccessDenied`: the request was refused by authorization.

### CreateRecoveryGroup

Creates a recovery group in an account.

```http
POST /recoverygroups HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "recoveryGroupName": "example"
}
```

```http
HTTP/1.1 403 Forbidden
content-type: application/json
x-amzn-errortype: AccessDeniedException
content-length: 104
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "AccessDeniedException",
  "message": "This operation is currently unavailable for new accounts."
}
```

`403` `AccessDeniedException`: the request was refused by authorization.

### CreateResourceSet

Creates a resource set.

```http
POST /resourcesets HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceSetName": "example",
  "resourceSetType": "example",
  "resources": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 222
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'resourceSetType' failed to satisfy constraint: Member must satisfy regular expression pattern: ^AWS::[A-Za-z0-9]+::[A-Za-z0-9]+$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteCell

Delete a cell.

```http
DELETE /cells/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteCrossAccountAuthorization

Deletes cross account readiness authorization.

```http
DELETE /crossaccountauthorizations/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 2
date: Wed, 16 Dec 2026 09:58:25 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteReadinessCheck

Deletes a readiness check.

```http
DELETE /readinesschecks/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteRecoveryGroup

Deletes a recovery group.

```http
DELETE /recoverygroups/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteResourceSet

Deletes a resource set.

```http
DELETE /resourcesets/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetArchitectureRecommendations

Gets recommendations about architecture designs for improving resiliency for an application, based on a recovery group.

```http
GET /recoverygroups/example/architectureRecommendations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCell

Gets information about a cell including cell name, cell Amazon Resource Name (ARN), ARNs of nested cells for this cell, and a list of those cell ARNs with their associated recovery group ARNs.

```http
GET /cells/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCellReadinessSummary

Gets readiness for a cell.

```http
GET /cellreadiness/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetReadinessCheck

Gets details about a readiness check.

```http
GET /readinesschecks/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetReadinessCheckResourceStatus

Gets individual readiness status for a readiness check.

```http
GET /readinesschecks/example/resource/example/status HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetReadinessCheckStatus

Gets the readiness status for an individual readiness check.

```http
GET /readinesschecks/example/status HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRecoveryGroup

Gets details about a recovery group, including a list of the cells that are included in it.

```http
GET /recoverygroups/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRecoveryGroupReadinessSummary

Displays a summary of information about a recovery group's readiness status.

```http
GET /recoverygroupreadiness/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResourceSet

Displays the details about a resource set, including a list of the resources in the set.

```http
GET /resourcesets/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListCells

Lists the cells for an account.

```http
GET /cells HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 12
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "cells": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListCrossAccountAuthorizations

Lists the cross-account readiness authorizations that are in place for an account.

```http
GET /crossaccountauthorizations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 33
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "crossAccountAuthorizations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListReadinessChecks

Lists the readiness checks for an account.

```http
GET /readinesschecks HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 22
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "readinessChecks": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListRecoveryGroups

Lists the recovery groups in an account.

```http
GET /recoverygroups HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 21
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "recoveryGroups": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResourceSets

Lists the resource sets in an account.

```http
GET /resourcesets HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 19
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "resourceSets": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListRules

Lists all readiness rules, or lists the readiness rules for a specific resource type.

```http
GET /rules HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 18596
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "nextToken": "76313a4157533a3a5244533a3a4442436c757374657223526473436c7573746572537461747573",
  "rules": [
    {
      "resourceType": "AWS::ApiGateway::Stage",
      "ruleDescription": "Inspects all API Gateway stages to ensure that they have same number of API Keys linked to them.",
      "ruleId": "ApiGwV1ApiKeyCount"
    },
    {
      "resourceType": "AWS::ApiGateway::Stage",
      "ruleDescription": "Inspects all API Gateway stages to ensure that they have the same API key source.",
      "ruleId": "ApiGwV1ApiKeySource"
    },
    {
      "resourceType": "AWS::ApiGateway::Stage",
      "ruleDescription": "Inspects all API Gateway stages to ensure that they have the same base path mappings.",
      "ruleId": "ApiGwV1BasePath"
    },
    {
      "resourceType": "AWS::ApiGateway::Stage",
… (485 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResources

Lists the tags for a resource.

```http
GET /tags/arn%3Aaws%3Aroute53-recovery-readiness%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 65
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotFoundException",
  "message": "Resource was not found"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagResource

Adds a tag to a resource.

```http
POST /tags/arn%3Aaws%3Aroute53-recovery-readiness%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 65
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotFoundException",
  "message": "Resource was not found"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagResource

Removes a tag from a resource.

```http
DELETE /tags/arn%3Aaws%3Aroute53-recovery-readiness%3Aus-east-1%3A000000000000%3Aexample%2Fexample?tagKeys=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 65
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotFoundException",
  "message": "Resource was not found"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateCell

Updates a cell to replace the list of nested cells with a new list of nested cells.

```http
PUT /cells/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "cells": [
    "example"
  ]
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateReadinessCheck

Updates a readiness check.

```http
PUT /readinesschecks/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceSetName": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateRecoveryGroup

Updates a recovery group.

```http
PUT /recoverygroups/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "cells": [
    "example"
  ]
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 69
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Resource not found"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateResourceSet

Updates a resource set.

```http
PUT /resourcesets/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53-recovery-readiness/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceSetType": "example",
  "resources": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 222
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'resourceSetType' failed to satisfy constraint: Member must satisfy regular expression pattern: ^AWS::[A-Za-z0-9]+::[A-Za-z0-9]+$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.
