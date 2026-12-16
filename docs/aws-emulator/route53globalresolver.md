# Amazon Route 53 Global Resolver

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Route53GlobalResolver`
- **sigv4 signing name:** `route53globalresolver`
- **Endpoint prefix:** `None`
- **ARN namespace:** `route53globalresolver`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `route53globalresolver`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListGlobalResolvers`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:route53globalresolver" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/global-resolver'
```

## End-to-end walkthrough

Create a global resolver, a DNS view that clients reach over DNS over HTTPS from one network, and a firewall rule that blocks a domain list in that view. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateGlobalResolver

Anycast DNS resolvers in the Regions listed.

**Request**

```http
POST /global-resolver HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "docs-demo",
  "regions": [
    "us-east-1",
    "eu-west-1"
  ],
  "clientToken": "docs-demo-1",
  "tags": {
    "app": "docs-demo"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 452
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "id": "gr-000000000001",
  "arn": "arn:aws:route53globalresolver:us-east-1:000000000000:global-resolver/gr-000000000001",
  "clientToken": "docs-demo-1",
  "createdAt": 1797415105.7558322,
  "dnsName": "gr-000000000001.resolver.route53globalresolver.aws",
  "ipAddressType": "IPV4",
  "publicIpStatus": "ENABLED_RESERVED",
  "ipv4Addresses": [
    "198.18.0.2",
    "198.18.0.3"
  ],
  "name": "docs-demo",
  "regions": [
    "us-east-1",
    "eu-west-1"
  ],
  "status": "CREATING",
  "updatedAt": 1797415105.7558322
}
```

### 2. CreateDNSView

A view holds the settings and rules for a set of clients.

**Request**

```http
POST /dns-views/gr-000000000001 HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "office",
  "dnssecValidation": "ENABLED",
  "clientToken": "docs-demo-2"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 375
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "id": "dnsv-000000000002",
  "arn": "arn:aws:route53globalresolver:us-east-1:000000000000:dns-view/dnsv-000000000002",
  "clientToken": "docs-demo-2",
  "dnssecValidation": "ENABLED",
  "ednsClientSubnet": "DISABLED",
  "firewallRulesFailOpen": "DISABLED",
  "name": "office",
  "globalResolverId": "gr-000000000001",
  "createdAt": 1797415105.7632375,
  "updatedAt": 1797415105.7632375,
  "status": "CREATING"
}
```

### 3. CreateAccessSource

Clients from this network may query the view, over DoH.

**Request**

```http
POST /access-sources HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "dnsViewId": "dnsv-000000000002",
  "protocol": "DOH",
  "cidr": "203.0.113.0/24",
  "name": "office-network",
  "clientToken": "docs-demo-3"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 321
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "arn": "arn:aws:route53globalresolver:us-east-1:000000000000:access-source/as-000000000003",
  "cidr": "203.0.113.0/24",
  "createdAt": 1797415105.7685287,
  "id": "as-000000000003",
  "ipAddressType": "IPV4",
  "name": "office-network",
  "dnsViewId": "dnsv-000000000002",
  "protocol": "DOH",
  "status": "CREATING",
  "updatedAt": 1797415105.7685287
}
```

### 4. CreateFirewallDomainList

**Request**

```http
POST /firewall-domain-lists/gr-000000000001 HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "blocked",
  "clientToken": "docs-demo-4"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 280
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "arn": "arn:aws:route53globalresolver:us-east-1:000000000000:firewall-domain-list/fdl-000000000004",
  "globalResolverId": "gr-000000000001",
  "createdAt": 1797415105.7733033,
  "domainCount": 0,
  "id": "fdl-000000000004",
  "name": "blocked",
  "status": "CREATING",
  "updatedAt": 1797415105.7733033
}
```

### 5. UpdateFirewallDomains

**Request**

```http
PATCH /firewall-domain-lists/fdl-000000000004/domains HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "operation": "ADD",
  "domains": [
    "malware.example.com"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 62
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "id": "fdl-000000000004",
  "name": "blocked",
  "status": "UPDATING"
}
```

### 6. CreateFirewallRule

**Request**

```http
POST /firewall-rules HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 184
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "dnsViewId": "dnsv-000000000002",
  "name": "block-listed",
  "action": "BLOCK",
  "blockResponse": "NXDOMAIN",
  "firewallDomainListId": "fdl-000000000004",
  "priority": 100,
  "clientToken": "docs-demo-5"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 265
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "action": "BLOCK",
  "blockResponse": "NXDOMAIN",
  "createdAt": 1797415105.7829065,
  "firewallDomainListId": "fdl-000000000004",
  "id": "fr-000000000005",
  "name": "block-listed",
  "priority": 100,
  "dnsViewId": "dnsv-000000000002",
  "status": "CREATING",
  "updatedAt": 1797415105.7829065
}
```

### 7. GetFirewallRule

**Request**

```http
GET /firewall-rules/fr-000000000005 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 265
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "action": "BLOCK",
  "blockResponse": "NXDOMAIN",
  "createdAt": 1797415105.7829065,
  "firewallDomainListId": "fdl-000000000004",
  "id": "fr-000000000005",
  "name": "block-listed",
  "priority": 100,
  "dnsViewId": "dnsv-000000000002",
  "status": "CREATING",
  "updatedAt": 1797415105.7829065
}
```

### 8. GetGlobalResolver

**Request**

```http
GET /global-resolver/gr-000000000001 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 452
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "id": "gr-000000000001",
  "arn": "arn:aws:route53globalresolver:us-east-1:000000000000:global-resolver/gr-000000000001",
  "clientToken": "docs-demo-1",
  "dnsName": "gr-000000000001.resolver.route53globalresolver.aws",
  "name": "docs-demo",
  "regions": [
    "us-east-1",
    "eu-west-1"
  ],
  "createdAt": 1797415105.7558322,
  "updatedAt": 1797415105.7558322,
  "status": "CREATING",
  "ipv4Addresses": [
    "198.18.0.2",
    "198.18.0.3"
  ],
  "ipAddressType": "IPV4",
  "publicIpStatus": "ENABLED_RESERVED"
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 53 operations, 4 accepted the placeholder call, 24 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AssociateHostedZone

