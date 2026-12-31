# Amazon Cognito Identity Pools

## Wire protocol

- **Protocol:** `awsJson1_1`
- **Request routing:** `POST /` with header `X-Amz-Target: AWSCognitoIdentityService.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `Cognito Identity`
- **sigv4 signing name:** `cognito-identity`
- **Endpoint prefix:** `cognito-identity`
- **ARN namespace:** `cognito-identity`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `cognito-identity`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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

### 1. CreateIdentityPool

Pool ids have the form `region:uuid`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityService.CreateIdentityPool
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityPoolName": "docs_demo_pool",
  "AllowUnauthenticatedIdentities": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 958ff1f2-2879-400d-a227-01e02ce2f3e3
content-length: 353
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "IdentityPoolId": "us-east-1:0e90cf19-04a9-410c-bc8e-15f222af0135",
  "IdentityPoolName": "docs_demo_pool",
  "AllowUnauthenticatedIdentities": true,
  "IdentityPoolTags": {},
  "IdentityPoolArn": "arn:aws:cognito-identity:us-east-1:000000000000:identitypool/us-east-1:0e90cf19-04a9-410c-bc8e-15f222af0135",
  "CreationDate": 1798748039.85,
  "LastModifiedDate": 1798748039.85
}
```

### 2. AWS Identity and Access Management: CreateRole

The IAM role guests receive; Cognito assumes it on their behalf with web identity federation. The trust policy's conditions limit it to guests of this pool; without the `aud` condition, IAM refuses the policy (`MalformedPolicyDocument`).

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 629
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRole
&Version=2010-05-08
&RoleName=docs-demo-guest
&AssumeRolePolicyDocument=%7B%22Version%22%3A%20%222012-10-17%22%2C%20%22Statement%22%3A%20%5B%7B%22Effect%22%3A%20%22Allow%22%2C%20%22Principal%22%3A%20%7B%22Federated%22%3A%20%22cognito-identity.amazonaws.com%22%7D%2C%20%22Action%22%3A%20%22sts%3AAssumeRoleWithWebIdentity%22%2C%20%22Condition%22%3A%20%7B%22StringEquals%22%3A%20%7B%22cognito-identity.amazonaws.com%3Aaud%22%3A%20%22us-east-1%3A0e90cf19-04a9-410c-bc8e-15f222af0135%22%7D%2C%20%22ForAnyValue%3AStringLike%22%3A%20%7B%22cognito-identity.amazonaws.com%3Aamr%22%3A%20%22unauthenticated%22%7D%7D%7D%5D%7D
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1163
date: Thu, 31 Dec 2026 20:13:59 GMT

<CreateRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateRoleResult>
    <Role xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <RoleName>docs-demo-guest</RoleName>
      <RoleId>AROAOWVOJOY3VBWOJCSHY</RoleId>
      <Arn>arn:aws:iam::000000000000:role/docs-demo-guest</Arn>
      <CreateDate>2026-12-31T20:13:59.904Z</CreateDate>
      <AssumeRolePolicyDocument>%7B%22Version%22%3A%20%222012-10-17%22%2C%20%22Statement%22%3A%20%5B%7B%22Effect%22%3A%20%22Allow%22%2C%20%22Principal%22%3A%20%7B%22Federated%22%3A%20%22cognito-identity.amazonaws.com%22%7D%2C%20%22Action%22%3A%20%22sts%3AAssumeRoleWithWebIdentity%22%2C%20%22Condition%22%3A%20%7B%22StringEquals%22%3A%20%7B%22cognito-identity.amazonaws.com%3Aaud%22%3A%20%22us-east-1%3A0e90cf19-04a9-410c-bc8e-15f222af0135%22%7D%2C%20%22ForAnyValue%3AStringLike%22%3A%20%7B%22cognito-identity.amazonaws.com%3Aamr%22%3A%20%22unauthenticated%22%7D%7D%7D%5D%7D</AssumeRolePolicyDocument>
      <MaxSessionDuration>3600</MaxSessionDuration>
      <Tags></Tags>
      <RoleLastUsed></RoleLastUsed>
    </Role>
  </CreateRoleResult>
  <ResponseMetadata>
    <RequestId>c8982242-fe51-4927-8cc9-2cce0c0980b1</RequestId>
  </ResponseMetadata>
