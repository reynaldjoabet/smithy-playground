# AWS Key Management Service

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `KMS`
- **sigv4 signing name:** `kms`
- **Endpoint prefix:** `kms`
- **ARN namespace:** `kms`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `kms`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListKeys`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:kms" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: TrentService.ListKeys' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a symmetric key and an alias, encrypt and decrypt with it, generate a data key for envelope encryption, then schedule the key's deletion. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateKey

A symmetric encryption key, the default kind.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.CreateKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Description": "docs demo key",
  "KeyUsage": "ENCRYPT_DECRYPT",
  "KeySpec": "SYMMETRIC_DEFAULT",
  "Tags": [
    {
      "TagKey": "app",
      "TagValue": "docs-demo"
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 56291308-8a57-49a1-80a5-d90e66e83400
content-length: 575
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "KeyMetadata": {
    "AWSAccountId": "000000000000",
    "KeyId": "940f42c4-8fc6-4aff-bb7d-1dd8738a77cf",
    "Arn": "arn:aws:kms:us-east-1:000000000000:key/940f42c4-8fc6-4aff-bb7d-1dd8738a77cf",
    "CreationDate": 1797415084.751,
    "Enabled": true,
    "Description": "docs demo key",
    "KeyUsage": "ENCRYPT_DECRYPT",
    "KeyState": "Enabled",
    "Origin": "AWS_KMS",
    "KeyManager": "CUSTOMER",
    "CustomerMasterKeySpec": "SYMMETRIC_DEFAULT",
    "KeySpec": "SYMMETRIC_DEFAULT",
    "EncryptionAlgorithms": [
      "SYMMETRIC_DEFAULT"
    ],
    "MultiRegion": false,
    "CurrentKeyMaterialId": "719d375a6b6b7687c20c1ef1835f1ba0d23b57db7b71f503052e07ba19732f4d"
  }
}
```

### 2. CreateAlias

A friendly name that applications use instead of the key id.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.CreateAlias
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "alias/docs-demo",
  "TargetKeyId": "940f42c4-8fc6-4aff-bb7d-1dd8738a77cf"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c4bd2d63-04de-4895-aefa-cf4036e8d14e
content-length: 2
date: Wed, 16 Dec 2026 09:58:04 GMT

{}
```

### 3. DescribeKey

The key, looked up by its alias.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.DescribeKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "alias/docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 09aae827-673c-471f-a4bc-404b97e32f1f
content-length: 575
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "KeyMetadata": {
    "AWSAccountId": "000000000000",
    "KeyId": "940f42c4-8fc6-4aff-bb7d-1dd8738a77cf",
    "Arn": "arn:aws:kms:us-east-1:000000000000:key/940f42c4-8fc6-4aff-bb7d-1dd8738a77cf",
    "CreationDate": 1797415084.751,
    "Enabled": true,
    "Description": "docs demo key",
    "KeyUsage": "ENCRYPT_DECRYPT",
    "KeyState": "Enabled",
    "Origin": "AWS_KMS",
    "KeyManager": "CUSTOMER",
    "CustomerMasterKeySpec": "SYMMETRIC_DEFAULT",
    "KeySpec": "SYMMETRIC_DEFAULT",
    "EncryptionAlgorithms": [
      "SYMMETRIC_DEFAULT"
    ],
    "MultiRegion": false,
    "CurrentKeyMaterialId": "719d375a6b6b7687c20c1ef1835f1ba0d23b57db7b71f503052e07ba19732f4d"
  }
}
```

### 4. Encrypt

