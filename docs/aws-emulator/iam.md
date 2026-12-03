# AWS Identity and Access Management

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `IAM`
- **sigv4 signing name:** `iam`
- **Endpoint prefix:** `iam`
- **ARN namespace:** `iam`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `iam`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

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
X-Amz-Date: 20261203T155712Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 03 Dec 2026 15:57:12 GMT

<CreateUserResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateUserResult>
    <User xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <UserName>docs-demo-user</UserName>
      <UserId>AIDABGXEQES5NRCCJJWAN</UserId>
      <Arn>arn:aws:iam::000000000000:user/docs-demo-user</Arn>
      <CreateDate>2026-12-03T15:57:12.724Z</CreateDate>
      <Tags>
        <member>
          <Key>team</Key>
          <Value>docs</Value>
        </member>
      </Tags>
    </User>
  </CreateUserResult>
  <ResponseMetadata>
    <RequestId>64c068de-d82f-4237-a589-a30a1e5158b6</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 301
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 03 Dec 2026 15:57:12 GMT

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
      <CreateDate>2026-12-03T15:57:12.726Z</CreateDate>
      <UpdateDate>2026-12-03T15:57:12.726Z</UpdateDate>
      <Tags></Tags>
    </Policy>
  </CreatePolicyResult>
  <ResponseMetadata>
    <RequestId>0e9c3bf2-3308-4666-8306-669983de93ad</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 03 Dec 2026 15:57:12 GMT

<AttachUserPolicyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <AttachUserPolicyResult></AttachUserPolicyResult>
  <ResponseMetadata>
    <RequestId>c5114ce9-815e-4b6a-b53d-f4b0e03115e5</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAttachedUserPolicies
&Version=2010-05-08
&UserName=docs-demo-user
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 525
date: Thu, 03 Dec 2026 15:57:12 GMT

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
    <RequestId>fc3eefe1-0672-477d-80f5-0e5fd348061f</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAccessKey
&Version=2010-05-08
&UserName=docs-demo-user
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 546
date: Thu, 03 Dec 2026 15:57:12 GMT

<CreateAccessKeyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateAccessKeyResult>
    <AccessKey xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <UserName>docs-demo-user</UserName>
      <AccessKeyId>EMULATORAKJRQN7HZQ6G</AccessKeyId>
      <Status>Active</Status>
      <SecretAccessKey><redacted></SecretAccessKey>
      <CreateDate>2026-12-03T15:57:12.734Z</CreateDate>
    </AccessKey>
  </CreateAccessKeyResult>
  <ResponseMetadata>
    <RequestId>2c474b26-03c2-4e53-9559-f44ae0908a32</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUser
&Version=2010-05-08
&UserName=docs-demo-user
```

**Response**

```http
HTTP/1.1 409 Conflict
content-type: text/xml
x-amzn-requestid: 0605272e-ed01-4857-9af9-ed7a0bd8be24
content-length: 273
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>DeleteConflict</Code>
    <Message>Cannot delete entity, must detach all policies first.</Message>
  </Error>
  <RequestId>0605272e-ed01-4857-9af9-ed7a0bd8be24</RequestId>
</ErrorResponse>
```

### 7. DeleteAccessKey

Remove the key ...

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAccessKey
&Version=2010-05-08
&UserName=docs-demo-user
&AccessKeyId=EMULATORAKJRQN7HZQ6G
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 244
date: Thu, 03 Dec 2026 15:57:12 GMT

<DeleteAccessKeyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteAccessKeyResult></DeleteAccessKeyResult>
  <ResponseMetadata>
    <RequestId>a97bbeee-f762-4379-b902-bab837303c4e</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 03 Dec 2026 15:57:12 GMT

<DetachUserPolicyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DetachUserPolicyResult></DetachUserPolicyResult>
  <ResponseMetadata>
    <RequestId>56e1c4b7-91af-44bb-8252-f281a4583d96</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePolicy
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3A%3A000000000000%3Apolicy%2Fdocs-demo-read
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 232
date: Thu, 03 Dec 2026 15:57:12 GMT

<DeletePolicyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeletePolicyResult></DeletePolicyResult>
  <ResponseMetadata>
    <RequestId>e231636a-5ab9-4604-8b95-e1515024fd0b</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUser
&Version=2010-05-08
&UserName=docs-demo-user
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Thu, 03 Dec 2026 15:57:12 GMT

<DeleteUserResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteUserResult></DeleteUserResult>
  <ResponseMetadata>
    <RequestId>c6fa2202-7f3d-4f95-af8b-28228fa7c94a</RequestId>
  </ResponseMetadata>
</DeleteUserResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 180 operations, 33 accepted the placeholder call, 4 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.595* answered `501` in 1.0.385 and were captured again on 2026-11-24.

### AcceptDelegationRequest

Accepts a delegation request, granting the requested temporary access.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcceptDelegationRequest
&Version=2010-05-08
&DelegationRequestId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f80c23c6-6ed5-4475-8a19-5712ee00b72b
content-length: 263
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>DelegationRequest not found: example000000000</Message>
  </Error>
  <RequestId>f80c23c6-6ed5-4475-8a19-5712ee00b72b</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AcquireRole

Creates an IAM role from the specified role template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AcquireRole
&Version=2010-05-08
&TemplateArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a2f194b1-603a-4baf-81cc-e16bb99f6cd7
content-length: 293
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Role template not found: arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>a2f194b1-603a-4baf-81cc-e16bb99f6cd7</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AddClientIDToOpenIDConnectProvider

Adds a new client ID (also known as audience) to the list of client IDs already registered for the specified IAM OpenID Connect (OIDC) provider resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 165
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddClientIDToOpenIDConnectProvider
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ClientID=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 421d4d14-49a3-4eb7-baa4-5cd9cf6ba40b
content-length: 309
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenIDConnect Provider not found for arn arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>421d4d14-49a3-4eb7-baa4-5cd9cf6ba40b</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AddRoleToInstanceProfile

Adds the specified IAM role to the specified instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddRoleToInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 53a8e811-15bd-4d59-8725-9053f70d5cb0
content-length: 259
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Instance Profile example cannot be found.</Message>
  </Error>
  <RequestId>53a8e811-15bd-4d59-8725-9053f70d5cb0</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AddUserToGroup

Adds the specified user to the specified group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddUserToGroup
&Version=2010-05-08
&GroupName=example
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 7413cf3e-5af7-4c90-8b46-885fb36192b4
content-length: 262
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>7413cf3e-5af7-4c90-8b46-885fb36192b4</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AssociateDelegationRequest

Associates a delegation request with the current identity.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateDelegationRequest
&Version=2010-05-08
&DelegationRequestId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2adaa571-330d-4903-ac80-564f0902e116
content-length: 264
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Delegation request not found: example000000000</Message>
  </Error>
  <RequestId>2adaa571-330d-4903-ac80-564f0902e116</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AttachGroupPolicy

Attaches the specified managed policy to the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachGroupPolicy
&Version=2010-05-08
&GroupName=example
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0ac62992-7424-4f50-96d6-e284187da546
content-length: 286
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>0ac62992-7424-4f50-96d6-e284187da546</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### AttachRolePolicy

Attaches the specified managed policy to the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachRolePolicy
&Version=2010-05-08
&RoleName=example
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 44a9cd49-c4e8-4fce-b4a5-a6910a7f1b4a
content-length: 286
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>44a9cd49-c4e8-4fce-b4a5-a6910a7f1b4a</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### AttachUserPolicy

Attaches the specified managed policy to the specified user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachUserPolicy
&Version=2010-05-08
&UserName=example
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b3769b97-bbd1-4183-be24-e486e4b6b32c
content-length: 286
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>b3769b97-bbd1-4183-be24-e486e4b6b32c</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-attachuserpolicy) for a successful call.

### ChangePassword

Changes the password of the IAM user who is calling this operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ChangePassword
&Version=2010-05-08
&OldPassword=<redacted>
&NewPassword=<redacted>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: caf710d7-c109-4ae6-b232-993560f2d8fd
content-length: 266
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Login Profile for User emulator cannot be found.</Message>
  </Error>
  <RequestId>caf710d7-c109-4ae6-b232-993560f2d8fd</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateAccessKey

Creates a new Amazon Web Services secret access key and corresponding Amazon Web Services access key ID for the specified user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAccessKey
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 540
date: Thu, 03 Dec 2026 15:57:12 GMT

<CreateAccessKeyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateAccessKeyResult>
    <AccessKey xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <UserName>emulator</UserName>
      <AccessKeyId>EMULATORAKEVFFSLZSLU</AccessKeyId>
      <Status>Active</Status>
      <SecretAccessKey><redacted></SecretAccessKey>
      <CreateDate>2026-12-03T15:57:12.759Z</CreateDate>
    </AccessKey>
  </CreateAccessKeyResult>
  <ResponseMetadata>
    <RequestId>772e8976-4efc-45c7-83fa-d0c5a00ce1f0</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAccountAlias
&Version=2010-05-08
&AccountAlias=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 256
date: Thu, 03 Dec 2026 15:57:12 GMT

<CreateAccountAliasResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateAccountAliasResult></CreateAccountAliasResult>
  <ResponseMetadata>
    <RequestId>ca6f2dbb-0bdf-4349-a3d3-fd475d5cbf5d</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 145
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 8e6d35a6-ec51-4644-8c71-b8fd75abf723
content-length: 307
date: Thu, 03 Dec 2026 15:57:12 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value at &apos;permissions&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>8e6d35a6-ec51-4644-8c71-b8fd75abf723</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateGroup

Creates a new group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateGroup
&Version=2010-05-08
&GroupName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 476
date: Thu, 03 Dec 2026 15:57:12 GMT

<CreateGroupResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateGroupResult>
    <Group xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <GroupName>example</GroupName>
      <GroupId>AGPABGXEQES5NRCCJJWAN</GroupId>
      <Arn>arn:aws:iam::000000000000:group/example</Arn>
      <CreateDate>2026-12-03T15:57:12.763Z</CreateDate>
    </Group>
  </CreateGroupResult>
  <ResponseMetadata>
    <RequestId>f5e3bbf2-4fc4-40a5-a301-ccb072df923e</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 615
date: Thu, 03 Dec 2026 15:57:12 GMT

<CreateInstanceProfileResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateInstanceProfileResult>
    <InstanceProfile xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <InstanceProfileName>example</InstanceProfileName>
      <InstanceProfileId>AIPABGXEQES5NRCCJJWAN</InstanceProfileId>
      <Arn>arn:aws:iam::000000000000:instance-profile/example</Arn>
      <CreateDate>2026-12-03T15:57:12.764Z</CreateDate>
      <Roles></Roles>
      <Tags></Tags>
    </InstanceProfile>
  </CreateInstanceProfileResult>
  <ResponseMetadata>
    <RequestId>0e675851-226b-406f-a25f-9486ff214d0a</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLoginProfile
&Version=2010-05-08
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 91154896-3a82-445f-a20b-98e086d9448e
content-length: 301
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Password must be specified unless the request is made with an AssumeRoot session</Message>
  </Error>
  <RequestId>91154896-3a82-445f-a20b-98e086d9448e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateOpenIDConnectProvider

Creates an IAM entity to describe an identity provider (IdP) that supports OpenID Connect (OIDC) .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateOpenIDConnectProvider
&Version=2010-05-08
&Url=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 291540b5-bb0b-4a35-bb2e-1178de016460
content-length: 199
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
  </Error>
  <RequestId>291540b5-bb0b-4a35-bb2e-1178de016460</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### CreatePolicy

Creates a new managed policy for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePolicy
&Version=2010-05-08
&PolicyName=example
&PolicyDocument=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ba81c21e-bd23-4255-91d7-f9abee25c9ca
content-length: 253
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedPolicyDocument</Code>
    <Message>Syntax errors in policy.</Message>
  </Error>
  <RequestId>ba81c21e-bd23-4255-91d7-f9abee25c9ca</RequestId>
</ErrorResponse>
```