</CreateRoleResponse>
```

### 3. SetIdentityPoolRoles

Map unauthenticated (guest) identities to the role.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSCognitoIdentityService.SetIdentityPoolRoles
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityPoolId": "us-east-1:0e90cf19-04a9-410c-bc8e-15f222af0135",
  "Roles": {
    "unauthenticated": "arn:aws:iam::000000000000:role/docs-demo-guest"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: ff52a178-12a2-4fd3-a816-c8f5635799d4
content-length: 2
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccountId": "000000000000",
  "IdentityPoolId": "us-east-1:0e90cf19-04a9-410c-bc8e-15f222af0135"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 96e39592-0c97-4a84-96d2-e78e0fd211d5
content-length: 63
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "IdentityId": "us-east-1:266be8d4-5687-43d7-a0dd-9664a35f1b9d"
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
X-Amz-Date: 20261231T201359Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityId": "us-east-1:266be8d4-5687-43d7-a0dd-9664a35f1b9d"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d7438c73-162e-42e1-b9a5-8e3e2eca953a
content-length: 929
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "IdentityId": "us-east-1:266be8d4-5687-43d7-a0dd-9664a35f1b9d",
  "Credentials": {
    "AccessKeyId": "EMULATORASLQCMUJAKXX",
    "SecretKey": "<redacted>",
    "SessionToken": "<redacted>",
    "Expiration": 1798751639.912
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
X-Amz-Date: 20261231T201359Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityPoolId": "us-east-1:0e90cf19-04a9-410c-bc8e-15f222af0135"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: fba880f4-0918-403e-a9ea-21e132ed6189
content-length: 353
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "IdentityPoolId": "us-east-1:0e90cf19-04a9-410c-bc8e-15f222af0135",
  "IdentityPoolName": "docs_demo_pool",
  "AllowUnauthenticatedIdentities": true,
  "IdentityPoolTags": {},
  "IdentityPoolArn": "arn:aws:cognito-identity:us-east-1:000000000000:identitypool/us-east-1:0e90cf19-04a9-410c-bc8e-15f222af0135",
  "CreationDate": 1798748039.85,
  "LastModifiedDate": 1798748039.85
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
X-Amz-Date: 20261231T201359Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdentityPoolId": "us-east-1:0e90cf19-04a9-410c-bc8e-15f222af0135"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 197c2722-72ea-47b7-bc76-ad20aba528c2
content-length: 2
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AccountId": "000000000000",
  "IdentityPoolId": "us-east-1:0e90cf19-04a9-410c-bc8e-15f222af0135"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a5ddf14a-f136-41d2-96b8-f4bca772fcbb
x-amzn-errortype: ResourceNotFoundException:
content-length: 123
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "IdentityPool 'us-east-1:0e90cf19-04a9-410c-bc8e-15f222af0135' not found."
}
```

### 9. AWS Identity and Access Management: DeleteRole

Clean up the role.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRole
&Version=2010-05-08
&RoleName=docs-demo-guest
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Thu, 31 Dec 2026 20:13:59 GMT

<DeleteRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteRoleResult></DeleteRoleResult>
  <ResponseMetadata>
    <RequestId>59a02e73-4e5a-4582-914c-d62b4075d62e</RequestId>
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
X-Amz-Date: 20261231T201359Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolName": "example","AllowUnauthenticatedIdentities": false}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5d8e2089-3ef8-4d22-9429-64e72204dfa4
content-length: 349
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "IdentityPoolId": "us-east-1:19846c1c-569c-41e9-bfad-e54d14803bef",
  "IdentityPoolName": "example",
  "AllowUnauthenticatedIdentities": false,
  "IdentityPoolTags": {},
  "IdentityPoolArn": "arn:aws:cognito-identity:us-east-1:000000000000:identitypool/us-east-1:19846c1c-569c-41e9-bfad-e54d14803bef",
  "CreationDate": 1798748039.921,
  "LastModifiedDate": 1798748039.921
}
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#1-createidentitypool) for a successful call.

### DeleteIdentities

