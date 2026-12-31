# AWS Certificate Manager

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `ACM`
- **sigv4 signing name:** `acm`
- **Endpoint prefix:** `acm`
- **ARN namespace:** `acm`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `acm`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261231T201346Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: a4d71966-73e5-4329-8a8a-3b779fdd2f5e
content-length: 104
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/5da2f2d5-e1b9-46fb-8ea9-de7a52c34676"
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
X-Amz-Date: 20261231T201346Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/5da2f2d5-e1b9-46fb-8ea9-de7a52c34676"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c3b6bf7c-4b3f-4981-8e18-6abeacc98d36
content-length: 1355
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "Certificate": {
    "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/5da2f2d5-e1b9-46fb-8ea9-de7a52c34676",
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
          "Name": "_72894b1bd57ace38fd7fcc40cb1ff30f.api.docs-demo.example.com.",
          "Type": "CNAME",
          "Value": "_e61794f377d8c7035cd221590c7015cb.0ac3f4ff1a.acm-validations.aws."
        },
        "ValidationMethod": "DNS"
      },
      {
        "DomainName": "www.docs-demo.example.com",
        "ValidationDomain": "www.docs-demo.example.com",
        "ValidationStatus": "PENDING_VALIDATION",
        "ResourceRecord": {
          "Name": "_90651264c50a8c395fba582a46561b5e.www.docs-demo.example.com.",
          "Type": "CNAME",
          "Value": "_a8208c5b074bdc2771bb469851f24b61.c089d87bac.acm-validations.aws."
        },
        "ValidationMethod": "DNS"
      }
    ],
    "Subject": "CN=api.docs-demo.example.com",
    "Issuer": "Amazon",
    "CreatedAt": 1798748026.34,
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
X-Amz-Date: 20261231T201346Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/5da2f2d5-e1b9-46fb-8ea9-de7a52c34676",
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
x-amzn-requestid: 9805b866-6656-478b-a6b3-ff1511862a4d
content-length: 2
date: Thu, 31 Dec 2026 20:13:46 GMT

{}
```

### 4. ListCertificates

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListCertificates
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2f30aa86-953a-4a7f-a966-f9eabfba55de
content-length: 586
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "CertificateSummaryList": [
    {
      "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/5da2f2d5-e1b9-46fb-8ea9-de7a52c34676",
      "DomainName": "api.docs-demo.example.com",
      "SubjectAlternativeNameSummaries": [
        "api.docs-demo.example.com",
        "www.docs-demo.example.com"
      ],
      "HasAdditionalSubjectAlternativeNames": false,
      "Status": "PENDING_VALIDATION",
      "Type": "AMAZON_ISSUED",
      "KeyAlgorithm": "RSA-2048",
      "KeyUsages": [],
      "ExtendedKeyUsages": [],
      "ExportOption": "DISABLED",
      "InUse": false,
      "Exported": false,
      "RenewalEligibility": "INELIGIBLE",
      "CreatedAt": 1798748026.34,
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
X-Amz-Date: 20261231T201346Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:certificate/5da2f2d5-e1b9-46fb-8ea9-de7a52c34676"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: fa97a68d-becb-4b8b-81f0-cb9a301aa0a7
content-length: 2
date: Thu, 31 Dec 2026 20:13:46 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 55 operations, 6 accepted the placeholder call, 8 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.1528* answered `501` in 1.0.1285.

### AddTagsToCertificate

Adds one or more tags to an ACM certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.AddTagsToCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 41ab8fe8-76c5-4a45-9543-ec615bf3e5ac
content-length: 114
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: f44e2e74-c3fe-4657-a62c-17ca1b3b7be5
content-length: 299
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: b2bc0065-c3ce-46d5-8c88-20631da2e5bb
content-length: 107
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:acme-endpoint/1802b3b8-87cb-40ef-8306-c824efb2898f"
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
X-Amz-Date: 20261231T201346Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "RoleArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8b9f81bc-a5bd-423a-86f4-32defbf029d6
content-length: 489
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeDomainValidationArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: a50d33aa-ae49-45ff-915f-bbe28fd97db9
content-length: 344
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1ede0eeb-bc9a-4e22-87e5-5bd16a02b511
content-length: 299
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeExternalAccountBindingArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3035cdec-c6aa-487d-868f-6a315dcfad0e
content-length: 357
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4d7cdbf6-c581-4238-aabf-fd9def310087
content-length: 114
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
x-amzn-requestid: f6ab2d1b-dad5-47f8-a3c6-7a3e32aa3e68
content-length: 124
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateAuthorityArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fc4cc72d-d403-4eed-964f-4e4b5525498e
content-length: 275
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "AccountUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ae0a151d-3bed-4259-b1de-af82851da7ea
content-length: 299
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeDomainValidationArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ef80db55-311d-4c38-b024-cc1e1ef05c0e
content-length: 344
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3ec8eba4-5e86-443a-ab4e-bf9e209c6436
content-length: 299
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeExternalAccountBindingArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e43192e7-aca5-41df-bf59-002b4318ccd4
content-length: 357
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9f8c5312-97a9-4b1c-8bb1-e144f6c4f880
content-length: 114
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "Passphrase": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d24d68ab-789f-4d84-827f-2e42cb367f46
content-length: 114
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 58a3db8b-d008-4581-865a-d94ca6dc6ef8
content-length: 40
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeExternalAccountBindingArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 97705323-a1c2-44df-84b1-b99d44aa43e9
content-length: 357
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4d980ca2-0762-4316-bef9-6cf0b2aafbc7
content-length: 114
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "InvalidArnException",
  "message": "arn:aws:acm:us-east-1:000000000000:example/example is not a valid ARN"
}
```