`400` `MalformedPolicyDocument`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createpolicy) for a successful call.

### CreatePolicyVersion

Creates a new version of the specified managed policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePolicyVersion
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&PolicyDocument=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b2ed71a0-25ea-474e-ae53-07e5714184a5
content-length: 286
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>b2ed71a0-25ea-474e-ae53-07e5714184a5</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### CreateRole

Creates a new role for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRole
&Version=2010-05-08
&RoleName=example
&AssumeRolePolicyDocument=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f39deffa-6ea4-4729-8c7d-bac91153354b
content-length: 262
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedPolicyDocument</Code>
    <Message>This policy contains invalid Json</Message>
  </Error>
  <RequestId>f39deffa-6ea4-4729-8c7d-bac91153354b</RequestId>
</ErrorResponse>
```

`400` `MalformedPolicyDocument`: the placeholder values failed the operation's input validation.

### CreateSAMLProvider

Creates an IAM resource that describes an identity provider (IdP) that supports SAML 2.0.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 1079
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSAMLProvider
&Version=2010-05-08
&SAMLMetadataDocument=example000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9078ebc6-38b8-4b7a-8acb-4aea587e4f38
content-length: 248
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Invalid SAML metadata document</Message>
  </Error>
  <RequestId>9078ebc6-38b8-4b7a-8acb-4aea587e4f38</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### CreateServiceLinkedRole

Creates an IAM role that is linked to a specific Amazon Web Services service.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateServiceLinkedRole
&Version=2010-05-08
&AWSServiceName=example
```