Up to 4 KB of data, encrypted directly with the key. `Plaintext` is base64 (`hello, world`).

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.Encrypt
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "alias/docs-demo",
  "Plaintext": "aGVsbG8sIHdvcmxk",
  "EncryptionContext": {
    "purpose": "docs-demo"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 528b924f-af40-4f65-99f2-c1f40427b2ad
content-length: 253
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "CiphertextBlob": "ASQ5NDBmNDJjNC04ZmM2LTRhZmYtYmI3ZC0xZGQ4NzM4YTc3Y2bnQf1PBkGlOJw0aJgf4rX5US36McEWS3d+qrotYtsKsWcykpZ6HTNG",
  "KeyId": "arn:aws:kms:us-east-1:000000000000:key/940f42c4-8fc6-4aff-bb7d-1dd8738a77cf",
  "EncryptionAlgorithm": "SYMMETRIC_DEFAULT"
}
```

### 5. Decrypt

The ciphertext names its key, so `KeyId` is optional; the encryption context must match.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.Decrypt
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 169
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CiphertextBlob": "ASQ5NDBmNDJjNC04ZmM2LTRhZmYtYmI3ZC0xZGQ4NzM4YTc3Y2bnQf1PBkGlOJw0aJgf4rX5US36McEWS3d+qrotYtsKsWcykpZ6HTNG",
  "EncryptionContext": {
    "purpose": "docs-demo"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3ce8321e-5dd7-4e5f-b8c9-479074be1155
content-length: 265
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "KeyId": "arn:aws:kms:us-east-1:000000000000:key/940f42c4-8fc6-4aff-bb7d-1dd8738a77cf",
  "Plaintext": "aGVsbG8sIHdvcmxk",
  "EncryptionAlgorithm": "SYMMETRIC_DEFAULT",
  "KeyMaterialId": "719d375a6b6b7687c20c1ef1835f1ba0d23b57db7b71f503052e07ba19732f4d",
  "KeyOrigin": "AWS_KMS"
}
```

### 6. GenerateDataKeyWithoutPlaintext

Envelope encryption: a data key encrypted under the KMS key, to store next to the data it will encrypt. Decrypt it later to get the plaintext key; this variant never returns it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.GenerateDataKeyWithoutPlaintext
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "alias/docs-demo",
  "KeySpec": "AES_256"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3bb2c528-c087-4456-8c33-34d8c0a42da1
content-length: 344
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "CiphertextBlob": "ASQ5NDBmNDJjNC04ZmM2LTRhZmYtYmI3ZC0xZGQ4NzM4YTc3Y2b+2uw7j8bfeRDTbUyk+kfla2T2cIXP5tYwALf+11tZC30Z6qN3yEMfJY5CgBMmQoyuncmY166umnrDrGI=",
  "KeyId": "arn:aws:kms:us-east-1:000000000000:key/940f42c4-8fc6-4aff-bb7d-1dd8738a77cf",
  "KeyMaterialId": "719d375a6b6b7687c20c1ef1835f1ba0d23b57db7b71f503052e07ba19732f4d",
  "KeyOrigin": "AWS_KMS"
}
```

### 7. ListAliases

The alias, and the AWS managed aliases.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ListAliases
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "940f42c4-8fc6-4aff-bb7d-1dd8738a77cf"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d9bb2e34-d5ec-4c9f-8b97-fad3c2f53866
content-length: 258
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "Aliases": [
    {
      "AliasName": "alias/docs-demo",
      "AliasArn": "arn:aws:kms:us-east-1:000000000000:alias/docs-demo",
      "TargetKeyId": "940f42c4-8fc6-4aff-bb7d-1dd8738a77cf",
      "CreationDate": 1797415084.758,
      "LastUpdatedDate": 1797415084.758
    }
  ],
  "Truncated": false,
  "AliasCount": 1
}
```

### 8. DeleteAlias

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.DeleteAlias
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "alias/docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2e01a27f-e051-4e0f-946c-afde531181ba
content-length: 2
date: Wed, 16 Dec 2026 09:58:04 GMT

{}
```

### 9. ScheduleKeyDeletion

Keys are never deleted at once: the waiting period is 7 to 30 days.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ScheduleKeyDeletion
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "940f42c4-8fc6-4aff-bb7d-1dd8738a77cf",
  "PendingWindowInDays": 7
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 95758dd7-0da4-4314-a09c-798f1f113dc8
content-length: 170
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "KeyId": "arn:aws:kms:us-east-1:000000000000:key/940f42c4-8fc6-4aff-bb7d-1dd8738a77cf",
  "DeletionDate": 1798019884.801,
  "KeyState": "PendingDeletion",
  "PendingWindowInDays": 7
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 56 operations, 4 accepted the placeholder call, 1 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CancelKeyDeletion

Cancels the deletion of a KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.CancelKeyDeletion
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 083644bb-65db-4dc5-89e7-b95ea233a99d
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ConnectCustomKeyStore

Connects or reconnects a custom key store to its backing key store.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ConnectCustomKeyStore
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 54e9077d-bb28-4b97-b9bd-61b01be286c6
content-length: 44
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "CustomKeyStoreNotFoundException"
}
```