`400` `InvalidArnException`: the placeholder values failed the operation's input validation.

### GetInventoryConfiguration

Returns the organization's configuration for Certificate inventory for organizations.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.GetInventoryConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7290be39-0e20-4670-aa23-40c434e5c258
content-length: 162
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "AccessDeniedException",
  "Message": "The caller could not be confirmed as the organization's delegated administrator for the inventory. Try again later."
}
```

`400` `AccessDeniedException`: the request was refused by authorization.

### GetInventoryInsights

Returns certificate counts from Certificate inventory for organizations, broken down by the requested aggregates.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.GetInventoryInsights
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: d9e52a1c-e525-4043-88c6-9b487202a58a
content-length: 121
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Certificate": "ZXhhbXBsZQ==",
  "PrivateKey": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 640a1ec9-cd19-45ce-b357-3fb3d1d199b9
content-length: 154
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b02467d9-cdb4-4bbc-a429-322d2a4a6a88
content-length: 299
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 108add00-0f4e-44b2-83ad-fa38f7cb9856
content-length: 299
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 44100c8b-07cf-4a9c-99d3-e99bda12d99e
content-length: 403
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "AcmeEndpoints": [
    {
      "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:acme-endpoint/1802b3b8-87cb-40ef-8306-c824efb2898f",
      "EndpointUrl": "https://127.0.0.1:40011/1802b3b8-87cb-40ef-8306-c824efb2898f/directory",
      "Status": "ACTIVE",
      "AuthorizationBehavior": "PRE_APPROVED",
      "Contact": "REQUIRED",
      "CertificateAuthority": {
        "PublicCertificateAuthority": {}
      },
      "CreatedAt": 1798748026.393,
      "UpdatedAt": 1798748026.393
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
X-Amz-Date: 20261231T201346Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5048221d-7fae-4c5e-bda1-f7aeaf58a08d
content-length: 299
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f44c2e28-ffdd-4038-ba85-4425b458fe28
content-length: 260
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3a9d5e60-1fe3-4fa6-a3b8-5ac2fa87aff3
content-length: 29
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateIdentifier": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3dab4322-438a-4c12-b9de-a398f4255f28
content-length: 122
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateIdentifier": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
x-amzn-requestid: b922f0c7-527b-4e91-bfbf-ea3a43bd380b
content-length: 130
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListInventoryRelatedResources is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListInventoryUsages

Lists the places where one certificate was observed in use, such as load balancers and Amazon CloudFront distributions.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListInventoryUsages
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateIdentifier": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1ebc88b5-183b-4ea4-a1fd-a0ceca12660f
content-length: 174
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "AccessDeniedException",
  "Message": "Only the organization's management account or its delegated administrator for Certificate Inventory can perform this operation."
}
```

`400` `AccessDeniedException`: the request was refused by authorization.

### ListTagsForCertificate

Lists the tags that have been applied to the ACM certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ListTagsForCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b0f63b18-7d55-48ba-9cbb-2c82cb6d0c9b
content-length: 114
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0a5bbd22-4190-42b3-a770-f3a66f310ff7
content-length: 125
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IdempotencyToken": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a427f1f1-9f05-45bd-abb6-eb3c624b6381
content-length: 2
date: Thu, 31 Dec 2026 20:13:46 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutInventoryConfiguration

Sets the organization's configuration for Certificate inventory for organizations, and returns it.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.PutInventoryConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 847455df-5e20-4f4b-88d5-593ab469b77c
content-length: 146
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "ValidationException",
  "message": "/InventoryTier: InventoryTier is required when Status is ENABLED and the organization has no ACM plan"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RemoveTagsFromCertificate

Remove one or more tags from an ACM certificate.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RemoveTagsFromCertificate
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 84dc3f00-dbdd-462e-b3c2-4c7fd50202c5
content-length: 114
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: eb498deb-4bff-4a88-9095-329f403bbf77
content-length: 114
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
x-amzn-requestid: 016f69c5-52a5-4dbb-ac18-115c032c9aac
content-length: 123
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DomainName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4c1672cb-4c19-49a9-ade0-f7830946317c
content-length: 274
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value of the input at 'domainName' failed to satisfy constraint: Member must satisfy regular expression pattern: (\\*\\.)?(((?!-)[A-Za-z0-9-]{0,62}[A-Za-z0-9])\\.)+((?!-)[A-Za-z0-9-]{1,62}[A-Za-z0-9])"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ResendValidationEmail

Resends the email that requests domain ownership validation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.ResendValidationEmail
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "Domain": "example",
  "ValidationDomain": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0251f3d4-f100-4cb6-94f6-3a2e8f257ed3
content-length: 479
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value of the input at 'domain' failed to satisfy constraint: Member must satisfy regular expression pattern: (\\*\\.)?(((?!-)[A-Za-z0-9-]{0,62}[A-Za-z0-9])\\.)+((?!-)[A-Za-z0-9-]{1,62}[A-Za-z0-9]); Value of the input at 'validationDomain' failed to satisfy constraint: Member must satisfy regular expression pattern: (\\*\\.)?(((?!-)[A-Za-z0-9-]{0,62}[A-Za-z0-9])\\.)+((?!-)[A-Za-z0-9-]{1,62}[A-Za-z0-9])"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RestoreMemberCertificateAuthority

Restores a deleted private certificate authority (CA) in a member account of the caller's organization.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.RestoreMemberCertificateAuthority
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateAuthorityArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b304a692-4eef-4168-9b2d-2bd11a93cd0e
content-length: 275
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "AccountUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 212ae0fa-c0d6-4275-9eab-abc4a48866b8
content-length: 299
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeExternalAccountBindingArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f0b6fce8-1d59-4730-9e15-63081f5b0d1a
content-length: 357
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "RevocationReason": "UNSPECIFIED"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fa051d33-3d3e-4989-9823-6f387f0d80e5
content-length: 114
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "RevocationReason": "UNSPECIFIED"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
x-amzn-requestid: d4bc1635-ce83-405e-8d50-54b98e79e933
content-length: 124
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateAuthorityArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "CertificateSerial": "example",
  "RevocationReason": "UNSPECIFIED"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: ca9f0153-3638-4a1d-ba1e-60da7e621d1a
content-length: 275
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5102bc93-d358-4674-ab8d-37da22e52c02
content-length: 14
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "Results": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### SearchInventory

Searches Certificate inventory for organizations and returns one page of certificates, with the number that match.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: CertificateManager.SearchInventory
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
x-amzn-requestid: 65164eab-c95c-4bfe-a0e9-427ca2427a1e
content-length: 116
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: dfdcfba3-e237-491b-a30a-8fb94d0f7ea6
content-length: 125
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
x-amzn-requestid: 232cff2c-09f5-400d-8998-cce5900c462c
content-length: 125
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeDomainValidationArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5afc2e68-80d8-47e7-917a-b7fc961b72d4
content-length: 344
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "AcmeEndpointArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c562659e-7fc7-45b4-9113-aa54c5f28a49
content-length: 299
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "Options": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b6f4c945-59b3-4db3-b87b-a205ea1027ee
content-length: 114
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateAuthorityArn": "arn:aws:acm:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e302d02b-c212-4064-81f2-68eccf56878c
content-length: 275
date: Thu, 31 Dec 2026 20:13:46 GMT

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
X-Amz-Date: 20261231T201346Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/acm/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CertificateArn": "arn:aws:acm:us-east-1:000000000000:example/example",
  "Options": {}
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
x-amzn-requestid: dd16d06c-e8b5-422f-940d-ae0ac77f2c87
content-length: 131
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateMemberCertificateOptions is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.
