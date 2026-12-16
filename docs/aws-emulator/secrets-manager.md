# AWS Secrets Manager

## Wire protocol

- **Protocol:** `awsJson1_1`
- **Request routing:** `POST /` with header `X-Amz-Target: secretsmanager.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `Secrets Manager`
- **sigv4 signing name:** `secretsmanager`
- **Endpoint prefix:** `secretsmanager`
- **ARN namespace:** `secretsmanager`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `secretsmanager`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListSecrets`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:secretsmanager" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: secretsmanager.ListSecrets' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Store a secret, read it, rotate its value by hand, then delete it. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateSecret

The ARN ends in the name plus six random characters; the version id is the `ClientRequestToken` the request supplied.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.CreateSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 121
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "prod/db/password",
  "ClientRequestToken": "11111111-2222-3333-4444-555555555555",
  "SecretString": "<redacted>"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c28d437f-9550-4ec7-b315-2fc239961a67
content-length: 163
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:prod/db/password-30b6I1",
  "Name": "prod/db/password",
  "VersionId": "11111111-2222-3333-4444-555555555555"
}
```

### 2. GetSecretValue

The current value comes back with the `AWSCURRENT` staging label. Reads and writes go through the secret's KMS key (the `aws/secretsmanager` key by default).

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.GetSecretValue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "prod/db/password"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0931d689-debe-4925-b29d-755918505fbe
content-length: 257
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:prod/db/password-30b6I1",
  "Name": "prod/db/password",
  "VersionId": "11111111-2222-3333-4444-555555555555",
  "SecretString": "<redacted>",
  "VersionStages": [
    "AWSCURRENT"
  ],
  "CreatedDate": 1797415111.968
}
```

### 3. PutSecretValue

A new version takes `AWSCURRENT`; the old one moves to `AWSPREVIOUS`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.PutSecretValue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "prod/db/password",
  "ClientRequestToken": "fda5fc4f-3168-415f-b711-a7f73fb034a7",
  "SecretString": "<redacted>"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: bd537d68-39eb-4b18-94d4-432f5e36086c
content-length: 194
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:prod/db/password-30b6I1",
  "Name": "prod/db/password",
  "VersionId": "fda5fc4f-3168-415f-b711-a7f73fb034a7",
  "VersionStages": [
    "AWSCURRENT"
  ]
}
```

### 4. ListSecretVersionIds

Both versions are listed with the labels they now carry.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.ListSecretVersionIds
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "prod/db/password"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: fcc5fb30-c979-48d7-a848-3956211e0a52
content-length: 456
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "Versions": [
    {
      "VersionId": "11111111-2222-3333-4444-555555555555",
      "VersionStages": [
        "AWSPREVIOUS"
      ],
      "LastAccessedDate": 1797379200,
      "CreatedDate": 1797415111.968,
      "KmsKeyIds": [
        "DefaultEncryptionKey"
      ]
    },
    {
      "VersionId": "fda5fc4f-3168-415f-b711-a7f73fb034a7",
      "VersionStages": [
        "AWSCURRENT"
      ],
      "CreatedDate": 1797415111.986,
      "KmsKeyIds": [
        "DefaultEncryptionKey"
      ]
    }
  ],
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:prod/db/password-30b6I1",
  "Name": "prod/db/password"
}
```

### 5. DescribeSecret

Metadata only, never the value. Any `SecretId` can be the name or the ARN.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.DescribeSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095831Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "arn:aws:secretsmanager:us-east-1:000000000000:secret:prod/db/password-30b6I1"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 05efc228-04ff-416c-8fdc-f6a654a9a43a
content-length: 336
date: Wed, 16 Dec 2026 09:58:31 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:prod/db/password-30b6I1",
  "Name": "prod/db/password",
  "LastChangedDate": 1797415111.986,
  "LastAccessedDate": 1797379200,
  "VersionIdsToStages": {
    "11111111-2222-3333-4444-555555555555": [
      "AWSPREVIOUS"
    ],
    "fda5fc4f-3168-415f-b711-a7f73fb034a7": [
      "AWSCURRENT"
    ]
  },
  "CreatedDate": 1797415111.968
}
```

### 6. DeleteSecret

Forced deletion skips the 7–30 day recovery window.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.DeleteSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "prod/db/password",
  "ForceDeleteWithoutRecovery": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4bd307ae-2b5b-414b-981c-97ca1b7481fa
content-length: 142
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:prod/db/password-30b6I1",
  "Name": "prod/db/password",
  "DeletionDate": 1797415112.001
}
```