`400` `CustomKeyStoreNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateAlias

Creates a friendly name for a KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.CreateAlias
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "example",
  "TargetKeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3d8d2791-a128-44d7-bbb1-83cba1bb0ae2
content-length: 169
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ValidationException",
  "message": "Alias must start with the prefix \"alias/\". Please see https://docs.aws.amazon.com/kms/latest/developerguide/kms-alias.html"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createalias) for a successful call.

### CreateCustomKeyStore

Creates a custom key store backed by a key store that you own and manage.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.CreateCustomKeyStore
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: dc8b8ef9-b7e8-4213-9872-14537eb07ff0
content-length: 186
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ValidationException",
  "message": "CloudHsmClusterId, KeyStorePassword and TrustAnchorCertificate are required for a custom key store with a CustomKeyStoreType of AWS_CLOUDHSM."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateGrant

Adds a grant to a KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.CreateGrant
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Operations": [
    "Decrypt"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 78e83d66-4139-4c9c-9b79-f86ec7ddf625
content-length: 127
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ValidationException",
  "message": "You must specify either GranteePrincipal or GranteeServicePrincipal, but not both."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateKey

Creates a unique customer managed KMS key in your Amazon Web Services account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.CreateKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 652e3aa1-a7bb-4eb4-830d-05cae879a29d
content-length: 562
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "KeyMetadata": {
    "AWSAccountId": "000000000000",
    "KeyId": "49d37c5d-7ca6-4ba3-a4ba-c665c07cee25",
    "Arn": "arn:aws:kms:us-east-1:000000000000:key/49d37c5d-7ca6-4ba3-a4ba-c665c07cee25",
    "CreationDate": 1797415084.829,
    "Enabled": true,
    "Description": "",
    "KeyUsage": "ENCRYPT_DECRYPT",
    "KeyState": "Enabled",
    "Origin": "AWS_KMS",
    "KeyManager": "CUSTOMER",
    "CustomerMasterKeySpec": "SYMMETRIC_DEFAULT",
    "KeySpec": "SYMMETRIC_DEFAULT",
    "EncryptionAlgorithms": [
      "SYMMETRIC_DEFAULT"
    ],
    "MultiRegion": false,
    "CurrentKeyMaterialId": "3cc786071521fbe266d7061b7ea508d430a20dbc37a77e9d4ad4a0cb1c4edd40"
  }
… (1 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### Decapsulate

Recovers the shared secret that was encapsulated with the public key of an ML-KEM KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.Decapsulate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "SharedSecretCiphertextBlob": "ZXhhbXBsZQ==",
  "EncapsulationAlgorithm": "ML_KEM"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3cb3a923-ce8d-40a1-88be-08e77d318830
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### Decrypt

Decrypts ciphertext that was encrypted by a KMS key using any of the following operations: Encrypt GenerateDataKey GenerateDataKeyPair GenerateDataKeyWithoutPlaintext GenerateDataKeyPairWithoutPlaintext You can use this operation to decrypt ciphertext that was encrypted under a symmetric encryption KMS key or an asymmetric encryption KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.Decrypt
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 95995c7d-0763-471b-afc8-fe00c36b2845
content-length: 92
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ValidationException",
  "message": "CiphertextBlob is required and was not provided"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-decrypt) for a successful call.

### DeleteAlias

Deletes the specified alias.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.DeleteAlias
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 912ce68b-f499-4ff9-a644-fafd34fa1d09
content-length: 105
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Alias arn:aws:kms:us-east-1:000000000000:example is not found."
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#8-deletealias) for a successful call.

### DeleteCustomKeyStore

Deletes a custom key store.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.DeleteCustomKeyStore
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3d2a9336-8521-4953-9c3c-e37668c39fad
content-length: 121
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteCustomKeyStore is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteImportedKeyMaterial

Deletes key material that was previously imported.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.DeleteImportedKeyMaterial
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1e52440b-6a2a-4b33-8acd-93f16b9cbb87
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeriveSharedSecret

Derives a shared secret using a key agreement algorithm.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.DeriveSharedSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "KeyAgreementAlgorithm": "ECDH",
  "PublicKey": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f35342d9-9386-43f4-8aa4-6feebfae7b66
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeCustomKeyStores

Gets information about custom key stores in the account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.DescribeCustomKeyStores
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: f185cfe2-1711-4bc4-b481-bbd923838162
content-length: 40
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "CustomKeyStores": [],
  "Truncated": false
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeKey

Provides detailed information about a KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.DescribeKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7e29708b-f193-4d0f-a629-32447f439ea0
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-describekey) for a successful call.

### DisableKey

Sets the state of a KMS key to disabled.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.DisableKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2814849e-6447-4067-8eef-c82fb4eb1378
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisableKeyRotation

Disables automatic rotation of the key material of the specified symmetric encryption KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.DisableKeyRotation
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8120b103-8ece-4d45-9864-5f6d8bb2309f
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisconnectCustomKeyStore

Disconnects the custom key store from its backing key store.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.DisconnectCustomKeyStore
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c9877dec-c411-462d-bc3e-6a41d61d143f
content-length: 44
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "CustomKeyStoreNotFoundException"
}
```

