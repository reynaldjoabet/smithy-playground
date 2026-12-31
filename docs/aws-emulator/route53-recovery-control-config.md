# Route 53 Application Recovery Controller (control plane)

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Route53 Recovery Control Config`
- **sigv4 signing name:** `route53-recovery-control-config`
- **Endpoint prefix:** `route53-recovery-control-config`
- **ARN namespace:** `route53-recovery-control-config`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `route53-recovery-control-config`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListClusters`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:route53-recovery-control-config" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/cluster'
```

## End-to-end walkthrough

Create an Application Recovery Controller cluster, a control panel and a routing control, which is an on/off switch for traffic to one cell of an application. Then delete them. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateCluster

Five Regional endpoints that serve the switches.

**Request**

```http
POST /cluster HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ClusterName": "docs-demo",
  "ClientToken": "docs-demo-1"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 863
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "Cluster": {
    "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
    "ClusterEndpoints": [
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
        "Region": "us-east-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
        "Region": "ap-northeast-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
        "Region": "ap-southeast-2"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
        "Region": "eu-west-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
        "Region": "us-west-2"
      }
    ],
    "Name": "docs-demo",
    "Status": "PENDING",
    "Owner": "000000000000",
    "NetworkType": "IPV4"
  }
}
```

### 2. DescribeCluster

**Request**

```http
GET /cluster/arn%3Aaws%3Aroute53-recovery-control%3A%3A000000000000%3Acluster%2F813ea00f-356d-ffe9-8ce9-a86cbabcbae7 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 863
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "Cluster": {
    "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
    "ClusterEndpoints": [
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
        "Region": "us-east-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
        "Region": "ap-northeast-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
        "Region": "ap-southeast-2"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
        "Region": "eu-west-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
        "Region": "us-west-2"
      }
    ],
    "Name": "docs-demo",
    "Status": "PENDING",
    "Owner": "000000000000",
    "NetworkType": "IPV4"
  }
}
```

### 3. CreateControlPanel

**Request**

```http
POST /controlpanel HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 167
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
  "ControlPanelName": "docs-demo",
  "ClientToken": "docs-demo-2"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 460
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "ControlPanel": {
    "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
    "ControlPanelArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/9c9b476f-5c18-fe11-ac5f-5cbafa4b8f90",
    "DefaultControlPanel": false,
    "Name": "docs-demo",
    "RoutingControlCount": 0,
    "Status": "PENDING",
    "Owner": "000000000000",
    "Arn": "arn:aws:route53-recovery-control::000000000000:controlpanel/9c9b476f-5c18-fe11-ac5f-5cbafa4b8f90"
  }
}
```

### 4. CreateRoutingControl

**Request**

```http
POST /routingcontrol HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 291
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/813ea00f-356d-ffe9-8ce9-a86cbabcbae7",
  "ControlPanelArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/9c9b476f-5c18-fe11-ac5f-5cbafa4b8f90",
  "RoutingControlName": "us-east-1-cell",
  "ClientToken": "docs-demo-3"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 411
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "RoutingControl": {
    "ControlPanelArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/9c9b476f-5c18-fe11-ac5f-5cbafa4b8f90",
    "Name": "us-east-1-cell",
    "RoutingControlArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/9c9b476f-5c18-fe11-ac5f-5cbafa4b8f90/routingcontrol/ac5f5cba-fa4b-8f90-f585-67dbe56551c1",
    "Status": "PENDING",
    "Owner": "000000000000",
    "Route53HealthCheckSequenceNumber": 1
  }
}
```

### 5. ListRoutingControls

**Request**

```http
GET /controlpanel/arn%3Aaws%3Aroute53-recovery-control%3A%3A000000000000%3Acontrolpanel%2F9c9b476f-5c18-fe11-ac5f-5cbafa4b8f90/routingcontrols HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 414
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "RoutingControls": [
    {
      "ControlPanelArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/9c9b476f-5c18-fe11-ac5f-5cbafa4b8f90",
      "Name": "us-east-1-cell",
      "RoutingControlArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/9c9b476f-5c18-fe11-ac5f-5cbafa4b8f90/routingcontrol/ac5f5cba-fa4b-8f90-f585-67dbe56551c1",
      "Status": "PENDING",
      "Owner": "000000000000",
      "Route53HealthCheckSequenceNumber": 1
    }
  ]
}
```

### 6. DeleteRoutingControl

**Request**

```http
DELETE /routingcontrol/arn%3Aaws%3Aroute53-recovery-control%3A%3A000000000000%3Acontrolpanel%2F9c9b476f-5c18-fe11-ac5f-5cbafa4b8f90%2Froutingcontrol%2Fac5f5cba-fa4b-8f90-f585-67dbe56551c1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 2
date: Thu, 31 Dec 2026 20:14:56 GMT

{}
```

### 7. DeleteControlPanel

**Request**

```http
DELETE /controlpanel/arn%3Aaws%3Aroute53-recovery-control%3A%3A000000000000%3Acontrolpanel%2F9c9b476f-5c18-fe11-ac5f-5cbafa4b8f90 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 2
date: Thu, 31 Dec 2026 20:14:56 GMT

{}
```

### 8. DeleteCluster

**Request**

```http
DELETE /cluster/arn%3Aaws%3Aroute53-recovery-control%3A%3A000000000000%3Acluster%2F813ea00f-356d-ffe9-8ce9-a86cbabcbae7 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 2
date: Thu, 31 Dec 2026 20:14:56 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 25 operations, 3 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CreateCluster

Create a new cluster.