### 7. GetSecretValue

Deletion completes in the background, so a read right after it is refused: the secret is marked for deletion.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.GetSecretValue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "prod/db/password"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cc338a0a-03e5-42c4-8424-a1a9d319b7d0
content-length: 131
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "InvalidRequestException",
  "Message": "You can't perform this operation on the secret because it was marked for deletion."
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 23 operations, 10 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### BatchGetSecretValue

Retrieves the contents of the encrypted fields SecretString or SecretBinary for up to 20 secrets.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.BatchGetSecretValue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2aef20c0-873d-469b-a1f4-ce109e12b778
content-length: 107
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "InvalidParameterException",
  "Message": "You must specify a list of Secret IDs or a filter value."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CancelRotateSecret

Turns off automatic rotation, and if a rotation is currently in progress, cancels the rotation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.CancelRotateSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c4026ca7-c141-4925-abfb-387f9b874efc
content-length: 99
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Secrets Manager can't find the specified secret."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateSecret

Creates a new secret.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.CreateSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ClientRequestToken": "fab5ace6-4b3f-4939-a6fc-94d01af1caac"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c28a1fd3-f271-4a79-acc2-2b00378ed8f1
content-length: 94
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:example-G5M35K",
  "Name": "example"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#1-createsecret) for a successful call.

### DeleteResourcePolicy

Deletes the resource-based permission policy attached to the secret.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.DeleteResourcePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 80857e48-4a5d-4885-9c1f-26bdc3cf28ed
content-length: 117
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:example-G5M35K",
  "Name": "example",
  "PolicyName": "default"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteSecret

Deletes a secret and all of its versions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.DeleteSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 68a47841-be97-46ca-853f-eb202b18fd62
content-length: 124
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:example-G5M35K",
  "Name": "example",
  "DeletionDate": 1800007112.033
}
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#6-deletesecret) for a successful call.

### DescribeSecret

Retrieves the details of a secret.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.DescribeSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: be4e9198-35dc-418d-aae7-4c0176a34840
content-length: 185
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:example-G5M35K",
  "Name": "example",
  "LastChangedDate": 1797415112.033,
  "DeletedDate": 1797415112.033,
  "CreatedDate": 1797415112.026
}
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#5-describesecret) for a successful call.

### GetRandomPassword

Generates a random password.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.GetRandomPassword
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 282fed4f-8fc6-48e7-91a2-deabb214d53a
content-length: 54
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "RandomPassword": "<redacted>"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetResourcePolicy

Retrieves the JSON text of the resource-based policy document attached to the secret.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.GetResourcePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 72dcaff5-7165-4e1c-ab9d-37059681db5f
content-length: 131
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "InvalidRequestException",
  "Message": "You can't perform this operation on the secret because it was marked for deletion."
}
```

`400` `InvalidRequestException`: the placeholder values failed the operation's input validation.

### GetSecretValue

Retrieves the contents of the encrypted fields SecretString or SecretBinary from the specified version of a secret, whichever contains content.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.GetSecretValue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4c203364-08ab-4f39-bce3-65ccc6504b48
content-length: 131
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "InvalidRequestException",
  "Message": "You can't perform this operation on the secret because it was marked for deletion."
}
```

`400` `InvalidRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-getsecretvalue) for a successful call.

### ListSecretVersionIds

Lists the versions of a secret.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.ListSecretVersionIds
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 332ff5b7-feda-428d-8790-2c7b362cbd03
content-length: 108
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "Versions": [],
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:example-G5M35K",
  "Name": "example"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#4-listsecretversionids) for a successful call.

### ListSecrets

Lists the secrets that are stored by Secrets Manager in the Amazon Web Services account, not including secrets that are marked for deletion.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.ListSecrets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 33a8014b-daed-4c7d-9016-333d19799d74
content-length: 17
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "SecretList": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutResourcePolicy

Attaches a resource-based permission policy to a secret.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.PutResourcePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example",
  "ResourcePolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d1ac9e52-7dfb-42b5-bb34-2be2cbae0807
content-length: 103
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "MalformedPolicyDocumentException",
  "Message": "This resource policy contains a syntax error."
}
```

