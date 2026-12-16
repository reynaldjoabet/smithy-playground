# AWS Certificate Manager

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `ACM`
- **sigv4 signing name:** `acm`
- **Endpoint prefix:** `acm`
- **ARN namespace:** `acm`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `acm`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListCertificates`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:acm" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: CertificateManager.ListCertificates' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Request a certificate validated through DNS, read the DNS record that proves you own the domain, tag it, list it, then delete it. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. RequestCertificate

Public certificates for CloudFront must be requested in `us-east-1`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RequestCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DomainName": "api.docs-demo.example.com",
  "ValidationMethod": "DNS",
  "SubjectAlternativeNames": [
    "www.docs-demo.example.com"
  ],
  "IdempotencyToken": "docsdemo1"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 104
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/7f146b87-5eb6-4b82-9b18-8c7121803605"
}
```

### 2. DescribeCertificate

`ResourceRecord` is the CNAME to create in the domain's zone.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DescribeCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/7f146b87-5eb6-4b82-9b18-8c7121803605"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 1356
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "Certificate": {
    "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/7f146b87-5eb6-4b82-9b18-8c7121803605",
    "DomainName": "api.docs-demo.example.com",
    "SubjectAlternativeNames": [
      "api.docs-demo.example.com",
      "www.docs-demo.example.com"
    ],
    "DomainValidationOptions": [
      {
        "DomainName": "api.docs-demo.example.com",
        "ValidationDomain": "api.docs-demo.example.com",
        "ValidationStatus": "PENDING_VALIDATION",
        "ResourceRecord": {
          "Name": "_8891a91d4002294d61632c858568978f.api.docs-demo.example.com.",
          "Type": "CNAME",
          "Value": "_b09f2a018b3309fff2dd6aba8e43b162.fc132b282e.acm-validations.aws."
        },
        "ValidationMethod": "DNS"
      },
      {
        "DomainName": "www.docs-demo.example.com",
        "ValidationDomain": "www.docs-demo.example.com",
        "ValidationStatus": "PENDING_VALIDATION",
        "ResourceRecord": {
          "Name": "_7a559d3aafa4171d2daafd27615bcd5c.www.docs-demo.example.com.",
          "Type": "CNAME",
          "Value": "_3af70e82d593830e115acc9d46cbb332.8954505697.acm-validations.aws."
        },
        "ValidationMethod": "DNS"
      }
    ],
    "Subject": "CN=api.docs-demo.example.com",
    "Issuer": "Amazon",
    "CreatedAt": 1797414984.445,
    "Status": "PENDING_VALIDATION",
    "KeyAlgorithm": "RSA-2048",
    "SignatureAlgorithm": "SHA256WITHRSA",
    "InUseBy": [],
    "Type": "AMAZON_ISSUED",
    "KeyUsages": [],
    "ExtendedKeyUsages": [],
    "RenewalEligibility": "INELIGIBLE",
    "Options": {
      "CertificateTransparencyLoggingPreference": "ENABLED",
      "Export": "DISABLED"
    },
    "CertificateKeyPairOrigin": "AWS_MANAGED"
  }
}
```

### 3. AddTagsToCertificate

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.AddTagsToCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/7f146b87-5eb6-4b82-9b18-8c7121803605",
  "Tags": [
    {
      "Key": "app",
      "Value": "docs-demo"
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 2
date: Wed, 16 Dec 2026 09:56:24 GMT

{}
```

