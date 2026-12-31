# AWS WAFV2

## Wire protocol

- **Protocol:** `awsJson1_1`
- **Request routing:** `POST /` with header `X-Amz-Target: AWSWAF_20190729.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `WAFV2`
- **sigv4 signing name:** `wafv2`
- **Endpoint prefix:** `wafv2`
- **ARN namespace:** `wafv2`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `wafv2`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListWebACLs`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:wafv2" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: AWSWAF_20190729.ListWebACLs' \
  --data-binary '{"Scope": "REGIONAL"}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Block an IP range with a regional web ACL, then delete it using lock tokens. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateIPSet

Every WAF resource comes back with a `LockToken`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.CreateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo-blocked",
  "Scope": "REGIONAL",
  "IPAddressVersion": "IPV4",
  "Addresses": [
    "192.0.2.0/24"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: bf8e9418-9b2d-4a44-a2f2-2ac7ecd13ad5
content-length: 267
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "Summary": {
    "Name": "docs-demo-blocked",
    "Id": "0f33b5f3-3a2f-4abc-b2a8-e02684169a2d",
    "Description": "",
    "LockToken": "123c5bfb-fe17-4781-aca0-9ed395212d57",
    "ARN": "arn:aws:wafv2:us-east-1:000000000000:regional/ipset/docs-demo-blocked/0f33b5f3-3a2f-4abc-b2a8-e02684169a2d"
  }
}
```

### 2. CreateWebACL

Allow by default, block the IP set.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.CreateWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 516
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo-acl",
  "Scope": "REGIONAL",
  "DefaultAction": {
    "Allow": {}
  },
  "Rules": [
    {
      "Name": "block-range",
      "Priority": 0,
      "Statement": {
        "IPSetReferenceStatement": {
          "ARN": "arn:aws:wafv2:us-east-1:000000000000:regional/ipset/docs-demo-blocked/0f33b5f3-3a2f-4abc-b2a8-e02684169a2d"
        }
      },
      "Action": {
        "Block": {}
      },
      "VisibilityConfig": {
        "SampledRequestsEnabled": true,
        "CloudWatchMetricsEnabled": true,
        "MetricName": "blockRange"
      }
    }
  ],
  "VisibilityConfig": {
    "SampledRequestsEnabled": true,
    "CloudWatchMetricsEnabled": true,
    "MetricName": "docsDemoAcl"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: dcb040c3-3aa5-463f-bb24-bc4c9a4144c9
content-length: 260
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "Summary": {
    "Name": "docs-demo-acl",
    "Id": "e0790dc1-2fb0-429b-86dc-9f240c46f2e5",
    "Description": "",
    "LockToken": "cea8267d-63a8-42b6-8521-73a89d76c49f",
    "ARN": "arn:aws:wafv2:us-east-1:000000000000:regional/webacl/docs-demo-acl/e0790dc1-2fb0-429b-86dc-9f240c46f2e5"
  }
}
```

### 3. GetWebACL

The ACL, its rules and its current lock token.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo-acl",
  "Scope": "REGIONAL",
  "Id": "e0790dc1-2fb0-429b-86dc-9f240c46f2e5"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: a774f5df-582d-4417-90fc-e36615c7f07b