Associates a Route 53 private hosted zone with a Route 53 Global Resolver resource.

```http
POST /hosted-zone-associations/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:route53globalresolver:us-east-1:000000000000:example/example",
  "name": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 120
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation AssociateHostedZone is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### BatchCreateFirewallRule

Creates multiple DNS firewall rules in a single operation.

```http
POST /firewall-rules/batch-create HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "firewallRules": [
    {
      "action": "ALLOW",
      "clientToken": "example",
      "name": "example",
      "dnsViewId": "example"
    }
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 124
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation BatchCreateFirewallRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### BatchDeleteFirewallRule

Deletes multiple DNS firewall rules in a single operation.

```http
POST /firewall-rules/batch-delete HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "firewallRules": [
    {
      "firewallRuleId": "example"
    }
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 124
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation BatchDeleteFirewallRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### BatchUpdateFirewallRule

Updates multiple DNS firewall rules in a single operation.

```http
POST /firewall-rules/batch-update HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "firewallRules": [
    {
      "firewallRuleId": "example"
    }
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 124
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation BatchUpdateFirewallRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateAccessSource

Creates an access source for a DNS view.

```http
POST /access-sources HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "dnsViewId": "example",
  "protocol": "DO53"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 102
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No DnsView found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-createaccesssource) for a successful call.

### CreateAccessToken

Creates an access token for a DNS view.

```http
POST /tokens/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 118
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateAccessToken is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateCoreNetworkEndpoint

Creates a core network endpoint, which enables DNS resolution for Amazon Web Services Cloud WAN core network segments.

```http
POST /core-network-endpoints HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 177
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "coreNetworkArn": "arn:aws:route53globalresolver:us-east-1:000000000000:example/example",
  "globalResolverId": "example",
  "ipAddresses": [
    {
      "dnsLabel": "example",
      "regionScope": "ALL"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 235
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ValidationException",
  "message": "ipAddresses[0]: must carry ipv4Address, ipv6Address or both",
  "reason": "FIELD_VALIDATION_FAILED",
  "fieldList": [
    {
      "name": "ipAddresses[0]",
      "message": "must carry ipv4Address, ipv6Address or both"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateDNSView

Creates a DNS view within a Route 53 Global Resolver.

```http
POST /dns-views/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 109
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No GlobalResolver found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#2-creatednsview) for a successful call.

### CreateFirewallDomainList

Creates a firewall domain list.

```http
POST /firewall-domain-lists/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 109
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No GlobalResolver found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-createfirewalldomainlist) for a successful call.

### CreateFirewallRule

Creates a DNS firewall rule.

```http
POST /firewall-rules HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "action": "ALLOW",
  "name": "example",
  "dnsViewId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 158
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ValidationException",
  "message": "[GR-ERR04003] Input should contain exactly one of FirewallDomainListId or DnsAdvancedProtection.",
  "reason": "OTHER"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-createfirewallrule) for a successful call.

### CreateGlobalResolver

Creates a new Route 53 Global Resolver instance.

```http
POST /global-resolver HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "regions": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 231
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ValidationException",
  "message": "regions: \"example\" is not an Amazon Web Services Region",
  "reason": "FIELD_VALIDATION_FAILED",
  "fieldList": [
    {
      "name": "regions",
      "message": "\"example\" is not an Amazon Web Services Region"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-createglobalresolver) for a successful call.

### DeleteAccessSource

Deletes an access source.

```http
DELETE /access-sources/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 107
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No AccessSource found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteAccessToken

Deletes an access token.

```http
DELETE /tokens/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 118
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteAccessToken is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteCoreNetworkEndpoint

Deletes a core network endpoint.

```http
DELETE /core-network-endpoints/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 114
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No CoreNetworkEndpoint found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDNSView

Deletes a DNS view.

```http
DELETE /dns-views/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 114
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteDNSView is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteFirewallDomainList

Deletes a firewall domain list.

```http
DELETE /firewall-domain-lists/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 113
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No FirewallDomainList found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFirewallRule

Deletes a DNS firewall rule.

```http
DELETE /firewall-rules/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 119
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteFirewallRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteGlobalResolver

Deletes a Route 53 Global Resolver instance.

```http
DELETE /global-resolver/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 109
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No GlobalResolver found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisableDNSView

Disables a DNS view, preventing it from serving DNS queries.

```http
PATCH /dns-views/example/disable HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 115
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation DisableDNSView is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DisassociateHostedZone

Disassociates a Route 53 private hosted zone from a Route 53 Global Resolver resource.

```http
DELETE /hosted-zone-associations/hosted-zone/example/resource-arn/arn%3Aaws%3Aroute53globalresolver%3Aus-east-1%3A000000000000%3Aexample/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 123
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation DisassociateHostedZone is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### EnableDNSView

Enables a disabled DNS view, allowing it to serve DNS queries again.

```http
PATCH /dns-views/example/enable HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 114
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation EnableDNSView is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetAccessSource

Retrieves information about an access source.

```http
GET /access-sources/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 107
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No AccessSource found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetAccessToken

Retrieves information about an access token.

```http
GET /tokens/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 115
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetAccessToken is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetCoreNetworkEndpoint

Retrieves information about a core network endpoint.

```http
GET /core-network-endpoints/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 114
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No CoreNetworkEndpoint found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDNSView

Retrieves information about a DNS view.

```http
GET /dns-views/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 102
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No DnsView found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFirewallDomainList

Retrieves information about a firewall domain list.

```http
GET /firewall-domain-lists/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 113
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No FirewallDomainList found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFirewallRule

Retrieves information about a DNS firewall rule.

```http
GET /firewall-rules/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 102
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR04500] No FirewallRule found with ID example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-getfirewallrule) for a successful call.

### GetGlobalResolver

Retrieves information about a Route 53 Global Resolver instance.

```http
GET /global-resolver/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 109
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No GlobalResolver found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#8-getglobalresolver) for a successful call.

### GetHostedZoneAssociation

Retrieves information about a hosted zone association.

```http
GET /hosted-zone-associations/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 125
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetHostedZoneAssociation is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetManagedFirewallDomainList

Retrieves information about an Amazon Web Services-managed firewall domain list.

```http
GET /managed-firewall-domain-lists/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 129
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetManagedFirewallDomainList is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ImportFirewallDomains

Imports a list of domains from an Amazon S3 file into a firewall domain list.

```http
PATCH /firewall-domain-lists/example/domains/s3_file_url HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "domainFileUrl": "example",
  "operation": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 122
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation ImportFirewallDomains is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListAccessSources

Lists all access sources with pagination support.

```http
GET /access-sources HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 341
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "accessSources": [
    {
      "arn": "arn:aws:route53globalresolver:us-east-1:000000000000:access-source/as-000000000003",
      "cidr": "203.0.113.0/24",
      "createdAt": 1797415105.7685287,
      "id": "as-000000000003",
      "ipAddressType": "IPV4",
      "name": "office-network",
      "dnsViewId": "dnsv-000000000002",
      "protocol": "DOH",
      "status": "CREATING",
      "updatedAt": 1797415105.7685287
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListAccessTokens

Lists all access tokens for a DNS view with pagination support.

```http
GET /tokens/dns-view/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 117
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListAccessTokens is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListCoreNetworkEndpoints

Lists the core network endpoints in your Amazon Web Services account, with pagination support.

```http
GET /core-network-endpoints HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 27
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "coreNetworkEndpoints": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListDNSViews

Lists all DNS views for a Route 53 Global Resolver with pagination support.

```http
GET /dns-views/resolver/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 104
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR02300] No GlobalResolver found with ID example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListFirewallDomainLists

Lists all firewall domain lists for a Route 53 Global Resolver with pagination support.

```http
GET /firewall-domain-lists HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 290
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "firewallDomainLists": [
    {
      "arn": "arn:aws:route53globalresolver:us-east-1:000000000000:firewall-domain-list/fdl-000000000004",
      "globalResolverId": "gr-000000000001",
      "createdAt": 1797415105.7733033,
      "id": "fdl-000000000004",
      "name": "blocked",
      "status": "UPDATING",
      "updatedAt": 1797415105.7769823
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListFirewallDomains

Lists all the domains in DNS Firewall domain list you have created.

```http
GET /firewall-domain-lists/example/domains HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 113
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No FirewallDomainList found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListFirewallRules

Lists all DNS firewall rules for a DNS view with pagination support.

```http
GET /firewall-rules?dnsview_id=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 101
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ValidationException",
  "message": "cannot read a list from a single HTTP-bound string value"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListGlobalResolvers

Lists all Route 53 Global Resolver instances in your account with pagination support.

```http
GET /global-resolver HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 474
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "globalResolvers": [
    {
      "id": "gr-000000000001",
      "arn": "arn:aws:route53globalresolver:us-east-1:000000000000:global-resolver/gr-000000000001",
      "clientToken": "docs-demo-1",
      "dnsName": "gr-000000000001.resolver.route53globalresolver.aws",
      "name": "docs-demo",
      "regions": [
        "us-east-1",
        "eu-west-1"
      ],
      "createdAt": 1797415105.7558322,
      "updatedAt": 1797415105.7558322,
      "status": "CREATING",
      "ipv4Addresses": [
        "198.18.0.2",
        "198.18.0.3"
      ],
      "ipAddressType": "IPV4",
… (4 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListHostedZoneAssociations

Lists hosted zone associations with pagination support.

```http
GET /hosted-zone-associations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 127
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListHostedZoneAssociations is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListManagedFirewallDomainLists

Returns a paginated list of the Amazon Web Services Managed DNS Lists and the categories for DNS Firewall.

```http
GET /list-managed-firewall-domain-lists/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 131
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListManagedFirewallDomainLists is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListSharedDNSViews

Lists the DNS views that have been shared with your Amazon Web Services account through Amazon Web Services Resource Access Manager (Amazon Web Services RAM), with pagination support.

```http
GET /shared-dns-views HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 119
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListSharedDNSViews is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListTagsForResource

Lists the tags associated with a Route 53 Global Resolver resource.

```http
POST /get-all-tags HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:route53globalresolver:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 306
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ValidationException",
  "message": "Invalid ARN format: arn:aws:route53globalresolver:us-east-1:000000000000:example/example",
  "reason": "FIELD_VALIDATION_FAILED",
  "fieldList": [
    {
      "name": "resourceArn",
      "message": "Invalid ARN format: arn:aws:route53globalresolver:us-east-1:000000000000:example/example"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TagResource

Adds or updates tags for a Route 53 Global Resolver resource.

```http
POST /tag-resource HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:route53globalresolver:us-east-1:000000000000:example/example",
  "tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 306
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ValidationException",
  "message": "Invalid ARN format: arn:aws:route53globalresolver:us-east-1:000000000000:example/example",
  "reason": "FIELD_VALIDATION_FAILED",
  "fieldList": [
    {
      "name": "resourceArn",
      "message": "Invalid ARN format: arn:aws:route53globalresolver:us-east-1:000000000000:example/example"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UntagResource

Removes tags from a Route 53 Global Resolver resource.

```http
POST /untag-resource HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:route53globalresolver:us-east-1:000000000000:example/example",
  "tagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 306
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ValidationException",
  "message": "Invalid ARN format: arn:aws:route53globalresolver:us-east-1:000000000000:example/example",
  "reason": "FIELD_VALIDATION_FAILED",
  "fieldList": [
    {
      "name": "resourceArn",
      "message": "Invalid ARN format: arn:aws:route53globalresolver:us-east-1:000000000000:example/example"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateAccessSource

Updates the configuration of an access source.

```http
PATCH /access-sources/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 107
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No AccessSource found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateAccessToken

Updates the configuration of an access token.

```http
PATCH /tokens/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095825Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 118
date: Wed, 16 Dec 2026 09:58:25 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateAccessToken is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateCoreNetworkEndpoint

Updates the configuration of a core network endpoint.

```http
PATCH /core-network-endpoints/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 114
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "[GR-ERR00309] No CoreNetworkEndpoint found with the ID: example"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDNSView

Updates the configuration of a DNS view.

```http
PATCH /dns-views/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 114
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateDNSView is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateFirewallDomains

Updates a DNS Firewall domain list from an array of specified domains.

```http
PATCH /firewall-domain-lists/example/domains HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "domains": [
    "example"
  ],
  "operation": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 209
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ValidationException",
  "message": "operation: must be one of ADD, REMOVE, REPLACE",
  "reason": "FIELD_VALIDATION_FAILED",
  "fieldList": [
    {
      "name": "operation",
      "message": "must be one of ADD, REMOVE, REPLACE"
    }
  ]
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-updatefirewalldomains) for a successful call.

### UpdateFirewallRule

Updates the configuration of a DNS firewall rule.

```http
PATCH /firewall-rules/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "clientToken": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 119
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateFirewallRule is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateGlobalResolver

Updates the configuration of a Route 53 Global Resolver instance.

```http
PATCH /global-resolver/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 121
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateGlobalResolver is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateHostedZoneAssociation

Updates the configuration of a hosted zone association.

```http
PATCH /hosted-zone-associations/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53globalresolver/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 128
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateHostedZoneAssociation is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.
