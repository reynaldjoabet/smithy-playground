# Amazon Route 53 Resolver

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `Route53Resolver`
- **sigv4 signing name:** `route53resolver`
- **Endpoint prefix:** `route53resolver`
- **ARN namespace:** `route53resolver`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `route53resolver`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListFirewallRuleGroups`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:route53resolver" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: Route53Resolver.ListFirewallRuleGroups' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Block a domain with DNS Firewall: a domain list, a rule group with a blocking rule, and the group associated with the emulator's default VPC. Then undo it all. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateFirewallDomainList

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.CreateFirewallDomainList
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo-blocked",
  "CreatorRequestId": "docs-demo-1"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 398
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallDomainList": {
    "Id": "rslvr-fdl-910a2dec89025cc1",
    "Arn": "arn:aws:route53resolver:us-east-1:000000000000:firewall-domain-list/rslvr-fdl-910a2dec89025cc1",
    "Name": "docs-demo-blocked",
    "DomainCount": 0,
    "Status": "COMPLETE",
    "StatusMessage": "Created Firewall Domain List",
    "CreatorRequestId": "docs-demo-1",
    "CreationTime": "2026-12-16T09:58:26.655175Z",
    "ModificationTime": "2026-12-16T09:58:26.655175Z"
  }
}
```

### 2. UpdateFirewallDomains

Wildcards cover every subdomain.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.UpdateFirewallDomains
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallDomainListId": "rslvr-fdl-910a2dec89025cc1",
  "Operation": "ADD",
  "Domains": [
    "malware.example.com",
    "*.tracker.example.net"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 129
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "Id": "rslvr-fdl-910a2dec89025cc1",
  "Name": "docs-demo-blocked",
  "Status": "COMPLETE",
  "StatusMessage": "Created Firewall Domain List"
}
```

### 3. CreateFirewallRuleGroup

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.CreateFirewallRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo",
  "CreatorRequestId": "docs-demo-2"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 437
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallRuleGroup": {
    "Id": "rslvr-frg-975835de1c9756ce",
    "Arn": "arn:aws:route53resolver:us-east-1:000000000000:firewall-rule-group/rslvr-frg-975835de1c9756ce",
    "Name": "docs-demo",
    "RuleCount": 0,
    "Status": "COMPLETE",
    "StatusMessage": "Created Firewall Rule Group",
    "OwnerId": "000000000000",
    "CreatorRequestId": "docs-demo-2",
    "ShareStatus": "NOT_SHARED",
    "CreationTime": "2026-12-16T09:58:26.664052Z",
    "ModificationTime": "2026-12-16T09:58:26.664052Z"
  }
}
```

### 4. CreateFirewallRule

Queries for the listed domains get `NXDOMAIN`, as if they didn't exist.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.CreateFirewallRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 218
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "block-listed",
  "CreatorRequestId": "docs-demo-3",
  "FirewallRuleGroupId": "rslvr-frg-975835de1c9756ce",
  "FirewallDomainListId": "rslvr-fdl-910a2dec89025cc1",
  "Priority": 100,
  "Action": "BLOCK",
  "BlockResponse": "NXDOMAIN"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 392
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallRule": {
    "FirewallRuleGroupId": "rslvr-frg-975835de1c9756ce",
    "FirewallDomainListId": "rslvr-fdl-910a2dec89025cc1",
    "Name": "block-listed",
    "Priority": 100,
    "Action": "BLOCK",
    "BlockResponse": "NXDOMAIN",
    "CreatorRequestId": "docs-demo-3",
    "CreationTime": "2026-12-16T09:58:26.669079Z",
    "ModificationTime": "2026-12-16T09:58:26.669079Z",
    "FirewallDomainRedirectionAction": "INSPECT_REDIRECTION_DOMAIN"
  }
}
```

### 5. AssociateFirewallRuleGroup

The rules now apply to every DNS query from the VPC.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.AssociateFirewallRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo",
  "CreatorRequestId": "docs-demo-4",
  "FirewallRuleGroupId": "rslvr-frg-975835de1c9756ce",
  "VpcId": "vpc-00000000000000001",
  "Priority": 101
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 547
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallRuleGroupAssociation": {
    "Id": "rslvr-frgassoc-1d0b14e4db018fed",
    "Arn": "arn:aws:route53resolver:us-east-1:000000000000:firewall-rule-group-association/rslvr-frgassoc-1d0b14e4db018fed",
    "FirewallRuleGroupId": "rslvr-frg-975835de1c9756ce",
    "VpcId": "vpc-00000000000000001",
    "Name": "docs-demo",
    "Priority": 101,
    "MutationProtection": "DISABLED",
    "Status": "UPDATING",
    "StatusMessage": "Creating Firewall Rule Group Association",
    "CreatorRequestId": "docs-demo-4",
    "CreationTime": "2026-12-16T09:58:26.672802Z",
    "ModificationTime": "2026-12-16T09:58:26.672802Z"
  }
}
```