```http
HTTP/1.1 403 Forbidden
content-type: text/xml
x-amzn-requestid: e3f75e4d-07cf-4674-bef9-2bd96d8f0f1f
content-length: 277
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>example is not a valid AWS service name (Service Principal)</Message>
  </Error>
  <RequestId>e3f75e4d-07cf-4674-bef9-2bd96d8f0f1f</RequestId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### CreateServiceSpecificCredential

Generates a set of credentials consisting of a user name and password that can be used to access the service specified in the request.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateServiceSpecificCredential
&Version=2010-05-08
&UserName=example
&ServiceName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 3564cad8-7529-4666-a837-bdfd3caa2932
content-length: 287
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>No such service example is supported for Service Specific Credentials</Message>
  </Error>
  <RequestId>3564cad8-7529-4666-a837-bdfd3caa2932</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateUser

Creates a new IAM user for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateUser
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 478
date: Thu, 03 Dec 2026 15:57:12 GMT

<CreateUserResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateUserResult>
    <User xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <UserName>example</UserName>
      <UserId>AIDAOWVOJOY3VBWOJCSHY</UserId>
      <Arn>arn:aws:iam::000000000000:user/example</Arn>
      <CreateDate>2026-12-03T15:57:12.781Z</CreateDate>
      <Tags></Tags>
    </User>
  </CreateUserResult>
  <ResponseMetadata>
    <RequestId>2fee609f-578d-4d56-b2f3-2b94e27ece91</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateVirtualMFADevice
&Version=2010-05-08
&VirtualMFADeviceName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1822
date: Thu, 03 Dec 2026 15:57:12 GMT

<CreateVirtualMFADeviceResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateVirtualMFADeviceResult>
    <VirtualMFADevice xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <SerialNumber>arn:aws:iam::000000000000:mfa/example</SerialNumber>
      <Base32StringSeed>STQzWElUVFhPRk1XTzRDSUc1REZBUktVSVZMVElaQlg=</Base32StringSeed>
      <QRCodePNG><redacted></QRCodePNG>
      <Tags></Tags>
    </VirtualMFADevice>
  </CreateVirtualMFADeviceResult>
  <ResponseMetadata>
    <RequestId>3d649ab0-fade-478e-a3f5-0e941d9e90a0</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeactivateMFADevice
&Version=2010-05-08
&SerialNumber=example00
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8fb7a3d8-c8c0-4078-9ea7-7d7562734ddb
content-length: 273
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>MFA Device with serial number example00 does not exist.</Message>
  </Error>
  <RequestId>8fb7a3d8-c8c0-4078-9ea7-7d7562734ddb</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteAccessKey

Deletes the access key pair associated with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAccessKey
&Version=2010-05-08
&AccessKeyId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f2246bb7-877e-4420-966e-f914da99547f
content-length: 274
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Access Key with id example000000000 cannot be found.</Message>
  </Error>
  <RequestId>f2246bb7-877e-4420-966e-f914da99547f</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-deleteaccesskey) for a successful call.

### DeleteAccountAlias

Deletes the specified Amazon Web Services account alias.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAccountAlias
&Version=2010-05-08
&AccountAlias=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 256
date: Thu, 03 Dec 2026 15:57:12 GMT

<DeleteAccountAliasResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteAccountAliasResult></DeleteAccountAliasResult>
  <ResponseMetadata>
    <RequestId>4f3c5a8e-3c1f-4cef-9241-46da74ff914f</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAccountPasswordPolicy
&Version=2010-05-08
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 447d64fa-8490-4a58-b556-e23730ec270e
content-length: 278
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The account policy with name PasswordPolicy cannot be found.</Message>
  </Error>
  <RequestId>447d64fa-8490-4a58-b556-e23730ec270e</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteGroup

Deletes the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteGroup
&Version=2010-05-08
&GroupName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 228
date: Thu, 03 Dec 2026 15:57:12 GMT

<DeleteGroupResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteGroupResult></DeleteGroupResult>
  <ResponseMetadata>
    <RequestId>7a3a809b-b1b2-470d-ab42-52416d95a66e</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteGroupPolicy
&Version=2010-05-08
&GroupName=example
&PolicyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 62a6faee-3c68-4955-a9bb-0a949f466446
content-length: 262
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>62a6faee-3c68-4955-a9bb-0a949f466446</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteInstanceProfile

Deletes the specified instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 268
date: Thu, 03 Dec 2026 15:57:12 GMT

<DeleteInstanceProfileResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteInstanceProfileResult></DeleteInstanceProfileResult>
  <ResponseMetadata>
    <RequestId>09b2e6fb-d519-4966-a025-9034bc89a528</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoginProfile
&Version=2010-05-08
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b0afc350-b12a-4276-bde3-8f67dc4ddced
content-length: 266
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Login Profile for User emulator cannot be found.</Message>
  </Error>
  <RequestId>b0afc350-b12a-4276-bde3-8f67dc4ddced</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteOpenIDConnectProvider

Deletes an OpenID Connect identity provider (IdP) resource object in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteOpenIDConnectProvider
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1bbc2327-fe96-4663-87fb-3bd0052e4839
content-length: 309
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenId connect Provider arn:aws:iam:us-east-1:000000000000:example/example cannot be found.</Message>
  </Error>
  <RequestId>1bbc2327-fe96-4663-87fb-3bd0052e4839</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeletePolicy

Deletes the specified managed policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePolicy
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 83c1d2a5-bd3d-4e90-a696-6e3ca914020b
content-length: 286
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>83c1d2a5-bd3d-4e90-a696-6e3ca914020b</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation. See [the walkthrough](#9-deletepolicy) for a successful call.

### DeletePolicyVersion

Deletes the specified version from the specified managed policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePolicyVersion
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&VersionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6d05a306-4597-4597-a7ef-b10880886ade
content-length: 360
date: Thu, 03 Dec 2026 15:57:12 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value at &apos;versionId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: v[1-9][0-9]*(\.[A-Za-z0-9-]*)?</Message>
  </Error>
  <RequestId>6d05a306-4597-4597-a7ef-b10880886ade</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteRole

Deletes the specified role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRole
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 02c62b1c-b4ce-490b-995e-e25f963ec835
content-length: 261
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>02c62b1c-b4ce-490b-995e-e25f963ec835</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteRolePermissionsBoundary

Deletes the permissions boundary for the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRolePermissionsBoundary
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a05456ab-fc8e-4e02-8a3c-2cc3f5f30f23
content-length: 261
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>a05456ab-fc8e-4e02-8a3c-2cc3f5f30f23</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteRolePolicy

Deletes the specified inline policy that is embedded in the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRolePolicy
&Version=2010-05-08
&RoleName=example
&PolicyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c5d7ddc0-636a-45ff-8b4a-5fd23b9aaf6b
content-length: 261
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>c5d7ddc0-636a-45ff-8b4a-5fd23b9aaf6b</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSAMLProvider

Deletes a SAML provider resource in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSAMLProvider
&Version=2010-05-08
&SAMLProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b647679f-3b93-4329-964c-6b884bb3133d
content-length: 249
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>b647679f-3b93-4329-964c-6b884bb3133d</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSSHPublicKey
&Version=2010-05-08
&UserName=example
&SSHPublicKeyId=example0000000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 3a666322-8fd1-4ca5-8e17-e69e1ae3d7f9
content-length: 278
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Public Key with id example0000000000000 cannot be found.</Message>
  </Error>
  <RequestId>3a666322-8fd1-4ca5-8e17-e69e1ae3d7f9</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteServerCertificate

Deletes the specified server certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteServerCertificate
&Version=2010-05-08
&ServerCertificateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4282f880-6817-467e-b50e-780ed10dd8a2
content-length: 275
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Server Certificate with name example cannot be found.</Message>
  </Error>
  <RequestId>4282f880-6817-467e-b50e-780ed10dd8a2</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteServiceLinkedRole

Submits a service-linked role deletion request and returns a DeletionTaskId , which you can use to check the status of the deletion.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteServiceLinkedRole
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: fbc408e9-3b4a-49ec-84f4-58d04a85a7ba
content-length: 257
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Cannot find the service role to delete.</Message>
  </Error>
  <RequestId>fbc408e9-3b4a-49ec-84f4-58d04a85a7ba</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteServiceSpecificCredential

Deletes the specified service-specific credential.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteServiceSpecificCredential
&Version=2010-05-08
&ServiceSpecificCredentialId=example0000000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 75686770-6da2-442a-860c-20cc9685c6e4
content-length: 264
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>No such credential example0000000000000 exists</Message>
  </Error>
  <RequestId>75686770-6da2-442a-860c-20cc9685c6e4</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSigningCertificate

Deletes a signing certificate associated with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSigningCertificate
&Version=2010-05-08
&CertificateId=example00000000000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 5250afa8-e889-4154-9903-04717960f69a
content-length: 283
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Certificate with id example00000000000000000 cannot be found.</Message>
  </Error>
  <RequestId>5250afa8-e889-4154-9903-04717960f69a</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUser

Deletes the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUser
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Thu, 03 Dec 2026 15:57:12 GMT

<DeleteUserResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteUserResult></DeleteUserResult>
  <ResponseMetadata>
    <RequestId>9d76eae1-eb59-47d0-9015-3a3fceb9ffa6</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUserPermissionsBoundary
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: cc35bcbd-7234-4562-8030-d2337d0cedec
content-length: 245
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>User example was not found.</Message>
  </Error>
  <RequestId>cc35bcbd-7234-4562-8030-d2337d0cedec</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserPolicy

Deletes the specified inline policy that is embedded in the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUserPolicy
&Version=2010-05-08
&UserName=example
&PolicyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 7abc0dc8-7257-4f52-a8a2-cc7f9ab75efe
content-length: 261
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>7abc0dc8-7257-4f52-a8a2-cc7f9ab75efe</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteVirtualMFADevice
&Version=2010-05-08
&SerialNumber=example00
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c0c023e2-ac11-4f2b-ab15-6a3be79596bf
content-length: 273
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>MFA Device with serial number example00 does not exist.</Message>
  </Error>
  <RequestId>c0c023e2-ac11-4f2b-ab15-6a3be79596bf</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DetachGroupPolicy

Removes the specified managed policy from the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachGroupPolicy
&Version=2010-05-08
&GroupName=example
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8c2ea254-88e7-4e02-bafc-8409ee88c107
content-length: 286
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>8c2ea254-88e7-4e02-bafc-8409ee88c107</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### DetachRolePolicy

Removes the specified managed policy from the specified role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachRolePolicy
&Version=2010-05-08
&RoleName=example
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4009546c-773f-4640-b9d5-bca9330bcc42
content-length: 286
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>4009546c-773f-4640-b9d5-bca9330bcc42</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### DetachUserPolicy

Removes the specified managed policy from the specified user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachUserPolicy
&Version=2010-05-08
&UserName=example
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 002761ec-668b-42a4-a299-7f760145d6bc
content-length: 286
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>002761ec-668b-42a4-a299-7f760145d6bc</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation. See [the walkthrough](#8-detachuserpolicy) for a successful call.

### DisableOrganizationsRootCredentialsManagement

Disables the management of privileged root user credentials across member accounts in your organization.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableOrganizationsRootCredentialsManagement
&Version=2010-05-08
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 210b0ea9-343e-464c-bad5-1b1a99b6a3cb
content-length: 328
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DisableOrganizationsRootCredentialsManagement is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>210b0ea9-343e-464c-bad5-1b1a99b6a3cb</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DisableOrganizationsRootSessions

Disables root user sessions for privileged tasks across member accounts in your organization.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableOrganizationsRootSessions
&Version=2010-05-08
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: bfe3d34d-a3f6-42db-9a3d-0ab67d04420d
content-length: 315
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DisableOrganizationsRootSessions is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>bfe3d34d-a3f6-42db-9a3d-0ab67d04420d</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DisableOutboundWebIdentityFederation

Disables the outbound identity federation feature for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableOutboundWebIdentityFederation
&Version=2010-05-08
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c03e9afd-f6cb-4893-b17e-b6d046b498f8
content-length: 294
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>FeatureDisabled</Code>
    <Message>Outbound identity federation is already disabled for account 000000000000</Message>
  </Error>
  <RequestId>c03e9afd-f6cb-4893-b17e-b6d046b498f8</RequestId>
</ErrorResponse>
```

`404` `FeatureDisabled`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableMFADevice

Enables the specified MFA device and associates it with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: f77684c6-2291-41df-a6b6-af1d0b675ed5
content-length: 261
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>f77684c6-2291-41df-a6b6-af1d0b675ed5</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableOrganizationsRootCredentialsManagement

Enables the management of privileged root user credentials across member accounts in your organization.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableOrganizationsRootCredentialsManagement
&Version=2010-05-08
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 6aa2007c-def0-4145-ae5b-a38c6c3a1248
content-length: 327
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation EnableOrganizationsRootCredentialsManagement is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>6aa2007c-def0-4145-ae5b-a38c6c3a1248</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### EnableOrganizationsRootSessions

Allows the management account or delegated administrator to perform privileged tasks on member accounts in your organization.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableOrganizationsRootSessions
&Version=2010-05-08
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 12f06385-30b2-4d6e-81c0-ebfde95d4d43
content-length: 314
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation EnableOrganizationsRootSessions is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>12f06385-30b2-4d6e-81c0-ebfde95d4d43</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### EnableOutboundWebIdentityFederation

Enables the outbound identity federation feature for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableOutboundWebIdentityFederation
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 416
date: Thu, 03 Dec 2026 15:57:12 GMT

<EnableOutboundWebIdentityFederationResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <EnableOutboundWebIdentityFederationResult>
    <IssuerIdentifier>https://127.0.0.1:9297/F7B11509F4D675C3C44F0DD37CA830BB</IssuerIdentifier>
  </EnableOutboundWebIdentityFederationResult>
  <ResponseMetadata>
    <RequestId>7a569b76-eaae-411d-9ed8-f31fe2ce2aff</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GenerateCredentialReport
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 384
date: Thu, 03 Dec 2026 15:57:12 GMT

<GenerateCredentialReportResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <GenerateCredentialReportResult>
    <State>STARTED</State>
    <Description>No report exists. Starting a new report generation task</Description>
  </GenerateCredentialReportResult>
  <ResponseMetadata>
    <RequestId>aba69da2-db5e-4ffd-be7b-0050d2716d9a</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GenerateOrganizationsAccessReport
&Version=2010-05-08
&EntityPath=example000000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e6c151f2-8ae9-407e-b1d8-5b5f9ccd1b56
content-length: 378
date: Thu, 03 Dec 2026 15:57:12 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value at &apos;entityPath&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: o-[0-9a-z]{10,32}\/r-[0-9a-z]{4,32}[0-9a-z-\/]*</Message>
  </Error>
  <RequestId>e6c151f2-8ae9-407e-b1d8-5b5f9ccd1b56</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GenerateServiceLastAccessedDetails

