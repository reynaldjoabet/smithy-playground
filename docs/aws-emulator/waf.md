# AWS WAF Classic

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `WAF`
- **sigv4 signing name:** `waf`
- **Endpoint prefix:** `waf`
- **ARN namespace:** `waf`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `waf`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListIPSets`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:waf" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: AWSWAF_20150824.ListIPSets' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

AWS WAF Classic, the first version of WAF: every change takes a change token. Create an IP set, add an address, check that the change went through, then empty and delete the set. The emulator implements only IP sets of WAF Classic; use WAFV2 for new work. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. GetChangeToken

A token for one change; WAF Classic refuses a change without a fresh one.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "ChangeToken": "18f1b387-28fe-9ee2-0000-000000000001"
}
```

### 2. CreateIPSet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo-blocked",
  "ChangeToken": "18f1b387-28fe-9ee2-0000-000000000001"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 162
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "IPSet": {
    "IPSetId": "18f1b387-2a06-789f-0000-000000000002",
    "Name": "docs-demo-blocked",
    "IPSetDescriptors": []
  },
  "ChangeToken": "18f1b387-28fe-9ee2-0000-000000000001"
}
```

### 3. GetChangeToken

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "ChangeToken": "18f1b387-2a60-ae35-0000-000000000003"
}
```

### 4. UpdateIPSet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IPSetId": "18f1b387-2a06-789f-0000-000000000002",
  "ChangeToken": "18f1b387-2a60-ae35-0000-000000000003",
  "Updates": [
    {
      "Action": "INSERT",
      "IPSetDescriptor": {
        "Type": "IPV4",
        "Value": "192.0.2.44/32"
      }
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "ChangeToken": "18f1b387-2a60-ae35-0000-000000000003"
}
```

### 5. GetChangeTokenStatus

`INSYNC` once the change has reached every edge location.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetChangeTokenStatus
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ChangeToken": "18f1b387-2a60-ae35-0000-000000000003"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 31
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "ChangeTokenStatus": "PENDING"
}
```

### 6. GetIPSet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IPSetId": "18f1b387-2a06-789f-0000-000000000002"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 148
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "IPSet": {
    "IPSetId": "18f1b387-2a06-789f-0000-000000000002",
    "Name": "docs-demo-blocked",
    "IPSetDescriptors": [
      {
        "Type": "IPV4",
        "Value": "192.0.2.44/32"
      }
    ]
  }
}
```

### 7. GetChangeToken

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "ChangeToken": "18f1b387-2bec-b170-0000-000000000004"
}
```

### 8. UpdateIPSet

A set must be empty before it can be deleted.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IPSetId": "18f1b387-2a06-789f-0000-000000000002",
  "ChangeToken": "18f1b387-2bec-b170-0000-000000000004",
  "Updates": [
    {
      "Action": "DELETE",
      "IPSetDescriptor": {
        "Type": "IPV4",
        "Value": "192.0.2.44/32"
      }
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "ChangeToken": "18f1b387-2bec-b170-0000-000000000004"
}
```

### 9. GetChangeToken

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "ChangeToken": "18f1b387-3156-379d-0000-000000000005"
}
```

### 10. DeleteIPSet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IPSetId": "18f1b387-2a06-789f-0000-000000000002",
  "ChangeToken": "18f1b387-3156-379d-0000-000000000005"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "ChangeToken": "18f1b387-3156-379d-0000-000000000005"
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 77 operations, 2 accepted the placeholder call, 69 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CreateByteMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateByteMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 119
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateByteMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateGeoMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateGeoMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 118
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateGeoMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateIPSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 117
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "WAFStaleDataException",
  "message": "the change token is not provisioned: get a new one with GetChangeToken"
}
```

`400` `WAFStaleDataException`. See [the walkthrough](#2-createipset) for a successful call.

### CreateRateBasedRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateRateBasedRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "MetricName": "example",
  "RateKey": "IP",
  "RateLimit": 100,
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateRateBasedRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateRegexMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateRegexMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateRegexMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateRegexPatternSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateRegexPatternSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 122
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateRegexPatternSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "MetricName": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 111
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateRuleGroup

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "MetricName": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 116
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateRuleGroup is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateSizeConstraintSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateSizeConstraintSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 124
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateSizeConstraintSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateSqlInjectionMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateSqlInjectionMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 127
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateSqlInjectionMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateWebACL

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "MetricName": "example",
  "DefaultAction": {
    "Type": "BLOCK"
  },
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 113
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateWebACL is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateWebACLMigrationStack

Creates an AWS CloudFormation WAFV2 template for the specified web ACL in the specified Amazon S3 bucket.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateWebACLMigrationStack
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebACLId": "example",
  "S3BucketName": "example",
  "IgnoreUnsupportedType": false
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 225
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 's3BucketName' failed to satisfy constraint: Member must satisfy regular expression pattern: ^aws-waf-migration-[0-9A-Za-z\\.\\-_]*$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateXssMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.CreateXssMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 118
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateXssMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteByteMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteByteMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ByteMatchSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 119
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteByteMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteGeoMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteGeoMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GeoMatchSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 118
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteGeoMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteIPSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IPSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 105
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "no IPSet with IPSetId example exists in this account"
}
```