### 4. ListCertificates

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListCertificates
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 549
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "CertificateSummaryList": [
    {
      "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/7f146b87-5eb6-4b82-9b18-8c7121803605",
      "DomainName": "api.docs-demo.example.com",
      "SubjectAlternativeNameSummaries": [
        "api.docs-demo.example.com",
        "www.docs-demo.example.com"
      ],
      "HasAdditionalSubjectAlternativeNames": false,
      "Status": "PENDING_VALIDATION",
      "Type": "AMAZON_ISSUED",
      "KeyAlgorithm": "RSA-2048",
      "ExportOption": "DISABLED",
      "InUse": false,
      "Exported": false,
      "RenewalEligibility": "INELIGIBLE",
      "CreatedAt": 1797414984.445,
      "CertificateKeyPairOrigin": "AWS_MANAGED"
    }
  ]
}
```

### 5. DeleteCertificate

Refused while a load balancer or distribution still uses it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DeleteCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/7f146b87-5eb6-4b82-9b18-8c7121803605"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 2
date: Wed, 16 Dec 2026 09:56:24 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 55 operations, 7 accepted the placeholder call, 11 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AddTagsToCertificate

Adds one or more tags to an ACM certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.AddTagsToCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "Tags": [
    {
      "Key": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 114
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "InvalidArnException",
  "message": "arn:aws:acm:us-east-1:000000000000:example/example is not a valid ARN"
}
```

`400` `InvalidArnException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-addtagstocertificate) for a successful call.

### CreateAcmeDomainValidation

Creates a domain validation for an ACME endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.CreateAcmeDomainValidation
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "DomainName": "example",
  "PrevalidationOptions": {
    "DnsPrevalidation": {}
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 299
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeEndpointArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateAcmeEndpoint

Creates an ACME endpoint, which is a managed ACME server with a unique endpoint URL.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.CreateAcmeEndpoint
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AuthorizationBehavior": "PRE_APPROVED",
  "CertificateAuthority": {
    "PublicCertificateAuthority": {}
  }
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 107
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:acme-endpoint/0b9bf48c-6f05-42c4-88b8-190648ad8ebe"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateAcmeExternalAccountBinding

Creates an external account binding (EAB) for an ACME endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.CreateAcmeExternalAccountBinding
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "RoleArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 489
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeEndpointArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+; Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'roleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:iam::[0-9]{12}:role/.+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteAcmeDomainValidation

Deletes a domain validation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DeleteAcmeDomainValidation
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeDomainValidationArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 344
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeDomainValidationArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+/acme-domain-validation/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteAcmeEndpoint

Deletes an ACME endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DeleteAcmeEndpoint
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 299
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeEndpointArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteAcmeExternalAccountBinding

Deletes an external account binding.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DeleteAcmeExternalAccountBinding
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeExternalAccountBindingArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 357
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeExternalAccountBindingArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+/acme-external-account-binding/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteCertificate

Deletes a certificate and its associated private key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DeleteCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 114
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "InvalidArnException",
  "message": "arn:aws:acm:us-east-1:000000000000:example/example is not a valid ARN"
}
```

`400` `InvalidArnException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-deletecertificate) for a successful call.

### DeleteMemberCertificate

Deletes an AWS Certificate Manager (ACM) certificate in a member account of the caller's organization.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DeleteMemberCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 124
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteMemberCertificate is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteMemberCertificateAuthority

Deletes a private certificate authority (CA) in a member account of the caller's organization.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DeleteMemberCertificateAuthority
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateAuthorityArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 275
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value of the input at 'certificateAuthorityArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[\\w+=/,.@-]+:acm-pca:[\\w+=/,.@-]*:[0-9]+:[\\w+=,.@-]+(/[\\w+=,.@-]+)*"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeAcmeAccount

Returns detailed metadata about the specified ACME account, including its status, public key thumbprint, and associated external account binding.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DescribeAcmeAccount
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "AccountUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 299
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeEndpointArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeAcmeDomainValidation

Returns detailed metadata about the specified domain validation, including its status, domain scope, and DNS resource records required for validation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DescribeAcmeDomainValidation
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeDomainValidationArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 344
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeDomainValidationArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+/acme-domain-validation/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeAcmeEndpoint

Returns detailed metadata about the specified ACME endpoint, including its status, URL, authorization behavior, and certificate authority configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DescribeAcmeEndpoint
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 299
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeEndpointArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeAcmeExternalAccountBinding

Returns detailed metadata about the specified external account binding, including the associated IAM role, expiration time, and usage history.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DescribeAcmeExternalAccountBinding
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeExternalAccountBindingArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 357
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeExternalAccountBindingArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+/acme-external-account-binding/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeCertificate

Returns detailed metadata about the specified ACM certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.DescribeCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 114
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "InvalidArnException",
  "message": "arn:aws:acm:us-east-1:000000000000:example/example is not a valid ARN"
}
```