Generates a report that includes details about when an IAM resource (user, group, role, or policy) was last used in an attempt to access Amazon Web Services services.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 127
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GenerateServiceLastAccessedDetails
&Version=2010-05-08
&Arn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6aa82329-6e2d-4706-a23b-0f9759abe911
content-length: 352
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid: Arn must be the ARN of an IAM user, group, role or managed policy</Message>
  </Error>
  <RequestId>6aa82329-6e2d-4706-a23b-0f9759abe911</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### GetAccessKeyLastUsed

Retrieves information about when the specified access key was last used.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAccessKeyLastUsed
&Version=2010-05-08
&AccessKeyId=example000000000
```

```http
HTTP/1.1 403 Forbidden
content-type: text/xml
x-amzn-requestid: b243777a-ccaa-4277-b6fb-97f59ce63208
content-length: 358
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>User: arn:aws:iam::000000000000:user/emulator is not authorized to perform iam:GetAccessKeyLastUsed on resource: access key example000000000</Message>
  </Error>
  <RequestId>b243777a-ccaa-4277-b6fb-97f59ce63208</RequestId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccountAuthorizationDetails

Retrieves information about all IAM users, groups, roles, and policies in your Amazon Web Services account, including their relationships to one another.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAccountAuthorizationDetails
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 8138
date: Thu, 03 Dec 2026 15:57:12 GMT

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
… (145 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetAccountPasswordPolicy

Retrieves the password policy for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAccountPasswordPolicy
&Version=2010-05-08
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 9d2ac82d-f9ac-47f9-bf86-82e53c4ee934
content-length: 284
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Password Policy with domain name 000000000000 cannot be found.</Message>
  </Error>
  <RequestId>9d2ac82d-f9ac-47f9-bf86-82e53c4ee934</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetAccountProperties

Retrieves the account-level properties for the caller's Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAccountProperties
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 354
date: Thu, 03 Dec 2026 15:57:12 GMT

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
    <RequestId>08af3555-8a7e-403f-83e5-34845a5d2d0b</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetAccountSummary
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2365
date: Thu, 03 Dec 2026 15:57:12 GMT

<GetAccountSummaryResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <GetAccountSummaryResult>
    <SummaryMap>
      <entry>
        <key>RolesQuota</key>
        <value>1000</value>
      </entry>
      <entry>
        <key>ServerCertificates</key>
        <value>0</value>
      </entry>
      <entry>
        <key>InstanceProfiles</key>
        <value>0</value>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetContextKeysForCustomPolicy
&Version=2010-05-08
&PolicyInputList.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: dffcba21-abc4-473e-a344-c738fa91dd01
content-length: 262
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Policy input list item 1 has invalid content</Message>
  </Error>
  <RequestId>dffcba21-abc4-473e-a344-c738fa91dd01</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### GetContextKeysForPrincipalPolicy

Gets a list of all of the context keys referenced in all the IAM policies that are attached to the specified IAM entity.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetContextKeysForPrincipalPolicy
&Version=2010-05-08
&PolicySourceArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e1907af0-06a3-4000-8bdb-dad3a94fd8ee
content-length: 305
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Invalid ARN provided in the request: arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>e1907af0-06a3-4000-8bdb-dad3a94fd8ee</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### GetCredentialReport

Retrieves a credential report for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetCredentialReport
&Version=2010-05-08
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d476b0f1-f969-4f9f-847e-d91d3190bf57
content-length: 203
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ReportInProgress</Code>
  </Error>
  <RequestId>d476b0f1-f969-4f9f-847e-d91d3190bf57</RequestId>
</ErrorResponse>
```

`404` `ReportInProgress`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDelegationRequest

Retrieves information about a specific delegation request.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetDelegationRequest
&Version=2010-05-08
&DelegationRequestId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 7cd0cfee-338e-43a2-93da-242d19da1d7e
content-length: 263
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>DelegationRequest not found: example000000000</Message>
  </Error>
  <RequestId>7cd0cfee-338e-43a2-93da-242d19da1d7e</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetGroup

Returns a list of IAM users that are in the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetGroup
&Version=2010-05-08
&GroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 3ca30807-78e1-4362-af37-dfa9264c32fd
content-length: 262
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>3ca30807-78e1-4362-af37-dfa9264c32fd</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetGroupPolicy

Retrieves the specified inline policy document that is embedded in the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetGroupPolicy
&Version=2010-05-08
&GroupName=example
&PolicyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1c3a0994-ebef-432b-ab54-4c2f68c904b5
content-length: 262
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>1c3a0994-ebef-432b-ab54-4c2f68c904b5</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetHumanReadableSummary

Retrieves a human readable summary for a given entity.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetHumanReadableSummary
&Version=2010-05-08
&EntityArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7a2717ff-522f-4b9b-b091-5baa1061de59
content-length: 249
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>7a2717ff-522f-4b9b-b091-5baa1061de59</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetInstanceProfile

Retrieves information about the specified instance profile, including the instance profile's path, GUID, ARN, and role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e9015a5c-f792-4c80-a301-43da1004002c
content-length: 259
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Instance Profile example cannot be found.</Message>
  </Error>
  <RequestId>e9015a5c-f792-4c80-a301-43da1004002c</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetLoginProfile

Retrieves the user name for the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetLoginProfile
&Version=2010-05-08
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 35efc7ce-016d-4b99-8b51-796ab71cdd3f
content-length: 266
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Login Profile for User emulator cannot be found.</Message>
  </Error>
  <RequestId>35efc7ce-016d-4b99-8b51-796ab71cdd3f</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetMFADevice

Retrieves information about an MFA device for a specified user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetMFADevice
&Version=2010-05-08
&SerialNumber=example00
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2085cc18-408b-468b-85d1-8daebce54069
content-length: 410
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The MFA device serial number sent in the request is invalid or not supported by this API. Currently, only hardware FIDO security keys are supported. Please use the compatible device or API.</Message>
  </Error>
  <RequestId>2085cc18-408b-468b-85d1-8daebce54069</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetOpenIDConnectProvider

Returns information about the specified OpenID Connect (OIDC) provider resource object in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetOpenIDConnectProvider
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: eec77f2b-5918-4ea7-8b07-14c89dc723ea
content-length: 309
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenIDConnect Provider not found for arn arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>eec77f2b-5918-4ea7-8b07-14c89dc723ea</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOrganizationsAccessReport

Retrieves the service last accessed data report for Organizations that was previously generated using the GenerateOrganizationsAccessReport operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetOrganizationsAccessReport
&Version=2010-05-08
&JobId=example00000000000000000000000000000
```

```http
HTTP/1.1 403 Forbidden
content-type: text/xml
x-amzn-requestid: b5fc25bc-2106-453b-b29e-611b049412d9
content-length: 267
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>You are not authorized to perform this operation.</Message>
  </Error>
  <RequestId>b5fc25bc-2106-453b-b29e-611b049412d9</RequestId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetOutboundWebIdentityFederationInfo

Retrieves the configuration information for the outbound identity federation feature in your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetOutboundWebIdentityFederationInfo
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 463
date: Thu, 03 Dec 2026 15:57:12 GMT

<GetOutboundWebIdentityFederationInfoResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <GetOutboundWebIdentityFederationInfoResult>
    <IssuerIdentifier>https://127.0.0.1:9297/F7B11509F4D675C3C44F0DD37CA830BB</IssuerIdentifier>
    <JwtVendingEnabled>true</JwtVendingEnabled>
  </GetOutboundWebIdentityFederationInfoResult>
  <ResponseMetadata>
    <RequestId>6964cbda-cf3e-4546-ba6f-0af1589175d5</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetPolicy
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 434c0b14-21a0-42df-bfae-4323ea49ce76
content-length: 286
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>434c0b14-21a0-42df-bfae-4323ea49ce76</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### GetPolicyVersion

Retrieves information about the specified version of the specified managed policy, including the policy document.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetPolicyVersion
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&VersionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 532f0ee5-e185-423d-8117-330f73cfe6ce
content-length: 360
date: Thu, 03 Dec 2026 15:57:12 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value at &apos;versionId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: v[1-9][0-9]*(\.[A-Za-z0-9-]*)?</Message>
  </Error>
  <RequestId>532f0ee5-e185-423d-8117-330f73cfe6ce</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetRole

Retrieves information about the specified role, including the role's path, GUID, ARN, and the role's trust policy that grants permission to assume the role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetRole
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0e6f1e78-c215-4387-8332-e29e49cfa0ca
content-length: 261
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>0e6f1e78-c215-4387-8332-e29e49cfa0ca</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRolePolicy

Retrieves the specified inline policy document that is embedded with the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetRolePolicy
&Version=2010-05-08
&RoleName=example
&PolicyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 782f0886-a9a0-40d4-8e6a-e8a4cbd78bf5
content-length: 261
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>782f0886-a9a0-40d4-8e6a-e8a4cbd78bf5</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRoleTemplateVersion

Retrieves information about a version of the specified role template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetRoleTemplateVersion
&Version=2010-05-08
&TemplateArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6469d87a-6b2d-4844-a60f-26775777b5a7
content-length: 439
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The specified role template ARN is not valid. Expected format is: arn:{partition}:iam::aws:role-template/{servicePrincipal}/{templateName}:{majorVersion} (majorVersion must be a positive integer with no leading zeros).</Message>
  </Error>
  <RequestId>6469d87a-6b2d-4844-a60f-26775777b5a7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetSAMLProvider

Returns the SAML provider metadocument that was uploaded when the IAM SAML provider resource object was created or updated.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSAMLProvider
&Version=2010-05-08
&SAMLProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1c5abe33-62c4-4fc9-a7a5-70690cc6fbcd
content-length: 249
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>1c5abe33-62c4-4fc9-a7a5-70690cc6fbcd</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetSSHPublicKey

Retrieves the specified SSH public key, including metadata about the key.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetSSHPublicKey
&Version=2010-05-08
&UserName=example
&SSHPublicKeyId=example0000000000000
&Encoding=SSH
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: bf2e29ca-6fbf-4700-bb84-abd01b46e105
content-length: 261
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>bf2e29ca-6fbf-4700-bb84-abd01b46e105</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetServerCertificate

Retrieves information about the specified server certificate stored in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetServerCertificate
&Version=2010-05-08
&ServerCertificateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e1fb3e55-2bbd-4b58-9302-16ebe9a97dae
content-length: 275
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Server Certificate with name example cannot be found.</Message>
  </Error>
  <RequestId>e1fb3e55-2bbd-4b58-9302-16ebe9a97dae</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetServiceLastAccessedDetails

Retrieves a service last accessed report that was created using the GenerateServiceLastAccessedDetails operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetServiceLastAccessedDetails
&Version=2010-05-08
&JobId=example00000000000000000000000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 22abb045-81b7-4e4e-9230-4b39e0044065
content-length: 274
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Job example00000000000000000000000000000 does not exist.</Message>
  </Error>
  <RequestId>22abb045-81b7-4e4e-9230-4b39e0044065</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetServiceLastAccessedDetailsWithEntities

After you generate a group or policy report using the GenerateServiceLastAccessedDetails operation, you can use the JobId parameter in GetServiceLastAccessedDetailsWithEntities .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetServiceLastAccessedDetailsWithEntities
&Version=2010-05-08
&JobId=example00000000000000000000000000000
&ServiceNamespace=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6c7ae365-9ded-45e2-a1a8-12173e8f2c54
content-length: 274
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Job example00000000000000000000000000000 does not exist.</Message>
  </Error>
  <RequestId>6c7ae365-9ded-45e2-a1a8-12173e8f2c54</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetServiceLinkedRoleDeletionStatus

Retrieves the status of your service-linked role deletion.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetServiceLinkedRoleDeletionStatus
&Version=2010-05-08
&DeletionTaskId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8f09c726-eaf3-471b-be3b-66c8e6be7873
content-length: 386
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>The deletion task ID example is not valid: DeletionTaskId must be in the format task/aws-service-role/&lt;service-principal-name&gt;/&lt;role-name&gt;/&lt;task-uuid&gt;</Message>
  </Error>
  <RequestId>8f09c726-eaf3-471b-be3b-66c8e6be7873</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### GetUser

Retrieves information about the specified IAM user, including the user's creation date, path, unique ID, and ARN.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetUser
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 464
date: Thu, 03 Dec 2026 15:57:12 GMT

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
    <RequestId>5011fe54-283f-4900-9397-4cc0bbbf54d6</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetUserPolicy
&Version=2010-05-08
&UserName=example
&PolicyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ec90d3bf-c051-418e-bf47-da5fa597eb11
content-length: 261
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>ec90d3bf-c051-418e-bf47-da5fa597eb11</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListAccessKeys

Returns information about the access key IDs associated with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAccessKeys
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 687
date: Thu, 03 Dec 2026 15:57:12 GMT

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
        <AccessKeyId>EMULATORAKEVFFSLZSLU</AccessKeyId>
        <Status>Active</Status>
        <CreateDate>2026-12-03T15:57:12.759Z</CreateDate>
      </member>
    </AccessKeyMetadata>
    <IsTruncated>false</IsTruncated>
  </ListAccessKeysResult>
  <ResponseMetadata>
    <RequestId>7e6825c4-8ccd-4fd4-a1e9-b50c76279b77</RequestId>
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListAccountAliases

Lists the account alias associated with the Amazon Web Services account (Note: you can have only one).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAccountAliases
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 321
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListAccountAliasesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListAccountAliasesResult>
    <AccountAliases></AccountAliases>
    <IsTruncated>false</IsTruncated>
  </ListAccountAliasesResult>
  <ResponseMetadata>
    <RequestId>fa6bc04f-2474-48eb-9104-904c242077ae</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAttachedGroupServerCertificates
&Version=2010-05-08
&GroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a56da370-d2bf-4e0f-bffb-054e18756aec
content-length: 241
date: Thu, 03 Dec 2026 15:57:13 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListAttachedGroupServerCertificates</Message>
  </Error>
  <RequestId>a56da370-d2bf-4e0f-bffb-054e18756aec</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListAttachedRolePolicies

Lists all managed policies that are attached to the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAttachedRoleServerCertificates
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1948dd24-5ee9-4d33-a8a3-e1dcd28671e3
content-length: 240
date: Thu, 03 Dec 2026 15:57:13 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListAttachedRoleServerCertificates</Message>
  </Error>
  <RequestId>1948dd24-5ee9-4d33-a8a3-e1dcd28671e3</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListAttachedUserPolicies

Lists all managed policies that are attached to the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAttachedUserServerCertificates
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f2c66a20-52ff-4ddb-8cde-b326d4e95930
content-length: 240
date: Thu, 03 Dec 2026 15:57:13 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListAttachedUserServerCertificates</Message>
  </Error>
  <RequestId>f2c66a20-52ff-4ddb-8cde-b326d4e95930</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`. See [the walkthrough](#4-listattacheduserpolicies) for a successful call.

### ListDelegationRequests

Lists delegation requests based on the specified criteria.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListDelegationRequests
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 345
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListDelegationRequestsResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListDelegationRequestsResult>
    <DelegationRequests></DelegationRequests>
    <isTruncated>false</isTruncated>
  </ListDelegationRequestsResult>
  <ResponseMetadata>
    <RequestId>14c89f74-5974-4da9-9573-c9101832ecd0</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListEntitiesForPolicy
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7325a5d4-3951-4906-aedd-05c13169511f
content-length: 286
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>7325a5d4-3951-4906-aedd-05c13169511f</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### ListGroupPolicies

Lists the names of the inline policies that are embedded in the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListGroupServerCertificates
&Version=2010-05-08
&GroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e7469c67-c92f-415c-b021-f9a110f39f7f
content-length: 233
date: Thu, 03 Dec 2026 15:57:13 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListGroupServerCertificates</Message>
  </Error>
  <RequestId>e7469c67-c92f-415c-b021-f9a110f39f7f</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListGroups

Lists the IAM groups that have the specified path prefix.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListInstanceProfiles
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 333
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListInstanceProfilesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListInstanceProfilesResult>
    <InstanceProfiles></InstanceProfiles>
    <IsTruncated>false</IsTruncated>
  </ListInstanceProfilesResult>
  <ResponseMetadata>
    <RequestId>83e8f395-0a88-4a66-90e7-93dc67abd881</RequestId>
  </ResponseMetadata>
</ListInstanceProfilesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListGroupsForUser

Lists the IAM groups that the specified IAM user belongs to.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListInstanceProfilesForUser
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 710eb36c-e4ba-43fc-bd94-95a3fa9743b7
content-length: 233
date: Thu, 03 Dec 2026 15:57:13 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListInstanceProfilesForUser</Message>
  </Error>
  <RequestId>710eb36c-e4ba-43fc-bd94-95a3fa9743b7</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListInstanceProfileTags

Lists the tags that are attached to the specified IAM instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListInstanceProfileTags
&Version=2010-05-08
&InstanceProfileName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4587be31-ca96-46cd-86e9-6266f17f4d8a
content-length: 259
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Instance Profile example cannot be found.</Message>
  </Error>
  <RequestId>4587be31-ca96-46cd-86e9-6266f17f4d8a</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListInstanceProfiles

Lists the instance profiles that have the specified path prefix.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListInstanceProfiles
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 333
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListInstanceProfilesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListInstanceProfilesResult>
    <InstanceProfiles></InstanceProfiles>
    <IsTruncated>false</IsTruncated>
  </ListInstanceProfilesResult>
  <ResponseMetadata>
    <RequestId>c6ff2e90-22fe-445f-86e8-01e32882fa7c</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListInstanceProfilesForRole
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a0729247-f767-4911-9a7f-fa14a67821b6
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>a0729247-f767-4911-9a7f-fa14a67821b6</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListMFADeviceTags
&Version=2010-05-08
&SerialNumber=example00
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 70633fba-042c-4399-adb8-1e961559d385
content-length: 273
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>MFA Device with serial number example00 does not exist.</Message>
  </Error>
  <RequestId>70633fba-042c-4399-adb8-1e961559d385</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListServerCertificates
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 367
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListServerCertificatesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListServerCertificatesResult>
    <ServerCertificateMetadataList></ServerCertificateMetadataList>
    <IsTruncated>false</IsTruncated>
  </ListServerCertificatesResult>
  <ResponseMetadata>
    <RequestId>9fffd228-7733-49be-8126-5a2767351b20</RequestId>
  </ResponseMetadata>
</ListServerCertificatesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListOpenIDConnectProviderTags

Lists the tags that are attached to the specified OpenID Connect (OIDC)-compatible identity provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListOpenIDConnectProviderTags
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 15187a90-8d80-49b7-9d11-12a8aa45eeca
content-length: 309
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenIDConnect Provider not found for arn arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>15187a90-8d80-49b7-9d11-12a8aa45eeca</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListOpenIDConnectProviders

Lists information about the IAM OpenID Connect (OIDC) provider resource objects defined in the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListOpenIDConnectProviders
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 343
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListOpenIDConnectProvidersResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListOpenIDConnectProvidersResult>
    <OpenIDConnectProviderList></OpenIDConnectProviderList>
  </ListOpenIDConnectProvidersResult>
  <ResponseMetadata>
    <RequestId>27f63e68-60da-44f3-8fb9-abe4e5249333</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListOrganizationsFeatures
&Version=2010-05-08
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 14740292-8f63-4e49-b162-4ab68319c4af
content-length: 316
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>OrganizationNotFoundException</Code>
    <Message>The request was rejected because no organization is associated with your account.</Message>
  </Error>
  <RequestId>14740292-8f63-4e49-b162-4ab68319c4af</RequestId>
</ErrorResponse>
```

`400` `OrganizationNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListPolicies

Lists all the managed policies that are available in your Amazon Web Services account, including your own customer-defined managed policies and all Amazon Web Services managed policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListServerCertificates
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 367
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListServerCertificatesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListServerCertificatesResult>
    <ServerCertificateMetadataList></ServerCertificateMetadataList>
    <IsTruncated>false</IsTruncated>
  </ListServerCertificatesResult>
  <ResponseMetadata>
    <RequestId>96f1507f-e310-437a-bd9e-76a9f5b11a2c</RequestId>
  </ResponseMetadata>
</ListServerCertificatesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListPoliciesGrantingServiceAccess

Retrieves a list of policies that the IAM identity (user, group, or role) can use to access each specified service.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 171
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListServerCertificatesGrantingServiceAccess
&Version=2010-05-08
&Arn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ServiceNamespaces.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: dba49b19-5505-4201-9456-22a3bcd3bf87
content-length: 249
date: Thu, 03 Dec 2026 15:57:13 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListServerCertificatesGrantingServiceAccess</Message>
  </Error>
  <RequestId>dba49b19-5505-4201-9456-22a3bcd3bf87</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListPolicyTags

Lists the tags that are attached to the specified IAM customer managed policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPolicyTags
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 97857c26-8824-48ed-8fc6-5e2615744671
content-length: 286
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>97857c26-8824-48ed-8fc6-5e2615744671</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### ListPolicyVersions

Lists information about the versions of the specified managed policy, including the version that is currently set as the policy's default version.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 117
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPolicyVersions
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: eaf0d366-4726-4219-af8b-d023cc5b4e92
content-length: 286
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>eaf0d366-4726-4219-af8b-d023cc5b4e92</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### ListRolePolicies

Lists the names of the inline policies that are embedded in the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListRoleServerCertificates
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6dbf842a-fdde-4317-9eba-d5dd00ac9295
content-length: 232
date: Thu, 03 Dec 2026 15:57:13 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListRoleServerCertificates</Message>
  </Error>
  <RequestId>6dbf842a-fdde-4317-9eba-d5dd00ac9295</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListRoleTags

Lists the tags that are attached to the specified role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListRoleTags
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d4a92d01-bd2f-47ea-b638-1c62f676b0d5
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>d4a92d01-bd2f-47ea-b638-1c62f676b0d5</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListRoles

Lists the IAM roles that have the specified path prefix.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListRoles
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2313
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListRolesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListRolesResult>
    <Roles>
      <member xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
        <Path>/aws-service-role/dynamodb.application-autoscaling.amazonaws.com/</Path>
        <RoleName>AWSServiceRoleForApplicationAutoScaling_DynamoDBTable</RoleName>
        <RoleId>AROABGXEQES5NRCCJJWAN</RoleId>
        <Arn>arn:aws:iam::000000000000:role/aws-service-role/dynamodb.application-autoscaling.amazonaws.com/AWSServiceRoleForApplicationAutoScaling_DynamoDBTable</Arn>
        <CreateDate>2026-12-03T15:56:32.108Z</CreateDate>
        <AssumeRolePolicyDocument>%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22dynamodb.application-autoscaling.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D</AssumeRolePolicyDocument>
        <MaxSessionDuration>3600</MaxSessionDuration>
      </member>
      <member>
        <Path>/aws-service-role/support.amazonaws.com/</Path>
        <RoleName>AWSServiceRoleForSupport</RoleName>
        <RoleId>AROA65WPD4XO6IA2PEUOZ</RoleId>
        <Arn>arn:aws:iam::000000000000:role/aws-service-role/support.amazonaws.com/AWSServiceRoleForSupport</Arn>
        <CreateDate>1970-01-01T00:00:00Z</CreateDate>
        <AssumeRolePolicyDocument>%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22support.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D</AssumeRolePolicyDocument>
        <MaxSessionDuration>3600</MaxSessionDuration>
… (17 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListSAMLProviderTags

Lists the tags that are attached to the specified Security Assertion Markup Language (SAML) identity provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSAMLProviderTags
&Version=2010-05-08
&SAMLProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5213af5a-1288-4849-bfa7-1bf74f287426
content-length: 249
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>5213af5a-1288-4849-bfa7-1bf74f287426</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListSAMLProviders

Lists the SAML provider resource objects defined in IAM in the account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSAMLProviders
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 289
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListSAMLProvidersResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListSAMLProvidersResult>
    <SAMLProviderList></SAMLProviderList>
  </ListSAMLProvidersResult>
  <ResponseMetadata>
    <RequestId>7d9413cd-074a-444a-a7d3-fa1f11308652</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSSHPublicKeys
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 315
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListSSHPublicKeysResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListSSHPublicKeysResult>
    <SSHPublicKeys></SSHPublicKeys>
    <IsTruncated>false</IsTruncated>
  </ListSSHPublicKeysResult>
  <ResponseMetadata>
    <RequestId>05041749-57e0-4d5c-9c1c-1a423886fc07</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListServerCertificateTags
&Version=2010-05-08
&ServerCertificateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1d64e58c-2de1-4958-ba71-cc203999e95b
content-length: 275
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Server Certificate with name example cannot be found.</Message>
  </Error>
  <RequestId>1d64e58c-2de1-4958-ba71-cc203999e95b</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListServerCertificates

Lists the server certificates stored in IAM that have the specified path prefix.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListServerCertificates
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 367
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListServerCertificatesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListServerCertificatesResult>
    <ServerCertificateMetadataList></ServerCertificateMetadataList>
    <IsTruncated>false</IsTruncated>
  </ListServerCertificatesResult>
  <ResponseMetadata>
    <RequestId>53f08cfa-3e7d-4ec7-9854-5bb39559444c</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListServiceSpecificCredentials
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 393
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListServiceSpecificCredentialsResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListServiceSpecificCredentialsResult>
    <ServiceSpecificCredentials></ServiceSpecificCredentials>
    <IsTruncated>false</IsTruncated>
  </ListServiceSpecificCredentialsResult>
  <ResponseMetadata>
    <RequestId>010501de-daaf-4032-8c3a-7a67a750f302</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListSigningCertificates
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 337
date: Thu, 03 Dec 2026 15:57:13 GMT

<ListSigningCertificatesResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <ListSigningCertificatesResult>
    <Certificates></Certificates>
    <IsTruncated>false</IsTruncated>
  </ListSigningCertificatesResult>
  <ResponseMetadata>
    <RequestId>90a5c24a-5332-4412-a487-08ab20b8c28f</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListUserServerCertificates
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7f577cc9-577f-45be-b892-38b915b2a379
content-length: 232
date: Thu, 03 Dec 2026 15:57:13 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListUserServerCertificates</Message>
  </Error>
  <RequestId>7f577cc9-577f-45be-b892-38b915b2a379</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### ListUserTags

Lists the tags that are attached to the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListUserTags
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e1ef5f3d-8504-48a9-918c-decff4931b04
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>e1ef5f3d-8504-48a9-918c-decff4931b04</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListUsers

Lists the IAM users that have the specified path prefix.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListUsers
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 510
date: Thu, 03 Dec 2026 15:57:13 GMT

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
    <RequestId>42e777b1-b338-4b62-95da-a75995706a61</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListVirtualServerCertificates
&Version=2010-05-08
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e4acd26f-5b1a-4665-8802-04c8a696c43c
content-length: 235
date: Thu, 03 Dec 2026 15:57:13 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidAction</Code>
    <Message>unknown action: ListVirtualServerCertificates</Message>
  </Error>
  <RequestId>e4acd26f-5b1a-4665-8802-04c8a696c43c</RequestId>
</ErrorResponse>
```

`400` `InvalidAction`.

### PutAccountProperties

Sets account-level properties for the caller's Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutAccountProperties
&Version=2010-05-08
&Properties.entry.1.key=key
&Properties.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ed3ee01f-867f-4f54-89fe-368a15c1b3b4
content-length: 276
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Property key must be in format Namespace/PropertyName: key</Message>
  </Error>
  <RequestId>ed3ee01f-867f-4f54-89fe-368a15c1b3b4</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### PutGroupPolicy

Adds or updates an inline policy document that is embedded in the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutGroupPolicy
&Version=2010-05-08
&GroupName=example
&PolicyName=example
&PolicyDocument=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2a529b5a-00fa-4e41-9196-db0dbb9a2254
content-length: 262
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>2a529b5a-00fa-4e41-9196-db0dbb9a2254</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutRolePermissionsBoundary

Adds or updates the policy that is specified as the IAM role's permissions boundary.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutRolePermissionsBoundary
&Version=2010-05-08
&RoleName=example
&PermissionsBoundary=example0000000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a3f26aac-c98e-49ef-9150-58a55ba74aa7
content-length: 259
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>ARN example0000000000000 is not valid.</Message>
  </Error>
  <RequestId>a3f26aac-c98e-49ef-9150-58a55ba74aa7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutRolePolicy

Adds or updates an inline policy document that is embedded in the specified IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutRolePolicy
&Version=2010-05-08
&RoleName=example
&PolicyName=example
&PolicyDocument=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b5939e4c-4adc-43e0-a6a0-fd390b22178f
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>b5939e4c-4adc-43e0-a6a0-fd390b22178f</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutUserPermissionsBoundary

Adds or updates the policy that is specified as the IAM user's permissions boundary.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutUserPermissionsBoundary
&Version=2010-05-08
&UserName=example
&PermissionsBoundary=example0000000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1c209521-2ec4-4cac-8e88-811cb2e15748
content-length: 259
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>ARN example0000000000000 is not valid.</Message>
  </Error>
  <RequestId>1c209521-2ec4-4cac-8e88-811cb2e15748</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutUserPolicy

Adds or updates an inline policy document that is embedded in the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutUserPolicy
&Version=2010-05-08
&UserName=example
&PolicyName=example
&PolicyDocument=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a60f7ad9-8f46-4ced-8c82-f3dbd32d2541
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>a60f7ad9-8f46-4ced-8c82-f3dbd32d2541</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RejectDelegationRequest

Rejects a delegation request, denying the requested temporary access.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RejectDelegationRequest
&Version=2010-05-08
&DelegationRequestId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 21bb778f-a593-4cfb-8b6d-4db869f8fdc7
content-length: 264
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Delegation request not found: example000000000</Message>
  </Error>
  <RequestId>21bb778f-a593-4cfb-8b6d-4db869f8fdc7</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveClientIDFromOpenIDConnectProvider

Removes the specified client ID (also known as audience) from the list of client IDs registered for the specified IAM OpenID Connect (OIDC) provider resource object.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveClientIDFromOpenIDConnectProvider
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ClientID=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 5a801d87-efc2-4741-9c16-032255a1f481
content-length: 309
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenIDConnect Provider not found for arn arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>5a801d87-efc2-4741-9c16-032255a1f481</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveRoleFromInstanceProfile

Removes the specified IAM role from the specified Amazon EC2 instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveRoleFromInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 508fa154-f3a7-4747-ae1e-a943320e8d99
content-length: 259
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Instance Profile example cannot be found.</Message>
  </Error>
  <RequestId>508fa154-f3a7-4747-ae1e-a943320e8d99</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveUserFromGroup

Removes the specified user from the specified group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveUserFromGroup
&Version=2010-05-08
&GroupName=example
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2377f5cb-74ee-45bd-93f4-673e5e83d8c3
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>2377f5cb-74ee-45bd-93f4-673e5e83d8c3</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ResetServiceSpecificCredential

Resets the password for a service-specific credential.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetServiceSpecificCredential
&Version=2010-05-08
&ServiceSpecificCredentialId=example0000000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f73ac331-cdda-4162-ac25-948901325962
content-length: 264
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>No such credential example0000000000000 exists</Message>
  </Error>
  <RequestId>f73ac331-cdda-4162-ac25-948901325962</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResyncMFADevice
&Version=2010-05-08
&UserName=example
&SerialNumber=example00
&AuthenticationCode1=100000
&AuthenticationCode2=100000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: bdf6395f-bbbf-4a28-b13c-04b05411cd6a
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>bdf6395f-bbbf-4a28-b13c-04b05411cd6a</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SendDelegationToken

Sends the exchange token for an accepted delegation request.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SendDelegationToken
&Version=2010-05-08
&DelegationRequestId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 416a437b-c554-48b7-8d0c-ee29f8ceb7db
content-length: 264
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Delegation request not found: example000000000</Message>
  </Error>
  <RequestId>416a437b-c554-48b7-8d0c-ee29f8ceb7db</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SetDefaultPolicyVersion

Sets the specified version of the specified policy as the policy's default (operative) version.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetDefaultPolicyVersion
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&VersionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7683087c-4a68-4c91-bbf7-f39a8df29ddf
content-length: 360
date: Thu, 03 Dec 2026 15:57:13 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value at &apos;versionId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: v[1-9][0-9]*(\.[A-Za-z0-9-]*)?</Message>
  </Error>
  <RequestId>7683087c-4a68-4c91-bbf7-f39a8df29ddf</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetSecurityTokenServicePreferences

Sets the specified version of the global endpoint token as the token version used for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSecurityTokenServicePreferences
&Version=2010-05-08
&InstanceProfiles=v1Token
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c536c9dd-4762-4bbe-b756-48ac423c03c8
content-length: 322
date: Thu, 03 Dec 2026 15:57:13 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value at &apos;globalEndpointTokenVersion&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>c536c9dd-4762-4bbe-b756-48ac423c03c8</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SimulateCustomPolicy

Simulate how a set of IAM policies and optionally a resource-based policy works with a list of API operations and Amazon Web Services resources to determine the policies' effective permissions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SimulateCustomPolicy
&Version=2010-05-08
&PolicyInputList.member.1=example
&ActionNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d6a22ff5-ba2b-497d-ba40-6aeed0e4d9b8
content-length: 262
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Policy input list item 1 has invalid content</Message>
  </Error>
  <RequestId>d6a22ff5-ba2b-497d-ba40-6aeed0e4d9b8</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### SimulatePrincipalPolicy

Simulate how a set of IAM policies attached to an IAM entity works with a list of API operations and Amazon Web Services resources to determine the policies' effective permissions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 157
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SimulatePrincipalPolicy
&Version=2010-05-08
&PolicySourceArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ActionNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cc4c1392-8dfe-4384-9253-47b4e1c49991
content-length: 265
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>The action is invalid since it is missing names</Message>
  </Error>
  <RequestId>cc4c1392-8dfe-4384-9253-47b4e1c49991</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### TagInstanceProfile

Adds one or more tags to an IAM instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ea3d137d-2fc1-44b7-9dde-0a995220bf26
content-length: 259
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Instance Profile example cannot be found.</Message>
  </Error>
  <RequestId>ea3d137d-2fc1-44b7-9dde-0a995220bf26</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagMFADevice
&Version=2010-05-08
&SerialNumber=example00
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 14d8e389-b634-45d2-862b-0406640fa60e
content-length: 273
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>MFA Device with serial number example00 does not exist.</Message>
  </Error>
  <RequestId>14d8e389-b634-45d2-862b-0406640fa60e</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagOpenIDConnectProvider

Adds one or more tags to an OpenID Connect (OIDC)-compatible identity provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 192
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagOpenIDConnectProvider
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 61f49f72-f8aa-44de-ac49-85f944bca5c1
content-length: 309
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenId connect Provider arn:aws:iam:us-east-1:000000000000:example/example cannot be found.</Message>
  </Error>
  <RequestId>61f49f72-f8aa-44de-ac49-85f944bca5c1</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagPolicy

Adds one or more tags to an IAM customer managed policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 162
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagPolicy
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cd2a2b52-c2a9-4bc5-8fdf-8993e892c188
content-length: 286
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>cd2a2b52-c2a9-4bc5-8fdf-8993e892c188</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### TagRole

Adds one or more tags to an IAM role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagRole
&Version=2010-05-08
&RoleName=example
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c4a19f09-390c-4d65-9038-8ee3e33b9c2b
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>c4a19f09-390c-4d65-9038-8ee3e33b9c2b</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagSAMLProvider

Adds one or more tags to a Security Assertion Markup Language (SAML) identity provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagSAMLProvider
&Version=2010-05-08
&SAMLProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fcbcf7b1-bd4b-44fe-a345-8edd2bcee0c7
content-length: 249
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>fcbcf7b1-bd4b-44fe-a345-8edd2bcee0c7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### TagServerCertificate

Adds one or more tags to an IAM server certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagServerCertificate
&Version=2010-05-08
&ServerCertificateName=example
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e4ea1c76-a986-458c-bbb6-b536b2627313
content-length: 275
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Server Certificate with name example cannot be found.</Message>
  </Error>
  <RequestId>e4ea1c76-a986-458c-bbb6-b536b2627313</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagUser

Adds one or more tags to an IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TagUser
&Version=2010-05-08
&UserName=example
&Tags.member.1.Key=example
&Tags.member.1.Value=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1925afbd-550f-4332-8fc6-7c78733b657c
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>1925afbd-550f-4332-8fc6-7c78733b657c</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagInstanceProfile

Removes the specified tags from the IAM instance profile.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagInstanceProfile
&Version=2010-05-08
&InstanceProfileName=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 7dbd7f04-97a9-4694-be3b-c4f6f317e18a
content-length: 259
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Instance Profile example cannot be found.</Message>
  </Error>
  <RequestId>7dbd7f04-97a9-4694-be3b-c4f6f317e18a</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagMFADevice
&Version=2010-05-08
&SerialNumber=example00
&TagKeys.member.1=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 85fc7ae5-148b-4133-a4b3-05192378f9fd
content-length: 273
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>MFA Device with serial number example00 does not exist.</Message>
  </Error>
  <RequestId>85fc7ae5-148b-4133-a4b3-05192378f9fd</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagOpenIDConnectProvider

Removes the specified tags from the specified OpenID Connect (OIDC)-compatible identity provider in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 165
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagOpenIDConnectProvider
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&TagKeys.member.1=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 77a91f1f-e49a-4e99-ac36-562271af6051
content-length: 309
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenId connect Provider arn:aws:iam:us-east-1:000000000000:example/example cannot be found.</Message>
  </Error>
  <RequestId>77a91f1f-e49a-4e99-ac36-562271af6051</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagPolicy

Removes the specified tags from the customer managed policy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagPolicy
&Version=2010-05-08
&PolicyArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&TagKeys.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 82776624-c1b7-4214-996b-a2a6da859c26
content-length: 286
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>ARN arn:aws:iam:us-east-1:000000000000:example/example is not valid.</Message>
  </Error>
  <RequestId>82776624-c1b7-4214-996b-a2a6da859c26</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### UntagRole

Removes the specified tags from the role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagRole
&Version=2010-05-08
&RoleName=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 852f5805-78cc-48e4-8eee-56d0a0688081
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>852f5805-78cc-48e4-8eee-56d0a0688081</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagSAMLProvider

Removes the specified tags from the specified Security Assertion Markup Language (SAML) identity provider in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagSAMLProvider
&Version=2010-05-08
&SAMLProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&TagKeys.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 25735e47-992d-4e96-b2a1-329e51867c2b
content-length: 249
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>25735e47-992d-4e96-b2a1-329e51867c2b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UntagServerCertificate

Removes the specified tags from the IAM server certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagServerCertificate
&Version=2010-05-08
&ServerCertificateName=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ad6ce0fd-0dab-4c45-b50b-92499bcb83b8
content-length: 275
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Server Certificate with name example cannot be found.</Message>
  </Error>
  <RequestId>ad6ce0fd-0dab-4c45-b50b-92499bcb83b8</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagUser

Removes the specified tags from the user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UntagUser
&Version=2010-05-08
&UserName=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1f44abee-74ae-4bf5-a7a3-f47310e6d0cc
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>1f44abee-74ae-4bf5-a7a3-f47310e6d0cc</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateAccessKey

Changes the status of the specified access key from Active to Inactive, or vice versa.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateAccessKey
&Version=2010-05-08
&AccessKeyId=example000000000
&Status=Active
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8eda6e0a-41db-4842-ae90-f370e31d37a7
content-length: 274
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Access Key with id example000000000 cannot be found.</Message>
  </Error>
  <RequestId>8eda6e0a-41db-4842-ae90-f370e31d37a7</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateAccountPasswordPolicy

Updates the password policy settings for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateAccountPasswordPolicy
&Version=2010-05-08
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 292
date: Thu, 03 Dec 2026 15:57:13 GMT

<UpdateAccountPasswordPolicyResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <UpdateAccountPasswordPolicyResult></UpdateAccountPasswordPolicyResult>
  <ResponseMetadata>
    <RequestId>6d0036d1-6851-4871-b65e-2d288377c634</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateAssumeRolePolicy
&Version=2010-05-08
&RoleName=example
&PolicyDocument=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: cceb92eb-1e00-4ee3-976a-cae3c6a247b7
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>cceb92eb-1e00-4ee3-976a-cae3c6a247b7</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDelegationRequest

Updates an existing delegation request with additional information.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateDelegationRequest
&Version=2010-05-08
&DelegationRequestId=example000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: cdc03011-6d30-406b-8efb-8d7a2fa1feab
content-length: 264
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>Delegation request not found: example000000000</Message>
  </Error>
  <RequestId>cdc03011-6d30-406b-8efb-8d7a2fa1feab</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateGroup

Updates the name and/or the path of the specified IAM group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateGroup
&Version=2010-05-08
&GroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 659e33a4-2b85-4785-bb92-577a9f23aab8
content-length: 262
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The group with name example cannot be found.</Message>
  </Error>
  <RequestId>659e33a4-2b85-4785-bb92-577a9f23aab8</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateLoginProfile

Changes the password for the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateLoginProfile
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f8ff4712-e926-4940-ada8-2f926f259fe5
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>f8ff4712-e926-4940-ada8-2f926f259fe5</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateOpenIDConnectProviderThumbprint

Replaces the existing list of server certificate thumbprints associated with an OpenID Connect (OIDC) provider resource object with a new list of thumbprints.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 216
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateOpenIDConnectProviderThumbprint
&Version=2010-05-08
&OpenIDConnectProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ThumbprintList.member.1=example000000000000000000000000000000000
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 498cf871-070d-4337-8100-8262a8202427
content-length: 309
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>OpenIDConnect Provider not found for arn arn:aws:iam:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>498cf871-070d-4337-8100-8262a8202427</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateRole

Updates the description or maximum session duration setting of a role.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateRole
&Version=2010-05-08
&RoleName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 13f298d4-5daa-47d2-8dca-2c42aee7656c
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>13f298d4-5daa-47d2-8dca-2c42aee7656c</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateRoleDescription

Use UpdateRole instead.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateRoleDescription
&Version=2010-05-08
&RoleName=example
&Description=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: cdb4e9b6-14d4-40c5-b0a7-c4e1b6834b5b
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The role with name example cannot be found.</Message>
  </Error>
  <RequestId>cdb4e9b6-14d4-40c5-b0a7-c4e1b6834b5b</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateSAMLProvider

Updates the metadata document, SAML encryption settings, and private keys for an existing SAML provider.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateSAMLProvider
&Version=2010-05-08
&SAMLProviderArn=arn%3Aaws%3Aiam%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 45ecb3e2-8413-46ee-9fb7-6ff09689b99e
content-length: 249
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid resource type in ARN</Message>
  </Error>
  <RequestId>45ecb3e2-8413-46ee-9fb7-6ff09689b99e</RequestId>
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
X-Amz-Date: 20261203T155713Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateSSHPublicKey
&Version=2010-05-08
&UserName=example
&SSHPublicKeyId=example0000000000000
&Status=Active
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6e395833-41e6-4bc8-b807-4f0a1f7870a4
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>6e395833-41e6-4bc8-b807-4f0a1f7870a4</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateServerCertificate

Updates the name and/or the path of the specified server certificate stored in IAM.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateServerCertificate
&Version=2010-05-08
&ServerCertificateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 79dac3bf-5bc2-4358-b2ab-dce391c03d32
content-length: 275
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Server Certificate with name example cannot be found.</Message>
  </Error>
  <RequestId>79dac3bf-5bc2-4358-b2ab-dce391c03d32</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateServiceSpecificCredential

Sets the status of a service-specific credential to Active or Inactive .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateServiceSpecificCredential
&Version=2010-05-08
&ServiceSpecificCredentialId=example0000000000000
&Status=Active
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8024352e-487d-4ef4-a1a3-53e71017b28d
content-length: 264
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>No such credential example0000000000000 exists</Message>
  </Error>
  <RequestId>8024352e-487d-4ef4-a1a3-53e71017b28d</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateSigningCertificate

Changes the status of the specified user signing certificate from active to disabled, or vice versa.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateSigningCertificate
&Version=2010-05-08
&CertificateId=example00000000000000000
&Status=Active
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 22a5c64e-7798-414c-b11d-5d7b64b8dc7e
content-length: 283
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The Certificate with id example00000000000000000 cannot be found.</Message>
  </Error>
  <RequestId>22a5c64e-7798-414c-b11d-5d7b64b8dc7e</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateUser

Updates the name and/or the path of the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateUser
&Version=2010-05-08
&UserName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 760f2eed-4cfe-409d-beda-163f1b881623
content-length: 261
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchEntity</Code>
    <Message>The user with name example cannot be found.</Message>
  </Error>
  <RequestId>760f2eed-4cfe-409d-beda-163f1b881623</RequestId>
</ErrorResponse>
```

`404` `NoSuchEntity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UploadSSHPublicKey

Uploads an SSH public key and associates it with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UploadSSHPublicKey
&Version=2010-05-08
&UserName=example
&SSHPublicKeyBody=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 28f29ade-4cc3-4821-b768-4ab55ba198a0
content-length: 263
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>UnrecognizedPublicKeyEncoding</Code>
    <Message>Invalid public key uploaded.</Message>
  </Error>
  <RequestId>28f29ade-4cc3-4821-b768-4ab55ba198a0</RequestId>
</ErrorResponse>
```

`400` `UnrecognizedPublicKeyEncoding`.

### UploadServerCertificate

Uploads a server certificate entity for the Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UploadServerCertificate
&Version=2010-05-08
&ServerCertificateName=example
&CertificateBody=example
&PrivateKey=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c0bdc8e2-a0c5-4ab6-b894-65dd75add241
content-length: 302
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedCertificate</Code>
    <Message>Unable to parse certificate. Please ensure the certificate is in PEM format.</Message>
  </Error>
  <RequestId>c0bdc8e2-a0c5-4ab6-b894-65dd75add241</RequestId>
</ErrorResponse>
```

`400` `MalformedCertificate`: the placeholder values failed the operation's input validation.

### UploadSigningCertificate

Uploads an X.509 signing certificate and associates it with the specified IAM user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155713Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UploadSigningCertificate
&Version=2010-05-08
&CertificateBody=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d057e214-a2c9-41f7-b4be-4261066957a4
content-length: 259
date: Thu, 03 Dec 2026 15:57:13 GMT

<ErrorResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedCertificate</Code>
    <Message>Certificate example is malformed.</Message>
  </Error>
  <RequestId>d057e214-a2c9-41f7-b4be-4261066957a4</RequestId>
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