`400` `MalformedPolicyDocumentException`: the placeholder values failed the operation's input validation.

### PutSecretValue

Creates a new version of your secret by creating a new encrypted value and attaching it to the secret. version can contain a new SecretString value or a new SecretBinary value.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.PutSecretValue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example",
  "ClientRequestToken": "a4e43738-3c56-4200-97cb-f8e5bd22cbc0"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 12d19249-b7ad-45c1-8900-479d7345825a
content-length: 102
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "InvalidRequestException",
  "Message": "You must provide either SecretString or SecretBinary."
}
```

`400` `InvalidRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-putsecretvalue) for a successful call.

### RemoveRegionsFromReplication

For a secret that is replicated to other Regions, deletes the secret replicas from the Regions you specify.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.RemoveRegionsFromReplication
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example",
  "RemoveReplicaRegions": [
    "example-1"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a551024e-290d-4f09-84aa-5de28f0283bf
content-length: 74
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "InvalidParameterException",
  "Message": "Invalid replica region."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ReplicateSecretToRegions

Replicates the secret to a new Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.ReplicateSecretToRegions
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example",
  "AddReplicaRegions": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 48342d33-ae39-423c-bcc0-91615d9f7313
content-length: 131
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "InvalidRequestException",
  "Message": "You can't perform this operation on the secret because it was marked for deletion."
}
```

`400` `InvalidRequestException`: the placeholder values failed the operation's input validation.

### RestoreSecret

Cancels the scheduled deletion of a secret by removing the DeletedDate time stamp.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.RestoreSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a9749728-9705-4f97-ba69-5834d5916663
content-length: 94
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:example-G5M35K",
  "Name": "example"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### RotateSecret

Configures and starts the asynchronous process of rotating the secret.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.RotateSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example",
  "ClientRequestToken": "cd6e38ed-a160-4072-92d3-5c9afc87eed8"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: aa4f00a7-bc95-4855-8c46-a17c983d1183
content-length: 112
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "InvalidRequestException",
  "Message": "No Lambda rotation function ARN is associated with this secret."
}
```

`400` `InvalidRequestException`: the placeholder values failed the operation's input validation.

### StopReplicationToReplica

Removes the link between the replica secret and the primary secret and promotes the replica to a primary secret in the replica Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.StopReplicationToReplica
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b6325ced-5786-4506-9f93-49a95542c392
content-length: 106
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "InvalidParameterException",
  "Message": "Operation not permitted on a primary/standalone secret."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### TagResource

Attaches tags to a secret.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example",
  "Tags": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 778acf74-38df-4dc6-a423-2dd64e944b9e
content-length: 91
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "InvalidParameterException",
  "Message": "Invalid Tags. Every tag must have a Key."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UntagResource

Removes specific tags from a secret.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: b697ab67-ef07-47b6-8d1e-6bfec08cfc69
content-length: 2
date: Wed, 16 Dec 2026 09:58:32 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### UpdateSecret

Modifies the details of a secret, including metadata and the secret value.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.UpdateSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example",
  "ClientRequestToken": "c22d96e5-910e-4261-a5b5-1fa449d77a85"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: eba8cf61-ccbb-419c-bbb7-009e12c93050
content-length: 94
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:example-G5M35K",
  "Name": "example"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### UpdateSecretVersionStage

Modifies the staging labels attached to a version of a secret.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.UpdateSecretVersionStage
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "example",
  "VersionStage": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 21f06d6f-0066-4b71-b3ea-ac1f666a0c21
content-length: 114
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "InvalidParameterException",
  "Message": "You must specify either MoveToVersionId or RemoveFromVersionId."
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ValidateResourcePolicy

Validates that a resource policy does not grant a wide range of principals access to your secret.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.ValidateResourcePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095832Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourcePolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d4862b3a-ea70-4446-9852-976fe4431ec2
content-length: 103
date: Wed, 16 Dec 2026 09:58:32 GMT

{
  "__type": "MalformedPolicyDocumentException",
  "Message": "This resource policy contains a syntax error."
}
```

`400` `MalformedPolicyDocumentException`: the placeholder values failed the operation's input validation.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/secretsmanager/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with the operation named in the `X-Amz-Target` header and a JSON body of the input's member names.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way AWS Secrets Manager answers in AWS: a JSON body. Errors captured on this page are a JSON body with `__type`, `Message`.
