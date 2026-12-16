# Route 53 Profiles

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Route53Profiles`
- **sigv4 signing name:** `route53profiles`
- **Endpoint prefix:** `None`
- **ARN namespace:** `route53profiles`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `route53profiles`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListProfiles`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:route53profiles" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/profiles'
```

## End-to-end walkthrough

Create a Route 53 profile, a bundle of DNS settings to share across VPCs and accounts, associate it with the emulator's default VPC, then undo it. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateProfile

**Request**

```http
POST /profile HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Name": "docs-demo",
  "ClientToken": "docs-demo-1",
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
content-type: application/json
content-length: 340
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "Profile": {
    "Id": "rp-23e88bb100000001",
    "Arn": "arn:aws:route53profiles:us-east-1:000000000000:profile/rp-23e88bb100000001",
    "Name": "docs-demo",
    "OwnerId": "000000000000",
    "Status": "COMPLETE",
    "StatusMessage": "Created Profile",
    "ShareStatus": "NOT_SHARED",
    "CreationTime": 1797415106.417,
    "ModificationTime": 1797415106.417,
    "ClientToken": "docs-demo-1"
  }
}
```

### 2. GetProfile

**Request**

```http
GET /profile/rp-23e88bb100000001 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 340
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "Profile": {
    "Id": "rp-23e88bb100000001",
    "Arn": "arn:aws:route53profiles:us-east-1:000000000000:profile/rp-23e88bb100000001",
    "Name": "docs-demo",
    "OwnerId": "000000000000",
    "Status": "COMPLETE",
    "StatusMessage": "Created Profile",
    "ShareStatus": "NOT_SHARED",
    "CreationTime": 1797415106.417,
    "ModificationTime": 1797415106.417,
    "ClientToken": "docs-demo-1"
  }
}
```

### 3. AssociateProfile

A VPC has at most one profile.

**Request**

```http
POST /profileassociation HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Name": "docs-demo-vpc",
  "ProfileId": "rp-23e88bb100000001",
  "ResourceId": "vpc-00000000000000001"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 321
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "ProfileAssociation": {
    "Id": "rpassoc-23e88bb100000002",
    "Name": "docs-demo-vpc",
    "OwnerId": "000000000000",
    "ProfileId": "rp-23e88bb100000001",
    "ResourceId": "vpc-00000000000000001",
    "Status": "COMPLETE",
    "StatusMessage": "Creating Profile Association",
    "CreationTime": 1797415106.434,
    "ModificationTime": 1797415106.434,
    "Priority": 100
  }
}
```

### 4. ListProfileAssociations

**Request**

```http
GET /profileassociations?profileId=rp-23e88bb100000001 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 323
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "ProfileAssociations": [
    {
      "Id": "rpassoc-23e88bb100000002",
      "Name": "docs-demo-vpc",
      "OwnerId": "000000000000",
      "ProfileId": "rp-23e88bb100000001",
      "ResourceId": "vpc-00000000000000001",
      "Status": "COMPLETE",
      "StatusMessage": "Created Profile Association",
      "CreationTime": 1797415106.434,
      "ModificationTime": 1797415106.434,
      "Priority": 100
    }
  ]
}
```

### 5. DisassociateProfile

**Request**

```http
DELETE /profileassociation/Profileid/rp-23e88bb100000001/resourceid/vpc-00000000000000001 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 321
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "ProfileAssociation": {
    "Id": "rpassoc-23e88bb100000002",
    "Name": "docs-demo-vpc",
    "OwnerId": "000000000000",
    "ProfileId": "rp-23e88bb100000001",
    "ResourceId": "vpc-00000000000000001",
    "Status": "DELETING",
    "StatusMessage": "Deleting Profile Association",
    "CreationTime": 1797415106.434,
    "ModificationTime": 1797415106.445,
    "Priority": 100
  }
}
```

### 6. DeleteProfile

**Request**

```http
DELETE /profile/rp-23e88bb100000001 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 341
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "Profile": {
    "Id": "rp-23e88bb100000001",
    "Arn": "arn:aws:route53profiles:us-east-1:000000000000:profile/rp-23e88bb100000001",
    "Name": "docs-demo",
    "OwnerId": "000000000000",
    "Status": "DELETING",
    "StatusMessage": "Deleting Profile",
    "ShareStatus": "NOT_SHARED",
    "CreationTime": 1797415106.417,
    "ModificationTime": 1797415106.453,
    "ClientToken": "docs-demo-1"
  }
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 17 operations, 3 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AssociateProfile

Associates a Route 53 Profiles profile with a VPC.

```http
POST /profileassociation HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ProfileId": "example",
  "ResourceId": "example",
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 134
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-05007] Can't find the resource with ID \"example\".",
  "ResourceType": "PROFILE"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-associateprofile) for a successful call.

### AssociateResourceToProfile

Associates a DNS resource configuration to a Route 53 Profile.

```http
POST /profileresourceassociation HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ProfileId": "example",
  "ResourceArn": "arn:aws:route53profiles:us-east-1:000000000000:example/example",
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 134
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-05007] Can't find the resource with ID \"example\".",
  "ResourceType": "PROFILE"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateProfile

Creates an empty Route 53 Profile.

```http
POST /profile HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Name": "example",
  "ClientToken": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 334
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "Profile": {
    "Id": "rp-23e88bb100000003",
    "Arn": "arn:aws:route53profiles:us-east-1:000000000000:profile/rp-23e88bb100000003",
    "Name": "example",
    "OwnerId": "000000000000",
    "Status": "COMPLETE",
    "StatusMessage": "Created Profile",
    "ShareStatus": "NOT_SHARED",
    "CreationTime": 1797415106.466,
    "ModificationTime": 1797415106.466,
    "ClientToken": "example"
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteProfile

Deletes the specified Route 53 Profile.

```http
DELETE /profile/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 134
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-05007] Can't find the resource with ID \"example\".",
  "ResourceType": "PROFILE"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-deleteprofile) for a successful call.

### DisassociateProfile

Dissociates a specified Route 53 Profile from the specified VPC.

```http
DELETE /profileassociation/Profileid/example/resourceid/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 170
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-05300] Can't locate the Profile ID: \"example\" or resource ID \"example\".",
  "ResourceType": "PROFILE_ASSOCIATION"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-disassociateprofile) for a successful call.

### DisassociateResourceFromProfile

Dissoaciated a specified resource, from the Route 53 Profile.

```http
DELETE /profileresourceassociation/profileid/example/resourcearn/arn%3Aaws%3Aroute53profiles%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 225
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-05300] Can't locate the Profile ID: \"example\" or resource ID \"arn:aws:route53profiles:us-east-1:000000000000:example/example\".",
  "ResourceType": "PROFILE_ASSOCIATION"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetProfile

Returns information about a specified Route 53 Profile, such as whether whether the Profile is shared, and the current status of the Profile.

```http
GET /profile/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 134
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-05007] Can't find the resource with ID \"example\".",
  "ResourceType": "PROFILE"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#2-getprofile) for a successful call.

### GetProfileAssociation

Retrieves a Route 53 Profile association for a VPC.

```http
GET /profileassociation/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 146
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-05007] Can't find the resource with ID \"example\".",
  "ResourceType": "PROFILE_ASSOCIATION"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetProfileResourceAssociation

Returns information about a specified Route 53 Profile resource association.

```http
GET /profileresourceassociation/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 164
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ValidationException",
  "Message": "[RSLVR-05200] The Profile resource association ID in your request isn't valid: \"example\". Check the ID and try again."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListProfileAssociations

Lists all the VPCs that the specified Route 53 Profile is associated with.

```http
GET /profileassociations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 26
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "ProfileAssociations": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListProfileResourceAssociations

Lists all the resource associations for the specified Route 53 Profile.

```http
GET /profileresourceassociations/profileid/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 134
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-05007] Can't find the resource with ID \"example\".",
  "ResourceType": "PROFILE"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListProfiles

Lists all the Route 53 Profiles associated with your Amazon Web Services account.

```http
GET /profiles HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 178
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "ProfileSummaries": [
    {
      "Id": "rp-23e88bb100000003",
      "Arn": "arn:aws:route53profiles:us-east-1:000000000000:profile/rp-23e88bb100000003",
      "Name": "example",
      "ShareStatus": "NOT_SHARED"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Lists the tags that you associated with the specified resource.

```http
GET /tags/arn%3Aaws%3Aroute53profiles%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 183
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ValidationException",
  "Message": "[RSLVR-05022] The ARN in your request isn't valid:\"arn:aws:route53profiles:us-east-1:000000000000:example/example\". Provide a valid ARN."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TagResource

Adds one or more tags to a specified resource.

```http
POST /tags/arn%3Aaws%3Aroute53profiles%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 183
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ValidationException",
  "Message": "[RSLVR-05022] The ARN in your request isn't valid:\"arn:aws:route53profiles:us-east-1:000000000000:example/example\". Provide a valid ARN."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UntagResource

Removes one or more tags from a specified resource.

```http
DELETE /tags/arn%3Aaws%3Aroute53profiles%3Aus-east-1%3A000000000000%3Aexample%2Fexample?tagKeys=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 183
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ValidationException",
  "Message": "[RSLVR-05022] The ARN in your request isn't valid:\"arn:aws:route53profiles:us-east-1:000000000000:example/example\". Provide a valid ARN."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateProfileAssociation

Updates the name or priority of the specified Route 53 Profile association with a VPC.

```http
PATCH /profileassociation/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 146
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "[RSLVR-05007] Can't find the resource with ID \"example\".",
  "ResourceType": "PROFILE_ASSOCIATION"
}
```

`400` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateProfileResourceAssociation

Updates the specified Route 53 Profile resourse association.

```http
PATCH /profileresourceassociation/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095826Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/route53profiles/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 164
date: Wed, 16 Dec 2026 09:58:26 GMT

{
  "__type": "ValidationException",
  "Message": "[RSLVR-05200] The Profile resource association ID in your request isn't valid: \"example\". Check the ID and try again."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.