`400` `CustomKeyStoreNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableKey

Sets the key state of a KMS key to enabled.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.EnableKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a377cd45-9199-4ee2-bcc6-d6f3837c76d2
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableKeyRotation

Enables automatic rotation of the key material of the specified symmetric encryption KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.EnableKeyRotation
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 455a1569-dcae-40f0-8e95-2fb6d555ba14
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### Encapsulate

Generates a shared secret and its encapsulated (ciphertext) form using the public key of an ML-KEM KMS key pair.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.Encapsulate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "EncapsulationAlgorithm": "ML_KEM"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 60f3a06e-5027-4f7f-bd89-a63c61ea3202
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### Encrypt

Encrypts plaintext of up to 4,096 bytes using a KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.Encrypt
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Plaintext": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5ac03b1f-c176-427a-8800-38041f9b2ba3
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-encrypt) for a successful call.

### GenerateDataKey

Returns a unique symmetric data key for use outside of KMS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.GenerateDataKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5f68eca3-8447-40aa-95c7-aca544b46ab5
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GenerateDataKeyPair

Returns a unique asymmetric data key pair for use outside of KMS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.GenerateDataKeyPair
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "KeyPairSpec": "RSA_2048"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 91e6b36d-b816-4636-915b-80a4787a2e6a
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GenerateDataKeyPairWithoutPlaintext

Returns a unique asymmetric data key pair for use outside of KMS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.GenerateDataKeyPairWithoutPlaintext
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "KeyPairSpec": "RSA_2048"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 20c09c89-a491-4703-a993-3054d0e2b28a
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GenerateDataKeyWithoutPlaintext

Returns a unique symmetric data key for use outside of KMS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.GenerateDataKeyWithoutPlaintext
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c3efb8f3-e555-401c-b253-84f8936a0b84
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-generatedatakeywithoutplaintext) for a successful call.

### GenerateMac

Generates a hash-based message authentication code (HMAC) for a message using an HMAC KMS key and a MAC algorithm that the key supports.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.GenerateMac
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Message": "ZXhhbXBsZQ==",
  "KeyId": "example",
  "MacAlgorithm": "HMAC_SHA_224"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8e97401f-caec-4b28-aba1-55fe0e4930f9
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GenerateRandom

Returns a random byte string that is cryptographically secure.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.GenerateRandom
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3a1e968c-8d5e-4c9b-b615-91cdc7ef48c2
content-length: 157
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value null at 'numberOfBytes' failed to satisfy constraint: Member must not be null"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetKeyLastUsage

Returns usage information about the last successful cryptographic operation performed with a specified KMS key, including the operation type, timestamp, and associated CloudTrail event ID.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.GetKeyLastUsage
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ac7b68f5-5690-461d-8dd7-3a8b110cb776
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetKeyPolicy

Gets a key policy attached to the specified KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.GetKeyPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3a4687a9-d110-4f75-98f1-0cb1581177a6
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetKeyRotationStatus

Provides detailed information about the rotation status for a KMS key, including whether automatic rotation of the key material is enabled for the specified KMS key, the rotation period, and the next scheduled rotation date.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.GetKeyRotationStatus
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 38f2f988-d9ca-4304-b2a8-456d4bf69894
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetParametersForImport

Returns the public key and an import token you need to import or reimport key material for a KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.GetParametersForImport
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "WrappingAlgorithm": "RSAES_PKCS1_V1_5",
  "WrappingKeySpec": "RSA_2048"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cf3d3613-7f43-49b2-b894-a6268970e8e2
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetPublicKey

Returns the public key of an asymmetric KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.GetPublicKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5552a205-d310-413e-956f-fb38ba6c615d
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ImportKeyMaterial

Imports or reimports key material into an existing KMS key that was created without key material.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ImportKeyMaterial
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "ImportToken": "ZXhhbXBsZQ==",
  "EncryptedKeyMaterial": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7824b1d0-9e61-4b1e-b48a-0ff8d25887c0
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListAliases

Gets a list of aliases in the caller's Amazon Web Services account and region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ListAliases
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 34d6b7d1-e56e-4fd2-b648-04fb597f1ebf
content-length: 254
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "Aliases": [
    {
      "AliasName": "alias/aws/rds",
      "AliasArn": "arn:aws:kms:us-east-1:000000000000:alias/aws/rds",
      "TargetKeyId": "99603b35-48f3-45f7-9c6d-3ef98f70b9ff",
      "CreationDate": 1797415012.425,
      "LastUpdatedDate": 1797415012.425
    }
  ],
  "Truncated": false,
  "AliasCount": 1
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListGrants

Gets a list of all grants for the specified KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ListGrants
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 27a7f99f-5b9e-4156-a638-110665f0c7b7
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListKeyPolicies

Gets the names of the key policies that are attached to a KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ListKeyPolicies
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a2065347-0203-49a4-bff1-03f96548790c
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListKeyRotations

Returns information about the key materials associated with the specified KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ListKeyRotations
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ef573249-12fd-45a2-9329-be1e4f8e38a4
content-length: 66
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListKeys

Gets a list of all KMS keys in the caller's Amazon Web Services account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ListKeys
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095804Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a7d63414-b084-4150-8037-beb067b09d81
content-length: 436
date: Wed, 16 Dec 2026 09:58:04 GMT

{
  "Keys": [
    {
      "KeyId": "99603b35-48f3-45f7-9c6d-3ef98f70b9ff",
      "KeyArn": "arn:aws:kms:us-east-1:000000000000:key/99603b35-48f3-45f7-9c6d-3ef98f70b9ff"
    },
    {
      "KeyId": "940f42c4-8fc6-4aff-bb7d-1dd8738a77cf",
      "KeyArn": "arn:aws:kms:us-east-1:000000000000:key/940f42c4-8fc6-4aff-bb7d-1dd8738a77cf"
    },
    {
      "KeyId": "49d37c5d-7ca6-4ba3-a4ba-c665c07cee25",
      "KeyArn": "arn:aws:kms:us-east-1:000000000000:key/49d37c5d-7ca6-4ba3-a4ba-c665c07cee25"
    }
  ],
  "Truncated": false
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResourceTags

Returns all tags on the specified KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ListResourceTags
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e3209fa8-83c1-4c54-9ff8-0faa34c3a933
content-length: 66
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListRetirableGrants

Returns information about all grants in the Amazon Web Services account and Region that have the specified retiring principal or retiring service principal.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ListRetirableGrants
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c94ac8e3-a6b8-4eb5-8001-af9fe4e60a22
content-length: 115
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "ValidationException",
  "message": "You must specify either RetiringPrincipal or RetiringServicePrincipal."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutKeyPolicy

Attaches a key policy to the specified KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.PutKeyPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f701e13b-07cc-4727-9f77-ce9ec3838423
content-length: 66
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ReEncrypt

Decrypts ciphertext and then reencrypts it entirely within KMS.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ReEncrypt
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DestinationKeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 20ab2d59-f752-4271-ad92-2e0fd0bab050
content-length: 92
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "ValidationException",
  "message": "CiphertextBlob is required and was not provided"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ReplicateKey

Replicates a multi-Region key into the specified Region.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ReplicateKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "ReplicaRegion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 04a52a81-4772-408e-9ae8-b44207a0ad0c
content-length: 205
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'replicaRegion' failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z]+-){2,3}\\d+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RetireGrant

Deletes a grant.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.RetireGrant
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f849850c-d8c1-4a57-85d6-d3139f2c2215
content-length: 140
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "ValidationException",
  "message": "You must specify either GrantToken, or both GrantId and KeyId, to identify the grant to retire."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RevokeGrant

Deletes the specified grant.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.RevokeGrant
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "GrantId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 41d054cb-1527-4784-83eb-c1dcd4b543df
content-length: 93
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "InvalidGrantIdException",
  "message": "The specified GrantId is not valid: example."
}
```