content-length: 952
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "WebACL": {
    "Name": "docs-demo-acl",
    "Id": "e0790dc1-2fb0-429b-86dc-9f240c46f2e5",
    "ARN": "arn:aws:wafv2:us-east-1:000000000000:regional/webacl/docs-demo-acl/e0790dc1-2fb0-429b-86dc-9f240c46f2e5",
    "DefaultAction": {
      "Allow": {}
    },
    "Description": "",
    "Rules": [
      {
        "Name": "block-range",
        "Priority": 0,
        "Statement": {
          "IPSetReferenceStatement": {
            "ARN": "arn:aws:wafv2:us-east-1:000000000000:regional/ipset/docs-demo-blocked/0f33b5f3-3a2f-4abc-b2a8-e02684169a2d"
          }
        },
        "Action": {
          "Block": {}
        },
        "VisibilityConfig": {
          "SampledRequestsEnabled": true,
          "CloudWatchMetricsEnabled": true,
          "MetricName": "blockRange"
        }
      }
    ],
    "VisibilityConfig": {
      "SampledRequestsEnabled": true,
      "CloudWatchMetricsEnabled": true,
      "MetricName": "docsDemoAcl"
    },
    "Capacity": 1,
    "ManagedByFirewallManager": false,
    "LabelNamespace": "awswaf:000000000000:webacl:docs-demo-acl:",
    "RetrofittedByFirewallManager": false,
    "OnSourceDDoSProtectionConfig": {
      "ALBLowReputationMode": "ACTIVE_UNDER_DDOS"
    }
  },
  "LockToken": "cea8267d-63a8-42b6-8521-73a89d76c49f"
}
```

### 4. DeleteIPSet

An IP set a rule references cannot be deleted: `WAFAssociatedItemException`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DeleteIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo-blocked",
  "Scope": "REGIONAL",
  "Id": "0f33b5f3-3a2f-4abc-b2a8-e02684169a2d",
  "LockToken": "123c5bfb-fe17-4781-aca0-9ed395212d57"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 01a8e68f-184f-4ed9-a52b-2162340e4e84
content-length: 192
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFAssociatedItemException",
  "Message": "AWS WAF couldn’t perform the operation because your resource is being used by another resource or it’s associated with another resource."
}
```

### 5. DeleteWebACL

A stale lock token is refused with `WAFOptimisticLockException`: writes are optimistic.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DeleteWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo-acl",
  "Scope": "REGIONAL",
  "Id": "e0790dc1-2fb0-429b-86dc-9f240c46f2e5",
  "LockToken": "00000000-0000-0000-0000-000000000000"
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8c961043-9708-4029-a21b-4561f2014eab
content-length: 177
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFOptimisticLockException",
  "Message": "AWS WAF couldn’t save your changes because someone changed the resource after you started to edit it. Reapply your changes."
}
```

### 6. DeleteWebACL

With the current token the ACL deletes ...

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DeleteWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo-acl",
  "Scope": "REGIONAL",
  "Id": "e0790dc1-2fb0-429b-86dc-9f240c46f2e5",
  "LockToken": "cea8267d-63a8-42b6-8521-73a89d76c49f"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1f9f879c-9802-4f10-abca-3e82954932f0
content-length: 2
date: Thu, 31 Dec 2026 20:15:01 GMT

{}
```

### 7. DeleteIPSet

... and then the IP set.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DeleteIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo-blocked",
  "Scope": "REGIONAL",
  "Id": "0f33b5f3-3a2f-4abc-b2a8-e02684169a2d",
  "LockToken": "123c5bfb-fe17-4781-aca0-9ed395212d57"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: bd6181a2-ad9b-46de-b016-35775f15ce06
content-length: 2
date: Thu, 31 Dec 2026 20:15:01 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 59 operations, 14 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AssociateWebACL

Associates a web ACL with a resource, to protect the resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.AssociateWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebACLArn": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "ResourceArn": "arn:aws:wafv2:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 751900a8-64de-4b2a-a6c3-d7c30194d5a2
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### CheckCapacity

Returns the web ACL capacity unit (WCU) requirements for a specified scope and set of rules.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.CheckCapacity
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 187
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT",
  "Rules": [
    {
      "Name": "example",
      "Priority": 0,
      "Statement": {},
      "VisibilityConfig": {
        "SampledRequestsEnabled": false,
        "CloudWatchMetricsEnabled": false,
        "MetricName": "example"
      }
    }
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: b9791a2b-b3d2-4978-9a7b-b7cec5ec7519
content-length: 14
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "Capacity": 0
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateAPIKey

Creates an API key that contains a set of token domains.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.CreateAPIKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT",
  "TokenDomains": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 04879fb5-b794-4159-abce-aac5111c54dc
content-length: 545
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "APIKey": "<redacted>"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateIPSet

Creates an IPSet , which you use to identify web requests that originate from specific IP addresses or ranges of IP addresses.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.CreateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "IPAddressVersion": "IPV4",
  "Addresses": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d64fbd42-8d77-4f7d-934e-cd4c8fc3a46b
content-length: 266
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The parameter contains formatting that is not valid., field: IP_ADDRESS, parameter: example",
  "Field": "IP_ADDRESS",
  "Parameter": "example",
  "Reason": "The parameter contains formatting that is not valid."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-createipset) for a successful call.

