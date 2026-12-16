# Amazon Cognito Identity Pools

## Wire protocol

- **Protocol:** `awsJson1_1`
- **Request routing:** `POST /` with header `X-Amz-Target: AWSCognitoIdentityService.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `Cognito Identity`
- **sigv4 signing name:** `cognito-identity`
- **Endpoint prefix:** `cognito-identity`
- **ARN namespace:** `cognito-identity`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `cognito-identity`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListIdentityPools`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:cognito-identity" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: AWSCognitoIdentityService.ListIdentityPools' \
  --data-binary '{"MaxResults": 10}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create an identity pool that allows guest access, and exchange a guest identity for temporary AWS credentials. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. AWS Identity and Access Management: CreateRole

The IAM role guests receive; Cognito assumes it on their behalf with web identity federation.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 347
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRole
&Version=2010-05-08
&RoleName=docs-demo-guest
&AssumeRolePolicyDocument=%7B%22Version%22%3A%20%222012-10-17%22%2C%20%22Statement%22%3A%20%5B%7B%22Effect%22%3A%20%22Allow%22%2C%20%22Principal%22%3A%20%7B%22Federated%22%3A%20%22cognito-identity.amazonaws.com%22%7D%2C%20%22Action%22%3A%20%22sts%3AAssumeRoleWithWebIdentity%22%7D%5D%7D
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 881
date: Wed, 16 Dec 2026 09:56:45 GMT

<CreateRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateRoleResult>
    <Role xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <RoleName>docs-demo-guest</RoleName>
      <RoleId>AROAOWVOJOY3VBWOJCSHY</RoleId>
      <Arn>arn:aws:iam::000000000000:role/docs-demo-guest</Arn>
      <CreateDate>2026-12-16T09:56:45.376Z</CreateDate>
      <AssumeRolePolicyDocument>%7B%22Version%22%3A%20%222012-10-17%22%2C%20%22Statement%22%3A%20%5B%7B%22Effect%22%3A%20%22Allow%22%2C%20%22Principal%22%3A%20%7B%22Federated%22%3A%20%22cognito-identity.amazonaws.com%22%7D%2C%20%22Action%22%3A%20%22sts%3AAssumeRoleWithWebIdentity%22%7D%5D%7D</AssumeRolePolicyDocument>
      <MaxSessionDuration>3600</MaxSessionDuration>
      <Tags></Tags>
      <RoleLastUsed></RoleLastUsed>
    </Role>
  </CreateRoleResult>
  <ResponseMetadata>
    <RequestId>383e618f-2358-4ab6-be9b-b1a130988c52</RequestId>
  </ResponseMetadata>
</CreateRoleResponse>
```

### 2. CreateIdentityPool

Pool ids have the form `region:uuid`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityService.CreateIdentityPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityPoolName": "docs_demo_pool",
  "AllowUnauthenticatedIdentities": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 07280e05-b84b-46db-ac98-2208921bf349
content-length: 355
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "IdentityPoolId": "us-east-1:77a2b6c4-a6ee-41fc-9149-b77f67ba52d6",
  "IdentityPoolName": "docs_demo_pool",
  "AllowUnauthenticatedIdentities": true,
  "IdentityPoolTags": {},
  "IdentityPoolArn": "arn:aws:cognito-identity:us-east-1:000000000000:identitypool/us-east-1:77a2b6c4-a6ee-41fc-9149-b77f67ba52d6",
  "CreationDate": 1797415005.389,
  "LastModifiedDate": 1797415005.389
}
```

### 3. SetIdentityPoolRoles