```http
POST /cluster HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ClusterName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 861
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "Cluster": {
    "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/f58567db-e565-51c1-da0a-367f6f65296c",
    "ClusterEndpoints": [
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/f58567db-e565-51c1-da0a-367f6f65296c",
        "Region": "us-east-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/f58567db-e565-51c1-da0a-367f6f65296c",
        "Region": "ap-northeast-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/f58567db-e565-51c1-da0a-367f6f65296c",
        "Region": "ap-southeast-2"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/f58567db-e565-51c1-da0a-367f6f65296c",
        "Region": "eu-west-1"
      },
… (11 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateControlPanel

Creates a new control panel.

```http
POST /controlpanel HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ClusterArn": "arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example",
  "ControlPanelName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-createcontrolpanel) for a successful call.

### CreateRoutingControl

Creates a new routing control.

```http
POST /routingcontrol HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ClusterArn": "arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example",
  "RoutingControlName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-createroutingcontrol) for a successful call.

### CreateSafetyRule

Creates a safety rule in a control panel.

```http
POST /safetyrule HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 401 Unauthorized
content-type: application/json
x-amzn-errortype: UnauthorizedException
content-length: 26
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "message": "Unauthorized"
}
```

`401` `UnauthorizedException`: the request was refused by authorization.

### DeleteCluster

Delete a cluster.

```http
DELETE /cluster/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#8-deletecluster) for a successful call.

### DeleteControlPanel

Deletes a control panel.

```http
DELETE /controlpanel/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deletecontrolpanel) for a successful call.

### DeleteRoutingControl

Deletes a routing control.

```http
DELETE /routingcontrol/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-deleteroutingcontrol) for a successful call.

### DeleteSafetyRule

Deletes a safety rule./>

```http
DELETE /safetyrule/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeCluster

Display the details about a cluster.

```http
GET /cluster/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-describecluster) for a successful call.

### DescribeControlPanel

Displays details about a control panel.

```http
GET /controlpanel/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeRoutingControl

Displays details about a routing control.

```http
GET /routingcontrol/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DescribeSafetyRule

Returns information about a safety rule.

```http
GET /safetyrule/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetResourcePolicy

Get information about the resource policy for a cluster.

```http
GET /resourcePolicy/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 170
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "No record corresponding to resource Arn(arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example)"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListAssociatedRoute53HealthChecks

Returns an array of all Amazon Route 53 health checks associated with a specific routing control.

```http
GET /routingcontrol/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample/associatedRoute53HealthChecks HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListClusters

Returns an array of all the clusters in an account.

```http
GET /cluster HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 864
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "Clusters": [
    {
      "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/f58567db-e565-51c1-da0a-367f6f65296c",
      "ClusterEndpoints": [
        {
          "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/f58567db-e565-51c1-da0a-367f6f65296c",
          "Region": "us-east-1"
        },
        {
          "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/f58567db-e565-51c1-da0a-367f6f65296c",
          "Region": "ap-northeast-1"
        },
        {
          "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/f58567db-e565-51c1-da0a-367f6f65296c",
          "Region": "ap-southeast-2"
        },
        {
          "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/f58567db-e565-51c1-da0a-367f6f65296c",
          "Region": "eu-west-1"
… (13 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListControlPanels

Returns an array of control panels in an account or in a cluster.

```http
GET /controlpanels HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 472
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "ControlPanels": [
    {
      "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/f58567db-e565-51c1-da0a-367f6f65296c",
      "ControlPanelArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/da0a367f-6f65-296c-aa20-e41ae5c9a154",
      "DefaultControlPanel": true,
      "Name": "DefaultControlPanel",
      "RoutingControlCount": 0,
      "Status": "PENDING",
      "Owner": "000000000000",
      "Arn": "arn:aws:route53-recovery-control::000000000000:controlpanel/da0a367f-6f65-296c-aa20-e41ae5c9a154"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListRoutingControls

Returns an array of routing controls for a control panel.

```http
GET /controlpanel/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample/routingcontrols HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-listroutingcontrols) for a successful call.

### ListSafetyRules

List the safety rules (the assertion rules and gating rules) that you've defined for the routing controls in a control panel.

```http
GET /controlpanel/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample/safetyrules HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListTagsForResource

Lists the tags for a resource.

```http
GET /tags/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 170
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "No record corresponding to resource Arn(arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example)"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagResource

Adds a tag to a resource.

```http
POST /tags/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 170
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "No record corresponding to resource Arn(arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example)"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagResource

Removes a tag from a resource.

```http
DELETE /tags/arn%3Aaws%3Aroute53-recovery-control-config%3Aus-east-1%3A000000000000%3Aexample%2Fexample?TagKeys=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 170
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "No record corresponding to resource Arn(arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example)"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateCluster

Updates an existing cluster.

```http
PUT /cluster HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ClusterArn": "arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example",
  "NetworkType": "IPV4"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateControlPanel

Updates a control panel.

```http
PUT /controlpanel HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 129
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ControlPanelArn": "arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example",
  "ControlPanelName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateRoutingControl

Updates a routing control.

```http
PUT /routingcontrol HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "RoutingControlArn": "arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example",
  "RoutingControlName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 137
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Malformed Arn arn:aws:route53-recovery-control-config:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateSafetyRule

Update a safety rule (an assertion rule or gating rule).

```http
PUT /safetyrule HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 401 Unauthorized
content-type: application/json
x-amzn-errortype: UnauthorizedException
content-length: 26
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "message": "Unauthorized"
}
```

`401` `UnauthorizedException`: the request was refused by authorization.