Deletes identities from an identity pool.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
X-Amz-Target: AWSCognitoIdentityService.DeleteIdentities
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201359Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityIdsToDelete": ["example"]}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: bc0307ce-2d2f-41e2-9789-9bc0c30cb576
x-amzn-errortype: ValidationException:
content-length: 349
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b47a3d25-07cc-4cd9-9521-f2cf69533bad
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ae451301-3919-44ee-a39a-eacd703a2b07
x-amzn-errortype: ValidationException:
content-length: 202
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6ea8ec42-6855-4079-be2f-6a66f79f005f
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2c9f4e6a-9b36-4aa8-9b7e-b68c842299fc
x-amzn-errortype: ValidationException:
content-length: 202
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: dd478742-c2bc-4dba-90e1-0a68fc040aea
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2554a272-b443-4f58-ba8a-1e009bdc0d82
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4c100959-5b95-4922-b837-67d1a9010389
x-amzn-errortype: ValidationException:
content-length: 202
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","Logins": {"key": "example"}}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ba6b8805-901f-4a2d-b3ea-6964f5a596c8
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","IdentityProviderName": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 61300200-0efd-4747-b906-e5202fd5b825
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","MaxResults": 1}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 264d7fdb-b4c9-4827-965f-57c04dc4290b
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 17
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"MaxResults": 1}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9dc7759e-d85e-456f-8ffa-714ebafd7050
content-length: 308
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "IdentityPools": [
    {
      "IdentityPoolId": "us-east-1:19846c1c-569c-41e9-bfad-e54d14803bef",
      "IdentityPoolName": "example",
      "IdentityPoolArn": "arn:aws:cognito-identity:us-east-1:000000000000:identitypool/us-east-1:19846c1c-569c-41e9-bfad-e54d14803bef",
      "CreationDate": 1798748039.921,
      "LastModifiedDate": 1798748039.921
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
X-Amz-Date: 20261231T201359Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"ResourceArn": "arn:aws:cognitoidentity:us-east-1:000000000000:example/example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 271d1b29-1e15-4a56-af12-86c8a9ece01e
x-amzn-errortype: InvalidParameterException:
content-length: 102
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 61d4694a-bc14-46e9-8a1a-9220e44176f5
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"SourceUserIdentifier": "example","DestinationUserIdentifier": "example","DeveloperProviderName": "example","IdentityPoolId": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 98a9bfe3-4f61-4c98-94fa-3231b05cdd52
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","Roles": {"key": "example0000000000000"}}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 54beae7e-0dea-4ae5-9343-0797d36da442
x-amzn-errortype: ValidationException:
content-length: 490
date: Thu, 31 Dec 2026 20:13:59 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'identityPoolId' failed to satisfy constraint: Member must satisfy regular expression pattern: [\\w-]+:[0-9a-f-]+; Value '{key=example0000000000000}' at 'roles' failed to satisfy constraint: Map keys must satisfy constraint: [Member must have length less than or equal to 128, Member must have length greater than or equal to 1, Member must satisfy regular expression pattern: (un)?authenticated]"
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
X-Amz-Date: 20261231T201359Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","IdentityProviderName": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ed54a2e0-d060-4ce6-a2e6-68f2789d7af2
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"ResourceArn": "arn:aws:cognitoidentity:us-east-1:000000000000:example/example","Tags": {"key": "example"}}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a46b69ca-5eea-4e3d-b799-d3e59eedbfca
x-amzn-errortype: InvalidParameterException:
content-length: 102
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example","IdentityPoolId": "example","DeveloperProviderName": "example","DeveloperUserIdentifier": "example"}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e05c2a07-b12c-43fc-81fa-367cec755749
x-amzn-errortype: ValidationException:
content-length: 337
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityId": "example","Logins": {"key": "example"},"LoginsToRemove": ["example"]}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c2335580-cb11-40eb-85d0-eafc89fef71b
x-amzn-errortype: ValidationException:
content-length: 202
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"ResourceArn": "arn:aws:cognitoidentity:us-east-1:000000000000:example/example","TagKeys": ["example"]}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 13d69e26-7932-4bbb-b746-0848d9af66cb
x-amzn-errortype: InvalidParameterException:
content-length: 102
date: Thu, 31 Dec 2026 20:13:59 GMT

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
X-Amz-Date: 20261231T201359Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cognito-identity/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{"IdentityPoolId": "example","IdentityPoolName": "example","AllowUnauthenticatedIdentities": false}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 58ea1ee4-2334-4916-8fab-e54423d0e669
x-amzn-errortype: ValidationException:
content-length: 206
date: Thu, 31 Dec 2026 20:13:59 GMT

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