### CreateRegexPatternSet

Creates a RegexPatternSet , which you reference in a RegexPatternSetReferenceStatement , to have WAF inspect a web request component for the specified patterns.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.CreateRegexPatternSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "RegularExpressionList": [
    {}
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 67dddeaa-54c5-4596-9eb5-81b065c920a0
content-length: 255
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "Summary": {
    "Name": "example",
    "Id": "75622d8d-eaa6-4304-8520-8582321c20ec",
    "Description": "",
    "LockToken": "5fd67f15-d0e8-4731-9c8a-2e5e7ac37c0b",
    "ARN": "arn:aws:wafv2:us-east-1:000000000000:global/regexpatternset/example/75622d8d-eaa6-4304-8520-8582321c20ec"
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateRuleGroup

Creates a RuleGroup per the specifications provided.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.CreateRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 160
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Capacity": 1,
  "VisibilityConfig": {
    "SampledRequestsEnabled": false,
    "CloudWatchMetricsEnabled": false,
    "MetricName": "example"
  }
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 496509c6-4393-4db7-9692-91ccc19e62a3
content-length: 249
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "Summary": {
    "Name": "example",
    "Id": "42cb50da-2c60-4484-9beb-f471e764604e",
    "Description": "",
    "LockToken": "b05904b5-999e-403e-a7f1-a9d079049b1e",
    "ARN": "arn:aws:wafv2:us-east-1:000000000000:global/rulegroup/example/42cb50da-2c60-4484-9beb-f471e764604e"
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateWebACL

Creates a WebACL per the specifications provided.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.CreateWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "DefaultAction": {},
  "VisibilityConfig": {
    "SampledRequestsEnabled": false,
    "CloudWatchMetricsEnabled": false,
    "MetricName": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 391b126d-ed2a-4a43-a49e-34cf6fb38ba8
content-length: 346
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: You have used none or multiple values for a field that requires exactly one value., field: DEFAULT_ACTION, parameter: DefaultAction",
  "Field": "DEFAULT_ACTION",
  "Parameter": "DefaultAction",
  "Reason": "You have used none or multiple values for a field that requires exactly one value."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createwebacl) for a successful call.

### DeleteAPIKey

Deletes the specified API key.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DeleteAPIKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT",
  "APIKey": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 15bf33c0-64ae-46c4-a063-e29401533f2e
content-length: 257
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The parameter contains formatting that is not valid., field: null, parameter: docs-demo-secret",
  "Parameter": "docs-demo-secret",
  "Reason": "The parameter contains formatting that is not valid."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteFirewallManagerRuleGroups

Deletes all rule groups that are managed by Firewall Manager from the specified WebACL .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DeleteFirewallManagerRuleGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebACLArn": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "WebACLLockToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3db547f5-7cf5-4fe7-81ab-18d880603f46
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteIPSet

Deletes the specified IPSet .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DeleteIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example",
  "LockToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fe074c67-8bf3-483d-9f6d-1813fe59a0b2
content-length: 378
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'id' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$; Value 'example' at 'lockToken' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deleteipset) for a successful call.

### DeleteLoggingConfiguration

Deletes the LoggingConfiguration from the specified web ACL.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DeleteLoggingConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:wafv2:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 883328a7-fc9e-4c7c-8152-4396b1406af2
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### DeletePermissionPolicy

Permanently deletes an IAM policy from the specified rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DeletePermissionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:wafv2:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c8013921-a345-44c0-8767-db50fd4fb86f
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### DeleteRegexPatternSet

Deletes the specified RegexPatternSet .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DeleteRegexPatternSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example",
  "LockToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9ab91c26-d74d-43e5-92fd-86ae34daf9bd
content-length: 378
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'id' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$; Value 'example' at 'lockToken' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteRuleGroup

Deletes the specified RuleGroup .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DeleteRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example",
  "LockToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3142b3b9-9c0e-430c-99d2-dd9abf2ef36d
content-length: 378
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'id' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$; Value 'example' at 'lockToken' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteWebACL

Deletes the specified WebACL .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DeleteWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example",
  "LockToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: bb952a1a-3bba-45d0-baf4-6e197f3b124d
content-length: 378
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'id' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$; Value 'example' at 'lockToken' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-deletewebacl) for a successful call.

### DescribeAllManagedProducts

Provides high-level information for the Amazon Web Services Managed Rules rule groups and Amazon Web Services Marketplace managed rule groups.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DescribeAllManagedProducts
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8afe8f5c-90f2-4c6b-acdb-5a2678dc095f
content-length: 14989
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "ManagedProducts": [
    {
      "VendorName": "Cyber Security Cloud Inc.",
      "ManagedRuleSetName": "CyberSecurityCloud-APIGatewayServerless-",
      "ProductId": "8bbf295b-34b3-40c0-bee7-5ba8f602705f",
      "ProductLink": "http://aws.amazon.com/marketplace/pp/B081TKTBQ8",
      "ProductTitle": "Cyber Security Cloud Managed Rules for AWS WAF -API Gateway/Serverless-",
      "ProductDescription": "The Cyber Security Cloud OWASP ruleset is designed to mitigate and minimize vulnerabilities, including all those on OWASP API Security/Serverless Top 10 Threats.",
      "SnsTopicArn": "arn:aws:sns:us-east-1:343255486711:CyberSecurityCloud-ManagedRule",
      "IsVersioningSupported": true,
      "IsAdvancedManagedRuleSet": false
    },
    {
      "VendorName": "Cyber Security Cloud Inc.",
      "ManagedRuleSetName": "CyberSecurityCloud-HighSecurityOWASPSet-",
      "ProductId": "fa8c6ca7-12c3-4e3f-8524-782177f2f2bd",
      "ProductLink": "http://aws.amazon.com/marketplace/pp/B081TD6XL1",
      "ProductTitle": "Cyber Security Cloud Managed Rules for AWS WAF -HighSecurity OWASP Set-",
      "ProductDescription": "The Cyber Security Cloud OWASP ruleset is designed to mitigate and minimize vulnerabilities, including all those on OWASP Top 10 Web Application Threats list.",
… (294 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeManagedProductsByVendor

Provides high-level information for the managed rule groups owned by a specific vendor.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DescribeManagedProductsByVendor
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "VendorName": "example",
  "Scope": "CLOUDFRONT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: bb959c48-4d3c-49b3-9d25-a40dd9fd094c
content-length: 22
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "ManagedProducts": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeManagedRuleGroup

Provides high-level information for a managed rule group, including descriptions of the rules.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DescribeManagedRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "VendorName": "example",
  "Name": "example",
  "Scope": "CLOUDFRONT"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fb080d9e-3f02-485e-8bf4-b8afaa2ee0e8
content-length: 143
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFNonexistentItemException",
  "Message": "ManagedRules with name example by vendor example does not exist. Please check your inputs."
}
```

`400` `WAFNonexistentItemException`.

### DisassociateWebACL

Disassociates the specified resource from its web ACL association, if it has one.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.DisassociateWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:wafv2:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 43b832fc-2c4d-4340-95b0-ffe15316ff84
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### GenerateMobileSdkReleaseUrl

Generates a presigned download URL for the specified release of the mobile SDK.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GenerateMobileSdkReleaseUrl
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Platform": "IOS",
  "ReleaseVersion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 25de9a72-3b39-4dba-a377-3d5dae08c1c3
content-length: 102
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidOperationException",
  "Message": "This account is not authorized to use Mobile-SDK"
}
```

`400` `WAFInvalidOperationException`.

### GetDecryptedAPIKey

Returns your API key in decrypted form.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetDecryptedAPIKey
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT",
  "APIKey": "<redacted>"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 71207250-1565-4162-a2e5-e08349ce1eff
content-length: 257
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The parameter contains formatting that is not valid., field: null, parameter: docs-demo-secret",
  "Parameter": "docs-demo-secret",
  "Reason": "The parameter contains formatting that is not valid."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### GetIPSet

Retrieves the specified IPSet .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 659b84b5-a1a0-4410-8213-852ecf0e421e
content-length: 221
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'id' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetLoggingConfiguration

Returns the LoggingConfiguration for the specified web ACL.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetLoggingConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:wafv2:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 27b84469-a5a1-4360-9b2d-5b9d61295f13
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### GetManagedRuleSet

Retrieves the specified managed rule set.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetManagedRuleSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 32949280-11d6-4a0f-9512-b7d05ee0680d
content-length: 221
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'id' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetMobileSdkRelease

Retrieves information for the specified mobile SDK release, including release notes and tags.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetMobileSdkRelease
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Platform": "IOS",
  "ReleaseVersion": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4066b19f-edd9-46a6-99e3-4d97b9e85992
content-length: 102
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidOperationException",
  "Message": "This account is not authorized to use Mobile-SDK"
}
```

`400` `WAFInvalidOperationException`.

### GetPermissionPolicy

Returns the IAM policy that is attached to the specified rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetPermissionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:wafv2:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 71c11847-983b-400e-9622-9e038d58058c
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### GetRateBasedStatementManagedKeys

Retrieves the IP addresses that are currently blocked by a rate-based rule instance.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetRateBasedStatementManagedKeys
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT",
  "WebACLName": "example",
  "WebACLId": "example",
  "RuleName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1bdf367e-96ef-4d93-8d5c-0b33bb1bf56a
content-length: 227
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'webACLId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetRegexPatternSet

Retrieves the specified RegexPatternSet .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetRegexPatternSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fd1d7aa6-4892-4da1-b254-2dec59335879
content-length: 221
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'id' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetRevenueStatistics

Retrieves ranked monetization statistics.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetRevenueStatistics
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 164
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StatisticType": "TOP_SOURCES_BY_REVENUE",
  "TimeWindow": {
    "StartTime": "2026-11-16T12:11:24Z",
    "EndTime": "2026-11-16T12:11:24Z"
  },
  "Scope": "CLOUDFRONT",
  "Currency": "USDC"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: bdceff6e-eaec-4fa4-be02-65927b0ccbf9
content-length: 83
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "invalid timestamp: failed to parse int"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetRevenueStatisticsSummary

Retrieves a summary of monetization revenue for the specified time window.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetRevenueStatisticsSummary
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TimeWindow": {
    "StartTime": "2026-11-16T12:11:24Z",
    "EndTime": "2026-11-16T12:11:24Z"
  },
  "Scope": "CLOUDFRONT",
  "Currency": "USDC"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 05f2568d-f2c9-4316-b977-ff4730b24c9b
content-length: 83
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "invalid timestamp: failed to parse int"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetRevenueStatisticsTimeSeries

Retrieves time series data for monetization revenue.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetRevenueStatisticsTimeSeries
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 178
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "StatisticType": "DATE_HISTOGRAM",
  "TimeWindow": {
    "StartTime": "2026-11-16T12:11:24Z",
    "EndTime": "2026-11-16T12:11:24Z"
  },
  "Scope": "CLOUDFRONT",
  "Interval": "MINUTELY",
  "Currency": "USDC"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2aabaac2-ff9a-4637-becd-8d027b24fb1c
content-length: 83
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "invalid timestamp: failed to parse int"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetRuleGroup

Retrieves the specified RuleGroup .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 7ffa03f3-3697-41ad-97f7-57599764e1f4
content-length: 284
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: a rule group is addressed by its ARN or by its name, scope and id, field: RULE_GROUP, parameter: ARN",
  "Field": "RULE_GROUP",
  "Parameter": "ARN",
  "Reason": "a rule group is addressed by its ARN or by its name, scope and id"
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### GetSampledRequests

Gets detailed information about a specified number of requests--a sample--that WAF randomly selects from among the first 5,000 requests that your Amazon Web Services resource received during a time range that you choose.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetSampledRequests
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 212
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebAclArn": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "RuleMetricName": "example",
  "Scope": "CLOUDFRONT",
  "TimeWindow": {
    "StartTime": "2026-11-16T12:11:24Z",
    "EndTime": "2026-11-16T12:11:24Z"
  },
  "MaxItems": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5b8d7de0-223d-44f1-900b-b35a1cf739b2
content-length: 83
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "invalid timestamp: failed to parse int"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetTopPathStatisticsByTraffic

Retrieves aggregated statistics about the top URI paths accessed by bot traffic for a specified web ACL and time window.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetTopPathStatisticsByTraffic
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 216
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebAclArn": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Scope": "CLOUDFRONT",
  "TimeWindow": {
    "StartTime": "2026-11-16T12:11:24Z",
    "EndTime": "2026-11-16T12:11:24Z"
  },
  "Limit": 1,
  "NumberOfTopTrafficBotsPerPath": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fa5fc012-f83b-475b-9648-4ab6e75c9932
content-length: 83
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "invalid timestamp: failed to parse int"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetWebACL

Retrieves the specified WebACL .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9411b583-8646-40b2-95dc-5ce6745f8490
content-length: 155
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "AccessDeniedException",
  "Message": "Critical information is missing in your request: GetWebACLRequest(name=null, scope=null, id=null, aRN=null)."
}
```

`400` `AccessDeniedException`. See [the walkthrough](#3-getwebacl) for a successful call.

### GetWebACLForResource

Retrieves the WebACL for the specified resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.GetWebACLForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:wafv2:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4d126403-e160-4506-a11e-4d9a23489096
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### ListAPIKeys

Retrieves a list of the API keys that you've defined for the specified scope.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListAPIKeys
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: ea6ba090-6747-4574-965b-538a32ebe3a0
content-length: 744
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "NextMarker": "00000000000000000001",
  "APIKeySummaries": [
    {
      "TokenDomains": [
        "example"
      ],
      "APIKey": "<redacted>",
      "CreationTimestamp": 1798748101.881,
      "Version": 1
    }
  ],
  "ApplicationIntegrationURL": "https://127.0.0.1:9297/aa730e0b0523/"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListAvailableManagedRuleGroupVersions

Returns a list of the available versions for the specified managed rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListAvailableManagedRuleGroupVersions
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "VendorName": "example",
  "Name": "example",
  "Scope": "CLOUDFRONT"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 37355fb1-b8cd-4890-b0f3-a71972337643
content-length: 143
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFNonexistentItemException",
  "Message": "ManagedRules with name example by vendor example does not exist. Please check your inputs."
}
```

`400` `WAFNonexistentItemException`.

### ListAvailableManagedRuleGroups

Retrieves an array of managed rule groups that are available for you to use.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListAvailableManagedRuleGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4a6baa1c-39a8-42dc-83f4-675902a2059d
content-length: 5892
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "ManagedRuleGroups": [
    {
      "VendorName": "AWS",
      "Name": "AWSManagedRulesCommonRuleSet",
      "VersioningSupported": true,
      "Description": "Contains rules that are generally applicable to web applications. This provides protection against exploitation of a wide range of vulnerabilities, including those described in OWASP publications."
    },
    {
      "VendorName": "AWS",
      "Name": "AWSManagedRulesAdminProtectionRuleSet",
      "VersioningSupported": true,
      "Description": "Contains rules that allow you to block external access to exposed admin pages. This may be useful if you are running third-party software or would like to reduce the risk of a malicious actor gaining administrative access to your application."
    },
    {
      "VendorName": "AWS",
      "Name": "AWSManagedRulesKnownBadInputsRuleSet",
      "VersioningSupported": true,
      "Description": "Contains rules that allow you to block request patterns that are known to be invalid and are associated with exploitation or discovery of vulnerabilities. This can help reduce the risk of a malicious actor discovering a vulnerable application."
    },
… (86 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListIPSets

Retrieves an array of IPSetSummary objects for the IP sets that you manage.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListIPSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: e000ded9-229c-4006-aaab-4dcf22a335f4
content-length: 13
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "IPSets": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListLoggingConfigurations

Retrieves an array of your LoggingConfiguration objects.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListLoggingConfigurations
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: ab7938b4-dc42-42c5-b4e6-50e06116d347
content-length: 28
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "LoggingConfigurations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListManagedRuleSets

Retrieves the managed rule sets that you own.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListManagedRuleSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5ab4d6bb-a765-4363-9f9f-469f95e4580a
content-length: 22
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "ManagedRuleSets": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListMobileSdkReleases

Retrieves a list of the available releases for the mobile SDK and the specified device platform.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListMobileSdkReleases
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Platform": "IOS"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 01661439-0184-4157-8ba2-eb9ff5f80070
content-length: 102
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidOperationException",
  "Message": "This account is not authorized to use Mobile-SDK"
}
```

`400` `WAFInvalidOperationException`.

### ListRegexPatternSets

Retrieves an array of RegexPatternSetSummary objects for the regex pattern sets that you manage.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListRegexPatternSets
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 78983094-3556-4202-9567-621e6a20fdaa
content-length: 289
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "NextMarker": "example",
  "RegexPatternSets": [
    {
      "Name": "example",
      "Id": "75622d8d-eaa6-4304-8520-8582321c20ec",
      "Description": "",
      "LockToken": "5fd67f15-d0e8-4731-9c8a-2e5e7ac37c0b",
      "ARN": "arn:aws:wafv2:us-east-1:000000000000:global/regexpatternset/example/75622d8d-eaa6-4304-8520-8582321c20ec"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResourcesForWebACL

Retrieves an array of the Amazon Resource Names (ARNs) for the resources that are associated with the specified web ACL.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListResourcesForWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "WebACLArn": "arn:aws:wafv2:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 355f7c95-6208-409c-b59c-5f970e2f3498
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### ListRuleGroups

Retrieves an array of RuleGroupSummary objects for the rule groups that you manage.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListRuleGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: b0e200ff-fe1d-41d8-a785-00511399f546
content-length: 277
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "NextMarker": "example",
  "RuleGroups": [
    {
      "Name": "example",
      "Id": "42cb50da-2c60-4484-9beb-f471e764604e",
      "Description": "",
      "LockToken": "b05904b5-999e-403e-a7f1-a9d079049b1e",
      "ARN": "arn:aws:wafv2:us-east-1:000000000000:global/rulegroup/example/42cb50da-2c60-4484-9beb-f471e764604e"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListSettlementRecords

Retrieves individual settlement transaction records for monetization.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListSettlementRecords
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TimeWindow": {
    "StartTime": "2026-11-16T12:11:24Z",
    "EndTime": "2026-11-16T12:11:24Z"
  },
  "Scope": "CLOUDFRONT",
  "Currency": "USDC"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b46bf5c7-3d71-4b7d-b475-3d5281d556b3
content-length: 83
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "invalid timestamp: failed to parse int"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListTagsForResource

Retrieves the TagInfoForResource for the specified resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:wafv2:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 755f0a1a-da16-42f9-a793-efc290dc61d5
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### ListWebACLs

Retrieves an array of WebACLSummary objects for the web ACLs that you manage.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.ListWebACLs
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Scope": "CLOUDFRONT"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 62bb4d66-ef19-4b12-99a8-3d1abec6e5bf
content-length: 14
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "WebACLs": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutLoggingConfiguration

Enables the specified LoggingConfiguration , to start logging from a web ACL, according to the configuration provided.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.PutLoggingConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "LoggingConfiguration": {
    "ResourceArn": "arn:aws:wafv2:us-east-1:000000000000:example/example",
    "LogDestinationConfigs": [
      "example0000000000000"
    ]
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8f29c3ef-7f6b-4cc9-ba49-3f0d5a2457bc
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### PutManagedRuleSetVersions

Defines the versions of your managed rule set that you are offering to the customers.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.PutManagedRuleSetVersions
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example",
  "LockToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5d285125-bc02-4541-afae-ed9bf59e74e0
content-length: 221
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'id' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutPermissionPolicy

Use this to share a rule group with other accounts.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.PutPermissionPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Policy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 45391f3c-4f02-475a-bdf0-42c0579efc37
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### TagResource

Associates tags with the specified Amazon Web Services resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:wafv2:us-east-1:000000000000:example/example",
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
x-amzn-requestid: eef9e203-a23f-4a0e-aa0a-b0cc6a3e0ed9
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### UntagResource

Disassociates tags from an Amazon Web Services resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARN": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 93a36631-1109-48c2-bc9f-52d9c2f7670b
content-length: 480
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "WAFInvalidParameterException",
  "message": "Error reason: The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes., field: RESOURCE_ARN, parameter: arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Field": "RESOURCE_ARN",
  "Parameter": "arn:aws:wafv2:us-east-1:000000000000:example/example",
  "Reason": "The ARN isn't valid. A valid ARN begins with arn: and includes other information separated by colons or slashes."
}
```

`400` `WAFInvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateIPSet

Updates the specified IPSet .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.UpdateIPSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example",
  "Addresses": [
    "example"
  ],
  "LockToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4c5f139a-46ea-4cb5-be8f-ae7849ba8eff
content-length: 378
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'id' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$; Value 'example' at 'lockToken' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateManagedRuleSetVersionExpiryDate

Updates the expiration information for your managed rule set.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.UpdateManagedRuleSetVersionExpiryDate
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 145
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example",
  "LockToken": "example",
  "VersionToExpire": "example",
  "ExpiryTimestamp": "2026-11-16T12:11:24Z"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 73963f48-710e-4336-8685-1997692ffd60
content-length: 83
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "invalid timestamp: failed to parse int"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateRegexPatternSet

Updates the specified RegexPatternSet .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.UpdateRegexPatternSet
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example",
  "RegularExpressionList": [
    {}
  ],
  "LockToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 0359486b-b654-41ba-b1b5-5a1ed132dde8
content-length: 378
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'id' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$; Value 'example' at 'lockToken' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateRuleGroup

Updates the specified RuleGroup .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.UpdateRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 184
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example",
  "VisibilityConfig": {
    "SampledRequestsEnabled": false,
    "CloudWatchMetricsEnabled": false,
    "MetricName": "example"
  },
  "LockToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 00d824be-3952-4956-8772-d23924b4a134
content-length: 378
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'id' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$; Value 'example' at 'lockToken' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateWebACL

Updates the specified WebACL .

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AWSWAF_20190729.UpdateWebACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201501Z
Content-Length: 203
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/wafv2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "Scope": "CLOUDFRONT",
  "Id": "example",
  "DefaultAction": {},
  "VisibilityConfig": {
    "SampledRequestsEnabled": false,
    "CloudWatchMetricsEnabled": false,
    "MetricName": "example"
  },
  "LockToken": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8e73a9ae-005d-4394-a9c4-09ed7055de04
content-length: 378
date: Thu, 31 Dec 2026 20:15:01 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'id' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$; Value 'example' at 'lockToken' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/wafv2/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with the operation named in the `X-Amz-Target` header and a JSON body of the input's member names.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way AWS WAFV2 answers in AWS: a JSON body. Errors captured on this page are a JSON body with `__type`, `Message`, `message`.