### 6. ListFirewallRules

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListFirewallRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupId": "rslvr-frg-975835de1c9756ce"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 395
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallRules": [
    {
      "FirewallRuleGroupId": "rslvr-frg-975835de1c9756ce",
      "FirewallDomainListId": "rslvr-fdl-910a2dec89025cc1",
      "Name": "block-listed",
      "Priority": 100,
      "Action": "BLOCK",
      "BlockResponse": "NXDOMAIN",
      "CreatorRequestId": "docs-demo-3",
      "CreationTime": "2026-12-16T09:58:26.669079Z",
      "ModificationTime": "2026-12-16T09:58:26.669079Z",
      "FirewallDomainRedirectionAction": "INSPECT_REDIRECTION_DOMAIN"
    }
  ]
}
```

### 7. DisassociateFirewallRuleGroup

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DisassociateFirewallRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupAssociationId": "rslvr-frgassoc-1d0b14e4db018fed"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 547
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallRuleGroupAssociation": {
    "Id": "rslvr-frgassoc-1d0b14e4db018fed",
    "Arn": "arn:aws:route53resolver:us-east-1:000000000000:firewall-rule-group-association/rslvr-frgassoc-1d0b14e4db018fed",
    "FirewallRuleGroupId": "rslvr-frg-975835de1c9756ce",
    "VpcId": "vpc-00000000000000001",
    "Name": "docs-demo",
    "Priority": 101,
    "MutationProtection": "DISABLED",
    "Status": "DELETING",
    "StatusMessage": "Deleting Firewall Rule Group Association",
    "CreatorRequestId": "docs-demo-4",
    "CreationTime": "2026-12-16T09:58:26.672802Z",
    "ModificationTime": "2026-12-16T09:58:26.681366Z"
  }
}
```

### 8. DeleteFirewallRule

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DeleteFirewallRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupId": "rslvr-frg-975835de1c9756ce",
  "FirewallDomainListId": "rslvr-fdl-910a2dec89025cc1"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 392
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallRule": {
    "FirewallRuleGroupId": "rslvr-frg-975835de1c9756ce",
    "FirewallDomainListId": "rslvr-fdl-910a2dec89025cc1",
    "Name": "block-listed",
    "Priority": 100,
    "Action": "BLOCK",
    "BlockResponse": "NXDOMAIN",
    "CreatorRequestId": "docs-demo-3",
    "CreationTime": "2026-12-16T09:58:26.669079Z",
    "ModificationTime": "2026-12-16T09:58:26.669079Z",
    "FirewallDomainRedirectionAction": "INSPECT_REDIRECTION_DOMAIN"
  }
}
```

### 9. DeleteFirewallRuleGroup

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DeleteFirewallRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupId": "rslvr-frg-975835de1c9756ce"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 436
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallRuleGroup": {
    "Id": "rslvr-frg-975835de1c9756ce",
    "Arn": "arn:aws:route53resolver:us-east-1:000000000000:firewall-rule-group/rslvr-frg-975835de1c9756ce",
    "Name": "docs-demo",
    "RuleCount": 0,
    "Status": "COMPLETE",
    "StatusMessage": "Finished rule group update",
    "OwnerId": "000000000000",
    "CreatorRequestId": "docs-demo-2",
    "ShareStatus": "NOT_SHARED",
    "CreationTime": "2026-12-16T09:58:26.664052Z",
    "ModificationTime": "2026-12-16T09:58:26.684379Z"
  }
}
```

### 10. DeleteFirewallDomainList

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DeleteFirewallDomainList
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallDomainListId": "rslvr-fdl-910a2dec89025cc1"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 403
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallDomainList": {
    "Id": "rslvr-fdl-910a2dec89025cc1",
    "Arn": "arn:aws:route53resolver:us-east-1:000000000000:firewall-domain-list/rslvr-fdl-910a2dec89025cc1",
    "Name": "docs-demo-blocked",
    "DomainCount": 2,
    "Status": "DELETING",
    "StatusMessage": "Deleting the Firewall Domain List",
    "CreatorRequestId": "docs-demo-1",
    "CreationTime": "2026-12-16T09:58:26.655175Z",
    "ModificationTime": "2026-12-16T09:58:26.692549Z"
  }
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 73 operations, 20 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AssociateFirewallRuleGroup