`400` `InvalidArnException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-describecertificate) for a successful call.

### ExportCertificate

Exports a private certificate issued by a private certificate authority (CA) or a public certificate for use anywhere.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ExportCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "Passphrase": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 114
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "InvalidArnException",
  "message": "arn:aws:acm:us-east-1:000000000000:example/example is not a valid ARN"
}
```

`400` `InvalidArnException`: the placeholder values failed the operation's input validation.

### GetAccountConfiguration

Returns the account configuration options associated with an Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.GetAccountConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 40
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "ExpiryEvents": {
    "DaysBeforeExpiry": 45
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetAcmeExternalAccountBindingCredentials

Retrieves the key ID and MAC key credentials for an external account binding.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.GetAcmeExternalAccountBindingCredentials
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeExternalAccountBindingArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 357
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeExternalAccountBindingArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+/acme-external-account-binding/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetCertificate

Retrieves a certificate and its certificate chain.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.GetCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 114
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "InvalidArnException",
  "message": "arn:aws:acm:us-east-1:000000000000:example/example is not a valid ARN"
}
```

`400` `InvalidArnException`: the placeholder values failed the operation's input validation.

### GetInventoryConfiguration

Returns the organization's configuration for Certificate inventory for organizations.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.GetInventoryConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 126
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetInventoryConfiguration is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetInventoryInsights

Returns certificate counts from Certificate inventory for organizations, broken down by the requested aggregates.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.GetInventoryInsights
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RequestedAggregates": [
    {
      "ExpiryWindow": {}
    }
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 121
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetInventoryInsights is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ImportCertificate

Imports a certificate into Certificate Manager (ACM) to use with services that are integrated with ACM.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ImportCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Certificate": "ZXhhbXBsZQ==",
  "PrivateKey": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 154
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "The certificate field contains more than one certificate. You can specify only one certificate in this field."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListAcmeAccounts

Retrieves a list of ACME accounts registered with the specified ACME endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListAcmeAccounts
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 299
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeEndpointArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListAcmeDomainValidations

Retrieves a list of domain validations for the specified ACME endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListAcmeDomainValidations
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 299
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeEndpointArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListAcmeEndpoints

Retrieves a list of ACME endpoints in your account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListAcmeEndpoints
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 403
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "AcmeEndpoints": [
    {
      "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:acme-endpoint/0b9bf48c-6f05-42c4-88b8-190648ad8ebe",
      "EndpointUrl": "https://127.0.0.1:42855/0b9bf48c-6f05-42c4-88b8-190648ad8ebe/directory",
      "Status": "ACTIVE",
      "AuthorizationBehavior": "PRE_APPROVED",
      "Contact": "REQUIRED",
      "CertificateAuthority": {
        "PublicCertificateAuthority": {}
      },
      "CreatedAt": 1797414984.511,
      "UpdatedAt": 1797414984.511
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListAcmeExternalAccountBindings

Retrieves a list of external account bindings for the specified ACME endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListAcmeExternalAccountBindings
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 299
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeEndpointArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListCertificateDomainValidations

Returns per-domain validation summaries for an ACM certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListCertificateDomainValidations
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 260
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value of the input at 'certificateArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[\\w+=/,.@-]+:acm:[\\w+=/,.@-]*:[0-9]+:certificate/[\\w+=,.@-]+.*"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListCertificates

Retrieves a list of certificate ARNs and domain names.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListCertificates
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 29
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "CertificateSummaryList": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListInventoryFindings

Lists the open findings for one certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListInventoryFindings
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateIdentifier": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 122
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListInventoryFindings is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListInventoryRelatedResources

Lists the resources that one certificate maps to: AWS Certificate Manager certificates, AWS Private Certificate Authority (AWS Private CA) certificates, and AWS Private CA certificate authorities.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListInventoryRelatedResources
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateIdentifier": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 130
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListInventoryRelatedResources is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListInventoryUsages

Lists the places where one certificate was observed in use, such as load balancers and Amazon CloudFront distributions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListInventoryUsages
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateIdentifier": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListInventoryUsages is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListTagsForCertificate

Lists the tags that have been applied to the ACM certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListTagsForCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 114
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "InvalidArnException",
  "message": "arn:aws:acm:us-east-1:000000000000:example/example is not a valid ARN"
}
```

