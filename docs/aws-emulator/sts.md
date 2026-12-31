# AWS Security Token Service

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `STS`
- **sigv4 signing name:** `sts`
- **Endpoint prefix:** `sts`
- **ARN namespace:** `sts`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `sts`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `GetCallerIdentity`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:sts" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-www-form-urlencoded; charset=utf-8' \
  --data-binary 'Action=GetCallerIdentity&Version=2011-06-15' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Find out who the credentials belong to, get temporary credentials, and assume an IAM role. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. GetCallerIdentity

Every request is signed with the emulator's credentials, which belong to IAM user `emulator` in account `000000000000`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetCallerIdentity
&Version=2011-06-15
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 371
date: Thu, 31 Dec 2026 20:15:00 GMT

<GetCallerIdentityResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <GetCallerIdentityResult>
    <UserId>AIDAH5I7GEMO7ADXNFAZU</UserId>
    <Account>000000000000</Account>
    <Arn>arn:aws:iam::000000000000:user/emulator</Arn>
  </GetCallerIdentityResult>
  <ResponseMetadata>
    <RequestId>3fc6c065-7176-4739-95ea-46c34f434ff4</RequestId>
  </ResponseMetadata>
</GetCallerIdentityResponse>
```

### 2. GetSessionToken

Temporary credentials for the same user. The secret key and session token are redacted on this page.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSessionToken
&Version=2011-06-15
&DurationSeconds=900
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1322
date: Thu, 31 Dec 2026 20:15:00 GMT

<GetSessionTokenResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <GetSessionTokenResult>
    <Credentials xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
      <AccessKeyId>EMULATORASQEX4MVCXVE</AccessKeyId>
      <SecretAccessKey><redacted></SecretAccessKey>
      <SessionToken><redacted></SessionToken>
      <Expiration>2026-12-31T20:30:00Z</Expiration>
    </Credentials>
    <SessionTokenUtilization>17</SessionTokenUtilization>
    <SessionTokenSize>712</SessionTokenSize>
  </GetSessionTokenResult>
  <ResponseMetadata>
    <RequestId>670d912d-bc59-42a2-9718-96cb641a4eb2</RequestId>
  </ResponseMetadata>
</GetSessionTokenResponse>
```

### 3. AWS Identity and Access Management: CreateRole

An IAM role whose trust policy lets principals of this account assume it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 335
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRole
&Version=2010-05-08
&RoleName=docs-demo-role
&AssumeRolePolicyDocument=%7B%22Version%22%3A%20%222012-10-17%22%2C%20%22Statement%22%3A%20%5B%7B%22Effect%22%3A%20%22Allow%22%2C%20%22Principal%22%3A%20%7B%22AWS%22%3A%20%22arn%3Aaws%3Aiam%3A%3A000000000000%3Aroot%22%7D%2C%20%22Action%22%3A%20%22sts%3AAssumeRole%22%7D%5D%7D
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 868
date: Thu, 31 Dec 2026 20:15:00 GMT

<CreateRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateRoleResult>
    <Role xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <RoleName>docs-demo-role</RoleName>
      <RoleId>AROAXODETMR4B7SHGBIBR</RoleId>
      <Arn>arn:aws:iam::000000000000:role/docs-demo-role</Arn>
      <CreateDate>2026-12-31T20:15:00.594Z</CreateDate>
      <AssumeRolePolicyDocument>%7B%22Version%22%3A%20%222012-10-17%22%2C%20%22Statement%22%3A%20%5B%7B%22Effect%22%3A%20%22Allow%22%2C%20%22Principal%22%3A%20%7B%22AWS%22%3A%20%22arn%3Aaws%3Aiam%3A%3A000000000000%3Aroot%22%7D%2C%20%22Action%22%3A%20%22sts%3AAssumeRole%22%7D%5D%7D</AssumeRolePolicyDocument>
      <MaxSessionDuration>3600</MaxSessionDuration>
      <Tags></Tags>
      <RoleLastUsed></RoleLastUsed>
    </Role>
  </CreateRoleResult>
  <ResponseMetadata>
    <RequestId>8b2cc6a9-102a-4b24-bd1a-aa6255e64885</RequestId>
  </ResponseMetadata>
</CreateRoleResponse>
```

### 4. AssumeRole

STS checks the role's trust policy and returns credentials for the role session, identified by `AssumedRoleUser`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssumeRole
&Version=2011-06-15
&RoleArn=arn%3Aaws%3Aiam%3A%3A000000000000%3Arole%2Fdocs-demo-role
&RoleSessionName=docs-demo
&DurationSeconds=900
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1511
date: Thu, 31 Dec 2026 20:15:00 GMT

<AssumeRoleResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <AssumeRoleResult>
    <Credentials xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
      <AccessKeyId>EMULATORASU6DSAYEACH</AccessKeyId>
      <SecretAccessKey><redacted></SecretAccessKey>
      <SessionToken><redacted></SessionToken>
      <Expiration>2026-12-31T20:30:00Z</Expiration>
    </Credentials>
    <AssumedRoleUser>
      <AssumedRoleId>AROAXODETMR4B7SHGBIBR:docs-demo</AssumedRoleId>
      <Arn>arn:aws:sts::000000000000:assumed-role/docs-demo-role/docs-demo</Arn>
    </AssumedRoleUser>
    <PackedPolicySize>1</PackedPolicySize>
    <SessionTokenUtilization>17</SessionTokenUtilization>
    <SessionTokenSize>712</SessionTokenSize>
  </AssumeRoleResult>
  <ResponseMetadata>
    <RequestId>8e557e07-f63b-4161-9beb-4881834b261e</RequestId>
  </ResponseMetadata>
</AssumeRoleResponse>
```

