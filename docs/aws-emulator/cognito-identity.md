# Amazon Cognito Identity Pools

## Wire protocol

- **Protocol:** `awsJson1_1`
- **Request routing:** `POST /` with header `X-Amz-Target: AWSCognitoIdentityService.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `Cognito Identity`
- **sigv4 signing name:** `cognito-identity`
- **Endpoint prefix:** `cognito-identity`
- **ARN namespace:** `cognito-identity`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `cognito-identity`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261203T155637Z
Content-Length: 347
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 03 Dec 2026 15:56:37 GMT

<CreateRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateRoleResult>
    <Role xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <RoleName>docs-demo-guest</RoleName>
      <RoleId>AROAOWVOJOY3VBWOJCSHY</RoleId>
      <Arn>arn:aws:iam::000000000000:role/docs-demo-guest</Arn>
      <CreateDate>2026-12-03T15:56:37.969Z</CreateDate>
      <AssumeRolePolicyDocument>%7B%22Version%22%3A%20%222012-10-17%22%2C%20%22Statement%22%3A%20%5B%7B%22Effect%22%3A%20%22Allow%22%2C%20%22Principal%22%3A%20%7B%22Federated%22%3A%20%22cognito-identity.amazonaws.com%22%7D%2C%20%22Action%22%3A%20%22sts%3AAssumeRoleWithWebIdentity%22%7D%5D%7D</AssumeRolePolicyDocument>
      <MaxSessionDuration>3600</MaxSessionDuration>
      <Tags></Tags>
      <RoleLastUsed></RoleLastUsed>
    </Role>
  </CreateRoleResult>
  <ResponseMetadata>
    <RequestId>79320d64-98da-4a4d-8b12-a67811c4c561</RequestId>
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
X-Amz-Date: 20261203T155637Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityPoolName": "docs_demo_pool",
  "AllowUnauthenticatedIdentities": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 73ae1090-62be-426d-abc0-30bdcc903ccf
content-length: 367
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "IdentityPoolId": "us-east-1:dbfb777d-2586-445e-bb6f-056034d9cbd6",
  "IdentityPoolName": "docs_demo_pool",
  "AllowUnauthenticatedIdentities": true,
  "IdentityPoolTags": {},
  "IdentityPoolArn": "arn:aws:cognito-identity:us-east-1:000000000000:identitypool/us-east-1:dbfb777d-2586-445e-bb6f-056034d9cbd6",
  "CreationDate": 1796313397.9726548,
  "LastModifiedDate": 1796313397.9726548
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
X-Amz-Date: 20261203T155637Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityPoolId": "us-east-1:dbfb777d-2586-445e-bb6f-056034d9cbd6",
  "Roles": {
    "unauthenticated": "arn:aws:iam::000000000000:role/docs-demo-guest"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: af29a73b-7c32-4160-bdfb-70106df9b1a8
content-length: 2
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccountId": "000000000000",
  "IdentityPoolId": "us-east-1:dbfb777d-2586-445e-bb6f-056034d9cbd6"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 00396d27-88fb-452b-b5bb-54c89b7ba7e0
content-length: 63
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "IdentityId": "us-east-1:78547d8d-25e9-47ca-8cf4-44f10e40498e"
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
X-Amz-Date: 20261203T155637Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityId": "us-east-1:78547d8d-25e9-47ca-8cf4-44f10e40498e"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 89d7bc46-83be-4543-9610-49fb225e576b
content-length: 934
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "IdentityId": "us-east-1:78547d8d-25e9-47ca-8cf4-44f10e40498e",
  "Credentials": {
    "AccessKeyId": "EMULATORASW57OA652QL",
    "SecretKey": "<redacted>",
    "SessionToken": "<redacted>",
    "Expiration": 1796316997.980719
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
X-Amz-Date: 20261203T155637Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityPoolId": "us-east-1:dbfb777d-2586-445e-bb6f-056034d9cbd6"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a93aba46-4607-4d22-9552-45e6773bc7e4
content-length: 367
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "IdentityPoolId": "us-east-1:dbfb777d-2586-445e-bb6f-056034d9cbd6",
  "IdentityPoolName": "docs_demo_pool",
  "AllowUnauthenticatedIdentities": true,
  "IdentityPoolTags": {},
  "IdentityPoolArn": "arn:aws:cognito-identity:us-east-1:000000000000:identitypool/us-east-1:dbfb777d-2586-445e-bb6f-056034d9cbd6",
  "CreationDate": 1796313397.9726548,
  "LastModifiedDate": 1796313397.9726548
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
X-Amz-Date: 20261203T155637Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityPoolId": "us-east-1:dbfb777d-2586-445e-bb6f-056034d9cbd6"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2c6487e9-ce0c-4ed3-b79f-a148a0f0377f
content-length: 2
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccountId": "000000000000",
  "IdentityPoolId": "us-east-1:dbfb777d-2586-445e-bb6f-056034d9cbd6"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ba3d4c5e-0bfd-4e2c-b0e9-943aae215dc2
x-amzn-errortype: ResourceNotFoundException:
content-length: 123
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "IdentityPool 'us-east-1:dbfb777d-2586-445e-bb6f-056034d9cbd6' not found."
}
```