`400` `InvalidArnException`: the placeholder values failed the operation's input validation.

### ListTagsForResource

Lists the tags associated with an ACM resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 125
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Could not find example arn:aws:acm:us-east-1:000000000000:example/example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutAccountConfiguration

Adds or modifies account-level configurations in ACM.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.PutAccountConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdempotencyToken": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 2
date: Wed, 16 Dec 2026 09:56:24 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutInventoryConfiguration

Sets the organization's configuration for Certificate inventory for organizations, and returns it.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.PutInventoryConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RegionalScope": {
    "Mode": "ALL_REGIONS"
  },
  "AccountScope": {
    "Mode": "ALL_ACCOUNTS"
  },
  "Status": "ENABLED"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 126
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "NotImplemented",
  "message": "operation PutInventoryConfiguration is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### RemoveTagsFromCertificate

Remove one or more tags from an ACM certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RemoveTagsFromCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "Tags": [
    {
      "Key": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 114
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "InvalidArnException",
  "message": "arn:aws:acm:us-east-1:000000000000:example/example is not a valid ARN"
}
```

`400` `InvalidArnException`: the placeholder values failed the operation's input validation.

### RenewCertificate

Renews an eligible ACM certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RenewCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 114
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "InvalidArnException",
  "message": "arn:aws:acm:us-east-1:000000000000:example/example is not a valid ARN"
}
```

`400` `InvalidArnException`: the placeholder values failed the operation's input validation.

### RenewMemberCertificate

Renews an AWS Certificate Manager (ACM) certificate in a member account of the caller's organization.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RenewMemberCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 123
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "NotImplemented",
  "message": "operation RenewMemberCertificate is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### RequestCertificate

Requests an ACM certificate for use with other Amazon Web Services services.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RequestCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DomainName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 104
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/a54549b5-f0d7-4616-ac98-34aa37c7ca11"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ResendValidationEmail

Resends the email that requests domain ownership validation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ResendValidationEmail
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "Domain": "example",
  "ValidationDomain": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 114
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "InvalidArnException",
  "message": "arn:aws:acm:us-east-1:000000000000:example/example is not a valid ARN"
}
```

`400` `InvalidArnException`: the placeholder values failed the operation's input validation.

### RestoreMemberCertificateAuthority

Restores a deleted private certificate authority (CA) in a member account of the caller's organization.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RestoreMemberCertificateAuthority
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateAuthorityArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 275
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value of the input at 'certificateAuthorityArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[\\w+=/,.@-]+:acm-pca:[\\w+=/,.@-]*:[0-9]+:[\\w+=,.@-]+(/[\\w+=,.@-]+)*"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RevokeAcmeAccount

Revokes an ACME account, preventing it from requesting or revoking certificates.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RevokeAcmeAccount
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "AccountUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 299
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeEndpointArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RevokeAcmeExternalAccountBinding

Revokes an external account binding, preventing new ACME accounts from being registered using this binding.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RevokeAcmeExternalAccountBinding
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeExternalAccountBindingArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 357
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeExternalAccountBindingArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+/acme-external-account-binding/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RevokeCertificate

Revokes a public ACM certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RevokeCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "RevocationReason": "UNSPECIFIED"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 114
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "InvalidArnException",
  "message": "arn:aws:acm:us-east-1:000000000000:example/example is not a valid ARN"
}
```