### 5. AssumeRole

A role that does not exist is refused with 403 `AccessDenied`, as AWS does, so a caller cannot probe which roles exist.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 128
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssumeRole
&Version=2011-06-15
&RoleArn=arn%3Aaws%3Aiam%3A%3A000000000000%3Arole%2Fdoes-not-exist
&RoleSessionName=docs-demo
```

**Response**

```http
HTTP/1.1 403 Forbidden
content-type: text/xml
x-amzn-requestid: dfcb6540-db05-4872-a08b-4fc1ea55d8ce
content-length: 367
date: Thu, 31 Dec 2026 20:15:00 GMT

<ErrorResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>User: arn:aws:iam::000000000000:user/emulator is not authorized to perform: sts:AssumeRole on resource: arn:aws:iam::000000000000:role/does-not-exist</Message>
  </Error>
  <RequestId>dfcb6540-db05-4872-a08b-4fc1ea55d8ce</RequestId>
</ErrorResponse>
```

### 6. AWS Identity and Access Management: DeleteRole

Clean up.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRole
&Version=2010-05-08
&RoleName=docs-demo-role
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Thu, 31 Dec 2026 20:15:00 GMT

<DeleteRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteRoleResult></DeleteRoleResult>
  <ResponseMetadata>
    <RequestId>4100a070-597d-4da8-87b5-0309dbeb2d91</RequestId>
  </ResponseMetadata>
</DeleteRoleResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 11 operations, 3 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AssumeRole

Returns a set of temporary security credentials that you can use to access Amazon Web Services resources.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssumeRole
&Version=2011-06-15
&RoleArn=arn%3Aaws%3Asts%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&RoleSessionName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ca6384c9-f9b5-4791-a843-e50310c032f0
content-length: 243
date: Thu, 31 Dec 2026 20:15:00 GMT

<ErrorResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Request ARN is invalid</Message>
  </Error>
  <RequestId>ca6384c9-f9b5-4791-a843-e50310c032f0</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-assumerole) for a successful call.

### AssumeRoleWithSAML

Returns a set of temporary security credentials for users who have been authenticated via a SAML authentication response.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 213
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssumeRoleWithSAML
&Version=2011-06-15
&RoleArn=arn%3Aaws%3Asts%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&PrincipalArn=arn%3Aaws%3Asts%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&SAMLAssertion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 166c8114-b3e0-4e9e-bab5-82996772438c
content-length: 243
date: Thu, 31 Dec 2026 20:15:00 GMT

<ErrorResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Request ARN is invalid</Message>
  </Error>
  <RequestId>166c8114-b3e0-4e9e-bab5-82996772438c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AssumeRoleWithWebIdentity

Returns a set of temporary security credentials for users who have been authenticated in a mobile or web application with a web identity provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 171
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssumeRoleWithWebIdentity
&Version=2011-06-15
&RoleArn=arn%3Aaws%3Asts%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&RoleSessionName=example
&WebIdentityToken=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a7a8f62f-56e7-4cbc-bee9-d768dae10915
content-length: 243
date: Thu, 31 Dec 2026 20:15:00 GMT

<ErrorResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Request ARN is invalid</Message>
  </Error>
  <RequestId>a7a8f62f-56e7-4cbc-bee9-d768dae10915</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AssumeRoot

Returns a set of short term credentials you can use to perform privileged tasks on a member account in your organization.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssumeRoot
&Version=2011-06-15
&TargetPrincipal=example00000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 66222428-0aaa-4511-b24f-dd7393877ed9
content-length: 304
date: Thu, 31 Dec 2026 20:15:00 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at 'taskPolicyArn' failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>66222428-0aaa-4511-b24f-dd7393877ed9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DecodeAuthorizationMessage

Decodes additional information about the authorization status of a request from an encoded message returned in response to an Amazon Web Services request.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DecodeAuthorizationMessage
&Version=2011-06-15
&EncodedMessage=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 38eec76c-e278-4c1e-945c-76846f6fa6d3
content-length: 287
date: Thu, 31 Dec 2026 20:15:00 GMT

<ErrorResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAuthorizationMessageException</Code>
    <Message>Message is not valid: [123, 22, -90, -90, 87]</Message>
  </Error>
  <RequestId>38eec76c-e278-4c1e-945c-76846f6fa6d3</RequestId>
</ErrorResponse>
```

`400` `InvalidAuthorizationMessageException`.

### GetAccessKeyInfo