`400` `InvalidGrantIdException`: the placeholder values failed the operation's input validation.

### RotateKeyOnDemand

Immediately initiates rotation of the key material of the specified symmetric encryption KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.RotateKeyOnDemand
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 696a4b52-3c76-4c7b-8c0f-84bfbb68816d
content-length: 66
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ScheduleKeyDeletion

Schedules the deletion of a KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ScheduleKeyDeletion
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: afe43097-ba98-4244-a077-d1015cb197ad
content-length: 66
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#9-schedulekeydeletion) for a successful call.

### Sign

Creates a digital signature for a message or message digest by using the private key in an asymmetric signing KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.Sign
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Message": "ZXhhbXBsZQ==",
  "SigningAlgorithm": "RSASSA_PSS_SHA_256"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 270c1a0a-ae1b-44ac-8eae-3bed3764500e
content-length: 66
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagResource

Adds or edits tags on a customer managed key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Tags": [
    {
      "TagKey": "example",
      "TagValue": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5b88c77b-ec73-45a1-9c21-d51caff8fd47
content-length: 66
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagResource

Deletes tags from a customer managed key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1bf6a8c7-6fc1-4115-9aef-a0f4f36cfc79
content-length: 66
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateAlias

Associates an existing KMS alias with a different KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.UpdateAlias
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "example",
  "TargetKeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f97658b5-dcdc-459f-af40-285b67ae984d
content-length: 105
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "NotFoundException",
  "message": "Alias arn:aws:kms:us-east-1:000000000000:example is not found."
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateCustomKeyStore

Changes the properties of a custom key store.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.UpdateCustomKeyStore
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d36206fe-fa54-43ae-a1af-f54353b71b13
content-length: 44
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "CustomKeyStoreNotFoundException"
}
```

`400` `CustomKeyStoreNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateKeyDescription

Updates the description of a KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.UpdateKeyDescription
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Description": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b39f4fd8-efc9-46f5-9f14-f5aef21e2585
content-length: 66
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdatePrimaryRegion

Changes the primary key of a multi-Region key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.UpdatePrimaryRegion
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "PrimaryRegion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e60b5766-e5bf-4ee5-8ef8-8f05dd53fd5b
content-length: 205
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'primaryRegion' failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z]+-){2,3}\\d+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### Verify

Verifies a digital signature that was generated by the Sign operation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.Verify
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Message": "ZXhhbXBsZQ==",
  "Signature": "ZXhhbXBsZQ==",
  "SigningAlgorithm": "RSASSA_PSS_SHA_256"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ec2804b5-e23b-4791-8395-37e55a2f7b83
content-length: 66
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### VerifyMac

Verifies the hash-based message authentication code (HMAC) for a specified message, HMAC KMS key, and MAC algorithm.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.VerifyMac
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095805Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Message": "ZXhhbXBsZQ==",
  "KeyId": "example",
  "MacAlgorithm": "HMAC_SHA_224",
  "Mac": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d0409cc0-9bb2-43f6-a9aa-d324177e145e
content-length: 66
date: Wed, 16 Dec 2026 09:58:05 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