Associates a FirewallRuleGroup with a VPC, to provide DNS filtering for the VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.AssociateFirewallRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CreatorRequestId": "example",
  "FirewallRuleGroupId": "example",
  "VpcId": "example",
  "Priority": 1,
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 150
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ValidationException",
  "Message": "[RSLVR-02017] The priority value you provided is reserved. Provide a number between \"100\" and \"9900\"."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-associatefirewallrulegroup) for a successful call.

### AssociateResolverEndpointIpAddress

Adds IP addresses to an inbound or an outbound Resolver endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.AssociateResolverEndpointIpAddress
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverEndpointId": "example",
  "IpAddress": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 124
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "InvalidParameterException",
  "Message": "[RSLVR-00403] Subnet ID cannot be empty.",
  "FieldName": "IpAddress.SubnetId"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AssociateResolverQueryLogConfig

Associates an Amazon VPC with a specified query logging configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.AssociateResolverQueryLogConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverQueryLogConfigId": "example",
  "ResourceId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 86
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "InvalidParameterException",
  "Message": "The vpc ID 'example' does not exist"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### AssociateResolverRule

Associates a Resolver rule with a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.AssociateResolverRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverRuleId": "example",
  "VPCId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 86
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "InvalidParameterException",
  "Message": "The vpc ID 'example' does not exist"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### BatchCreateFirewallRule