Map unauthenticated (guest) identities to the role.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityService.SetIdentityPoolRoles
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityPoolId": "us-east-1:77a2b6c4-a6ee-41fc-9149-b77f67ba52d6",
  "Roles": {
    "unauthenticated": "arn:aws:iam::000000000000:role/docs-demo-guest"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2216c752-20b2-44c0-99ef-8ce32c049060
content-length: 2
date: Wed, 16 Dec 2026 09:56:45 GMT

{}
```

### 4. GetId

Without any login provider this mints a guest identity id.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityService.GetId
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccountId": "000000000000",
  "IdentityPoolId": "us-east-1:77a2b6c4-a6ee-41fc-9149-b77f67ba52d6"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c45ed3f8-8191-4a11-b669-c6d50d514685
content-length: 63
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "IdentityId": "us-east-1:0b34a4a7-56d9-4f58-be20-cdb687afa3a0"
}
```

### 5. GetCredentialsForIdentity

Cognito assumes the guest role and returns temporary credentials (the secret key and session token are redacted).

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityService.GetCredentialsForIdentity
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityId": "us-east-1:0b34a4a7-56d9-4f58-be20-cdb687afa3a0"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4509dbe1-4a97-45f4-acda-4ec738f7695b
content-length: 929
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "IdentityId": "us-east-1:0b34a4a7-56d9-4f58-be20-cdb687afa3a0",
  "Credentials": {
    "AccessKeyId": "EMULATORAS6W4M43MYID",
    "SecretKey": "<redacted>",
    "SessionToken": "<redacted>",
    "Expiration": 1797418605.409
  }
}
```

### 6. DescribeIdentityPool

The pool's settings.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityService.DescribeIdentityPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityPoolId": "us-east-1:77a2b6c4-a6ee-41fc-9149-b77f67ba52d6"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: e119a1c8-a6c5-42d8-b34b-5889a7200606
content-length: 355
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "IdentityPoolId": "us-east-1:77a2b6c4-a6ee-41fc-9149-b77f67ba52d6",
  "IdentityPoolName": "docs_demo_pool",
  "AllowUnauthenticatedIdentities": true,
  "IdentityPoolTags": {},
  "IdentityPoolArn": "arn:aws:cognito-identity:us-east-1:000000000000:identitypool/us-east-1:77a2b6c4-a6ee-41fc-9149-b77f67ba52d6",
  "CreationDate": 1797415005.389,
  "LastModifiedDate": 1797415005.389
}
```

### 7. DeleteIdentityPool

Delete the pool ...

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityService.DeleteIdentityPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityPoolId": "us-east-1:77a2b6c4-a6ee-41fc-9149-b77f67ba52d6"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 90f17ed0-6be2-4755-886c-6ff38ede239a
content-length: 2
date: Wed, 16 Dec 2026 09:56:45 GMT

{}
```

### 8. GetId

... after which identities can no longer be minted from it: `ResourceNotFoundException`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityService.GetId
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccountId": "000000000000",
  "IdentityPoolId": "us-east-1:77a2b6c4-a6ee-41fc-9149-b77f67ba52d6"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 77fa235f-937a-4b8c-92c0-56a93fec8c55
x-amzn-errortype: ResourceNotFoundException:
content-length: 123
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "IdentityPool 'us-east-1:77a2b6c4-a6ee-41fc-9149-b77f67ba52d6' not found."
}
```

### 9. AWS Identity and Access Management: DeleteRole

Clean up the role.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRole
&Version=2010-05-08
&RoleName=docs-demo-guest
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Wed, 16 Dec 2026 09:56:45 GMT

<DeleteRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteRoleResult></DeleteRoleResult>
  <ResponseMetadata>
    <RequestId>ce12a65c-18a7-438d-9b63-a23837f97461</RequestId>
  </ResponseMetadata>
</DeleteRoleResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 23 operations, 2 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CreateIdentityPool

Creates a new identity pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.CreateIdentityPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolName": "example","AllowUnauthenticatedIdentities": false}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 238ad750-059c-4d19-8158-ac2b3e519c2e
content-length: 349
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "IdentityPoolId": "us-east-1:482ede96-8fc6-4b24-8fb0-ce1961d71102",
  "IdentityPoolName": "example",
  "AllowUnauthenticatedIdentities": false,
  "IdentityPoolTags": {},
  "IdentityPoolArn": "arn:aws:cognito-identity:us-east-1:000000000000:identitypool/us-east-1:482ede96-8fc6-4b24-8fb0-ce1961d71102",
  "CreationDate": 1797415005.436,
  "LastModifiedDate": 1797415005.436
}
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#2-createidentitypool) for a successful call.