`400` `WAFNonexistentItemException`. See [the walkthrough](#10-deleteipset) for a successful call.

### DeleteLoggingConfiguration

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteLoggingConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:waf:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 127
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteLoggingConfiguration is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeletePermissionPolicy

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeletePermissionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:waf:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 123
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeletePermissionPolicy is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteRateBasedRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteRateBasedRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteRateBasedRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteRegexMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteRegexMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RegexMatchSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteRegexMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteRegexPatternSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteRegexPatternSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RegexPatternSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 122
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteRegexPatternSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 111
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteRuleGroup

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleGroupId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 116
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteRuleGroup is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteSizeConstraintSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteSizeConstraintSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SizeConstraintSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 124
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteSizeConstraintSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteSqlInjectionMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteSqlInjectionMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SqlInjectionMatchSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 127
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteSqlInjectionMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteWebACL

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebACLId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 113
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteWebACL is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteXssMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.DeleteXssMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "XssMatchSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 118
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteXssMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetByteMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetByteMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ByteMatchSetId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 116
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetByteMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetChangeToken

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "ChangeToken": "18f1b387-44a6-de81-0000-000000000006"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetChangeTokenStatus

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetChangeTokenStatus
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 99
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "no change token example exists in this account"
}
```

`400` `WAFNonexistentItemException`. See [the walkthrough](#5-getchangetokenstatus) for a successful call.

### GetGeoMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetGeoMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GeoMatchSetId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 115
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetGeoMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetIPSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IPSetId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 105
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "no IPSet with IPSetId example exists in this account"
}
```