`400` `InvalidArnException`: the placeholder values failed the operation's input validation.

### RevokeMemberCertificate

Revokes an AWS Certificate Manager (ACM) certificate in a member account of the caller's organization, and returns the ARN of the revoked certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RevokeMemberCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "RevocationReason": "UNSPECIFIED"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 124
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "NotImplemented",
  "message": "operation RevokeMemberCertificate is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### RevokeMemberIssuedCertificate

Revokes a certificate that a private certificate authority (CA) in a member account of the caller's organization issued.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RevokeMemberIssuedCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateAuthorityArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "CertificateSerial": "example",
  "RevocationReason": "UNSPECIFIED"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 275
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value of the input at 'certificateAuthorityArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[\\w+=/,.@-]+:acm-pca:[\\w+=/,.@-]*:[0-9]+:[\\w+=,.@-]+(/[\\w+=,.@-]+)*"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### SearchCertificates

Retrieves a list of certificates matching search criteria.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.SearchCertificates
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 538
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "Results": [
    {
      "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/a54549b5-f0d7-4616-ac98-34aa37c7ca11",
      "X509Attributes": {
        "Subject": {
          "CommonName": "example"
        },
        "SubjectAlternativeNames": [
          {
            "DnsName": "example"
          }
        ],
        "KeyAlgorithm": "RSA_2048"
      },
      "CertificateMetadata": {
        "AcmCertificateMetadata": {
          "CreatedAt": 1797414984.685,
          "Exported": false,
          "InUse": false,
… (11 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### SearchInventory

Searches Certificate inventory for organizations and returns one page of certificates, with the number that match.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.SearchInventory
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 116
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "NotImplemented",
  "message": "operation SearchInventory is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### TagResource

Adds one or more tags to an ACM resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "Tags": [
    {
      "Key": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 125
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Could not find example arn:aws:acm:us-east-1:000000000000:example/example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagResource

Removes one or more tags from an ACM resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 125
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Could not find example arn:aws:acm:us-east-1:000000000000:example/example."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateAcmeDomainValidation

Updates the prevalidation configuration of an existing domain validation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.UpdateAcmeDomainValidation
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeDomainValidationArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 344
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeDomainValidationArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+/acme-domain-validation/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateAcmeEndpoint

Updates the configuration of an existing ACME endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.UpdateAcmeEndpoint
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 299
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:acm:us-east-1:000000000000:example/example' at 'acmeEndpointArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:acm:[a-z0-9-]+:[0-9]{12}:acme-endpoint/[a-zA-Z0-9-]+"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateCertificateOptions

Updates certificate options.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.UpdateCertificateOptions
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "Options": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 114
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "InvalidArnException",
  "message": "arn:aws:acm:us-east-1:000000000000:example/example is not a valid ARN"
}
```

`400` `InvalidArnException`: the placeholder values failed the operation's input validation.

### UpdateMemberCertificateAuthority

Updates the status or the revocation configuration of a private certificate authority (CA) in a member account of the caller's organization.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.UpdateMemberCertificateAuthority
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateAuthorityArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 275
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value of the input at 'certificateAuthorityArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[\\w+=/,.@-]+:acm-pca:[\\w+=/,.@-]*:[0-9]+:[\\w+=,.@-]+(/[\\w+=,.@-]+)*"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateMemberCertificateOptions

Updates the options of an AWS Certificate Manager (ACM) certificate in a member account of the caller's organization.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.UpdateMemberCertificateOptions
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095624Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "Options": {}
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 131
date: Wed, 16 Dec 2026 09:56:24 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateMemberCertificateOptions is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.
