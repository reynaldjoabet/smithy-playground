# AWS Identity and Access Management

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `IAM`
- **sigv4 signing name:** `iam`
- **Endpoint prefix:** `iam`
- **ARN namespace:** `iam`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `iam`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListUsers`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:iam" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-www-form-urlencoded; charset=utf-8' \
  --data-binary 'Action=ListUsers&Version=2010-05-08' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a user, give it a managed policy and an access key, then remove everything. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateUser

IAM is global: the ARN has no Region. The user id starts with `AIDA`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateUser
&Version=2010-05-08
&UserName=docs-demo-user
&Tags.member.1.Key=team
&Tags.member.1.Value=docs
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 543
date: Thu, 31 Dec 2026 20:14:35 GMT

<CreateUserResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateUserResult>
    <User xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <UserName>docs-demo-user</UserName>
      <UserId>AIDABGXEQES5NRCCJJWAN</UserId>
      <Arn>arn:aws:iam::000000000000:user/docs-demo-user</Arn>
      <CreateDate>2026-12-31T20:14:35.545Z</CreateDate>
      <Tags>
        <member>
          <Key>team</Key>
          <Value>docs</Value>
        </member>
      </Tags>
    </User>
  </CreateUserResult>
  <ResponseMetadata>
    <RequestId>cf1e3d38-16cd-45eb-a269-9ffd0ccc6815</RequestId>
  </ResponseMetadata>
</CreateUserResponse>
```

### 2. CreatePolicy

A customer managed policy, created at version `v1`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 301
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePolicy
&Version=2010-05-08
&PolicyName=docs-demo-read
&PolicyDocument=%7B%22Version%22%3A%20%222012-10-17%22%2C%20%22Statement%22%3A%20%5B%7B%22Effect%22%3A%20%22Allow%22%2C%20%22Action%22%3A%20%5B%22s3%3AGetObject%22%2C%20%22s3%3AListBucket%22%5D%2C%20%22Resource%22%3A%20%22%2A%22%7D%5D%7D
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 735
date: Thu, 31 Dec 2026 20:14:35 GMT

<CreatePolicyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreatePolicyResult>
    <Policy xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <PolicyName>docs-demo-read</PolicyName>
      <PolicyId>ANPABGXEQES5NRCCJJWAN</PolicyId>
      <Arn>arn:aws:iam::000000000000:policy/docs-demo-read</Arn>
      <Path>/</Path>
      <DefaultVersionId>v1</DefaultVersionId>
      <AttachmentCount>0</AttachmentCount>
      <PermissionsBoundaryUsageCount>0</PermissionsBoundaryUsageCount>
      <IsAttachable>true</IsAttachable>
      <CreateDate>2026-12-31T20:14:35.593Z</CreateDate>
      <UpdateDate>2026-12-31T20:14:35.593Z</UpdateDate>
      <Tags></Tags>
    </Policy>
  </CreatePolicyResult>
  <ResponseMetadata>
    <RequestId>9cd78082-37e7-4834-aef2-61fbc0f7ed78</RequestId>
  </ResponseMetadata>
</CreatePolicyResponse>
```

### 3. AttachUserPolicy

Attaching returns an empty result.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachUserPolicy
&Version=2010-05-08
&UserName=docs-demo-user
&PolicyArn=arn%3Aaws%3Aiam%3A%3A000000000000%3Apolicy%2Fdocs-demo-read
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 248
date: Thu, 31 Dec 2026 20:14:35 GMT

<AttachUserPolicyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <AttachUserPolicyResult></AttachUserPolicyResult>
  <ResponseMetadata>
    <RequestId>e04d9a0e-b718-47d6-b54b-93784284c15e</RequestId>
  </ResponseMetadata>
</AttachUserPolicyResponse>
```

### 4. ListAttachedUserPolicies

The attachment is visible on the user.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAttachedUserPolicies
&Version=2010-05-08
&UserName=docs-demo-user
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 525
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListAttachedUserPoliciesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListAttachedUserPoliciesResult>
    <AttachedPolicies>
      <member xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
        <PolicyName>docs-demo-read</PolicyName>
        <PolicyArn>arn:aws:iam::000000000000:policy/docs-demo-read</PolicyArn>
      </member>
    </AttachedPolicies>
    <IsTruncated>false</IsTruncated>
  </ListAttachedUserPoliciesResult>
  <ResponseMetadata>
    <RequestId>290a9b0c-52f7-4b8d-b6da-853177e4623d</RequestId>
  </ResponseMetadata>
</ListAttachedUserPoliciesResponse>
```

### 5. CreateAccessKey

The secret access key is only ever returned here; it is redacted on this page.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAccessKey
&Version=2010-05-08
&UserName=docs-demo-user
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 546
date: Thu, 31 Dec 2026 20:14:35 GMT

<CreateAccessKeyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateAccessKeyResult>
    <AccessKey xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <UserName>docs-demo-user</UserName>
      <AccessKeyId>EMULATORAKS5Y7HGML33</AccessKeyId>
      <Status>Active</Status>
      <SecretAccessKey><redacted></SecretAccessKey>
      <CreateDate>2026-12-31T20:14:35.601Z</CreateDate>
    </AccessKey>
  </CreateAccessKeyResult>
  <ResponseMetadata>
    <RequestId>a069c9e2-5ec7-446c-9658-06a2a064ec61</RequestId>
  </ResponseMetadata>
</CreateAccessKeyResponse>
```

### 6. DeleteUser

A user that still has keys and policies cannot be deleted: 409 `DeleteConflict`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUser
&Version=2010-05-08
&UserName=docs-demo-user
```

**Response**

```http
HTTP/1.1 409 Conflict
content-type: text/xml
x-amzn-requestid: a7ab8b13-9bd0-4411-9462-1fcbccec6a04
content-length: 273
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>DeleteConflict</Code>
    <Message>Cannot delete entity, must detach all policies first.</Message>
  </Error>
  <RequestId>a7ab8b13-9bd0-4411-9462-1fcbccec6a04</RequestId>
</ErrorResponse>
```

### 7. DeleteAccessKey

Remove the key ...

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAccessKey
&Version=2010-05-08
&UserName=docs-demo-user
&AccessKeyId=EMULATORAKS5Y7HGML33
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 244
date: Thu, 31 Dec 2026 20:14:35 GMT

<DeleteAccessKeyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteAccessKeyResult></DeleteAccessKeyResult>
  <ResponseMetadata>
    <RequestId>96af8372-d56d-494f-957d-9f5833601607</RequestId>
  </ResponseMetadata>
</DeleteAccessKeyResponse>
```

### 8. DetachUserPolicy

... detach the policy ...

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachUserPolicy
&Version=2010-05-08
&UserName=docs-demo-user
&PolicyArn=arn%3Aaws%3Aiam%3A%3A000000000000%3Apolicy%2Fdocs-demo-read
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 248
date: Thu, 31 Dec 2026 20:14:35 GMT

<DetachUserPolicyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DetachUserPolicyResult></DetachUserPolicyResult>
  <ResponseMetadata>
    <RequestId>13cd14c3-4341-4318-b9c1-31c564207b10</RequestId>
  </ResponseMetadata>
</DetachUserPolicyResponse>
```

### 9. DeletePolicy

... delete it ...

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePolicy
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3A%3A000000000000%3Apolicy%2Fdocs-demo-read
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 232
date: Thu, 31 Dec 2026 20:14:35 GMT

<DeletePolicyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeletePolicyResult></DeletePolicyResult>
  <ResponseMetadata>
    <RequestId>c7494d12-6d4a-4367-a782-f6bc18f813d4</RequestId>
  </ResponseMetadata>
</DeletePolicyResponse>
```

### 10. DeleteUser

... and now the user can be deleted.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUser
&Version=2010-05-08
&UserName=docs-demo-user
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Thu, 31 Dec 2026 20:14:35 GMT

<DeleteUserResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteUserResult></DeleteUserResult>
  <ResponseMetadata>
    <RequestId>bee8989d-056b-43f8-8523-900d75386764</RequestId>
  </ResponseMetadata>
</DeleteUserResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 180 operations, 34 accepted the placeholder call, 4 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.595* answered `501` in 1.0.385 and were captured again on 2026-11-24.

### AcceptDelegationRequest

Accepts a delegation request, granting the requested temporary access.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcceptDelegationRequest
&Version=2010-05-08
&DelegationRequestId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 5fa66d43-d6af-42be-ae13-6815a4fde905
content-length: 263
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>DelegationRequest not found: example000000000</Message>
  </Error>
  <RequestId>5fa66d43-d6af-42be-ae13-6815a4fde905</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AcquireRole

Creates an IAM role from the specified role template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcquireRole
&Version=2010-05-08
&TemplateArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 57eec9a3-a264-4512-bf1d-4a966fc86891
content-length: 255
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid ARN:  Could not be parsed!</Message>
  </Error>
  <RequestId>57eec9a3-a264-4512-bf1d-4a966fc86891</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AddClientIDToOpenIDConnectProvider

Adds a new client ID (also known as audience) to the list of client IDs already registered for the specified IAM OpenID Connect (OIDC) provider resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 165
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddClientIDToOpenIDConnectProvider
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ClientID=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a0235794-d04d-486f-9acf-e5dcbcafe60b
content-length: 309
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenIDConnect Provider not found for arn arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>a0235794-d04d-486f-9acf-e5dcbcafe60b</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AddRoleToInstanceProfile

Adds the specified IAM role to the specified instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddRoleToInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0d684a81-8cdd-4dc7-91d4-431ac52586bb
content-length: 259
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Instance Profile example cannot be found.</Message>
  </Error>
  <RequestId>0d684a81-8cdd-4dc7-91d4-431ac52586bb</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AddUserToGroup

Adds the specified user to the specified group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddUserToGroup
&Version=2010-05-08
&GroupName=example
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: aae5a176-c519-44e5-a849-f44d6d542e7a
content-length: 262
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>aae5a176-c519-44e5-a849-f44d6d542e7a</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AssociateDelegationRequest

Associates a delegation request with the current identity.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateDelegationRequest
&Version=2010-05-08
&DelegationRequestId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d5061697-77a7-44e3-a689-92fe19954ec7
content-length: 264
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Delegation request not found: example000000000</Message>
  </Error>
  <RequestId>d5061697-77a7-44e3-a689-92fe19954ec7</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AttachGroupPolicy

Attaches the specified managed policy to the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachGroupPolicy
&Version=2010-05-08
&GroupName=example
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 90dd50ba-1e80-4825-9a51-8d508f4475ec
content-length: 289
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>90dd50ba-1e80-4825-9a51-8d508f4475ec</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AttachRolePolicy