`400` `WAFNonexistentItemException`. See [the walkthrough](#6-getipset) for a successful call.

### GetLoggingConfiguration

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetLoggingConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:waf:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 124
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetLoggingConfiguration is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetPermissionPolicy

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetPermissionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:waf:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetPermissionPolicy is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetRateBasedRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetRateBasedRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 117
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetRateBasedRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetRateBasedRuleManagedKeys

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetRateBasedRuleManagedKeys
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 128
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetRateBasedRuleManagedKeys is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetRegexMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetRegexMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RegexMatchSetId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 117
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetRegexMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetRegexPatternSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetRegexPatternSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RegexPatternSetId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 119
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetRegexPatternSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 108
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetRuleGroup

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleGroupId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 113
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetRuleGroup is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetSampledRequests

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetSampledRequests
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebAclId": "example",
  "RuleId": "example",
  "TimeWindow": {
    "StartTime": 1767225600,
    "EndTime": 1767225600
  },
  "MaxItems": 1
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 119
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetSampledRequests is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetSizeConstraintSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetSizeConstraintSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SizeConstraintSetId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 121
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetSizeConstraintSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetSqlInjectionMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetSqlInjectionMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SqlInjectionMatchSetId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 124
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetSqlInjectionMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetWebACL

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebACLId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 110
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetWebACL is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetXssMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.GetXssMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "XssMatchSetId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 115
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetXssMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListActivatedRulesInRuleGroup

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListActivatedRulesInRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 130
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListActivatedRulesInRuleGroup is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListByteMatchSets

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListByteMatchSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 118
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListByteMatchSets is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListGeoMatchSets

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListGeoMatchSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 117
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListGeoMatchSets is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListIPSets

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListIPSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 13
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "IPSets": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListLoggingConfigurations

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListLoggingConfigurations
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 126
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListLoggingConfigurations is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListRateBasedRules

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListRateBasedRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 119
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListRateBasedRules is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListRegexMatchSets

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListRegexMatchSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 119
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListRegexMatchSets is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListRegexPatternSets

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListRegexPatternSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 121
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListRegexPatternSets is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListRuleGroups

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListRuleGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 115
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListRuleGroups is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListRules

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 110
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListRules is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListSizeConstraintSets

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListSizeConstraintSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 123
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListSizeConstraintSets is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListSqlInjectionMatchSets

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListSqlInjectionMatchSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 126
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListSqlInjectionMatchSets is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListSubscribedRuleGroups

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListSubscribedRuleGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 125
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListSubscribedRuleGroups is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListTagsForResource

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:waf:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListTagsForResource is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListWebACLs

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListWebACLs
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 112
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListWebACLs is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListXssMatchSets

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.ListXssMatchSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 117
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListXssMatchSets is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### PutLoggingConfiguration

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.PutLoggingConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095839Z
Content-Length: 129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "LoggingConfiguration": {
    "ResourceArn": "arn:aws:waf:us-east-1:000000000000:example/example",
    "LogDestinationConfigs": [
      "example"
    ]
  }
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 124
date: Wed, 16 Dec 2026 09:58:39 GMT

{
  "__type": "NotImplemented",
  "message": "operation PutLoggingConfiguration is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### PutPermissionPolicy

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.PutPermissionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:waf:us-east-1:000000000000:example/example",
  "Policy": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation PutPermissionPolicy is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### TagResource

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:waf:us-east-1:000000000000:example/example",
  "Tags": [
    {
      "Key": "example",
      "Value": "example"
    }
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 112
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation TagResource is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UntagResource

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:waf:us-east-1:000000000000:example/example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 114
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation UntagResource is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateByteMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateByteMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 224
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ByteMatchSetId": "example",
  "ChangeToken": "example",
  "Updates": [
    {
      "Action": "INSERT",
      "ByteMatchTuple": {
        "FieldToMatch": {
          "Type": "URI"
        },
        "TargetString": "ZXhhbXBsZQ==",
        "TextTransformation": "NONE",
        "PositionalConstraint": "EXACTLY"
      }
    }
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 119
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateByteMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateGeoMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateGeoMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GeoMatchSetId": "example",
  "ChangeToken": "example",
  "Updates": [
    {
      "Action": "INSERT",
      "GeoMatchConstraint": {
        "Type": "Country",
        "Value": "AF"
      }
    }
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 118
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateGeoMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateIPSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IPSetId": "example",
  "ChangeToken": "example",
  "Updates": [
    {
      "Action": "INSERT",
      "IPSetDescriptor": {
        "Type": "IPV4",
        "Value": "example"
      }
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 110
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "WAFNonexistentContainerException",
  "message": "no IPSet with IPSetId example exists in this account"
}
```

`400` `WAFNonexistentContainerException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-updateipset) for a successful call.

### UpdateRateBasedRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateRateBasedRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 158
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "example",
  "ChangeToken": "example",
  "Updates": [
    {
      "Action": "INSERT",
      "Predicate": {
        "Negated": false,
        "Type": "IPMatch",
        "DataId": "example"
      }
    }
  ],
  "RateLimit": 100
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateRateBasedRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateRegexMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateRegexMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RegexMatchSetId": "example",
  "Updates": [
    {
      "Action": "INSERT",
      "RegexMatchTuple": {
        "FieldToMatch": {
          "Type": "URI"
        },
        "TextTransformation": "NONE",
        "RegexPatternSetId": "example"
      }
    }
  ],
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateRegexMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateRegexPatternSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateRegexPatternSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RegexPatternSetId": "example",
  "Updates": [
    {
      "Action": "INSERT",
      "RegexPatternString": "example"
    }
  ],
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 122
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateRegexPatternSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "example",
  "ChangeToken": "example",
  "Updates": [
    {
      "Action": "INSERT",
      "Predicate": {
        "Negated": false,
        "Type": "IPMatch",
        "DataId": "example"
      }
    }
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 111
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateRuleGroup

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleGroupId": "example",
  "Updates": [
    {
      "Action": "INSERT",
      "ActivatedRule": {
        "Priority": 1,
        "RuleId": "example"
      }
    }
  ],
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 116
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateRuleGroup is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateSizeConstraintSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateSizeConstraintSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 201
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SizeConstraintSetId": "example",
  "ChangeToken": "example",
  "Updates": [
    {
      "Action": "INSERT",
      "SizeConstraint": {
        "FieldToMatch": {
          "Type": "URI"
        },
        "TextTransformation": "NONE",
        "ComparisonOperator": "EQ",
        "Size": 1
      }
    }
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 124
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateSizeConstraintSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateSqlInjectionMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateSqlInjectionMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 177
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SqlInjectionMatchSetId": "example",
  "ChangeToken": "example",
  "Updates": [
    {
      "Action": "INSERT",
      "SqlInjectionMatchTuple": {
        "FieldToMatch": {
          "Type": "URI"
        },
        "TextTransformation": "NONE"
      }
    }
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 127
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateSqlInjectionMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateWebACL

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebACLId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 113
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateWebACL is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateXssMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20150824.UpdateXssMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095840Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "XssMatchSetId": "example",
  "ChangeToken": "example",
  "Updates": [
    {
      "Action": "INSERT",
      "XssMatchTuple": {
        "FieldToMatch": {
          "Type": "URI"
        },
        "TextTransformation": "NONE"
      }
    }
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 118
date: Wed, 16 Dec 2026 09:58:40 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateXssMatchSet is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.