Creates multiple DNS Firewall rules in the specified rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.BatchCreateFirewallRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CreateFirewallRuleEntries": [
    {
      "CreatorRequestId": "example",
      "FirewallRuleGroupId": "example",
      "Priority": 1,
      "Action": "ALLOW",
      "Name": "example"
    }
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 325
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "CreatedFirewallRules": [],
  "CreateErrors": [
    {
      "FirewallRule": {
        "CreatorRequestId": "example",
        "FirewallRuleGroupId": "example",
        "Priority": 1,
        "Action": "ALLOW",
        "Name": "example"
      },
      "Code": "ValidationException",
      "Message": "Exactly one of FirewallDomainListId, DnsThreatProtection and FirewallRuleType identifies the rule's match source"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### BatchDeleteFirewallRule

Deletes multiple DNS Firewall rules from the specified rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.BatchDeleteFirewallRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "DeleteFirewallRuleEntries": [
    {
      "FirewallRuleGroupId": "example"
    }
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 203
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "DeletedFirewallRules": [],
  "DeleteErrors": [
    {
      "FirewallRule": {
        "FirewallRuleGroupId": "example"
      },
      "Code": "ResourceNotFoundException",
      "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\"."
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### BatchUpdateFirewallRule

Updates multiple DNS Firewall rules in the specified rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.BatchUpdateFirewallRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UpdateFirewallRuleEntries": [
    {
      "FirewallRuleGroupId": "example"
    }
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 203
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "UpdatedFirewallRules": [],
  "UpdateErrors": [
    {
      "FirewallRule": {
        "FirewallRuleGroupId": "example"
      },
      "Code": "ResourceNotFoundException",
      "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\"."
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateFirewallDomainList

Creates an empty firewall domain list for use in DNS Firewall rules.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.CreateFirewallDomainList
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CreatorRequestId": "example",
  "Name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 384
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallDomainList": {
    "Id": "rslvr-fdl-6e73e372e2338aca",
    "Arn": "arn:aws:route53resolver:us-east-1:000000000000:firewall-domain-list/rslvr-fdl-6e73e372e2338aca",
    "Name": "example",
    "DomainCount": 0,
    "Status": "COMPLETE",
    "StatusMessage": "Created Firewall Domain List",
    "CreatorRequestId": "example",
    "CreationTime": "2026-12-16T09:58:26.754175Z",
    "ModificationTime": "2026-12-16T09:58:26.754175Z"
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateFirewallRule

Creates a single DNS Firewall rule in the specified rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.CreateFirewallRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CreatorRequestId": "example",
  "FirewallRuleGroupId": "example",
  "Priority": 1,
  "Action": "ALLOW",
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 157
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ValidationException",
  "Message": "Exactly one of FirewallDomainListId, DnsThreatProtection and FirewallRuleType identifies the rule's match source"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-createfirewallrule) for a successful call.

### CreateFirewallRuleGroup

Creates an empty DNS Firewall rule group for filtering DNS network traffic in a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.CreateFirewallRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CreatorRequestId": "example",
  "Name": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 431
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallRuleGroup": {
    "Id": "rslvr-frg-63033b0ca389c35a",
    "Arn": "arn:aws:route53resolver:us-east-1:000000000000:firewall-rule-group/rslvr-frg-63033b0ca389c35a",
    "Name": "example",
    "RuleCount": 0,
    "Status": "COMPLETE",
    "StatusMessage": "Created Firewall Rule Group",
    "OwnerId": "000000000000",
    "CreatorRequestId": "example",
    "ShareStatus": "NOT_SHARED",
    "CreationTime": "2026-12-16T09:58:26.762181Z",
    "ModificationTime": "2026-12-16T09:58:26.762181Z"
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateOutpostResolver

Creates a Route 53 Resolver on an Outpost.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.CreateOutpostResolver
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CreatorRequestId": "example",
  "Name": "example",
  "PreferredInstanceType": "example",
  "OutpostArn": "arn:aws:route53resolver:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 310
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'arn:aws:route53resolver:us-east-1:000000000000:example/example' at 'outpostArn' failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws([a-z-]+)?:outposts:[a-z\\d-]+:\\d{12}:outpost/op-[a-f0-9]{17}$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateResolverEndpoint

Creates a Resolver endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.CreateResolverEndpoint
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CreatorRequestId": "example",
  "SecurityGroupIds": [
    "example"
  ],
  "Direction": "INBOUND",
  "IpAddresses": [
    {
      "SubnetId": "example"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 187
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value '1 items' at 'ipAddresses' failed to satisfy constraint: Member must have length greater than or equal to 2"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### CreateResolverQueryLogConfig

Creates a Resolver query logging configuration, which defines where you want Resolver to save DNS query logs that originate in your VPCs.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.CreateResolverQueryLogConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "example",
  "DestinationArn": "arn:aws:route53resolver:us-east-1:000000000000:example/example",
  "CreatorRequestId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 288
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "InvalidParameterException",
  "Message": "Invalid destination ARN \"arn:aws:route53resolver:us-east-1:000000000000:example/example\": query logs can be sent only to an S3 bucket, a CloudWatch Logs log group or a Kinesis Data Firehose delivery stream.",
  "FieldName": "DestinationArn"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreateResolverRule

For DNS queries that originate in your VPCs, specifies which Resolver endpoint the queries pass through, one domain name that you want to forward to your network, and the IP addresses of the DNS resolvers in your network.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.CreateResolverRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "CreatorRequestId": "example",
  "RuleType": "FORWARD"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 142
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "InvalidRequestException",
  "Message": "[RSLVR-00706] Resolver endpoint ID and target IP are required for FORWARD type resolver rule."
}
```

`400` `InvalidRequestException`: the placeholder values failed the operation's input validation.

### DeleteFirewallDomainList

Deletes the specified domain list.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DeleteFirewallDomainList
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallDomainListId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 197
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c2-69404702a6b9c83b8d85a580\"",
  "ResourceType": "FirewallDomainList"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#10-deletefirewalldomainlist) for a successful call.

### DeleteFirewallRule

Deletes the specified firewall rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DeleteFirewallRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 196
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c2-37e34d01a58cf619dca7d832\"",
  "ResourceType": "FirewallRuleGroup"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#8-deletefirewallrule) for a successful call.

### DeleteFirewallRuleGroup

Deletes the specified firewall rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DeleteFirewallRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 196
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c2-6ea84b5894739d3fb3ccf06b\"",
  "ResourceType": "FirewallRuleGroup"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#9-deletefirewallrulegroup) for a successful call.

### DeleteOutpostResolver

Deletes a Resolver on the Outpost.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DeleteOutpostResolver
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Id": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 2
date: Wed, 16 Dec 2026 09:58:26 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteResolverEndpoint

Deletes a Resolver endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DeleteResolverEndpoint
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverEndpointId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 152
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-00501] Resolver endpoint with ID \"example\" does not exist.",
  "ResourceType": "ResolverEndpoint"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteResolverQueryLogConfig

Deletes a query logging configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DeleteResolverQueryLogConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverQueryLogConfigId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 211
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-01601] The specified query logging configuration doesn't exist. Trace Id: \"1-6b2260c2-0fe0470cacffc6c669e5e15f\"",
  "ResourceType": "ResolverQueryLogConfig"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteResolverRule

Deletes a Resolver rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DeleteResolverRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverRuleId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 144
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-00703] Resolver rule with ID \"example\" does not exist.",
  "ResourceType": "ResolverRule"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisassociateFirewallRuleGroup

Disassociates a FirewallRuleGroup from a VPC, to remove DNS filtering from the VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DisassociateFirewallRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupAssociationId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 207
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c2-e136416abe8fc1a63c368766\"",
  "ResourceType": "FirewallRuleGroupAssociation"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-disassociatefirewallrulegroup) for a successful call.

### DisassociateResolverEndpointIpAddress

Removes IP addresses from an inbound or an outbound Resolver endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DisassociateResolverEndpointIpAddress
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverEndpointId": "example",
  "IpAddress": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 153
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "InvalidParameterException",
  "Message": "IpAddress must identify the IP address to remove by IpId, Ip, Ipv6 or SubnetId",
  "FieldName": "IpAddress"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DisassociateResolverQueryLogConfig

Disassociates a VPC from a query logging configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DisassociateResolverQueryLogConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverQueryLogConfigId": "example",
  "ResourceId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 234
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-01602] The specified query logging configuration association doesn't exist. Trace Id: \"1-6b2260c2-54e347b096d8c7b1e43a83e9\"",
  "ResourceType": "ResolverQueryLogConfigAssociation"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisassociateResolverRule

Removes the association between a specified Resolver rule and a specified VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.DisassociateResolverRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "VPCId": "example",
  "ResolverRuleId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 201
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-00800] Resolver Rule Association between Resolver Rule \"example\" and VPC \"example\" does not exist.",
  "ResourceType": "ResolverRuleAssociation"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFirewallConfig

Retrieves the configuration of the firewall behavior provided by DNS Firewall for a single VPC from Amazon Virtual Private Cloud (Amazon VPC).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetFirewallConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 161
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c2-dde5450e9859ad9c34db6526\""
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFirewallDomainList

Retrieves the specified firewall domain list.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetFirewallDomainList
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallDomainListId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 197
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c2-93a04044948fbc6be9fbce24\"",
  "ResourceType": "FirewallDomainList"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFirewallRuleGroup

Retrieves the specified firewall rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetFirewallRuleGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 196
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c2-a0d54ae09050874c52f6e985\"",
  "ResourceType": "FirewallRuleGroup"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFirewallRuleGroupAssociation

Retrieves a firewall rule group association, which enables DNS filtering for a VPC with one rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetFirewallRuleGroupAssociation
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupAssociationId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 207
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c2-6f9749feaba0b9fdbcdadc5e\"",
  "ResourceType": "FirewallRuleGroupAssociation"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFirewallRuleGroupPolicy

Returns the Identity and Access Management (Amazon Web Services IAM) policy for sharing the specified rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetFirewallRuleGroupPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Arn": "arn:aws:route53resolver:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 196
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c2-42184ab798626db157d46e41\"",
  "ResourceType": "FirewallRuleGroup"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOutpostResolver

Gets information about a specified Resolver on the Outpost, such as its instance count and type, name, and the current status of the Resolver.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetOutpostResolver
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Id": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 2
date: Wed, 16 Dec 2026 09:58:26 GMT

{}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetResolverConfig

Retrieves the behavior configuration of Route 53 Resolver behavior for a single VPC from Amazon Virtual Private Cloud.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetResolverConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 111
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-00913] Can’t find the resource with ID \"example\"."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResolverDnssecConfig

Gets DNSSEC validation information for a specified resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetResolverDnssecConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 140
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "AccessDeniedException",
  "Message": "[RSLVR-01803] Access to resource is denied. Trace Id: \"1-6b2260c2-5fc34199a50fcfcbc7bb342a\""
}
```

`400` `AccessDeniedException`: the request was refused by authorization.

### GetResolverEndpoint

Gets information about a specified Resolver endpoint, such as whether it's an inbound or an outbound Resolver endpoint, and the current status of the endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetResolverEndpoint
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverEndpointId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 152
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-00501] Resolver endpoint with ID \"example\" does not exist.",
  "ResourceType": "ResolverEndpoint"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResolverQueryLogConfig

Gets information about a specified Resolver query logging configuration, such as the number of VPCs that the configuration is logging queries for and the location that logs are sent to.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetResolverQueryLogConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverQueryLogConfigId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 211
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-01601] The specified query logging configuration doesn't exist. Trace Id: \"1-6b2260c2-445c466aaaaa771460f7d452\"",
  "ResourceType": "ResolverQueryLogConfig"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResolverQueryLogConfigAssociation

Gets information about a specified association between a Resolver query logging configuration and an Amazon VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetResolverQueryLogConfigAssociation
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverQueryLogConfigAssociationId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 234
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-01602] The specified query logging configuration association doesn't exist. Trace Id: \"1-6b2260c2-66d04a5cafe335584afe4215\"",
  "ResourceType": "ResolverQueryLogConfigAssociation"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResolverQueryLogConfigPolicy

Gets information about a query logging policy.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetResolverQueryLogConfigPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Arn": "arn:aws:route53resolver:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 124
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "AccessDeniedException",
  "Message": "[RSLVR-01600] Access denied Trace Id: \"1-6b2260c2-197847eeb88a10b895390e7f\""
}
```

`400` `AccessDeniedException`: the request was refused by authorization.

### GetResolverRule

Gets information about a specified Resolver rule, such as the domain name that the rule forwards DNS queries for and the ID of the outbound Resolver endpoint that the rule is associated with.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetResolverRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverRuleId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 144
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-00703] Resolver rule with ID \"example\" does not exist.",
  "ResourceType": "ResolverRule"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResolverRuleAssociation

Gets information about an association between a specified Resolver rule and a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetResolverRuleAssociation
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverRuleAssociationId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 143
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "ResolverRuleAssociation \"example\" does not Exist.",
  "ResourceType": "ResolverRuleAssociation"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResolverRulePolicy

Gets information about the Resolver rule policy for a specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.GetResolverRulePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Arn": "arn:aws:route53resolver:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 155
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "UnknownResourceException",
  "Message": "Resolver rule with ARN \"arn:aws:route53resolver:us-east-1:000000000000:example/example\" does not exist."
}
```

`400` `UnknownResourceException`.

### ImportFirewallDomains

Imports domain names from a file into a domain list, for use in a DNS firewall rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ImportFirewallDomains
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallDomainListId": "example",
  "Operation": "REPLACE",
  "DomainFileUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 96
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ValidationException",
  "Message": "[RSLVR-02038] A valid S3 URL or S3 URI is required."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListFirewallConfigs

Retrieves the firewall configurations that you have defined.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListFirewallConfigs
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 148
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallConfigs": [
    {
      "Id": "rslvr-fc-cd1614f060ae790f",
      "ResourceId": "vpc-00000000000000001",
      "OwnerId": "000000000000",
      "FirewallFailOpen": "DISABLED"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListFirewallDomainLists

Retrieves the firewall domain lists that you have defined.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListFirewallDomainLists
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 1652
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallDomainLists": [
    {
      "Id": "rslvr-fdl-fe17696f22a445f6",
      "Arn": "arn:aws:route53resolver:us-east-1:229214028842:firewall-domain-list/rslvr-fdl-fe17696f22a445f6",
      "Name": "AWSManagedDomainsMalwareDomainList",
      "CreatorRequestId": "AWSManagedDomainsMalwareDomainList",
      "ManagedOwnerName": "Route 53 Resolver DNS Firewall",
      "ManagedListType": "THREAT",
      "Category": "Malware"
    },
    {
      "Id": "rslvr-fdl-c80983a1f0284c99",
      "Arn": "arn:aws:route53resolver:us-east-1:229214028842:firewall-domain-list/rslvr-fdl-c80983a1f0284c99",
      "Name": "AWSManagedDomainsBotnetCommandandControl",
      "CreatorRequestId": "AWSManagedDomainsBotnetCommandandControl",
      "ManagedOwnerName": "Route 53 Resolver DNS Firewall",
      "ManagedListType": "THREAT",
      "Category": "Botnet/Command and Control"
    },
… (26 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListFirewallDomains

Retrieves the domains that you have defined for the specified firewall domain list.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListFirewallDomains
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallDomainListId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 197
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c2-39cf4057a34ea0f8db0638c4\"",
  "ResourceType": "FirewallDomainList"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListFirewallRuleDomains

Retrieves the domains of an AutoAllowlist firewall rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListFirewallRuleDomains
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 196
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c2-22994249b4f1ee126ccb7a71\"",
  "ResourceType": "FirewallRuleGroup"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListFirewallRuleGroupAssociations

Retrieves the firewall rule group associations that you have defined.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListFirewallRuleGroupAssociations
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 36
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallRuleGroupAssociations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListFirewallRuleGroups

Retrieves the minimal high-level information for the rule groups that you have defined.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListFirewallRuleGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 260
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallRuleGroups": [
    {
      "Id": "rslvr-frg-63033b0ca389c35a",
      "Arn": "arn:aws:route53resolver:us-east-1:000000000000:firewall-rule-group/rslvr-frg-63033b0ca389c35a",
      "Name": "example",
      "OwnerId": "000000000000",
      "CreatorRequestId": "example",
      "ShareStatus": "NOT_SHARED"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListFirewallRuleTypes

Retrieves the rule-type variants that can be used in the FirewallRuleType field of CreateFirewallRule and UpdateFirewallRule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListFirewallRuleTypes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 4926
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "FirewallRuleTypes": [
    {
      "RuleType": "FirewallAdvancedContentCategory",
      "Value": "ADULT_CONTENT",
      "DisplayName": "Adult content",
      "Description": "Matches DNS queries for domains in the Amazon Web Services-managed adult content content category."
    },
    {
      "RuleType": "FirewallAdvancedContentCategory",
      "Value": "ALCOHOL_AND_TOBACCO",
      "DisplayName": "Alcohol and tobacco",
      "Description": "Matches DNS queries for domains in the Amazon Web Services-managed alcohol and tobacco content category."
    },
    {
      "RuleType": "FirewallAdvancedContentCategory",
      "Value": "CRIMINAL_ACTIVITY",
      "DisplayName": "Criminal activity",
      "Description": "Matches DNS queries for domains in the Amazon Web Services-managed criminal activity content category."
    },
… (116 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListFirewallRules

Retrieves the firewall rules that you have defined for the specified firewall rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListFirewallRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 196
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c2-720e4081ba3eb92caf81b3fa\"",
  "ResourceType": "FirewallRuleGroup"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-listfirewallrules) for a successful call.

### ListOutpostResolvers

Lists all the Resolvers on Outposts that were created using the current Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListOutpostResolvers
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 23
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "OutpostResolvers": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResolverConfigs

Retrieves the Resolver configurations that you have defined.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListResolverConfigs
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 150
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "ResolverConfigs": [
    {
      "Id": "rslvr-rc-b2366ddda475308f0",
      "ResourceId": "vpc-00000000000000001",
      "OwnerId": "000000000000",
      "AutodefinedReverse": "ENABLED"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResolverDnssecConfigs

Lists the configurations for DNSSEC validation that are associated with the current Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListResolverDnssecConfigs
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 28
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "ResolverDnssecConfigs": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResolverEndpointIpAddresses

Gets the IP addresses for a specified Resolver endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListResolverEndpointIpAddresses
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverEndpointId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 152
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-00501] Resolver endpoint with ID \"example\" does not exist.",
  "ResourceType": "ResolverEndpoint"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListResolverEndpoints

Lists all the Resolver endpoints that were created using the current Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListResolverEndpoints
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 41
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "MaxResults": 100,
  "ResolverEndpoints": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResolverQueryLogConfigAssociations

Lists information about associations between Amazon VPCs and query logging configurations.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListResolverQueryLogConfigAssociations
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 79
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "TotalCount": 0,
  "TotalFilteredCount": 0,
  "ResolverQueryLogConfigAssociations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResolverQueryLogConfigs

Lists information about the specified query logging configurations.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListResolverQueryLogConfigs
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 68
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "TotalCount": 0,
  "TotalFilteredCount": 0,
  "ResolverQueryLogConfigs": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResolverRuleAssociations

Lists the associations that were created between Resolver rules and VPCs using the current Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListResolverRuleAssociations
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 48
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "MaxResults": 100,
  "ResolverRuleAssociations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResolverRules

Lists the Resolver rules that were created using the current Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListResolverRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 349
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "MaxResults": 100,
  "ResolverRules": [
    {
      "Id": "rslvr-autodefined-rr-internet-resolver",
      "CreatorRequestId": "",
      "Arn": "arn:aws:route53resolver:us-east-1::autodefined-rule/rslvr-autodefined-rr-internet-resolver",
      "DomainName": ".",
      "Status": "COMPLETE",
      "RuleType": "RECURSIVE",
      "Name": "Internet Resolver",
      "OwnerId": "Route 53 Resolver",
      "ShareStatus": "NOT_SHARED"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Lists the tags that you associated with the specified resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:route53resolver:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 111
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\"."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutFirewallRuleGroupPolicy

Attaches an Identity and Access Management (Amazon Web Services IAM) policy for sharing the rule group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.PutFirewallRuleGroupPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Arn": "arn:aws:route53resolver:us-east-1:000000000000:example/example",
  "FirewallRuleGroupPolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 259
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ValidationException",
  "Message": "[RSLVR-02035] The specified IAM policy isn't valid: \"example\". Provide a valid policy that allows a DNS Firewall rule group to be shared with another AWS account. Trace Id: \"1-6b2260c3-472a4704953d28af862add4b\""
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### PutResolverQueryLogConfigPolicy

Specifies an Amazon Web Services account that you want to share a query logging configuration with, the query logging configuration that you want to share, and the operations that you want the account to be able to perform on the configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.PutResolverQueryLogConfigPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Arn": "arn:aws:route53resolver:us-east-1:000000000000:example/example",
  "ResolverQueryLogConfigPolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 166
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "InvalidRequestException",
  "Message": "[RSLVR-00312] The specified IAM policy for sharing a query logging configuration with another AWS account is invalid."
}
```

`400` `InvalidRequestException`: the placeholder values failed the operation's input validation.

### PutResolverRulePolicy

Specifies an Amazon Web Services rule that you want to share with another account, the account that you want to share the rule with, and the operations that you want the account to be able to perform on the rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.PutResolverRulePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Arn": "arn:aws:route53resolver:us-east-1:000000000000:example/example",
  "ResolverRulePolicy": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 75
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "InvalidPolicyDocument",
  "Message": "[RSLVR-00312] Invalid Policy"
}
```

`400` `InvalidPolicyDocument`: the placeholder values failed the operation's input validation.

### TagResource

Adds one or more tags to a specified resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:route53resolver:us-east-1:000000000000:example/example",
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
content-length: 111
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\"."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagResource

Removes one or more tags from a specified resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:route53resolver:us-east-1:000000000000:example/example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 111
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\"."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateFirewallConfig

Updates the configuration of the firewall behavior provided by DNS Firewall for a single VPC from Amazon Virtual Private Cloud (Amazon VPC).

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.UpdateFirewallConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceId": "example",
  "FirewallFailOpen": "ENABLED"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 161
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c3-c5684f6c8f08346d09415ac2\""
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateFirewallDomains

Updates the firewall domain list from an array of domain specifications.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.UpdateFirewallDomains
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallDomainListId": "example",
  "Operation": "ADD",
  "Domains": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 197
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c3-3dc3459b970d783900bef542\"",
  "ResourceType": "FirewallDomainList"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#2-updatefirewalldomains) for a successful call.

### UpdateFirewallRule

Updates the specified firewall rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.UpdateFirewallRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 196
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c3-7bd04d809139836265ae1adc\"",
  "ResourceType": "FirewallRuleGroup"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateFirewallRuleGroupAssociation

Changes the association of a FirewallRuleGroup with a VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.UpdateFirewallRuleGroupAssociation
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "FirewallRuleGroupAssociationId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 207
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-02025] Can’t find the resource with ID \"example\". Trace Id: \"1-6b2260c3-038a47bbb941c98fa4d8135f\"",
  "ResourceType": "FirewallRuleGroupAssociation"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateOutpostResolver

You can use UpdateOutpostResolver to update the instance count, type, or name of a Resolver on an Outpost.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.UpdateOutpostResolver
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 16
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Id": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 139
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "Resolver on Outpost with ID \"example\" does not exist.",
  "ResourceType": "OutpostResolver"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateResolverConfig

Updates the behavior configuration of Route 53 Resolver behavior for a single VPC from Amazon Virtual Private Cloud.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.UpdateResolverConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceId": "example",
  "AutodefinedReverseFlag": "ENABLE"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 111
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-00913] Can’t find the resource with ID \"example\"."
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateResolverDnssecConfig

Updates an existing DNSSEC validation configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.UpdateResolverDnssecConfig
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceId": "example",
  "Validation": "ENABLE"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 140
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "AccessDeniedException",
  "Message": "[RSLVR-01803] Access to resource is denied. Trace Id: \"1-6b2260c3-b491426e841869d725231f17\""
}
```

`400` `AccessDeniedException`: the request was refused by authorization.

### UpdateResolverEndpoint

Updates the name, or endpoint type for an inbound or an outbound Resolver endpoint.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.UpdateResolverEndpoint
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverEndpointId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 152
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-00501] Resolver endpoint with ID \"example\" does not exist.",
  "ResourceType": "ResolverEndpoint"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateResolverRule

Updates settings for a specified Resolver rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: Route53Resolver.UpdateResolverRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095827Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53resolver/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResolverRuleId": "example",
  "Config": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 144
date: Wed, 16 Dec 2026 09:58:27 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-00703] Resolver rule with ID \"example\" does not exist.",
  "ResourceType": "ResolverRule"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