### 9. AWS Identity and Access Management: DeleteRole

Clean up the role.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155637Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRole
&Version=2010-05-08
&RoleName=docs-demo-guest
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Thu, 03 Dec 2026 15:56:37 GMT

<DeleteRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteRoleResult></DeleteRoleResult>
  <ResponseMetadata>
    <RequestId>96bd1c7b-cd1d-48ef-ad99-131bb3e745fe</RequestId>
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
X-Amz-Date: 20261203T155637Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolName": "example","AllowUnauthenticatedIdentities": false}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d7eb530a-6072-468e-914c-e884d052d4ce
content-length: 361
date: Thu, 03 Dec 2026 15:56:37 GMT

{
  "IdentityPoolId": "us-east-1:53d40571-2cd8-4f5b-926f-6f6169b832e3",
  "IdentityPoolName": "example",
  "AllowUnauthenticatedIdentities": false,
  "IdentityPoolTags": {},
  "IdentityPoolArn": "arn:aws:cognito-identity:us-east-1:000000000000:identitypool/us-east-1:53d40571-2cd8-4f5b-926f-6f6169b832e3",
  "CreationDate": 1796313397.9892476,
  "LastModifiedDate": 1796313397.9892476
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
X-Amz-Date: 20261203T155637Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityIdsToDelete": ["example"]}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0810fe11-00e6-474f-9704-6d49ef5ba4b8
x-amzn-errortype: ValidationException:
content-length: 349
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d6d0c0b4-8c58-4fa4-b79d-69cebe46c4f6
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: db01079e-abed-4ff6-b373-13779f3fe14f
x-amzn-errortype: ValidationException:
content-length: 202
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2cce095d-6eb3-4ff2-a6d9-28adba097ea8
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155637Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5b891651-cf12-4068-87d9-12ec89235751
x-amzn-errortype: ValidationException:
content-length: 202
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 270feaa9-35fe-4d6b-97e7-1f83f1c2612a
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 03 Dec 2026 15:56:37 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fca61208-03ad-4efe-ac30-eaa48d1cc8b3
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a6490d2c-f878-4c65-a1f9-e86191656434
x-amzn-errortype: ValidationException:
content-length: 202
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","Logins": {"key": "example"}}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b1148c7b-e4a8-425d-861f-185c771c8783
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","IdentityProviderName": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e7c61019-9b46-43f1-9248-2254d55cee26
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","MaxResults": 1}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1f011594-1a88-41b3-8699-e599eb735a9d
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 17
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"MaxResults": 1}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a050c452-e304-41ed-9be3-e11327ac3040
content-length: 320
date: Thu, 03 Dec 2026 15:56:38 GMT

{
  "IdentityPools": [
    {
      "IdentityPoolId": "us-east-1:53d40571-2cd8-4f5b-926f-6f6169b832e3",
      "IdentityPoolName": "example",
      "IdentityPoolArn": "arn:aws:cognito-identity:us-east-1:000000000000:identitypool/us-east-1:53d40571-2cd8-4f5b-926f-6f6169b832e3",
      "CreationDate": 1796313397.9892476,
      "LastModifiedDate": 1796313397.9892476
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
X-Amz-Date: 20261203T155638Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"ResourceArn": "arn:aws:cognitoidentity:us-east-1:000000000000:example/example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 65a61b50-168c-4cee-b72a-93f376b4f549
x-amzn-errortype: InvalidParameterException:
content-length: 102
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 34b2c377-d6bf-4ce4-85b8-bc598ee9ab96
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"SourceUserIdentifier": "example","DestinationUserIdentifier": "example","DeveloperProviderName": "example","IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a3056df7-f188-4a21-bcef-fc862d4ebd40
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","Roles": {"key": "example0000000000000"}}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5e27c2d4-f981-4a9e-97ff-8e94d1a7ba78
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","IdentityProviderName": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6c150c37-c460-4426-b070-6f11b8810da7
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"ResourceArn": "arn:aws:cognitoidentity:us-east-1:000000000000:example/example","Tags": {"key": "example"}}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 31da998f-3d67-4fea-9715-e9a5048ec1e0
x-amzn-errortype: InvalidParameterException:
content-length: 102
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example","IdentityPoolId": "example","DeveloperProviderName": "example","DeveloperUserIdentifier": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 779ca127-8449-4ba7-92b5-69fee3ad5138
x-amzn-errortype: ValidationException:
content-length: 337
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example","Logins": {"key": "example"},"LoginsToRemove": ["example"]}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 65a0ec21-5a2e-450f-a311-a97d661867b7
x-amzn-errortype: ValidationException:
content-length: 202
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"ResourceArn": "arn:aws:cognitoidentity:us-east-1:000000000000:example/example","TagKeys": ["example"]}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 12b5e1d9-7cee-47f0-8aa8-9bacc9bdacc6
x-amzn-errortype: InvalidParameterException:
content-length: 102
date: Thu, 03 Dec 2026 15:56:38 GMT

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
X-Amz-Date: 20261203T155638Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","IdentityPoolName": "example","AllowUnauthenticatedIdentities": false}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7d027255-6b85-42f6-9dc5-0d355dace7aa
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 03 Dec 2026 15:56:38 GMT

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
