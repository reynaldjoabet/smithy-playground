# AWS Key Management Service

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `KMS`
- **sigv4 signing name:** `kms`
- **Endpoint prefix:** `kms`
- **ARN namespace:** `kms`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `kms`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261203T170206Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: adbf964f-4811-4a8a-941e-89ea5c094ff6
content-length: 574
date: Thu, 03 Dec 2026 17:02:06 GMT

{
  "KeyMetadata": {
    "AWSAccountId": "000000000000",
    "KeyId": "9c8e0592-b95a-4336-8042-1cd9a67497aa",
    "Arn": "arn:aws:kms:us-east-1:000000000000:key/9c8e0592-b95a-4336-8042-1cd9a67497aa",
    "CreationDate": 1796317326.87,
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
    "CurrentKeyMaterialId": "4e6bb51d535f43a137c7c55c3e7e5c57c4833de97bad5911929289a58c85449b"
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
X-Amz-Date: 20261203T170206Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "alias/docs-demo",
  "TargetKeyId": "9c8e0592-b95a-4336-8042-1cd9a67497aa"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a7917f60-f267-4897-ae7b-5b42e42fd06f
content-length: 2
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "alias/docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7dcd5eb5-6055-4bc5-975f-25e4072c0f3d
content-length: 574
date: Thu, 03 Dec 2026 17:02:06 GMT

{
  "KeyMetadata": {
    "AWSAccountId": "000000000000",
    "KeyId": "9c8e0592-b95a-4336-8042-1cd9a67497aa",
    "Arn": "arn:aws:kms:us-east-1:000000000000:key/9c8e0592-b95a-4336-8042-1cd9a67497aa",
    "CreationDate": 1796317326.87,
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
    "CurrentKeyMaterialId": "4e6bb51d535f43a137c7c55c3e7e5c57c4833de97bad5911929289a58c85449b"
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
X-Amz-Date: 20261203T170206Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 31353478-1ae0-4bf6-a2ca-8f0f804308aa
content-length: 253
date: Thu, 03 Dec 2026 17:02:06 GMT

{
  "CiphertextBlob": "ASQ5YzhlMDU5Mi1iOTVhLTQzMzYtODA0Mi0xY2Q5YTY3NDk3YWHQqAtol07JnPa/7U3MqqdCF66J0p764Eq7E4JjrOXTiLM0PpiQhnDM",
  "KeyId": "arn:aws:kms:us-east-1:000000000000:key/9c8e0592-b95a-4336-8042-1cd9a67497aa",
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
X-Amz-Date: 20261203T170206Z
Content-Length: 169
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CiphertextBlob": "ASQ5YzhlMDU5Mi1iOTVhLTQzMzYtODA0Mi0xY2Q5YTY3NDk3YWHQqAtol07JnPa/7U3MqqdCF66J0p764Eq7E4JjrOXTiLM0PpiQhnDM",
  "EncryptionContext": {
    "purpose": "docs-demo"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3964df30-aeef-42d0-b48e-33a6f5c901f9
content-length: 265
date: Thu, 03 Dec 2026 17:02:06 GMT

{
  "KeyId": "arn:aws:kms:us-east-1:000000000000:key/9c8e0592-b95a-4336-8042-1cd9a67497aa",
  "Plaintext": "aGVsbG8sIHdvcmxk",
  "EncryptionAlgorithm": "SYMMETRIC_DEFAULT",
  "KeyMaterialId": "4e6bb51d535f43a137c7c55c3e7e5c57c4833de97bad5911929289a58c85449b",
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
X-Amz-Date: 20261203T170206Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "alias/docs-demo",
  "KeySpec": "AES_256"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 32d5b9fa-6d92-48c7-a354-161bc71982cd
content-length: 322
date: Thu, 03 Dec 2026 17:02:06 GMT

{
  "CiphertextBlob": "ASQ5YzhlMDU5Mi1iOTVhLTQzMzYtODA0Mi0xY2Q5YTY3NDk3YWExQz+PMrg+Ab9s6r9c87QUrRVL5A+PPilCD1TpJV5eC3bSeQd4VKPGdfD8jHPkjP84UhJ25AKMGi233AI=",
  "KeyId": "arn:aws:kms:us-east-1:000000000000:key/9c8e0592-b95a-4336-8042-1cd9a67497aa",
  "KeyMaterialId": "4e6bb51d535f43a137c7c55c3e7e5c57c4833de97bad5911929289a58c85449b"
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
X-Amz-Date: 20261203T170206Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "9c8e0592-b95a-4336-8042-1cd9a67497aa"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 863badc5-3172-4f08-81bc-0531a7604811
content-length: 258
date: Thu, 03 Dec 2026 17:02:06 GMT

{
  "Aliases": [
    {
      "AliasName": "alias/docs-demo",
      "AliasArn": "arn:aws:kms:us-east-1:000000000000:alias/docs-demo",
      "TargetKeyId": "9c8e0592-b95a-4336-8042-1cd9a67497aa",
      "CreationDate": 1796317326.875,
      "LastUpdatedDate": 1796317326.875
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
X-Amz-Date: 20261203T170206Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "alias/docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 78fb2509-9f15-420e-8611-bf1c93d95ab0
content-length: 2
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "9c8e0592-b95a-4336-8042-1cd9a67497aa",
  "PendingWindowInDays": 7
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 420f8c34-952a-4dbc-bb7f-3a82ab2233b5
content-length: 170
date: Thu, 03 Dec 2026 17:02:06 GMT

{
  "KeyId": "arn:aws:kms:us-east-1:000000000000:key/9c8e0592-b95a-4336-8042-1cd9a67497aa",
  "DeletionDate": 1796922126.885,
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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 70f61e81-ac8f-43ad-a0f1-a7038d03dd1e
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a9cdac6c-c939-46bf-b6bb-e47af069340a
content-length: 44
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "example",
  "TargetKeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5e93e920-49d2-47cb-afe9-a4554bffde1b
content-length: 169
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3350c002-24b6-41f4-ac8a-5a2aa8868454
content-length: 186
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: d5a539c1-1991-4b41-8e99-b5aaaf193d40
content-length: 127
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: fbb6cec3-a95f-44e5-9bba-eaaef6566850
content-length: 562
date: Thu, 03 Dec 2026 17:02:06 GMT

{
  "KeyMetadata": {
    "AWSAccountId": "000000000000",
    "KeyId": "6bab2120-d6d3-4230-b0e2-46eb590a65dc",
    "Arn": "arn:aws:kms:us-east-1:000000000000:key/6bab2120-d6d3-4230-b0e2-46eb590a65dc",
    "CreationDate": 1796317326.939,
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
    "CurrentKeyMaterialId": "755f2f4995e67a71155eeea62adc31a357b0a27f98f6ec64f02e214c3e5af893"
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
X-Amz-Date: 20261203T170206Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "SharedSecretCiphertextBlob": "ZXhhbXBsZQ==",
  "EncapsulationAlgorithm": "ML_KEM"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: da8e683f-6b93-479a-ae47-ea632452a042
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 55ec6dad-991a-46d7-9ab5-4d36efc5639a
content-length: 92
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 84205ff9-34a4-4495-af35-757763397f98
content-length: 105
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2e4f6933-6fe0-476f-abea-029cb3636038
content-length: 121
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8b644ca0-181d-49fb-a517-e922eb04a14d
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "KeyAgreementAlgorithm": "ECDH",
  "PublicKey": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5f474dc1-5e36-45c5-b181-f45c091b1f7b
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c5eac3cf-a2d1-45b1-bc18-6b1531e0da50
content-length: 40
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e6db9852-15bb-4be9-a227-42b5472ebe16
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ce31f19e-8b86-417b-a01e-7bd8085e3428
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2fbec6d7-9b6d-4809-b9d8-27fda90d12d3
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d36bc7c4-bc9e-4b06-ab64-159bead348da
content-length: 44
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2a20768c-5573-47e2-a1f2-abf21a2d2860
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a09fa36b-219f-4d9a-9dd7-0d734e591be9
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "EncapsulationAlgorithm": "ML_KEM"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e5d66637-8f67-42b1-85da-40ebe3260f5a
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Plaintext": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4eb6bb7e-30f9-4153-93dc-685b2c25351c
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1149ef1b-8c29-42e6-9f7e-c3a2c4481619
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "KeyPairSpec": "RSA_2048"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b9c093a1-0358-487b-ae83-07a29579a13a
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "KeyPairSpec": "RSA_2048"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 40b65db6-409f-4089-8690-a05a7ea8e920
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b2a5ffbd-e791-4a83-9dcd-f532b7d2aea5
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Message": "ZXhhbXBsZQ==",
  "KeyId": "example",
  "MacAlgorithm": "HMAC_SHA_224"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 35a41358-db76-4258-9da5-ce624d1385fc
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fed4e649-903b-4c4a-8b10-b7c547f593df
content-length: 157
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fae33828-5ee7-4c7e-85f2-b74d6627a126
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 475c8a43-00f6-4f04-b3de-b24cb4e3e751
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8accbf3f-98d6-4936-a786-ca2854769a79
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "WrappingAlgorithm": "RSAES_PKCS1_V1_5",
  "WrappingKeySpec": "RSA_2048"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a55d2356-dc05-45e9-a029-586674e97ffd
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: bd3a0777-6d43-4bc4-b0cb-361ba5379b1d
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "ImportToken": "ZXhhbXBsZQ==",
  "EncryptedKeyMaterial": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ff870ab9-dd71-4818-9859-5226f37a8454
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 39a3405f-0022-4ceb-8fc4-7cd8a66d9741
content-length: 47
date: Thu, 03 Dec 2026 17:02:06 GMT

{
  "Aliases": [],
  "Truncated": false,
  "AliasCount": 0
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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d641a63c-231e-42fe-b9d2-3d33b76b2926
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1eeee2d1-b314-4a8b-a2aa-e2854af4ee4c
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7bbaad8e-8b03-4c2f-941c-24f4fa58c8d8
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: dfc5a2c0-997e-4c2e-bb6b-24cc08e2c46b
content-length: 300
date: Thu, 03 Dec 2026 17:02:06 GMT

{
  "Keys": [
    {
      "KeyId": "9c8e0592-b95a-4336-8042-1cd9a67497aa",
      "KeyArn": "arn:aws:kms:us-east-1:000000000000:key/9c8e0592-b95a-4336-8042-1cd9a67497aa"
    },
    {
      "KeyId": "6bab2120-d6d3-4230-b0e2-46eb590a65dc",
      "KeyArn": "arn:aws:kms:us-east-1:000000000000:key/6bab2120-d6d3-4230-b0e2-46eb590a65dc"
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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f36cce76-b005-45fe-b6b4-cd85db7f6ed8
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 195b7a6c-2929-4d49-a337-d387f3f7e003
content-length: 115
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: eab6fdfb-7e21-484d-9e14-ae1cda492d93
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DestinationKeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 01291f43-f37a-4697-a65e-4d375b1fbf8e
content-length: 92
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "ReplicaRegion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d7f3e29e-6cdc-430d-9438-40947767def6
content-length: 207
date: Thu, 03 Dec 2026 17:02:06 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'replicaRegion' failed to satisfy constraint: Member must satisfy regular expression pattern: ^([a-z]+-){2,3}\\d+$"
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
X-Amz-Date: 20261203T170206Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4f2bf84c-1388-40f7-b1a5-d06e4f277289
content-length: 140
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "GrantId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 56a61712-4981-4222-96f6-7d8f9804ff3a
content-length: 93
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 73a1351e-0580-4204-8df4-fa84236b51b2
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f79c7cd6-e8ce-4214-a785-8e2b0063bd58
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Message": "ZXhhbXBsZQ==",
  "SigningAlgorithm": "RSASSA_PSS_SHA_256"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fc078683-000e-488a-bf14-8b2a6a4d7773
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: ffd57a15-0a77-4290-a8a3-e782c3fed013
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: cfeb1ca5-0d57-4faf-b3ee-f6e7423fd8f1
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "example",
  "TargetKeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5f32039c-585f-4bb9-85c7-4d6aef1678d3
content-length: 105
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b688e3c1-9316-47b8-814c-0d3baa4f7614
content-length: 44
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Description": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 78b309c1-16b1-4c6b-bc27-8dfb469a17a4
content-length: 66
date: Thu, 03 Dec 2026 17:02:06 GMT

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
X-Amz-Date: 20261203T170206Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "PrimaryRegion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c1f5d5ca-df5b-42e4-b30b-7454446943f3
content-length: 207
date: Thu, 03 Dec 2026 17:02:06 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'primaryRegion' failed to satisfy constraint: Member must satisfy regular expression pattern: ^([a-z]+-){2,3}\\d+$"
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
X-Amz-Date: 20261203T170207Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 499c3dd7-11b1-421a-8854-d85615ca2cef
content-length: 66
date: Thu, 03 Dec 2026 17:02:07 GMT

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
X-Amz-Date: 20261203T170207Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: b84ecda5-afd7-4680-a341-0ce82465d053
content-length: 66
date: Thu, 03 Dec 2026 17:02:07 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