### DeleteIdentities

Deletes identities from an identity pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.DeleteIdentities
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityIdsToDelete": ["example"]}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b78cf6e1-b5db-4436-afb4-98e68fffc673
x-amzn-errortype: ValidationException:
content-length: 349
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value '[example]' at 'identityIdsToDelete' failed to satisfy constraint: Member must satisfy constraint: [Member must have length less than or equal to 55, Member must have length greater than or equal to 1, Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+]"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteIdentityPool

Deletes an identity pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.DeleteIdentityPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: eee33085-7bda-42a6-a0dd-8a59e7cde8f4
x-amzn-errortype: ValidationException:
content-length: 206
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deleteidentitypool) for a successful call.

### DescribeIdentity

Returns metadata related to the given identity, including when the identity was created and any associated linked logins.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.DescribeIdentity
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f8d2bb12-e626-409f-809d-c1ab7d2c13f4
x-amzn-errortype: ValidationException:
content-length: 202
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeIdentityPool

Gets details about a particular identity pool, including the pool name, ID description, creation date, and current number of users.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.DescribeIdentityPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4ec9712d-16b0-4b37-b450-d8ac9345b678
x-amzn-errortype: ValidationException:
content-length: 206
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-describeidentitypool) for a successful call.

### GetCredentialsForIdentity

Returns credentials for the provided identity ID.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.GetCredentialsForIdentity
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2f1b1c12-b1e7-4598-9135-57dd516b28f7
x-amzn-errortype: ValidationException:
content-length: 202
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-getcredentialsforidentity) for a successful call.

### GetId

Generates (or retrieves) IdentityID.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.GetId
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 09946a95-30ef-4779-a7c6-8e96fea65245
x-amzn-errortype: ValidationException:
content-length: 206
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-getid) for a successful call.

### GetIdentityPoolRoles

Gets the roles for an identity pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.GetIdentityPoolRoles
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a87934fa-7dbc-4eee-8bfb-2a4305a7ba2b
x-amzn-errortype: ValidationException:
content-length: 206
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetOpenIdToken

Gets an OpenID token, using a known Cognito ID.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.GetOpenIdToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 73720b69-f802-4c01-ba71-fd6478a23942
x-amzn-errortype: ValidationException:
content-length: 202
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetOpenIdTokenForDeveloperIdentity

Registers (or retrieves) a Cognito IdentityId and an OpenID Connect token for a user authenticated by your backend authentication process.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.GetOpenIdTokenForDeveloperIdentity
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","Logins": {"key": "example"}}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4160386e-b3e1-462a-af34-a52de3f5d01f
x-amzn-errortype: ValidationException:
content-length: 206
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetPrincipalTagAttributeMap

Use GetPrincipalTagAttributeMap to list all mappings between PrincipalTags and user attributes.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.GetPrincipalTagAttributeMap
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","IdentityProviderName": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a6a8d13e-f504-4b48-a976-984a028912aa
x-amzn-errortype: ValidationException:
content-length: 206
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListIdentities

Lists the identities in an identity pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.ListIdentities
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","MaxResults": 1}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 81ddc62a-71c1-430e-929d-4f6cd43a335e
x-amzn-errortype: ValidationException:
content-length: 206
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListIdentityPools

Lists all of the Cognito identity pools registered for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.ListIdentityPools
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 17
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"MaxResults": 1}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0626e413-befa-42c3-96e1-bedd1ed607b0
content-length: 308
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "IdentityPools": [
    {
      "IdentityPoolId": "us-east-1:482ede96-8fc6-4b24-8fb0-ce1961d71102",
      "IdentityPoolName": "example",
      "IdentityPoolArn": "arn:aws:cognito-identity:us-east-1:000000000000:identitypool/us-east-1:482ede96-8fc6-4b24-8fb0-ce1961d71102",
      "CreationDate": 1797415005.436,
      "LastModifiedDate": 1797415005.436
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Lists the tags that are assigned to an Amazon Cognito identity pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"ResourceArn": "arn:aws:cognitoidentity:us-east-1:000000000000:example/example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 809ea2a7-8c25-4f85-b339-a93780c312f7
x-amzn-errortype: InvalidParameterException:
content-length: 102
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "InvalidParameterException",
  "message": "ARN in SecureServiceAuthStrategy failed validation:"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### LookupDeveloperIdentity

Retrieves the IdentityID associated with a DeveloperUserIdentifier or the list of DeveloperUserIdentifier values associated with an IdentityId for an existing identity.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.LookupDeveloperIdentity
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 816beb9e-baab-4bba-8630-eb18526f9dd0
x-amzn-errortype: ValidationException:
content-length: 206
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### MergeDeveloperIdentities

Merges two users having different IdentityId s, existing in the same identity pool, and identified by the same developer provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.MergeDeveloperIdentities
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"SourceUserIdentifier": "example","DestinationUserIdentifier": "example","DeveloperProviderName": "example","IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 920d3b2d-877e-4d72-a90e-55075851fc09
x-amzn-errortype: ValidationException:
content-length: 206
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### SetIdentityPoolRoles

Sets the roles for an identity pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.SetIdentityPoolRoles
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","Roles": {"key": "example0000000000000"}}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 28b3de88-321c-474e-88c7-4de2477268cc
x-amzn-errortype: ValidationException:
content-length: 206
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-setidentitypoolroles) for a successful call.

### SetPrincipalTagAttributeMap

You can use this operation to use default (username and clientID) attribute or custom attribute mappings.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.SetPrincipalTagAttributeMap
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","IdentityProviderName": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 65005fed-e954-4580-850f-5760c7c93aeb
x-amzn-errortype: ValidationException:
content-length: 206
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TagResource

Assigns a set of tags to the specified Amazon Cognito identity pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"ResourceArn": "arn:aws:cognitoidentity:us-east-1:000000000000:example/example","Tags": {"key": "example"}}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 70402dab-f509-414c-8811-5150ccf3a647
x-amzn-errortype: InvalidParameterException:
content-length: 102
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "InvalidParameterException",
  "message": "ARN in SecureServiceAuthStrategy failed validation:"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UnlinkDeveloperIdentity

Unlinks a DeveloperUserIdentifier from an existing identity.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.UnlinkDeveloperIdentity
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example","IdentityPoolId": "example","DeveloperProviderName": "example","DeveloperUserIdentifier": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b2c44a1a-880f-4150-8b4a-de579c93fe08
x-amzn-errortype: ValidationException:
content-length: 337
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'identityId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+; Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UnlinkIdentity

Unlinks a federated identity from an existing account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.UnlinkIdentity
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example","Logins": {"key": "example"},"LoginsToRemove": ["example"]}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: aac32ef6-41af-46db-9388-9f9ae2c0b7f4
x-amzn-errortype: ValidationException:
content-length: 202
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UntagResource

Removes the specified tags from the specified Amazon Cognito identity pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"ResourceArn": "arn:aws:cognitoidentity:us-east-1:000000000000:example/example","TagKeys": ["example"]}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 538aaa3f-af16-479d-8092-b1c81f21593b
x-amzn-errortype: InvalidParameterException:
content-length: 102
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "InvalidParameterException",
  "message": "ARN in SecureServiceAuthStrategy failed validation:"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateIdentityPool

Updates the configuration of an identity pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.UpdateIdentityPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095645Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","IdentityPoolName": "example","AllowUnauthenticatedIdentities": false}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 45d51baa-5a67-472c-be81-07e2d9228ba4
x-amzn-errortype: ValidationException:
content-length: 206
date: Wed, 16 Dec 2026 09:56:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/cognito-identity/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with the operation named in the `X-Amz-Target` header and a JSON body of the input's member names.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon Cognito Identity Pools answers in AWS: a JSON body. Errors captured on this page are a JSON body with `__type`, `message`, plus the `x-amzn-errortype` header.

### Other services involved

The walkthrough also called [AWS Identity and Access Management](iam.md). They are separate services behind the same endpoint, sharing one account and one in-memory engine, so a resource created through one is immediately visible to the other.