Returns the account identifier for the specified access key ID.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAccessKeyInfo
&Version=2011-06-15
&AccessKeyId=example000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 37df90f8-2167-4916-8570-682dcff6383d
content-length: 248
date: Thu, 31 Dec 2026 20:15:00 GMT

<ErrorResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Access key ID is not valid.</Message>
  </Error>
  <RequestId>37df90f8-2167-4916-8570-682dcff6383d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetCallerIdentity

Returns details about the IAM user or role whose credentials are used to call the operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetCallerIdentity
&Version=2011-06-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 371
date: Thu, 31 Dec 2026 20:15:00 GMT

<GetCallerIdentityResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <GetCallerIdentityResult>
    <UserId>AIDAH5I7GEMO7ADXNFAZU</UserId>
    <Account>000000000000</Account>
    <Arn>arn:aws:iam::000000000000:user/emulator</Arn>
  </GetCallerIdentityResult>
  <ResponseMetadata>
    <RequestId>1af25974-4093-435c-8113-63f0acae37d1</RequestId>
  </ResponseMetadata>
</GetCallerIdentityResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#1-getcalleridentity) for a successful call.

### GetDelegatedAccessToken

Exchanges a trade-in token for temporary Amazon Web Services credentials with the permissions associated with the assumed principal.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetDelegatedAccessToken
&Version=2011-06-15
&TradeInToken=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2910c46d-6b57-48fc-8a8a-c0cb509a8bbc
content-length: 243
date: Thu, 31 Dec 2026 20:15:00 GMT

<ErrorResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid trade-in token</Message>
  </Error>
  <RequestId>2910c46d-6b57-48fc-8a8a-c0cb509a8bbc</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetFederationToken

Returns a set of temporary security credentials (consisting of an access key ID, a secret access key, and a security token) for a user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetFederationToken
&Version=2011-06-15
&Name=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1517
date: Thu, 31 Dec 2026 20:15:00 GMT

<GetFederationTokenResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <GetFederationTokenResult>
    <Credentials xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
      <AccessKeyId>EMULATORASTGTDMRLLVU</AccessKeyId>
      <SecretAccessKey><redacted></SecretAccessKey>
      <SessionToken><redacted></SessionToken>
      <Expiration>2027-01-01T08:15:00Z</Expiration>
    </Credentials>
    <FederatedUser>
      <FederatedUserId>000000000000:example</FederatedUserId>
      <Arn>arn:aws:sts::000000000000:federated-user/example</Arn>
    </FederatedUser>
    <PackedPolicySize>1</PackedPolicySize>
    <SessionTokenUtilization>17</SessionTokenUtilization>
    <SessionTokenSize>712</SessionTokenSize>
  </GetFederationTokenResult>
  <ResponseMetadata>
    <RequestId>6ed06816-6b43-4b6d-9d5f-c54db2525cd7</RequestId>
  </ResponseMetadata>
</GetFederationTokenResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetSessionToken

Returns a set of temporary credentials for an Amazon Web Services account or IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSessionToken
&Version=2011-06-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1322
date: Thu, 31 Dec 2026 20:15:00 GMT

<GetSessionTokenResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <GetSessionTokenResult>
    <Credentials xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
      <AccessKeyId>EMULATORASURTU7QC5UP</AccessKeyId>
      <SecretAccessKey><redacted></SecretAccessKey>
      <SessionToken><redacted></SessionToken>
      <Expiration>2027-01-01T08:15:00Z</Expiration>
    </Credentials>
    <SessionTokenUtilization>17</SessionTokenUtilization>
    <SessionTokenSize>712</SessionTokenSize>
  </GetSessionTokenResult>
  <ResponseMetadata>
    <RequestId>07fd09b9-0eaa-4bc8-b73a-8e056e4c6417</RequestId>
  </ResponseMetadata>
</GetSessionTokenResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#2-getsessiontoken) for a successful call.

### GetWebIdentityToken

Returns a signed JSON Web Token (JWT) that represents the calling Amazon Web Services identity.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201500Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetWebIdentityToken
&Version=2011-06-15
&Audience.member.1=example
&SigningAlgorithm=examp
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: af8ea887-41ef-4513-8060-0ed91b509b07
content-length: 332
date: Thu, 31 Dec 2026 20:15:00 GMT

<ErrorResponse xmlns="https://sts.amazonaws.com/doc/2011-06-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Requested SigningAlgorithm is not supported. See the GetWebIdentityToken documentation for supported algorithms</Message>
  </Error>
  <RequestId>af8ea887-41ef-4513-8060-0ed91b509b07</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/sts/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with a form-encoded body: `Action` names the operation, `Version` the API version, and every input member is a flattened key such as `Tags.member.1.Key`.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way AWS Security Token Service answers in AWS: XML wrapped in `<OperationResponse><OperationResult>`. Errors captured on this page are an XML document rooted at `<ErrorResponse>`.

### Other services involved

The walkthrough also called [AWS Identity and Access Management](iam.md). They are separate services behind the same endpoint, sharing one account and one in-memory engine, so a resource created through one is immediately visible to the other.
