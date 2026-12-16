# AWS WAF Classic Regional

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `WAF Regional`
- **sigv4 signing name:** `waf-regional`
- **Endpoint prefix:** `waf-regional`
- **ARN namespace:** `waf-regional`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `waf-regional`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListWebACLs`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:waf-regional" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: AWSWAF_Regional_20161128.ListWebACLs' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

AWS WAF Classic for Regional resources such as load balancers: create an IP set and a rule that matches it; every change takes a change token. A new web ACL is refused, as in AWS: WAF Classic no longer accepts them. Then remove the rule and the set. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. GetChangeToken

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000001"
}
```

### 2. CreateIPSet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo-blocked",
  "ChangeToken": "00000000-0000-4000-8000-000000000001"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 162
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "IPSet": {
    "IPSetId": "00000000-0000-4000-8000-000000000002",
    "Name": "docs-demo-blocked",
    "IPSetDescriptors": []
  },
  "ChangeToken": "00000000-0000-4000-8000-000000000001"
}
```

### 3. GetChangeToken

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000003"
}
```

### 4. UpdateIPSet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IPSetId": "00000000-0000-4000-8000-000000000002",
  "ChangeToken": "00000000-0000-4000-8000-000000000003",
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
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000003"
}
```

### 5. GetChangeToken

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000004"
}
```

### 6. CreateRule

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo-block-ips",
  "MetricName": "DocsDemoBlockIps",
  "ChangeToken": "00000000-0000-4000-8000-000000000004"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 188
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "Rule": {
    "RuleId": "00000000-0000-4000-8000-000000000005",
    "Name": "docs-demo-block-ips",
    "MetricName": "DocsDemoBlockIps",
    "Predicates": []
  },
  "ChangeToken": "00000000-0000-4000-8000-000000000004"
}
```

### 7. GetChangeToken

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000006"
}
```

### 8. UpdateRule

The rule matches requests from the IP set.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 229
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "00000000-0000-4000-8000-000000000005",
  "ChangeToken": "00000000-0000-4000-8000-000000000006",
  "Updates": [
    {
      "Action": "INSERT",
      "Predicate": {
        "Negated": false,
        "Type": "IPMatch",
        "DataId": "00000000-0000-4000-8000-000000000002"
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
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000006"
}
```

### 9. GetChangeToken

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000007"
}
```

### 10. CreateWebACL

Refused: new web ACLs have to be created in WAFV2.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo",
  "MetricName": "DocsDemo",
  "DefaultAction": {
    "Type": "ALLOW"
  },
  "ChangeToken": "00000000-0000-4000-8000-000000000007"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 142
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFBadRequestException",
  "message": "AWS WAF Classic is no longer supported. Use the latest version of AWS WAF (AWS WAFV2) instead."
}
```

### 11. GetRule

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "00000000-0000-4000-8000-000000000005"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 217
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "Rule": {
    "RuleId": "00000000-0000-4000-8000-000000000005",
    "Name": "docs-demo-block-ips",
    "MetricName": "DocsDemoBlockIps",
    "Predicates": [
      {
        "Negated": false,
        "Type": "IPMatch",
        "DataId": "00000000-0000-4000-8000-000000000002"
      }
    ]
  }
}
```

### 12. GetChangeToken

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000007"
}
```

### 13. UpdateRule

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 229
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "00000000-0000-4000-8000-000000000005",
  "ChangeToken": "00000000-0000-4000-8000-000000000007",
  "Updates": [
    {
      "Action": "DELETE",
      "Predicate": {
        "Negated": false,
        "Type": "IPMatch",
        "DataId": "00000000-0000-4000-8000-000000000002"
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
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000007"
}
```

### 14. GetChangeToken

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000008"
}
```

### 15. DeleteRule

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.DeleteRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "00000000-0000-4000-8000-000000000005",
  "ChangeToken": "00000000-0000-4000-8000-000000000008"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000008"
}
```

### 16. GetChangeToken

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000009"
}
```

### 17. UpdateIPSet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IPSetId": "00000000-0000-4000-8000-000000000002",
  "ChangeToken": "00000000-0000-4000-8000-000000000009",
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
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-000000000009"
}
```

