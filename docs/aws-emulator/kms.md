# AWS Key Management Service

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `KMS`
- **sigv4 signing name:** `kms`
- **Endpoint prefix:** `kms`
- **ARN namespace:** `kms`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `kms`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261231T201445Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 1ab76d1b-0978-4c8f-a128-9b0f6e0c77ca
content-length: 575
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "KeyMetadata": {
    "AWSAccountId": "000000000000",
    "KeyId": "7300d825-1fa8-48cb-98ed-45d3872c3533",
    "Arn": "arn:aws:kms:us-east-1:000000000000:key/7300d825-1fa8-48cb-98ed-45d3872c3533",
    "CreationDate": 1798748085.719,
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
    "CurrentKeyMaterialId": "332e303ea18a581106128395fb920cfdd56333fe6b1a40e68ccd5491b1debb5b"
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
X-Amz-Date: 20261231T201445Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "alias/docs-demo",
  "TargetKeyId": "7300d825-1fa8-48cb-98ed-45d3872c3533"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: d75317a5-1c76-43f7-9fa6-d766760c4386
content-length: 2
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "alias/docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 44f43681-74f8-4683-98b7-4191d1d9ae56
content-length: 575
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "KeyMetadata": {
    "AWSAccountId": "000000000000",
    "KeyId": "7300d825-1fa8-48cb-98ed-45d3872c3533",
    "Arn": "arn:aws:kms:us-east-1:000000000000:key/7300d825-1fa8-48cb-98ed-45d3872c3533",
    "CreationDate": 1798748085.719,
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
    "CurrentKeyMaterialId": "332e303ea18a581106128395fb920cfdd56333fe6b1a40e68ccd5491b1debb5b"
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
X-Amz-Date: 20261231T201445Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 2b210d50-df97-47f8-9341-5eff8ba7b0e4
content-length: 353
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "CiphertextBlob": "AQICAHih2zOgrTf6flcSPiXQRIvztfziCharoD3QUtB4iNxwEl+jZbUXTI4uStF79j2byGraoDW4+cXjuFVCHR/4dRwmmf/61hWetv0d2g1khgsa6jR5s2Crw2LBSTdGsRDoyePAzI83L+0OPD7Gi0ZW8MlLGH9R6EaAJ1om3vr1ndsIeLy/yt3R3tps2P2shfnCVcUCUKeW",
  "KeyId": "arn:aws:kms:us-east-1:000000000000:key/7300d825-1fa8-48cb-98ed-45d3872c3533",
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
X-Amz-Date: 20261231T201445Z
Content-Length: 269
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CiphertextBlob": "AQICAHih2zOgrTf6flcSPiXQRIvztfziCharoD3QUtB4iNxwEl+jZbUXTI4uStF79j2byGraoDW4+cXjuFVCHR/4dRwmmf/61hWetv0d2g1khgsa6jR5s2Crw2LBSTdGsRDoyePAzI83L+0OPD7Gi0ZW8MlLGH9R6EaAJ1om3vr1ndsIeLy/yt3R3tps2P2shfnCVcUCUKeW",
  "EncryptionContext": {
    "purpose": "docs-demo"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4a5d6e88-db5e-4459-8523-9332c54c2f48
content-length: 265
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "KeyId": "arn:aws:kms:us-east-1:000000000000:key/7300d825-1fa8-48cb-98ed-45d3872c3533",
  "Plaintext": "aGVsbG8sIHdvcmxk",
  "EncryptionAlgorithm": "SYMMETRIC_DEFAULT",
  "KeyMaterialId": "332e303ea18a581106128395fb920cfdd56333fe6b1a40e68ccd5491b1debb5b",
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
X-Amz-Date: 20261231T201445Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "alias/docs-demo",
  "KeySpec": "AES_256"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3784898b-a84a-4619-96a1-2625546e7f6d
content-length: 444
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "CiphertextBlob": "AQICAHih2zOgrTf6flcSPiXQRIvztfziCharoD3QUtB4iNxwEl+jZbUXTI4uStF79j2byGraoDW4+cXjuFVCHR/4dRwmcE//CqvLTLuPcLEOs+mS8+BuJmKCrmJH3rSv+tKu18Q9of1WYfk6/LViUt9fKA5spW9NINPEQWKdA3qr7Ez9V0/E84PmBif0Jzip2oSxUnvmxxnw3KWtbq0jAYzae5Hwyvv9KHF67IM=",
  "KeyId": "arn:aws:kms:us-east-1:000000000000:key/7300d825-1fa8-48cb-98ed-45d3872c3533",
  "KeyMaterialId": "332e303ea18a581106128395fb920cfdd56333fe6b1a40e68ccd5491b1debb5b",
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
X-Amz-Date: 20261231T201445Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "7300d825-1fa8-48cb-98ed-45d3872c3533"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a13cd330-3c3b-46db-b8cc-52ce365ec26c
content-length: 258
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "Aliases": [
    {
      "AliasName": "alias/docs-demo",
      "AliasArn": "arn:aws:kms:us-east-1:000000000000:alias/docs-demo",
      "TargetKeyId": "7300d825-1fa8-48cb-98ed-45d3872c3533",
      "CreationDate": 1798748085.767,
      "LastUpdatedDate": 1798748085.767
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
X-Amz-Date: 20261231T201445Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "alias/docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 53238bc8-1760-46b7-b379-a1a937d503e4
content-length: 2
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "7300d825-1fa8-48cb-98ed-45d3872c3533",
  "PendingWindowInDays": 7
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a2860f14-5804-4782-8669-e83216c2860c
content-length: 170
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "KeyId": "arn:aws:kms:us-east-1:000000000000:key/7300d825-1fa8-48cb-98ed-45d3872c3533",
  "DeletionDate": 1799352885.786,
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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7ad98c37-f9aa-499d-ad85-d577aba66357
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 61315d76-51a7-4405-aefc-73e78920ee14
content-length: 44
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "example",
  "TargetKeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a8b170d7-f166-45c6-9c24-fa2d63f0f18a
content-length: 169
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c0ce0d29-fd4c-4bf2-8b61-6e96a7568fef
content-length: 186
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 2222459c-caa8-4cc1-a988-5df664e173ee
content-length: 127
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c10d36c0-13d1-4c09-b248-7717b3d6eb3e
content-length: 562
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "KeyMetadata": {
    "AWSAccountId": "000000000000",
    "KeyId": "e195954c-7428-4d48-a1cc-3124d0ffa11b",
    "Arn": "arn:aws:kms:us-east-1:000000000000:key/e195954c-7428-4d48-a1cc-3124d0ffa11b",
    "CreationDate": 1798748085.802,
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
    "CurrentKeyMaterialId": "8dd4f7a7151fd239b27f3e9ba99e2c011f981311b4512d3041ebcc7f515642cc"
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
X-Amz-Date: 20261231T201445Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "SharedSecretCiphertextBlob": "ZXhhbXBsZQ==",
  "EncapsulationAlgorithm": "ML_KEM"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ec9efc15-64ef-48ed-bde3-f99211ed16be
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 001951bd-fd65-498f-9221-cbc9638f12b4
content-length: 158
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value null at 'ciphertextBlob' failed to satisfy constraint: Member must not be null"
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
X-Amz-Date: 20261231T201445Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a393c1c4-ac88-4d0f-8f10-8587c2f9940c
content-length: 105
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
x-amzn-requestid: c6eba52a-ba0f-409a-973a-65f8a60932f6
content-length: 121
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6afb4542-e436-4528-8ac2-8e7dca0ef7f3
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "KeyAgreementAlgorithm": "ECDH",
  "PublicKey": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 00dda05b-e089-4c9f-af82-8b359bf15668
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 45912773-ec8b-4203-aabd-97001270ac59
content-length: 40
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1c1172b4-62a9-480e-b5f8-809fe59d80a7
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3c139e5e-c24e-4ab1-a89b-1a7dd2bea462
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 719055c8-3cf5-4aec-ab99-2f6106cc5003
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3d4c3c64-0638-43c7-ab4e-10c73ed61b5f
content-length: 44
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2040b823-48c6-46e8-9cba-9986ba65f413
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7e90f2eb-2a89-4a08-b2eb-d3d0b9e2dc1c
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "EncapsulationAlgorithm": "ML_KEM"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ba588abe-d529-415c-8829-a3880333dfc8
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Plaintext": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4027caca-439d-48f6-ae75-0223dfb61130
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 69d47d5b-c90c-4c7f-9fe9-a5905eb2756a
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "KeyPairSpec": "RSA_2048"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4c3feb6c-1c1c-4674-9189-9fa400d72bcc
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "KeyPairSpec": "RSA_2048"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8fbec4a0-d9ae-44e7-9e37-4b8ed2097001
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2334ad0b-2723-4318-b577-fc9909c96c40
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Message": "ZXhhbXBsZQ==",
  "KeyId": "example",
  "MacAlgorithm": "HMAC_SHA_224"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8cbd168a-f8a5-4ed3-9f68-3bc108b3eef7
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 827a13e6-2745-4796-801c-03bc6228c7f3
content-length: 157
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: dc9f1ea0-bba5-48b8-b763-e0377af8078b
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5611518a-a171-4fdf-a66c-71c67e36f4fd
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: cb481d5c-694d-48e9-8ed7-45ba5279fdd6
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "WrappingAlgorithm": "RSAES_PKCS1_V1_5",
  "WrappingKeySpec": "RSA_2048"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3bd8f55a-5c2a-41d9-90fc-f474cd0f1d9f
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a42f209c-70c9-47da-b6e5-88ebb101e839
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "ImportToken": "ZXhhbXBsZQ==",
  "EncryptedKeyMaterial": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3fe6aef1-b2c3-4883-aa43-d8e54ac5f461
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: b7c80029-1868-48d3-824f-59331ed1c7af
content-length: 1976
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "Aliases": [
    {
      "AliasName": "alias/aws/dynamodb",
      "AliasArn": "arn:aws:kms:us-east-1:000000000000:alias/aws/dynamodb",
      "TargetKeyId": "0ea815d1-a5fe-40ea-a22c-97a7fa72fbe9",
      "CreationDate": 1798748085.78,
      "LastUpdatedDate": 1798748085.78
    },
    {
      "AliasName": "alias/aws/ebs",
      "AliasArn": "arn:aws:kms:us-east-1:000000000000:alias/aws/ebs",
      "TargetKeyId": "cadcc1ba-ec1a-4043-8b95-28531c45a389",
      "CreationDate": 1798748085.78,
      "LastUpdatedDate": 1798748085.78
    },
    {
      "AliasName": "alias/aws/elasticfilesystem",
      "AliasArn": "arn:aws:kms:us-east-1:000000000000:alias/aws/elasticfilesystem",
      "TargetKeyId": "5d58c39e-c3d4-4849-abae-31ba156a54d8",
… (49 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListGrants

Gets a list of all grants for the specified KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ListGrants
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ad2884e4-008e-4b68-8148-fa667b7da96e
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3458e80d-b0f6-47f4-86d8-4b6ca01a9c32
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e498c894-e3c0-46c5-a715-072b706826d3
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4a5e892a-6bb6-4e69-b020-ac243e7c29ad
content-length: 1524
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "Keys": [
    {
      "KeyId": "7c743e9d-eef0-4c1f-b182-294aaf1ec3e8",
      "KeyArn": "arn:aws:kms:us-east-1:000000000000:key/7c743e9d-eef0-4c1f-b182-294aaf1ec3e8"
    },
    {
      "KeyId": "7300d825-1fa8-48cb-98ed-45d3872c3533",
      "KeyArn": "arn:aws:kms:us-east-1:000000000000:key/7300d825-1fa8-48cb-98ed-45d3872c3533"
    },
    {
      "KeyId": "0ea815d1-a5fe-40ea-a22c-97a7fa72fbe9",
      "KeyArn": "arn:aws:kms:us-east-1:000000000000:key/0ea815d1-a5fe-40ea-a22c-97a7fa72fbe9"
    },
    {
      "KeyId": "cadcc1ba-ec1a-4043-8b95-28531c45a389",
      "KeyArn": "arn:aws:kms:us-east-1:000000000000:key/cadcc1ba-ec1a-4043-8b95-28531c45a389"
    },
    {
      "KeyId": "5d58c39e-c3d4-4849-abae-31ba156a54d8",
… (29 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResourceTags

Returns all tags on the specified KMS key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: TrentService.ListResourceTags
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8a76dba3-a977-43f9-93da-0c036d177b01
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6e448948-29fb-44a2-a747-b80b77db9087
content-length: 115
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 286f7287-0aa6-4188-93c0-fbc7899f477e
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DestinationKeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6200c9bc-4876-4ea3-979c-e6357fbdebcb
content-length: 158
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value null at 'ciphertextBlob' failed to satisfy constraint: Member must not be null"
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
X-Amz-Date: 20261231T201445Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "ReplicaRegion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b3e49429-d12d-413e-b824-662a88a00f3b
content-length: 207
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f5276464-79ec-4b5d-8008-7335edf230db
content-length: 140
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "GrantId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ab9893c4-e8fa-488b-acb1-60010e6c4284
content-length: 93
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 11a72af1-31de-499f-84a2-56268e310c47
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3dfcbeda-6faf-4d3a-9b84-18a941aacec8
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Message": "ZXhhbXBsZQ==",
  "SigningAlgorithm": "RSASSA_PSS_SHA_256"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 858a32f9-c32a-4338-a96d-182eaadf6068
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 25226b03-2863-4928-a027-9568f1303395
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 1cb39dba-0900-4be0-896e-95cd27589973
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AliasName": "example",
  "TargetKeyId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6e5039e6-d7ea-498f-a8c6-ce708ecfadec
content-length: 105
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CustomKeyStoreId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a2364993-cebf-4f2f-b111-cd97eba287dd
content-length: 44
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "Description": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 03ae1c32-5737-46ed-8edb-35a159d5ac9b
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "KeyId": "example",
  "PrimaryRegion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2d87ccf7-77ab-4efd-9ef0-f800bbc54185
content-length: 207
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 0adfd055-a708-4c68-aee0-30ecd6230d43
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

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
X-Amz-Date: 20261231T201445Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/kms/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 21b8ed2b-330f-441a-aab0-e61588f31fce
content-length: 66
date: Thu, 31 Dec 2026 20:14:45 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid keyId 'example'"
}
```

`400` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