Attaches the specified managed policy to the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachRolePolicy
&Version=2010-05-08
&RoleName=example
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1b761dc1-a08a-4372-9794-a76400cbf4c5
content-length: 289
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>1b761dc1-a08a-4372-9794-a76400cbf4c5</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AttachUserPolicy

Attaches the specified managed policy to the specified user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachUserPolicy
&Version=2010-05-08
&UserName=example
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f535111a-8601-4b11-8b7e-954d142a0f8a
content-length: 289
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>f535111a-8601-4b11-8b7e-954d142a0f8a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-attachuserpolicy) for a successful call.

### ChangePassword

Changes the password of the IAM user who is calling this operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ChangePassword
&Version=2010-05-08
&OldPassword=<redacted>
&NewPassword=<redacted>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 54d1bcb3-e9aa-4a8f-b3bf-5878789cd99c
content-length: 266
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Login Profile for User emulator cannot be found.</Message>
  </Error>
  <RequestId>54d1bcb3-e9aa-4a8f-b3bf-5878789cd99c</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateAccessKey

Creates a new Amazon Web Services secret access key and corresponding Amazon Web Services access key ID for the specified user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAccessKey
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 540
date: Thu, 31 Dec 2026 20:14:35 GMT

<CreateAccessKeyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateAccessKeyResult>
    <AccessKey xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <UserName>emulator</UserName>
      <AccessKeyId>EMULATORAK4P3UOKFXPE</AccessKeyId>
      <Status>Active</Status>
      <SecretAccessKey><redacted></SecretAccessKey>
      <CreateDate>2026-12-31T20:14:35.635Z</CreateDate>
    </AccessKey>
  </CreateAccessKeyResult>
  <ResponseMetadata>
    <RequestId>a19dc7e8-a687-4749-a9e2-ed128a8be7c5</RequestId>
  </ResponseMetadata>
</CreateAccessKeyResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#5-createaccesskey) for a successful call.

### CreateAccountAlias

Creates an alias for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAccountAlias
&Version=2010-05-08
&AccountAlias=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 256
date: Thu, 31 Dec 2026 20:14:35 GMT

<CreateAccountAliasResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateAccountAliasResult></CreateAccountAliasResult>
  <ResponseMetadata>
    <RequestId>7fd48d5d-33e0-46bb-9a2a-c88449a9707d</RequestId>
  </ResponseMetadata>
</CreateAccountAliasResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateDelegationRequest

Creates an IAM delegation request for temporary access delegation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 145
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDelegationRequest
&Version=2010-05-08
&Description=example
&RequestorWorkflowId=example
&NotificationChannel=example
&SessionDuration=300
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 267e0c9d-508a-4649-b103-4c40c2e23e7a
content-length: 307
date: Thu, 31 Dec 2026 20:14:35 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value at &apos;permissions&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>267e0c9d-508a-4649-b103-4c40c2e23e7a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateGroup

Creates a new group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateGroup
&Version=2010-05-08
&GroupName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 476
date: Thu, 31 Dec 2026 20:14:35 GMT

<CreateGroupResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateGroupResult>
    <Group xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <GroupName>example</GroupName>
      <GroupId>AGPABGXEQES5NRCCJJWAN</GroupId>
      <Arn>arn:aws:iam::000000000000:group/example</Arn>
      <CreateDate>2026-12-31T20:14:35.641Z</CreateDate>
    </Group>
  </CreateGroupResult>
  <ResponseMetadata>
    <RequestId>c6f1aed4-2ecb-4ae6-871e-b2c4c6dc43d9</RequestId>
  </ResponseMetadata>
</CreateGroupResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateInstanceProfile

Creates a new instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 615
date: Thu, 31 Dec 2026 20:14:35 GMT

<CreateInstanceProfileResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateInstanceProfileResult>
    <InstanceProfile xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <InstanceProfileName>example</InstanceProfileName>
      <InstanceProfileId>AIPABGXEQES5NRCCJJWAN</InstanceProfileId>
      <Arn>arn:aws:iam::000000000000:instance-profile/example</Arn>
      <CreateDate>2026-12-31T20:14:35.643Z</CreateDate>
      <Roles></Roles>
      <Tags></Tags>
    </InstanceProfile>
  </CreateInstanceProfileResult>
  <ResponseMetadata>
    <RequestId>b327f1a9-e5d3-4c65-b1d0-066ec47572a5</RequestId>
  </ResponseMetadata>
</CreateInstanceProfileResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateLoginProfile

Creates a password for the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLoginProfile
&Version=2010-05-08
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cbfd279a-2241-46d7-944e-ee9d27104ba9
content-length: 301
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Password must be specified unless the request is made with an AssumeRoot session</Message>
  </Error>
  <RequestId>cbfd279a-2241-46d7-944e-ee9d27104ba9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateOpenIDConnectProvider

Creates an IAM entity to describe an identity provider (IdP) that supports OpenID Connect (OIDC) .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateOpenIDConnectProvider
&Version=2010-05-08
&Url=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7489645d-a9e9-456e-9215-17759c713442
content-length: 199
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
  </Error>
  <RequestId>7489645d-a9e9-456e-9215-17759c713442</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### CreatePolicy

Creates a new managed policy for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePolicy
&Version=2010-05-08
&PolicyName=example
&PolicyDocument=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2da40582-075e-4865-8dab-7c75754fe787
content-length: 253
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedPolicyDocument</Code>
    <Message>Syntax errors in policy.</Message>
  </Error>
  <RequestId>2da40582-075e-4865-8dab-7c75754fe787</RequestId>
</ErrorResponse>
```

`400` `MalformedPolicyDocument`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createpolicy) for a successful call.

### CreatePolicyVersion

Creates a new version of the specified managed policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePolicyVersion
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&PolicyDocument=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 507cfe73-8957-4b12-a648-858e26a86580
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>507cfe73-8957-4b12-a648-858e26a86580</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### CreateRole

Creates a new role for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRole
&Version=2010-05-08
&RoleName=example
&AssumeRolePolicyDocument=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1ac68336-41a9-4d67-b283-a1b295d5dadd
content-length: 262
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedPolicyDocument</Code>
    <Message>This policy contains invalid Json</Message>
  </Error>
  <RequestId>1ac68336-41a9-4d67-b283-a1b295d5dadd</RequestId>
</ErrorResponse>
```

`400` `MalformedPolicyDocument`: the placeholder values failed the operation's input validation.

### CreateSAMLProvider

Creates an IAM resource that describes an identity provider (IdP) that supports SAML 2.0.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 1079
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSAMLProvider
&Version=2010-05-08
&SAMLMetadataDocument=example000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 70df0df0-8c1f-44bd-8175-1e146bba8718
content-length: 248
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Invalid SAML metadata document</Message>
  </Error>
  <RequestId>70df0df0-8c1f-44bd-8175-1e146bba8718</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### CreateServiceLinkedRole

Creates an IAM role that is linked to a specific Amazon Web Services service.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateServiceLinkedRole
&Version=2010-05-08
&AWSServiceName=example
```

```http
HTTP/1.1 403 Forbidden
content-type: text/xml
x-amzn-requestid: a0878214-13d4-4900-b31a-bd86957b5b54
content-length: 277
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>example is not a valid AWS service name (Service Principal)</Message>
  </Error>
  <RequestId>a0878214-13d4-4900-b31a-bd86957b5b54</RequestId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### CreateServiceSpecificCredential

Generates a set of credentials consisting of a user name and password that can be used to access the service specified in the request.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateServiceSpecificCredential
&Version=2010-05-08
&UserName=example
&ServiceName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c659e414-388f-4c83-a197-8d278fe0e901
content-length: 287
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>No such service example is supported for Service Specific Credentials</Message>
  </Error>
  <RequestId>c659e414-388f-4c83-a197-8d278fe0e901</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateUser

Creates a new IAM user for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateUser
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 477
date: Thu, 31 Dec 2026 20:14:35 GMT

<CreateUserResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateUserResult>
    <User xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <UserName>example</UserName>
      <UserId>AIDAOWVOJOY3VBWOJCSHY</UserId>
      <Arn>arn:aws:iam::000000000000:user/example</Arn>
      <CreateDate>2026-12-31T20:14:35.67Z</CreateDate>
      <Tags></Tags>
    </User>
  </CreateUserResult>
  <ResponseMetadata>
    <RequestId>68d9ddeb-bef4-4e50-844f-f8670fc5cb22</RequestId>
  </ResponseMetadata>
</CreateUserResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#1-createuser) for a successful call.

### CreateVirtualMFADevice

Creates a new virtual MFA device for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVirtualMFADevice
&Version=2010-05-08
&VirtualMFADeviceName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1830
date: Thu, 31 Dec 2026 20:14:35 GMT

<CreateVirtualMFADeviceResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateVirtualMFADeviceResult>
    <VirtualMFADevice xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <SerialNumber>arn:aws:iam::000000000000:mfa/example</SerialNumber>
      <Base32StringSeed>SVpIVk1ZM0hOUkNFNlRMWE1WSUhHNkpUTlZUWEVNSlo=</Base32StringSeed>
      <QRCodePNG><redacted></QRCodePNG>
      <Tags></Tags>
    </VirtualMFADevice>
  </CreateVirtualMFADeviceResult>
  <ResponseMetadata>
    <RequestId>ca2a32e8-ca7f-4255-95c9-34955a856288</RequestId>
  </ResponseMetadata>
</CreateVirtualMFADeviceResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeactivateMFADevice

Deactivates the specified MFA device and removes it from association with the user name for which it was originally enabled.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeactivateMFADevice
&Version=2010-05-08
&SerialNumber=example00
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: de2f8967-5535-4346-ae76-84da49727c56
content-length: 273
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>MFA Device with serial number example00 does not exist.</Message>
  </Error>
  <RequestId>de2f8967-5535-4346-ae76-84da49727c56</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteAccessKey

Deletes the access key pair associated with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAccessKey
&Version=2010-05-08
&AccessKeyId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 19bf99aa-b90c-4c11-bbcb-e9c8e956019a
content-length: 274
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Access Key with id example000000000 cannot be found.</Message>
  </Error>
  <RequestId>19bf99aa-b90c-4c11-bbcb-e9c8e956019a</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-deleteaccesskey) for a successful call.

### DeleteAccountAlias

Deletes the specified Amazon Web Services account alias.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAccountAlias
&Version=2010-05-08
&AccountAlias=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 256
date: Thu, 31 Dec 2026 20:14:35 GMT

<DeleteAccountAliasResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteAccountAliasResult></DeleteAccountAliasResult>
  <ResponseMetadata>
    <RequestId>130e9f37-87f3-422f-ad43-a60a6ad5585c</RequestId>
  </ResponseMetadata>
</DeleteAccountAliasResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteAccountPasswordPolicy

Deletes the password policy for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAccountPasswordPolicy
&Version=2010-05-08
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 71f35ad7-4154-4e50-a842-4845b61eb341
content-length: 278
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The account policy with name PasswordPolicy cannot be found.</Message>
  </Error>
  <RequestId>71f35ad7-4154-4e50-a842-4845b61eb341</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteGroup

Deletes the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteGroup
&Version=2010-05-08
&GroupName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 228
date: Thu, 31 Dec 2026 20:14:35 GMT

<DeleteGroupResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteGroupResult></DeleteGroupResult>
  <ResponseMetadata>
    <RequestId>fd96dbb6-87f6-40e4-93cd-7b34d067cd9a</RequestId>
  </ResponseMetadata>
</DeleteGroupResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteGroupPolicy

Deletes the specified inline policy that is embedded in the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteGroupPolicy
&Version=2010-05-08
&GroupName=example
&PolicyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 86d20aa1-37ca-4cac-8774-d76eeee047dd
content-length: 262
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>86d20aa1-37ca-4cac-8774-d76eeee047dd</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteInstanceProfile

Deletes the specified instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 268
date: Thu, 31 Dec 2026 20:14:35 GMT

<DeleteInstanceProfileResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteInstanceProfileResult></DeleteInstanceProfileResult>
  <ResponseMetadata>
    <RequestId>eb942d54-c7fc-4763-9363-dc7c0bb83465</RequestId>
  </ResponseMetadata>
</DeleteInstanceProfileResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteLoginProfile

Deletes the password for the specified IAM user or root user, For more information, see Managing passwords for IAM users .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoginProfile
&Version=2010-05-08
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 09f82e66-1bbf-4db6-b968-f2b6a90d6902
content-length: 266
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Login Profile for User emulator cannot be found.</Message>
  </Error>
  <RequestId>09f82e66-1bbf-4db6-b968-f2b6a90d6902</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteOpenIDConnectProvider

Deletes an OpenID Connect identity provider (IdP) resource object in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteOpenIDConnectProvider
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: fa1fa7a3-e1e0-4385-ac0f-1197d6136d90
content-length: 309
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenId connect Provider arn:aws:iam:us-east-1:000000000000:example/example cannot be found.</Message>
  </Error>
  <RequestId>fa1fa7a3-e1e0-4385-ac0f-1197d6136d90</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeletePolicy

Deletes the specified managed policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePolicy
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b4658c27-05a9-414e-878c-d3bc04e2c19e
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>b4658c27-05a9-414e-878c-d3bc04e2c19e</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation. See [the walkthrough](#9-deletepolicy) for a successful call.

### DeletePolicyVersion

Deletes the specified version from the specified managed policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePolicyVersion
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&VersionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: da98ccc7-35c7-483d-af3a-adc5f570475d
content-length: 360
date: Thu, 31 Dec 2026 20:14:35 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value at &apos;versionId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: v[1-9][0-9]*(\.[A-Za-z0-9-]*)?</Message>
  </Error>
  <RequestId>da98ccc7-35c7-483d-af3a-adc5f570475d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteRole

Deletes the specified role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRole
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 19a6b5fc-a8ee-4596-840c-8764eeb12de1
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>19a6b5fc-a8ee-4596-840c-8764eeb12de1</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteRolePermissionsBoundary

Deletes the permissions boundary for the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRolePermissionsBoundary
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6192ee07-acde-426a-86c1-7907d2961098
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>6192ee07-acde-426a-86c1-7907d2961098</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteRolePolicy

Deletes the specified inline policy that is embedded in the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRolePolicy
&Version=2010-05-08
&RoleName=example
&PolicyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 65359ac7-3275-4bcb-b02d-c613f0c94b51
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>65359ac7-3275-4bcb-b02d-c613f0c94b51</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSAMLProvider

Deletes a SAML provider resource in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSAMLProvider
&Version=2010-05-08
&SAMLProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 52bf922d-59f7-40f2-879a-eadb082ec081
content-length: 249
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>52bf922d-59f7-40f2-879a-eadb082ec081</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteSSHPublicKey

Deletes the specified SSH public key.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSSHPublicKey
&Version=2010-05-08
&UserName=example
&SSHPublicKeyId=example0000000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0b80436e-bd96-425b-ae76-b4fbc9a3efb3
content-length: 278
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Public Key with id example0000000000000 cannot be found.</Message>
  </Error>
  <RequestId>0b80436e-bd96-425b-ae76-b4fbc9a3efb3</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteServerCertificate

Deletes the specified server certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteServerCertificate
&Version=2010-05-08
&ServerCertificateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2c56dcb9-ec57-44d5-8f42-5e763e971004
content-length: 275
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Server Certificate with name example cannot be found.</Message>
  </Error>
  <RequestId>2c56dcb9-ec57-44d5-8f42-5e763e971004</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteServiceLinkedRole

Submits a service-linked role deletion request and returns a DeletionTaskId , which you can use to check the status of the deletion.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteServiceLinkedRole
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 34687892-eb82-41ae-a4d5-341cbf151e3d
content-length: 257
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Cannot find the service role to delete.</Message>
  </Error>
  <RequestId>34687892-eb82-41ae-a4d5-341cbf151e3d</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteServiceSpecificCredential

Deletes the specified service-specific credential.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteServiceSpecificCredential
&Version=2010-05-08
&ServiceSpecificCredentialId=example0000000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a8b3320d-f234-4559-8fc3-498b75227b7b
content-length: 264
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>No such credential example0000000000000 exists</Message>
  </Error>
  <RequestId>a8b3320d-f234-4559-8fc3-498b75227b7b</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSigningCertificate

Deletes a signing certificate associated with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSigningCertificate
&Version=2010-05-08
&CertificateId=example00000000000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 91324731-79ef-4822-b2e2-e6089eb2ef1f
content-length: 283
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Certificate with id example00000000000000000 cannot be found.</Message>
  </Error>
  <RequestId>91324731-79ef-4822-b2e2-e6089eb2ef1f</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUser

Deletes the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUser
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Thu, 31 Dec 2026 20:14:35 GMT

<DeleteUserResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteUserResult></DeleteUserResult>
  <ResponseMetadata>
    <RequestId>8915efaf-0adf-40e7-a066-72fa689ef2f1</RequestId>
  </ResponseMetadata>
</DeleteUserResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#10-deleteuser) for a successful call.

### DeleteUserPermissionsBoundary

Deletes the permissions boundary for the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUserPermissionsBoundary
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: cf340fc1-fe98-42cb-ab61-2ecf69fd57c5
content-length: 245
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>User example was not found.</Message>
  </Error>
  <RequestId>cf340fc1-fe98-42cb-ab61-2ecf69fd57c5</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserPolicy

Deletes the specified inline policy that is embedded in the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUserPolicy
&Version=2010-05-08
&UserName=example
&PolicyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b06f7f9c-702a-4766-9940-35734fdc15d2
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>b06f7f9c-702a-4766-9940-35734fdc15d2</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteVirtualMFADevice

Deletes a virtual MFA device.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVirtualMFADevice
&Version=2010-05-08
&SerialNumber=example00
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a2665112-42ae-4d33-bd05-902537b42369
content-length: 273
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>MFA Device with serial number example00 does not exist.</Message>
  </Error>
  <RequestId>a2665112-42ae-4d33-bd05-902537b42369</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DetachGroupPolicy

Removes the specified managed policy from the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachGroupPolicy
&Version=2010-05-08
&GroupName=example
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9b4d24cf-f92a-4f00-b555-6871dbd4e67d
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>9b4d24cf-f92a-4f00-b555-6871dbd4e67d</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### DetachRolePolicy

Removes the specified managed policy from the specified role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachRolePolicy
&Version=2010-05-08
&RoleName=example
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 83468f8a-731d-4690-88a2-24f36531d5b9
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>83468f8a-731d-4690-88a2-24f36531d5b9</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### DetachUserPolicy

Removes the specified managed policy from the specified user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachUserPolicy
&Version=2010-05-08
&UserName=example
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8ece3961-232e-47a2-823e-8befa69ae422
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>8ece3961-232e-47a2-823e-8befa69ae422</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation. See [the walkthrough](#8-detachuserpolicy) for a successful call.

### DisableOrganizationsRootCredentialsManagement

Disables the management of privileged root user credentials across member accounts in your organization.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableOrganizationsRootCredentialsManagement
&Version=2010-05-08
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: c12f625e-0fd6-4ba3-b4eb-a76e2ff5eeb0
content-length: 328
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DisableOrganizationsRootCredentialsManagement is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>c12f625e-0fd6-4ba3-b4eb-a76e2ff5eeb0</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DisableOrganizationsRootSessions

Disables root user sessions for privileged tasks across member accounts in your organization.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableOrganizationsRootSessions
&Version=2010-05-08
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 8218031b-33c5-4bfd-9935-579f4266cc2a
content-length: 315
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DisableOrganizationsRootSessions is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>8218031b-33c5-4bfd-9935-579f4266cc2a</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DisableOutboundWebIdentityFederation

Disables the outbound identity federation feature for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableOutboundWebIdentityFederation
&Version=2010-05-08
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b4ecb7e4-7648-4af8-b9bf-5fccdceaa65b
content-length: 294
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>FeatureDisabled</Code>
    <Message>Outbound identity federation is already disabled for account 000000000000</Message>
  </Error>
  <RequestId>b4ecb7e4-7648-4af8-b9bf-5fccdceaa65b</RequestId>
</ErrorResponse>
```

`404` `FeatureDisabled`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableMFADevice

Enables the specified MFA device and associates it with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableMFADevice
&Version=2010-05-08
&UserName=example
&SerialNumber=example00
&AuthenticationCode1=100000
&AuthenticationCode2=100000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 48334771-4a57-45eb-a07f-97ce11e687e7
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>48334771-4a57-45eb-a07f-97ce11e687e7</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableOrganizationsRootCredentialsManagement

Enables the management of privileged root user credentials across member accounts in your organization.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableOrganizationsRootCredentialsManagement
&Version=2010-05-08
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: ddf5ce4c-8cfa-4c50-a586-25a825e9cc52
content-length: 327
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation EnableOrganizationsRootCredentialsManagement is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>ddf5ce4c-8cfa-4c50-a586-25a825e9cc52</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### EnableOrganizationsRootSessions

Allows the management account or delegated administrator to perform privileged tasks on member accounts in your organization.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableOrganizationsRootSessions
&Version=2010-05-08
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 3a002413-4c2d-4ef7-8600-691300255d75
content-length: 314
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation EnableOrganizationsRootSessions is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>3a002413-4c2d-4ef7-8600-691300255d75</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### EnableOutboundWebIdentityFederation

Enables the outbound identity federation feature for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableOutboundWebIdentityFederation
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 416
date: Thu, 31 Dec 2026 20:14:35 GMT

<EnableOutboundWebIdentityFederationResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <EnableOutboundWebIdentityFederationResult>
    <IssuerIdentifier>https://127.0.0.1:9297/F7B11509F4D675C3C44F0DD37CA830BB</IssuerIdentifier>
  </EnableOutboundWebIdentityFederationResult>
  <ResponseMetadata>
    <RequestId>e1d7189b-c972-4429-9660-9f3e12bfd745</RequestId>
  </ResponseMetadata>
</EnableOutboundWebIdentityFederationResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GenerateCredentialReport

Generates a credential report for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GenerateCredentialReport
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 384
date: Thu, 31 Dec 2026 20:14:35 GMT

<GenerateCredentialReportResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <GenerateCredentialReportResult>
    <State>STARTED</State>
    <Description>No report exists. Starting a new report generation task</Description>
  </GenerateCredentialReportResult>
  <ResponseMetadata>
    <RequestId>e8d978e1-645a-42c9-9a89-dbdb7d2e4031</RequestId>
  </ResponseMetadata>
</GenerateCredentialReportResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GenerateOrganizationsAccessReport

Generates a report for service last accessed data for Organizations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GenerateOrganizationsAccessReport
&Version=2010-05-08
&EntityPath=example000000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fd08ba95-00b6-4e13-859e-55edd02572d8
content-length: 378
date: Thu, 31 Dec 2026 20:14:35 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value at &apos;entityPath&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: o-[0-9a-z]{10,32}\/r-[0-9a-z]{4,32}[0-9a-z-\/]*</Message>
  </Error>
  <RequestId>fd08ba95-00b6-4e13-859e-55edd02572d8</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GenerateServiceLastAccessedDetails

Generates a report that includes details about when an IAM resource (user, group, role, or policy) was last used in an attempt to access Amazon Web Services services.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 127
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GenerateServiceLastAccessedDetails
&Version=2010-05-08
&Arn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6e2231d4-3c45-4340-9ad3-534efc27ea21
content-length: 306
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Invalid Entity Arn: arn:aws:iam:us-east-1:000000000000:example/example is not supported.</Message>
  </Error>
  <RequestId>6e2231d4-3c45-4340-9ad3-534efc27ea21</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### GetAccessKeyLastUsed

Retrieves information about when the specified access key was last used.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAccessKeyLastUsed
&Version=2010-05-08
&AccessKeyId=example000000000
```

```http
HTTP/1.1 403 Forbidden
content-type: text/xml
x-amzn-requestid: ebc16999-18d4-46fa-9707-ca64a7c84a62
content-length: 358
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>User: arn:aws:iam::000000000000:user/emulator is not authorized to perform iam:GetAccessKeyLastUsed on resource: access key example000000000</Message>
  </Error>
  <RequestId>ebc16999-18d4-46fa-9707-ca64a7c84a62</RequestId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccountAuthorizationDetails

Retrieves information about all IAM users, groups, roles, and policies in your Amazon Web Services account, including their relationships to one another.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAccountAuthorizationDetails
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 9125
date: Thu, 31 Dec 2026 20:14:35 GMT

<GetAccountAuthorizationDetailsResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <GetAccountAuthorizationDetailsResult>
    <UserDetailList>
      <member xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
        <Path>/</Path>
        <UserName>emulator</UserName>
        <UserId>AIDAH5I7GEMO7ADXNFAZU</UserId>
        <Arn>arn:aws:iam::000000000000:user/emulator</Arn>
        <CreateDate>1970-01-01T00:00:00Z</CreateDate>
        <UserPolicyList></UserPolicyList>
        <GroupList></GroupList>
        <AttachedManagedPolicies>
          <member>
            <PolicyName>AdministratorAccess</PolicyName>
            <PolicyArn>arn:aws:iam::aws:policy/AdministratorAccess</PolicyArn>
          </member>
        </AttachedManagedPolicies>
        <Tags></Tags>
      </member>
    </UserDetailList>
… (146 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetAccountPasswordPolicy

Retrieves the password policy for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAccountPasswordPolicy
&Version=2010-05-08
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4d5e42e9-e22a-4e05-88f6-13411af37ae9
content-length: 284
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Password Policy with domain name 000000000000 cannot be found.</Message>
  </Error>
  <RequestId>4d5e42e9-e22a-4e05-88f6-13411af37ae9</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetAccountProperties

Retrieves the account-level properties for the caller's Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAccountProperties
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 354
date: Thu, 31 Dec 2026 20:14:35 GMT

<GetAccountPropertiesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <GetAccountPropertiesResult>
    <Properties>
      <entry>
        <key>RoleManager/Enabled</key>
        <value>false</value>
      </entry>
    </Properties>
  </GetAccountPropertiesResult>
  <ResponseMetadata>
    <RequestId>b49c6b36-2fca-4ac7-8140-c3343366501e</RequestId>
  </ResponseMetadata>
</GetAccountPropertiesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetAccountSummary

Retrieves information about IAM entity usage and IAM quotas in the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAccountSummary
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2365
date: Thu, 31 Dec 2026 20:14:35 GMT

<GetAccountSummaryResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <GetAccountSummaryResult>
    <SummaryMap>
      <entry>
        <key>AccessKeysPerUserQuota</key>
        <value>2</value>
      </entry>
      <entry>
        <key>AccountPasswordPresent</key>
        <value>0</value>
      </entry>
      <entry>
        <key>MFADevices</key>
        <value>1</value>
      </entry>
      <entry>
        <key>UserPolicySizeQuota</key>
        <value>2048</value>
      </entry>
      <entry>
… (125 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetContextKeysForCustomPolicy

Gets a list of all of the context keys referenced in the input policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetContextKeysForCustomPolicy
&Version=2010-05-08
&PolicyInputList.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1b941eec-7185-4bed-8443-232b52e72d5b
content-length: 262
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Policy input list item 1 has invalid content</Message>
  </Error>
  <RequestId>1b941eec-7185-4bed-8443-232b52e72d5b</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### GetContextKeysForPrincipalPolicy

Gets a list of all of the context keys referenced in all the IAM policies that are attached to the specified IAM entity.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetContextKeysForPrincipalPolicy
&Version=2010-05-08
&PolicySourceArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7e60b3dd-e6a0-46b8-81a5-23cfd4a6ccc4
content-length: 305
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Invalid ARN provided in the request: arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>7e60b3dd-e6a0-46b8-81a5-23cfd4a6ccc4</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### GetCredentialReport

Retrieves a credential report for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetCredentialReport
&Version=2010-05-08
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 22c1ed50-1f86-44cc-9411-63cb1d616766
content-length: 203
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ReportInProgress</Code>
  </Error>
  <RequestId>22c1ed50-1f86-44cc-9411-63cb1d616766</RequestId>
</ErrorResponse>
```

`404` `ReportInProgress`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDelegationRequest

Retrieves information about a specific delegation request.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetDelegationRequest
&Version=2010-05-08
&DelegationRequestId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a2f3216f-227c-4862-af1f-bc68b5448c1e
content-length: 263
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>DelegationRequest not found: example000000000</Message>
  </Error>
  <RequestId>a2f3216f-227c-4862-af1f-bc68b5448c1e</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetGroup

Returns a list of IAM users that are in the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetGroup
&Version=2010-05-08
&GroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 9dce7d69-1641-47bc-9a5e-dfcc099ff97b
content-length: 262
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>9dce7d69-1641-47bc-9a5e-dfcc099ff97b</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetGroupPolicy

Retrieves the specified inline policy document that is embedded in the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetGroupPolicy
&Version=2010-05-08
&GroupName=example
&PolicyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 7e773635-81d6-437a-b8a4-5c6ab132508c
content-length: 262
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>7e773635-81d6-437a-b8a4-5c6ab132508c</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetHumanReadableSummary

Retrieves a human readable summary for a given entity.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetHumanReadableSummary
&Version=2010-05-08
&EntityArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f08baff0-643c-4437-82c9-67c27932ece2
content-length: 249
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>f08baff0-643c-4437-82c9-67c27932ece2</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetInstanceProfile

Retrieves information about the specified instance profile, including the instance profile's path, GUID, ARN, and role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4180eeaa-35ce-44a1-bd6b-1b778c34a1ff
content-length: 259
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Instance Profile example cannot be found.</Message>
  </Error>
  <RequestId>4180eeaa-35ce-44a1-bd6b-1b778c34a1ff</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetLoginProfile

Retrieves the user name for the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetLoginProfile
&Version=2010-05-08
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e0c8e949-dedb-4ce1-a90d-fd783d1cab9f
content-length: 266
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Login Profile for User emulator cannot be found.</Message>
  </Error>
  <RequestId>e0c8e949-dedb-4ce1-a90d-fd783d1cab9f</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetMFADevice

Retrieves information about an MFA device for a specified user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetMFADevice
&Version=2010-05-08
&SerialNumber=example00
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 939ccd86-be06-419e-ab18-196e0018f647
content-length: 410
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The MFA device serial number sent in the request is invalid or not supported by this API. Currently, only hardware FIDO security keys are supported. Please use the compatible device or API.</Message>
  </Error>
  <RequestId>939ccd86-be06-419e-ab18-196e0018f647</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetOpenIDConnectProvider

Returns information about the specified OpenID Connect (OIDC) provider resource object in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetOpenIDConnectProvider
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 438759e4-0344-4c53-9132-fb07bc981791
content-length: 309
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenIDConnect Provider not found for arn arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>438759e4-0344-4c53-9132-fb07bc981791</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOrganizationsAccessReport

Retrieves the service last accessed data report for Organizations that was previously generated using the GenerateOrganizationsAccessReport operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetOrganizationsAccessReport
&Version=2010-05-08
&JobId=example00000000000000000000000000000
```

```http
HTTP/1.1 403 Forbidden
content-type: text/xml
x-amzn-requestid: ffdc5d71-7771-4cfc-a0d6-9c6c1c693085
content-length: 267
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>You are not authorized to perform this operation.</Message>
  </Error>
  <RequestId>ffdc5d71-7771-4cfc-a0d6-9c6c1c693085</RequestId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetOutboundWebIdentityFederationInfo

Retrieves the configuration information for the outbound identity federation feature in your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetOutboundWebIdentityFederationInfo
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 463
date: Thu, 31 Dec 2026 20:14:35 GMT

<GetOutboundWebIdentityFederationInfoResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <GetOutboundWebIdentityFederationInfoResult>
    <IssuerIdentifier>https://127.0.0.1:9297/F7B11509F4D675C3C44F0DD37CA830BB</IssuerIdentifier>
    <JwtVendingEnabled>true</JwtVendingEnabled>
  </GetOutboundWebIdentityFederationInfoResult>
  <ResponseMetadata>
    <RequestId>7520f2b9-afa5-40be-a6bd-7988169dc00c</RequestId>
  </ResponseMetadata>
</GetOutboundWebIdentityFederationInfoResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetPolicy

Retrieves information about the specified managed policy, including the policy's default version and the total number of IAM users, groups, and roles to which the policy is attached.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetPolicy
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 38e2ab29-6483-4c5e-960b-997ec394b4b4
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>38e2ab29-6483-4c5e-960b-997ec394b4b4</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### GetPolicyVersion

Retrieves information about the specified version of the specified managed policy, including the policy document.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetPolicyVersion
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&VersionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 21063590-f4ca-4f18-8c4d-9d20957b1a39
content-length: 360
date: Thu, 31 Dec 2026 20:14:35 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value at &apos;versionId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: v[1-9][0-9]*(\.[A-Za-z0-9-]*)?</Message>
  </Error>
  <RequestId>21063590-f4ca-4f18-8c4d-9d20957b1a39</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetRole

Retrieves information about the specified role, including the role's path, GUID, ARN, and the role's trust policy that grants permission to assume the role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetRole
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 104b6174-78f8-4b13-a849-e89067cf12db
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>104b6174-78f8-4b13-a849-e89067cf12db</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRolePolicy

Retrieves the specified inline policy document that is embedded with the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetRolePolicy
&Version=2010-05-08
&RoleName=example
&PolicyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 64493383-7c84-43b6-8207-1d74a20d791a
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>64493383-7c84-43b6-8207-1d74a20d791a</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRoleTemplateVersion

Retrieves information about a version of the specified role template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetRoleTemplateVersion
&Version=2010-05-08
&TemplateArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e71520ee-6f3a-4aa8-aba7-a0c5d9852339
content-length: 439
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The specified role template ARN is not valid. Expected format is: arn:{partition}:iam::aws:role-template/{servicePrincipal}/{templateName}:{majorVersion} (majorVersion must be a positive integer with no leading zeros).</Message>
  </Error>
  <RequestId>e71520ee-6f3a-4aa8-aba7-a0c5d9852339</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetSAMLProvider

Returns the SAML provider metadocument that was uploaded when the IAM SAML provider resource object was created or updated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSAMLProvider
&Version=2010-05-08
&SAMLProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 03cd99ee-2b1f-4cea-8429-bea92cb7fdd9
content-length: 249
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>03cd99ee-2b1f-4cea-8429-bea92cb7fdd9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetSSHPublicKey

Retrieves the specified SSH public key, including metadata about the key.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSSHPublicKey
&Version=2010-05-08
&UserName=example
&SSHPublicKeyId=example0000000000000
&Encoding=SSH
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d02f2366-5d9c-407c-9682-269dd61b4a52
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>d02f2366-5d9c-407c-9682-269dd61b4a52</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetServerCertificate

Retrieves information about the specified server certificate stored in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetServerCertificate
&Version=2010-05-08
&ServerCertificateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8d7cd9a0-58d7-419d-a5da-7d23622d82d9
content-length: 275
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Server Certificate with name example cannot be found.</Message>
  </Error>
  <RequestId>8d7cd9a0-58d7-419d-a5da-7d23622d82d9</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetServiceLastAccessedDetails

Retrieves a service last accessed report that was created using the GenerateServiceLastAccessedDetails operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetServiceLastAccessedDetails
&Version=2010-05-08
&JobId=example00000000000000000000000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d405c77d-93fd-4414-966e-893c3efc0069
content-length: 274
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Job example00000000000000000000000000000 does not exist.</Message>
  </Error>
  <RequestId>d405c77d-93fd-4414-966e-893c3efc0069</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetServiceLastAccessedDetailsWithEntities

After you generate a group or policy report using the GenerateServiceLastAccessedDetails operation, you can use the JobId parameter in GetServiceLastAccessedDetailsWithEntities .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetServiceLastAccessedDetailsWithEntities
&Version=2010-05-08
&JobId=example00000000000000000000000000000
&ServiceNamespace=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b72ee20e-4b38-4bc6-a42c-fdfd6a5a236e
content-length: 274
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Job example00000000000000000000000000000 does not exist.</Message>
  </Error>
  <RequestId>b72ee20e-4b38-4bc6-a42c-fdfd6a5a236e</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetServiceLinkedRoleDeletionStatus

Retrieves the status of your service-linked role deletion.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetServiceLinkedRoleDeletionStatus
&Version=2010-05-08
&DeletionTaskId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 100483de-730f-4e09-9e7b-3fe5630f86ab
content-length: 386
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>The deletion task ID example is not valid: DeletionTaskId must be in the format task/aws-service-role/&lt;service-principal-name&gt;/&lt;role-name&gt;/&lt;task-uuid&gt;</Message>
  </Error>
  <RequestId>100483de-730f-4e09-9e7b-3fe5630f86ab</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### GetUser

Retrieves information about the specified IAM user, including the user's creation date, path, unique ID, and ARN.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetUser
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 464
date: Thu, 31 Dec 2026 20:14:35 GMT

<GetUserResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <GetUserResult>
    <User xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <UserName>emulator</UserName>
      <UserId>AIDAH5I7GEMO7ADXNFAZU</UserId>
      <Arn>arn:aws:iam::000000000000:user/emulator</Arn>
      <CreateDate>1970-01-01T00:00:00Z</CreateDate>
      <Tags></Tags>
    </User>
  </GetUserResult>
  <ResponseMetadata>
    <RequestId>872846a0-7b27-48a8-bf9b-35ddd8744f74</RequestId>
  </ResponseMetadata>
</GetUserResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetUserPolicy

Retrieves the specified inline policy document that is embedded in the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetUserPolicy
&Version=2010-05-08
&UserName=example
&PolicyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ec7690ed-1fbf-4189-80e9-dd2a1326e463
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>ec7690ed-1fbf-4189-80e9-dd2a1326e463</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListAccessKeys

Returns information about the access key IDs associated with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAccessKeys
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 687
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListAccessKeysResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListAccessKeysResult>
    <AccessKeyMetadata>
      <member xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
        <UserName>emulator</UserName>
        <AccessKeyId><access-key-id></AccessKeyId>
        <Status>Active</Status>
        <CreateDate>1970-01-01T00:00:00Z</CreateDate>
      </member>
      <member>
        <UserName>emulator</UserName>
        <AccessKeyId>EMULATORAK4P3UOKFXPE</AccessKeyId>
        <Status>Active</Status>
        <CreateDate>2026-12-31T20:14:35.635Z</CreateDate>
      </member>
    </AccessKeyMetadata>
    <IsTruncated>false</IsTruncated>
  </ListAccessKeysResult>
  <ResponseMetadata>
    <RequestId>39638468-0fda-4f3d-908f-099f988664ca</RequestId>
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListAccountAliases

Lists the account alias associated with the Amazon Web Services account (Note: you can have only one).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAccountAliases
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 321
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListAccountAliasesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListAccountAliasesResult>
    <AccountAliases></AccountAliases>
    <IsTruncated>false</IsTruncated>
  </ListAccountAliasesResult>
  <ResponseMetadata>
    <RequestId>3b96b9d5-12b2-42b9-a78c-633686085645</RequestId>
  </ResponseMetadata>
</ListAccountAliasesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListAttachedGroupPolicies

Lists all managed policies that are attached to the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAttachedGroupPolicies
&Version=2010-05-08
&GroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: abb30291-e130-4fd7-b998-f1ad91effe9d
content-length: 262
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>abb30291-e130-4fd7-b998-f1ad91effe9d</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListAttachedRolePolicies

Lists all managed policies that are attached to the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAttachedRolePolicies
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e41e4365-118e-4de0-bf53-1d6a0363e681
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>e41e4365-118e-4de0-bf53-1d6a0363e681</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListAttachedUserPolicies

Lists all managed policies that are attached to the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAttachedUserPolicies
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b7e4fb60-4ffe-4956-b5e4-eb5f9d89ceec
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>b7e4fb60-4ffe-4956-b5e4-eb5f9d89ceec</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-listattacheduserpolicies) for a successful call.

### ListDelegationRequests

Lists delegation requests based on the specified criteria.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListDelegationRequests
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 345
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListDelegationRequestsResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListDelegationRequestsResult>
    <DelegationRequests></DelegationRequests>
    <isTruncated>false</isTruncated>
  </ListDelegationRequestsResult>
  <ResponseMetadata>
    <RequestId>214edf44-5a5b-48ae-935b-4f1917b2f046</RequestId>
  </ResponseMetadata>
</ListDelegationRequestsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListEntitiesForPolicy

Lists all IAM users, groups, and roles that the specified managed policy is attached to.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListEntitiesForPolicy
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c34a5bd8-5898-4162-95b3-9a93c2455ba8
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>c34a5bd8-5898-4162-95b3-9a93c2455ba8</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### ListGroupPolicies

Lists the names of the inline policies that are embedded in the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListGroupPolicies
&Version=2010-05-08
&GroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 698cea24-649a-4fab-a72f-a54413369802
content-length: 262
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>698cea24-649a-4fab-a72f-a54413369802</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListGroups

Lists the IAM groups that have the specified path prefix.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListGroups
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 273
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListGroupsResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListGroupsResult>
    <Groups></Groups>
    <IsTruncated>false</IsTruncated>
  </ListGroupsResult>
  <ResponseMetadata>
    <RequestId>a614f720-5d03-4992-b345-e9dfac9771cc</RequestId>
  </ResponseMetadata>
</ListGroupsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListGroupsForUser

Lists the IAM groups that the specified IAM user belongs to.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListGroupsForUser
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 43fbcdce-3cc4-46da-9934-ae75509e33de
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>43fbcdce-3cc4-46da-9934-ae75509e33de</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListInstanceProfileTags

Lists the tags that are attached to the specified IAM instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListInstanceProfileTags
&Version=2010-05-08
&InstanceProfileName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 67c51a83-6f65-4c6d-b6c7-499f47a8324c
content-length: 259
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Instance Profile example cannot be found.</Message>
  </Error>
  <RequestId>67c51a83-6f65-4c6d-b6c7-499f47a8324c</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListInstanceProfiles

Lists the instance profiles that have the specified path prefix.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListInstanceProfiles
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 333
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListInstanceProfilesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListInstanceProfilesResult>
    <InstanceProfiles></InstanceProfiles>
    <IsTruncated>false</IsTruncated>
  </ListInstanceProfilesResult>
  <ResponseMetadata>
    <RequestId>d037ca5c-e6c5-4e8c-984d-5b3c97f5b10e</RequestId>
  </ResponseMetadata>
</ListInstanceProfilesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListInstanceProfilesForRole

Lists the instance profiles that have the specified associated IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListInstanceProfilesForRole
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d7e06c29-7ba4-40b1-821d-bb3989777497
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>d7e06c29-7ba4-40b1-821d-bb3989777497</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListMFADeviceTags

Lists the tags that are attached to the specified IAM virtual multi-factor authentication (MFA) device.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListMFADeviceTags
&Version=2010-05-08
&SerialNumber=example00
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 51adcd36-b10c-4e67-8138-0826e1622ab9
content-length: 241
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Invalid ARN: example00.</Message>
  </Error>
  <RequestId>51adcd36-b10c-4e67-8138-0826e1622ab9</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListMFADevices

Lists the MFA devices for an IAM user.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListMFADevices
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 297
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListMFADevicesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListMFADevicesResult>
    <MFADevices></MFADevices>
    <IsTruncated>false</IsTruncated>
  </ListMFADevicesResult>
  <ResponseMetadata>
    <RequestId>9c71888e-3976-4c51-b653-f6cba52262db</RequestId>
  </ResponseMetadata>
</ListMFADevicesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListOpenIDConnectProviderTags

Lists the tags that are attached to the specified OpenID Connect (OIDC)-compatible identity provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListOpenIDConnectProviderTags
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 7118f317-326b-45fb-8d25-f3671c842570
content-length: 309
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenIDConnect Provider not found for arn arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>7118f317-326b-45fb-8d25-f3671c842570</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListOpenIDConnectProviders

Lists information about the IAM OpenID Connect (OIDC) provider resource objects defined in the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListOpenIDConnectProviders
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 343
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListOpenIDConnectProvidersResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListOpenIDConnectProvidersResult>
    <OpenIDConnectProviderList></OpenIDConnectProviderList>
  </ListOpenIDConnectProvidersResult>
  <ResponseMetadata>
    <RequestId>efce6235-584d-4dd2-bc3b-2027a538fcd2</RequestId>
  </ResponseMetadata>
</ListOpenIDConnectProvidersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListOrganizationsFeatures

Lists the centralized root access features enabled for your organization.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListOrganizationsFeatures
&Version=2010-05-08
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b4a48e79-c07b-411c-b019-ddc5f27e6968
content-length: 316
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>OrganizationNotFoundException</Code>
    <Message>The request was rejected because no organization is associated with your account.</Message>
  </Error>
  <RequestId>b4a48e79-c07b-411c-b019-ddc5f27e6968</RequestId>
</ErrorResponse>
```

`400` `OrganizationNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListPolicies

Lists all the managed policies that are available in your Amazon Web Services account, including your own customer-defined managed policies and all Amazon Web Services managed policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPolicies
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 45587
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListPoliciesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListPoliciesResult>
    <Policies>
      <member xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
        <PolicyName>AWSBackupFullAccess</PolicyName>
        <PolicyId>ANPAQ4ZTKWVMLH3YPRB01</PolicyId>
        <Arn>arn:aws:iam::aws:policy/AWSBackupFullAccess</Arn>
        <Path>/</Path>
        <DefaultVersionId>v3</DefaultVersionId>
        <AttachmentCount>0</AttachmentCount>
        <PermissionsBoundaryUsageCount>0</PermissionsBoundaryUsageCount>
        <IsAttachable>true</IsAttachable>
        <CreateDate>2019-01-16T19:00:14Z</CreateDate>
        <UpdateDate>2023-04-27T17:40:52Z</UpdateDate>
      </member>
      <member>
        <PolicyName>AWSBackupOperatorAccess</PolicyName>
        <PolicyId>ANPAW5MJTZQKV7PNHLR02</PolicyId>
        <Arn>arn:aws:iam::aws:policy/AWSBackupOperatorAccess</Arn>
        <Path>/</Path>
… (1191 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListPoliciesGrantingServiceAccess

Retrieves a list of policies that the IAM identity (user, group, or role) can use to access each specified service.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 161
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPoliciesGrantingServiceAccess
&Version=2010-05-08
&Arn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ServiceNamespaces.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1743aefe-c014-44b4-a167-7497065f8c56
content-length: 306
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Invalid Entity Arn: arn:aws:iam:us-east-1:000000000000:example/example is not supported.</Message>
  </Error>
  <RequestId>1743aefe-c014-44b4-a167-7497065f8c56</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### ListPolicyTags

Lists the tags that are attached to the specified IAM customer managed policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPolicyTags
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 24a0dd09-e02c-480b-8279-07a17a39c8a4
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>24a0dd09-e02c-480b-8279-07a17a39c8a4</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### ListPolicyVersions

Lists information about the versions of the specified managed policy, including the version that is currently set as the policy's default version.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 117
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPolicyVersions
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8165b537-d06b-4f07-b1b5-bfba98aaed15
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>8165b537-d06b-4f07-b1b5-bfba98aaed15</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### ListRolePolicies

Lists the names of the inline policies that are embedded in the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListRolePolicies
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 5385f1e1-d0c2-458f-ad51-a35939e7e40c
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>5385f1e1-d0c2-458f-ad51-a35939e7e40c</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListRoleTags

Lists the tags that are attached to the specified role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListRoleTags
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8108333c-b99a-4a97-993c-05ac24a56fd7
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>8108333c-b99a-4a97-993c-05ac24a56fd7</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListRoles

Lists the IAM roles that have the specified path prefix.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListRoles
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2484
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListRolesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListRolesResult>
    <Roles>
      <member xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
        <Path>/aws-service-role/dynamodb.application-autoscaling.amazonaws.com/</Path>
        <RoleName>AWSServiceRoleForApplicationAutoScaling_DynamoDBTable</RoleName>
        <RoleId>AROABGXEQES5NRCCJJWAN</RoleId>
        <Arn>arn:aws:iam::000000000000:role/aws-service-role/dynamodb.application-autoscaling.amazonaws.com/AWSServiceRoleForApplicationAutoScaling_DynamoDBTable</Arn>
        <CreateDate>2026-12-31T20:13:50.138Z</CreateDate>
        <AssumeRolePolicyDocument>%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22dynamodb.application-autoscaling.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D</AssumeRolePolicyDocument>
        <MaxSessionDuration>3600</MaxSessionDuration>
        <MaxSigninSessionDuration>3600</MaxSigninSessionDuration>
      </member>
      <member>
        <Path>/aws-service-role/support.amazonaws.com/</Path>
        <RoleName>AWSServiceRoleForSupport</RoleName>
        <RoleId>AROAPZFC223BSJSODYLIJ</RoleId>
        <Arn>arn:aws:iam::000000000000:role/aws-service-role/support.amazonaws.com/AWSServiceRoleForSupport</Arn>
        <CreateDate>1970-01-01T00:00:00Z</CreateDate>
        <AssumeRolePolicyDocument>%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22support.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D</AssumeRolePolicyDocument>
… (20 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListSAMLProviderTags

Lists the tags that are attached to the specified Security Assertion Markup Language (SAML) identity provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSAMLProviderTags
&Version=2010-05-08
&SAMLProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9f4e7b02-ade6-479e-846c-1670c2fa8097
content-length: 249
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>9f4e7b02-ade6-479e-846c-1670c2fa8097</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListSAMLProviders

Lists the SAML provider resource objects defined in IAM in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSAMLProviders
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 289
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListSAMLProvidersResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListSAMLProvidersResult>
    <SAMLProviderList></SAMLProviderList>
  </ListSAMLProvidersResult>
  <ResponseMetadata>
    <RequestId>adffff2f-1dae-4596-a222-0b010061257a</RequestId>
  </ResponseMetadata>
</ListSAMLProvidersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListSSHPublicKeys

Returns information about the SSH public keys associated with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSSHPublicKeys
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 315
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListSSHPublicKeysResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListSSHPublicKeysResult>
    <SSHPublicKeys></SSHPublicKeys>
    <IsTruncated>false</IsTruncated>
  </ListSSHPublicKeysResult>
  <ResponseMetadata>
    <RequestId>edeef60c-c2de-44f9-85ae-e11dae14a764</RequestId>
  </ResponseMetadata>
</ListSSHPublicKeysResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListServerCertificateTags

Lists the tags that are attached to the specified IAM server certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListServerCertificateTags
&Version=2010-05-08
&ServerCertificateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 9f303794-a4b1-4aa1-b97b-5840517eb23a
content-length: 275
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Server Certificate with name example cannot be found.</Message>
  </Error>
  <RequestId>9f303794-a4b1-4aa1-b97b-5840517eb23a</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListServerCertificates

Lists the server certificates stored in IAM that have the specified path prefix.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListServerCertificates
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 367
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListServerCertificatesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListServerCertificatesResult>
    <ServerCertificateMetadataList></ServerCertificateMetadataList>
    <IsTruncated>false</IsTruncated>
  </ListServerCertificatesResult>
  <ResponseMetadata>
    <RequestId>53d18e1d-373b-4671-b3ec-f1bcc581d4e5</RequestId>
  </ResponseMetadata>
</ListServerCertificatesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListServiceSpecificCredentials

Returns information about the service-specific credentials associated with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListServiceSpecificCredentials
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 393
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListServiceSpecificCredentialsResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListServiceSpecificCredentialsResult>
    <ServiceSpecificCredentials></ServiceSpecificCredentials>
    <IsTruncated>false</IsTruncated>
  </ListServiceSpecificCredentialsResult>
  <ResponseMetadata>
    <RequestId>fb4fc67b-5a45-4c27-ba1d-8f8eda6f91cb</RequestId>
  </ResponseMetadata>
</ListServiceSpecificCredentialsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListSigningCertificates

Returns information about the signing certificates associated with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSigningCertificates
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 337
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListSigningCertificatesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListSigningCertificatesResult>
    <Certificates></Certificates>
    <IsTruncated>false</IsTruncated>
  </ListSigningCertificatesResult>
  <ResponseMetadata>
    <RequestId>a9e9bf08-0d56-46da-b049-4d06d7ed5b82</RequestId>
  </ResponseMetadata>
</ListSigningCertificatesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListUserPolicies

Lists the names of the inline policies embedded in the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListUserPolicies
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 9dd980dc-8e5e-4283-a4c4-d83de7cdcd6d
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>9dd980dc-8e5e-4283-a4c4-d83de7cdcd6d</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListUserTags

Lists the tags that are attached to the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListUserTags
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1a683895-190e-49b9-952d-d0676d784f48
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>1a683895-190e-49b9-952d-d0676d784f48</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListUsers

Lists the IAM users that have the specified path prefix.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListUsers
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 510
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListUsersResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListUsersResult>
    <Users>
      <member xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
        <Path>/</Path>
        <UserName>emulator</UserName>
        <UserId>AIDAH5I7GEMO7ADXNFAZU</UserId>
        <Arn>arn:aws:iam::000000000000:user/emulator</Arn>
        <CreateDate>1970-01-01T00:00:00Z</CreateDate>
      </member>
    </Users>
    <IsTruncated>false</IsTruncated>
  </ListUsersResult>
  <ResponseMetadata>
    <RequestId>5e0cd948-cc63-414e-908b-a13512b07bbe</RequestId>
  </ResponseMetadata>
</ListUsersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListVirtualMFADevices

Lists the virtual MFA devices defined in the Amazon Web Services account by assignment status.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListVirtualMFADevices
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 472
date: Thu, 31 Dec 2026 20:14:35 GMT

<ListVirtualMFADevicesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListVirtualMFADevicesResult>
    <VirtualMFADevices>
      <member xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
        <SerialNumber>arn:aws:iam::000000000000:mfa/example</SerialNumber>
      </member>
    </VirtualMFADevices>
    <IsTruncated>false</IsTruncated>
  </ListVirtualMFADevicesResult>
  <ResponseMetadata>
    <RequestId>e797c4b1-af51-477e-8a55-7b5232230fee</RequestId>
  </ResponseMetadata>
</ListVirtualMFADevicesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutAccountProperties

Sets account-level properties for the caller's Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutAccountProperties
&Version=2010-05-08
&Properties.entry.1.key=key
&Properties.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c2437434-58c9-41e7-b8fa-805913742283
content-length: 276
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Property key must be in format Namespace/PropertyName: key</Message>
  </Error>
  <RequestId>c2437434-58c9-41e7-b8fa-805913742283</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### PutGroupPolicy

Adds or updates an inline policy document that is embedded in the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutGroupPolicy
&Version=2010-05-08
&GroupName=example
&PolicyName=example
&PolicyDocument=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a4f9f4d3-e618-4fd3-bb47-b0df0bf44ff6
content-length: 262
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>a4f9f4d3-e618-4fd3-bb47-b0df0bf44ff6</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutRolePermissionsBoundary

Adds or updates the policy that is specified as the IAM role's permissions boundary.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutRolePermissionsBoundary
&Version=2010-05-08
&RoleName=example
&PermissionsBoundary=example0000000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9498f935-b2bd-4ac0-ae5d-bbd06f4df945
content-length: 259
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>ARN example0000000000000 is not valid.</Message>
  </Error>
  <RequestId>9498f935-b2bd-4ac0-ae5d-bbd06f4df945</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutRolePolicy

Adds or updates an inline policy document that is embedded in the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutRolePolicy
&Version=2010-05-08
&RoleName=example
&PolicyName=example
&PolicyDocument=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 896581c3-4d50-4b7b-81f7-a8b4f1bee2e0
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>896581c3-4d50-4b7b-81f7-a8b4f1bee2e0</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutUserPermissionsBoundary

Adds or updates the policy that is specified as the IAM user's permissions boundary.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutUserPermissionsBoundary
&Version=2010-05-08
&UserName=example
&PermissionsBoundary=example0000000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9df23741-a1ba-487d-b7e3-29aa0155118f
content-length: 259
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>ARN example0000000000000 is not valid.</Message>
  </Error>
  <RequestId>9df23741-a1ba-487d-b7e3-29aa0155118f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutUserPolicy

Adds or updates an inline policy document that is embedded in the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutUserPolicy
&Version=2010-05-08
&UserName=example
&PolicyName=example
&PolicyDocument=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a446d092-e68d-4ec9-aa43-99cba5adb796
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>a446d092-e68d-4ec9-aa43-99cba5adb796</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RejectDelegationRequest

Rejects a delegation request, denying the requested temporary access.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RejectDelegationRequest
&Version=2010-05-08
&DelegationRequestId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: da52359a-d76a-43c6-a178-91c332a0a380
content-length: 264
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Delegation request not found: example000000000</Message>
  </Error>
  <RequestId>da52359a-d76a-43c6-a178-91c332a0a380</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveClientIDFromOpenIDConnectProvider

Removes the specified client ID (also known as audience) from the list of client IDs registered for the specified IAM OpenID Connect (OIDC) provider resource object.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveClientIDFromOpenIDConnectProvider
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ClientID=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ffca41cb-ad9e-48d6-a52b-66ff70e59304
content-length: 309
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenIDConnect Provider not found for arn arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>ffca41cb-ad9e-48d6-a52b-66ff70e59304</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveRoleFromInstanceProfile

Removes the specified IAM role from the specified Amazon EC2 instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveRoleFromInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 623fd857-c9bd-4201-a058-ed54e3c18454
content-length: 259
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Instance Profile example cannot be found.</Message>
  </Error>
  <RequestId>623fd857-c9bd-4201-a058-ed54e3c18454</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveUserFromGroup

Removes the specified user from the specified group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveUserFromGroup
&Version=2010-05-08
&GroupName=example
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a58dae64-815a-446c-a86f-929069b89294
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>a58dae64-815a-446c-a86f-929069b89294</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ResetServiceSpecificCredential

Resets the password for a service-specific credential.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetServiceSpecificCredential
&Version=2010-05-08
&ServiceSpecificCredentialId=example0000000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1ca1c751-d991-4e88-96cb-cd92dfa927ac
content-length: 264
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>No such credential example0000000000000 exists</Message>
  </Error>
  <RequestId>1ca1c751-d991-4e88-96cb-cd92dfa927ac</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ResyncMFADevice

Synchronizes the specified MFA device with its IAM resource object on the Amazon Web Services servers.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResyncMFADevice
&Version=2010-05-08
&UserName=example
&SerialNumber=example00
&AuthenticationCode1=2000
&AuthenticationCode2=2000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 44fc8fd7-c156-4162-bc6a-88c5a1cfe2f9
content-length: 466
date: Thu, 31 Dec 2026 20:14:35 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>2 validation errors detected: Value at &apos;authenticationCode1&apos; failed to satisfy constraint: Member must have length greater than or equal to 6; Value at &apos;authenticationCode2&apos; failed to satisfy constraint: Member must have length greater than or equal to 6</Message>
  </Error>
  <RequestId>44fc8fd7-c156-4162-bc6a-88c5a1cfe2f9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SendDelegationToken

Sends the exchange token for an accepted delegation request.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SendDelegationToken
&Version=2010-05-08
&DelegationRequestId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 3b630b1e-1d4d-4214-802e-fd8786965bdc
content-length: 264
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Delegation request not found: example000000000</Message>
  </Error>
  <RequestId>3b630b1e-1d4d-4214-802e-fd8786965bdc</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SetDefaultPolicyVersion

Sets the specified version of the specified policy as the policy's default (operative) version.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetDefaultPolicyVersion
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&VersionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d176b858-3046-4297-870f-ad5f55b162c3
content-length: 360
date: Thu, 31 Dec 2026 20:14:35 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value at &apos;versionId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: v[1-9][0-9]*(\.[A-Za-z0-9-]*)?</Message>
  </Error>
  <RequestId>d176b858-3046-4297-870f-ad5f55b162c3</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetSecurityTokenServicePreferences

Sets the specified version of the global endpoint token as the token version used for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSecurityTokenServicePreferences
&Version=2010-05-08
&Policies=v1Token
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c033ffa5-fa34-4bcf-b09f-614c4c83cf65
content-length: 322
date: Thu, 31 Dec 2026 20:14:35 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value at &apos;globalEndpointTokenVersion&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>c033ffa5-fa34-4bcf-b09f-614c4c83cf65</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SimulateCustomPolicy

Simulate how a set of IAM policies and optionally a resource-based policy works with a list of API operations and Amazon Web Services resources to determine the policies' effective permissions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SimulateCustomPolicy
&Version=2010-05-08
&PolicyInputList.member.1=example
&ActionNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 69de2195-e190-4864-bfb9-3cd358677ccf
content-length: 262
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Policy input list item 1 has invalid content</Message>
  </Error>
  <RequestId>69de2195-e190-4864-bfb9-3cd358677ccf</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### SimulatePrincipalPolicy

Simulate how a set of IAM policies attached to an IAM entity works with a list of API operations and Amazon Web Services resources to determine the policies' effective permissions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 157
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SimulatePrincipalPolicy
&Version=2010-05-08
&PolicySourceArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ActionNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 318c482d-2e45-45df-98be-e1001214707f
content-length: 265
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>The action is invalid since it is missing names</Message>
  </Error>
  <RequestId>318c482d-2e45-45df-98be-e1001214707f</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### TagInstanceProfile

Adds one or more tags to an IAM instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 96fce078-ed24-425b-8ee6-fd204555c98b
content-length: 259
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Instance Profile example cannot be found.</Message>
  </Error>
  <RequestId>96fce078-ed24-425b-8ee6-fd204555c98b</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagMFADevice

Adds one or more tags to an IAM virtual multi-factor authentication (MFA) device.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagMFADevice
&Version=2010-05-08
&SerialNumber=example00
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1597c147-e7a6-47f5-b0fb-9121423e702e
content-length: 241
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Invalid ARN: example00.</Message>
  </Error>
  <RequestId>1597c147-e7a6-47f5-b0fb-9121423e702e</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagOpenIDConnectProvider

Adds one or more tags to an OpenID Connect (OIDC)-compatible identity provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 192
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagOpenIDConnectProvider
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e0d6ba4e-ccfe-48e0-9d14-c06d581c1efa
content-length: 309
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenId connect Provider arn:aws:iam:us-east-1:000000000000:example/example cannot be found.</Message>
  </Error>
  <RequestId>e0d6ba4e-ccfe-48e0-9d14-c06d581c1efa</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagPolicy

Adds one or more tags to an IAM customer managed policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 162
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagPolicy
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 16788da0-7f94-4dd0-a403-227ebeb551e4
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>16788da0-7f94-4dd0-a403-227ebeb551e4</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### TagRole

Adds one or more tags to an IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagRole
&Version=2010-05-08
&RoleName=example
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 24063617-855e-4d27-9f50-8d28dc6c4fcb
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>24063617-855e-4d27-9f50-8d28dc6c4fcb</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagSAMLProvider

Adds one or more tags to a Security Assertion Markup Language (SAML) identity provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagSAMLProvider
&Version=2010-05-08
&SAMLProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ef5d0951-9b4c-42c4-a05c-b4ddc73d8257
content-length: 249
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>ef5d0951-9b4c-42c4-a05c-b4ddc73d8257</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### TagServerCertificate

Adds one or more tags to an IAM server certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagServerCertificate
&Version=2010-05-08
&ServerCertificateName=example
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 5559dce7-3555-40d9-9212-1e308dc679e3
content-length: 275
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Server Certificate with name example cannot be found.</Message>
  </Error>
  <RequestId>5559dce7-3555-40d9-9212-1e308dc679e3</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagUser

Adds one or more tags to an IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagUser
&Version=2010-05-08
&UserName=example
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b429361e-53db-4ed7-b97b-5e933c6245ff
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>b429361e-53db-4ed7-b97b-5e933c6245ff</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagInstanceProfile

Removes the specified tags from the IAM instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2693f3fc-48d0-416a-a115-19eb2d1ddf42
content-length: 259
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Instance Profile example cannot be found.</Message>
  </Error>
  <RequestId>2693f3fc-48d0-416a-a115-19eb2d1ddf42</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagMFADevice

Removes the specified tags from the IAM virtual multi-factor authentication (MFA) device.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagMFADevice
&Version=2010-05-08
&SerialNumber=example00
&TagKeys.member.1=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 660495f9-062e-493b-9505-19f75ae57164
content-length: 241
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Invalid ARN: example00.</Message>
  </Error>
  <RequestId>660495f9-062e-493b-9505-19f75ae57164</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagOpenIDConnectProvider

Removes the specified tags from the specified OpenID Connect (OIDC)-compatible identity provider in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 165
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagOpenIDConnectProvider
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&TagKeys.member.1=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 9c44371c-3974-498d-93a2-9d15c6c22d02
content-length: 309
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenId connect Provider arn:aws:iam:us-east-1:000000000000:example/example cannot be found.</Message>
  </Error>
  <RequestId>9c44371c-3974-498d-93a2-9d15c6c22d02</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagPolicy

Removes the specified tags from the customer managed policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagPolicy
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&TagKeys.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d437fb15-1ed7-4b4b-b03e-56e40202a81b
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>d437fb15-1ed7-4b4b-b03e-56e40202a81b</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### UntagRole

Removes the specified tags from the role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagRole
&Version=2010-05-08
&RoleName=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6d26a5e8-b118-49e4-a902-67fb7f5effa6
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>6d26a5e8-b118-49e4-a902-67fb7f5effa6</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagSAMLProvider

Removes the specified tags from the specified Security Assertion Markup Language (SAML) identity provider in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagSAMLProvider
&Version=2010-05-08
&SAMLProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&TagKeys.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ab31c964-45d3-4d8f-956c-1f06dee9ce21
content-length: 249
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>ab31c964-45d3-4d8f-956c-1f06dee9ce21</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UntagServerCertificate

Removes the specified tags from the IAM server certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagServerCertificate
&Version=2010-05-08
&ServerCertificateName=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 95796a3a-1420-42fe-89d9-3d577391908a
content-length: 275
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Server Certificate with name example cannot be found.</Message>
  </Error>
  <RequestId>95796a3a-1420-42fe-89d9-3d577391908a</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagUser

Removes the specified tags from the user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagUser
&Version=2010-05-08
&UserName=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0f85c73e-35cc-46fe-8ed5-7f5b67d4ecd3
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>0f85c73e-35cc-46fe-8ed5-7f5b67d4ecd3</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateAccessKey

Changes the status of the specified access key from Active to Inactive, or vice versa.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateAccessKey
&Version=2010-05-08
&AccessKeyId=example000000000
&Status=Active
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f3d26bd4-00b9-497c-980d-4c863beec9da
content-length: 274
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Access Key with id example000000000 cannot be found.</Message>
  </Error>
  <RequestId>f3d26bd4-00b9-497c-980d-4c863beec9da</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateAccountPasswordPolicy

Updates the password policy settings for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateAccountPasswordPolicy
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 292
date: Thu, 31 Dec 2026 20:14:35 GMT

<UpdateAccountPasswordPolicyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <UpdateAccountPasswordPolicyResult></UpdateAccountPasswordPolicyResult>
  <ResponseMetadata>
    <RequestId>e641da69-f614-4fc6-85ee-e7c6219b30a3</RequestId>
  </ResponseMetadata>
</UpdateAccountPasswordPolicyResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### UpdateAssumeRolePolicy

Updates the policy that grants an IAM entity permission to assume a role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateAssumeRolePolicy
&Version=2010-05-08
&RoleName=example
&PolicyDocument=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e921bbc7-262b-4445-8393-c5c01b3085bc
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>e921bbc7-262b-4445-8393-c5c01b3085bc</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDelegationRequest

Updates an existing delegation request with additional information.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateDelegationRequest
&Version=2010-05-08
&DelegationRequestId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1cd0dc7b-78d6-4f40-a848-99f15ad7220e
content-length: 264
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Delegation request not found: example000000000</Message>
  </Error>
  <RequestId>1cd0dc7b-78d6-4f40-a848-99f15ad7220e</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateGroup

Updates the name and/or the path of the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateGroup
&Version=2010-05-08
&GroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 34f1df6c-802a-44c0-95b6-f76ec1926233
content-length: 262
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>34f1df6c-802a-44c0-95b6-f76ec1926233</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateLoginProfile

Changes the password for the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateLoginProfile
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b0738fe8-5db8-4a34-9ef6-63bf7a6f0785
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>b0738fe8-5db8-4a34-9ef6-63bf7a6f0785</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateOpenIDConnectProviderThumbprint

Replaces the existing list of server certificate thumbprints associated with an OpenID Connect (OIDC) provider resource object with a new list of thumbprints.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 216
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateOpenIDConnectProviderThumbprint
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ThumbprintList.member.1=example000000000000000000000000000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d064367d-66fd-4549-843f-81ba602bacd0
content-length: 309
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenIDConnect Provider not found for arn arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>d064367d-66fd-4549-843f-81ba602bacd0</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateRole

Updates the description or maximum session duration setting of a role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateRole
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 7a956d7b-0787-4409-b45e-c66c5c7b7aa1
content-length: 261
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>7a956d7b-0787-4409-b45e-c66c5c7b7aa1</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateRoleDescription

Use UpdateRole instead.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateRoleDescription
&Version=2010-05-08
&RoleName=example
&Description=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f58383e8-fc37-4cc9-a676-f7f7c93bd103
content-length: 261
date: Thu, 31 Dec 2026 20:14:36 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>f58383e8-fc37-4cc9-a676-f7f7c93bd103</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateSAMLProvider

Updates the metadata document, SAML encryption settings, and private keys for an existing SAML provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateSAMLProvider
&Version=2010-05-08
&SAMLProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: dec9ab72-5d8a-4f94-9606-27866a57c07e
content-length: 249
date: Thu, 31 Dec 2026 20:14:36 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>dec9ab72-5d8a-4f94-9606-27866a57c07e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateSSHPublicKey

Sets the status of an IAM user's SSH public key to active or inactive.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateSSHPublicKey
&Version=2010-05-08
&UserName=example
&SSHPublicKeyId=example0000000000000
&Status=Active
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b67a9230-f302-4e03-9685-20dabff96d98
content-length: 261
date: Thu, 31 Dec 2026 20:14:36 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>b67a9230-f302-4e03-9685-20dabff96d98</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateServerCertificate

Updates the name and/or the path of the specified server certificate stored in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateServerCertificate
&Version=2010-05-08
&ServerCertificateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a1841e8f-1491-43f7-97fc-20ea1709dd8b
content-length: 275
date: Thu, 31 Dec 2026 20:14:36 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Server Certificate with name example cannot be found.</Message>
  </Error>
  <RequestId>a1841e8f-1491-43f7-97fc-20ea1709dd8b</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateServiceSpecificCredential

Sets the status of a service-specific credential to Active or Inactive .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateServiceSpecificCredential
&Version=2010-05-08
&ServiceSpecificCredentialId=example0000000000000
&Status=Active
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6b914a34-4a69-4e78-90b9-7e5aadd2a99d
content-length: 264
date: Thu, 31 Dec 2026 20:14:36 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>No such credential example0000000000000 exists</Message>
  </Error>
  <RequestId>6b914a34-4a69-4e78-90b9-7e5aadd2a99d</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateSigningCertificate

Changes the status of the specified user signing certificate from active to disabled, or vice versa.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateSigningCertificate
&Version=2010-05-08
&CertificateId=example00000000000000000
&Status=Active
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a2272333-4e4f-43e6-924c-66f98031248a
content-length: 283
date: Thu, 31 Dec 2026 20:14:36 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Certificate with id example00000000000000000 cannot be found.</Message>
  </Error>
  <RequestId>a2272333-4e4f-43e6-924c-66f98031248a</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateUser

Updates the name and/or the path of the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateUser
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e1b189cf-2847-4c38-8ef2-7087092446be
content-length: 261
date: Thu, 31 Dec 2026 20:14:36 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>e1b189cf-2847-4c38-8ef2-7087092446be</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UploadSSHPublicKey

Uploads an SSH public key and associates it with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UploadSSHPublicKey
&Version=2010-05-08
&UserName=example
&SSHPublicKeyBody=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: af73b659-9c8f-4350-bbbc-3a7ffeda4025
content-length: 263
date: Thu, 31 Dec 2026 20:14:36 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>UnrecognizedPublicKeyEncoding</Code>
    <Message>Invalid public key uploaded.</Message>
  </Error>
  <RequestId>af73b659-9c8f-4350-bbbc-3a7ffeda4025</RequestId>
</ErrorResponse>
```

`400` `UnrecognizedPublicKeyEncoding`.

### UploadServerCertificate

Uploads a server certificate entity for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UploadServerCertificate
&Version=2010-05-08
&ServerCertificateName=example
&CertificateBody=example
&PrivateKey=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8782a49b-0906-4150-877f-6f321fa8bf74
content-length: 302
date: Thu, 31 Dec 2026 20:14:36 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedCertificate</Code>
    <Message>Unable to parse certificate. Please ensure the certificate is in PEM format.</Message>
  </Error>
  <RequestId>8782a49b-0906-4150-877f-6f321fa8bf74</RequestId>
</ErrorResponse>
```

`400` `MalformedCertificate`: the placeholder values failed the operation's input validation.

### UploadSigningCertificate

Uploads an X.509 signing certificate and associates it with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201436Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UploadSigningCertificate
&Version=2010-05-08
&CertificateBody=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 51c36c6b-72cd-499c-916d-495318d1b7e3
content-length: 259
date: Thu, 31 Dec 2026 20:14:36 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedCertificate</Code>
    <Message>Certificate example is malformed.</Message>
  </Error>
  <RequestId>51c36c6b-72cd-499c-916d-495318d1b7e3</RequestId>
</ErrorResponse>
```

`400` `MalformedCertificate`: the placeholder values failed the operation's input validation.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/iam/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with a form-encoded body: `Action` names the operation, `Version` the API version, and every input member is a flattened key such as `Tags.member.1.Key`.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way AWS Identity and Access Management answers in AWS: XML wrapped in `<OperationResponse><OperationResult>`. Errors captured on this page are an XML document rooted at `<ErrorResponse>`.