### 18. GetChangeToken

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-00000000000a"
}
```

### 19. DeleteIPSet

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.DeleteIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IPSetId": "00000000-0000-4000-8000-000000000002",
  "ChangeToken": "00000000-0000-4000-8000-00000000000a"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-00000000000a"
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 81 operations, 6 accepted the placeholder call, 27 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AssociateWebACL

This is AWS WAF Classic Regional documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.AssociateWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebACLId": "example",
  "ResourceArn": "arn:aws:waf-regional:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 166
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFInvalidParameterException",
  "field": "RESOURCE_ARN",
  "parameter": "arn:aws:waf-regional:us-east-1:000000000000:example/example",
  "reason": "ILLEGAL_ARGUMENT"
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateByteMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateByteMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 84
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFStaleDataException",
  "message": "The input token is no longer current."
}
```

`400` `WAFStaleDataException`.

### CreateGeoMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateGeoMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 84
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFStaleDataException",
  "message": "The input token is no longer current."
}
```

`400` `WAFStaleDataException`.

### CreateIPSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 84
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFStaleDataException",
  "message": "The input token is no longer current."
}
```

`400` `WAFStaleDataException`. See [the walkthrough](#2-createipset) for a successful call.

### CreateRateBasedRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateRateBasedRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "MetricName": "example",
  "RateKey": "IP",
  "RateLimit": 100,
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 84
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFStaleDataException",
  "message": "The input token is no longer current."
}
```

`400` `WAFStaleDataException`.

### CreateRegexMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateRegexMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 84
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFStaleDataException",
  "message": "The input token is no longer current."
}
```

`400` `WAFStaleDataException`.

### CreateRegexPatternSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateRegexPatternSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 84
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFStaleDataException",
  "message": "The input token is no longer current."
}
```

`400` `WAFStaleDataException`.

### CreateRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "MetricName": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 84
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFStaleDataException",
  "message": "The input token is no longer current."
}
```

`400` `WAFStaleDataException`. See [the walkthrough](#6-createrule) for a successful call.

### CreateRuleGroup

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "MetricName": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 84
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFStaleDataException",
  "message": "The input token is no longer current."
}
```

`400` `WAFStaleDataException`.

### CreateSizeConstraintSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateSizeConstraintSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 84
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFStaleDataException",
  "message": "The input token is no longer current."
}
```

`400` `WAFStaleDataException`.

### CreateSqlInjectionMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateSqlInjectionMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 84
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFStaleDataException",
  "message": "The input token is no longer current."
}
```

`400` `WAFStaleDataException`.

### CreateWebACL

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 142
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFBadRequestException",
  "message": "AWS WAF Classic is no longer supported. Use the latest version of AWS WAF (AWS WAFV2) instead."
}
```

`400` `WAFBadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#10-createwebacl) for a successful call.

### CreateWebACLMigrationStack

Creates an AWS CloudFormation WAFV2 template for the specified web ACL in the specified Amazon S3 bucket.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.CreateWebACLMigrationStack
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.CreateXssMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 84
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFStaleDataException",
  "message": "The input token is no longer current."
}
```

`400` `WAFStaleDataException`.

### DeleteByteMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.DeleteByteMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ByteMatchSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 119
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.DeleteGeoMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GeoMatchSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 118
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.DeleteIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IPSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`. See [the walkthrough](#19-deleteipset) for a successful call.

### DeleteLoggingConfiguration

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.DeleteLoggingConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:waf-regional:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 127
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.DeletePermissionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:waf-regional:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 123
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.DeleteRateBasedRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.DeleteRegexMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RegexMatchSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.DeleteRegexPatternSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RegexPatternSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 122
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.DeleteRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`. See [the walkthrough](#15-deleterule) for a successful call.

### DeleteRuleGroup

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.DeleteRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleGroupId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 116
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.DeleteSizeConstraintSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SizeConstraintSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 124
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.DeleteSqlInjectionMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SqlInjectionMatchSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 127
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.DeleteWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebACLId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 113
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.DeleteXssMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "XssMatchSetId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### DisassociateWebACL

This is AWS WAF Classic Regional documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.DisassociateWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:waf-regional:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 166
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFInvalidParameterException",
  "field": "RESOURCE_ARN",
  "parameter": "arn:aws:waf-regional:us-east-1:000000000000:example/example",
  "reason": "ILLEGAL_ARGUMENT"
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### GetByteMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetByteMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ByteMatchSetId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### GetChangeToken

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetChangeToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 54
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "ChangeToken": "00000000-0000-4000-8000-00000000000b"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetChangeTokenStatus

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetChangeTokenStatus
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### GetGeoMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetGeoMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "GeoMatchSetId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### GetIPSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "IPSetId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### GetLoggingConfiguration

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetLoggingConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:waf-regional:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 124
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.GetPermissionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:waf-regional:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### GetRateBasedRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetRateBasedRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### GetRateBasedRuleManagedKeys

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetRateBasedRuleManagedKeys
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 128
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.GetRegexMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RegexMatchSetId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### GetRegexPatternSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetRegexPatternSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RegexPatternSetId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### GetRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`. See [the walkthrough](#11-getrule) for a successful call.

### GetRuleGroup

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RuleGroupId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### GetSampledRequests

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetSampledRequests
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.GetSizeConstraintSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SizeConstraintSetId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### GetSqlInjectionMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetSqlInjectionMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SqlInjectionMatchSetId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### GetWebACL

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebACLId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### GetWebACLForResource

This is AWS WAF Classic Regional documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetWebACLForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:waf-regional:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 166
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFInvalidParameterException",
  "field": "RESOURCE_ARN",
  "parameter": "arn:aws:waf-regional:us-east-1:000000000000:example/example",
  "reason": "ILLEGAL_ARGUMENT"
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### GetXssMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.GetXssMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "XssMatchSetId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### ListActivatedRulesInRuleGroup

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.ListActivatedRulesInRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### ListByteMatchSets

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.ListByteMatchSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 118
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.ListGeoMatchSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 117
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.ListIPSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 13
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.ListLoggingConfigurations
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 126
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.ListRateBasedRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 12
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "Rules": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListRegexMatchSets

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.ListRegexMatchSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 119
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.ListRegexPatternSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 121
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListRegexPatternSets is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListResourcesForWebACL

This is AWS WAF Classic Regional documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.ListResourcesForWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebACLId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 123
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListResourcesForWebACL is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListRuleGroups

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.ListRuleGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 115
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.ListRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 12
date: Wed, 16 Dec 2026 09:58:37 GMT

{
  "Rules": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListSizeConstraintSets

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.ListSizeConstraintSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 123
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.ListSqlInjectionMatchSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 126
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.ListSubscribedRuleGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095837Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 125
date: Wed, 16 Dec 2026 09:58:37 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:waf-regional:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### ListWebACLs

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.ListWebACLs
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 14
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "WebACLs": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListXssMatchSets

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.ListXssMatchSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 19
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "XssMatchSets": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutLoggingConfiguration

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.PutLoggingConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "LoggingConfiguration": {
    "ResourceArn": "arn:aws:waf-regional:us-east-1:000000000000:example/example",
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
date: Wed, 16 Dec 2026 09:58:38 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.PutPermissionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:waf-regional:us-east-1:000000000000:example/example",
  "Policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 105
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFInvalidPermissionPolicyException",
  "message": "The specific permission policy is not valid."
}
```

`400` `WAFInvalidPermissionPolicyException`.

### TagResource

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:waf-regional:us-east-1:000000000000:example/example",
  "Tags": [
    {
      "Key": "example",
      "Value": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### UntagResource

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:waf-regional:us-east-1:000000000000:example/example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentItemException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentItemException`.

### UpdateByteMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateByteMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 224
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 93
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentContainerException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentContainerException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateGeoMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateGeoMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 136
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
date: Wed, 16 Dec 2026 09:58:38 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.UpdateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
content-length: 93
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentContainerException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentContainerException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-updateipset) for a successful call.

### UpdateRateBasedRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateRateBasedRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 158
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 93
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentContainerException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentContainerException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateRegexMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateRegexMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 93
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentContainerException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentContainerException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateRegexPatternSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateRegexPatternSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 93
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentContainerException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentContainerException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateRule

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 93
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentContainerException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentContainerException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#8-updaterule) for a successful call.

### UpdateRuleGroup

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 93
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentContainerException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentContainerException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateSizeConstraintSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateSizeConstraintSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 201
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 93
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentContainerException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentContainerException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateSqlInjectionMatchSet

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateSqlInjectionMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 177
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 93
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentContainerException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentContainerException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateWebACL

This is AWS WAF Classic documentation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_Regional_20161128.UpdateWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebACLId": "example",
  "ChangeToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 113
date: Wed, 16 Dec 2026 09:58:38 GMT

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
X-Amz-Target: AWSWAF_Regional_20161128.UpdateXssMatchSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095838Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/waf-regional/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 93
date: Wed, 16 Dec 2026 09:58:38 GMT

{
  "__type": "WAFNonexistentContainerException",
  "message": "The referenced item does not exist."
}
```

`400` `WAFNonexistentContainerException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
