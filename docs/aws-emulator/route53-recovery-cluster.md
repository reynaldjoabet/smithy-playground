# Route 53 Application Recovery Controller (data plane)

## Wire protocol

- **Protocol:** `awsJson1_0`
- **SDK id:** `Route53 Recovery Cluster`
- **sigv4 signing name:** `route53-recovery-cluster`
- **Endpoint prefix:** `route53-recovery-cluster`
- **ARN namespace:** `route53-recovery-cluster`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `route53-recovery-cluster`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListRoutingControls`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:route53-recovery-cluster" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.0' \
  -H 'X-Amz-Target: ToggleCustomerAPI.ListRoutingControls' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

The data plane of Application Recovery Controller: create a routing control with the control plane, then turn it on and off through a cluster endpoint, as a failover would, and delete it all. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. AWS Route53 Recovery Control Config: CreateCluster

**Request**

```http
POST /cluster HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ClusterName": "docs-demo",
  "ClientToken": "docs-demo-data-plane-1"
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
    "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
    "ClusterEndpoints": [
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
        "Region": "us-east-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
        "Region": "ap-northeast-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
        "Region": "ap-southeast-2"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
        "Region": "eu-west-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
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

### 2. AWS Route53 Recovery Control Config: DescribeCluster

Requests to the data plane go to one of `ClusterEndpoints`.

**Request**

```http
GET /cluster/arn%3Aaws%3Aroute53-recovery-control%3A%3A000000000000%3Acluster%2F8c0c9051-3af0-4f78-5bc1-25186cc120e9 HTTP/1.1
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
    "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
    "ClusterEndpoints": [
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
        "Region": "us-east-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
        "Region": "ap-northeast-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
        "Region": "ap-southeast-2"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
        "Region": "eu-west-1"
      },
      {
        "Endpoint": "https://127.0.0.1:9297/_aws/route53-recovery-cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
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

### 3. AWS Route53 Recovery Control Config: CreateControlPanel

**Request**

```http
POST /controlpanel HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 178
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
  "ControlPanelName": "docs-demo",
  "ClientToken": "docs-demo-data-plane-2"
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
    "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
    "ControlPanelArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/392e4f45-9807-769e-f069-0e7edd24d61d",
    "DefaultControlPanel": false,
    "Name": "docs-demo",
    "RoutingControlCount": 0,
    "Status": "PENDING",
    "Owner": "000000000000",
    "Arn": "arn:aws:route53-recovery-control::000000000000:controlpanel/392e4f45-9807-769e-f069-0e7edd24d61d"
  }
}
```

### 4. AWS Route53 Recovery Control Config: CreateRoutingControl

**Request**

```http
POST /routingcontrol HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 302
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-control-config/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ClusterArn": "arn:aws:route53-recovery-control::000000000000:cluster/8c0c9051-3af0-4f78-5bc1-25186cc120e9",
  "ControlPanelArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/392e4f45-9807-769e-f069-0e7edd24d61d",
  "RoutingControlName": "us-east-1-cell",
  "ClientToken": "docs-demo-data-plane-3"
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
    "ControlPanelArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/392e4f45-9807-769e-f069-0e7edd24d61d",
    "Name": "us-east-1-cell",
    "RoutingControlArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/392e4f45-9807-769e-f069-0e7edd24d61d/routingcontrol/f0690e7e-dd24-d61d-813e-a00f356dffe9",
    "Status": "PENDING",
    "Owner": "000000000000",
    "Route53HealthCheckSequenceNumber": 1
  }
}
```

### 5. GetRoutingControlState

A new routing control is off.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: ToggleCustomerAPI.GetRoutingControlState
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 172
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-cluster/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RoutingControlArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/392e4f45-9807-769e-f069-0e7edd24d61d/routingcontrol/f0690e7e-dd24-d61d-813e-a00f356dffe9"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 238
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "RoutingControlArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/392e4f45-9807-769e-f069-0e7edd24d61d/routingcontrol/f0690e7e-dd24-d61d-813e-a00f356dffe9",
  "RoutingControlState": "Off",
  "RoutingControlName": "us-east-1-cell"
}
```

### 6. UpdateRoutingControlState

On: the health check tied to it reports healthy.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: ToggleCustomerAPI.UpdateRoutingControlState
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 199
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-cluster/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RoutingControlArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/392e4f45-9807-769e-f069-0e7edd24d61d/routingcontrol/f0690e7e-dd24-d61d-813e-a00f356dffe9",
  "RoutingControlState": "On"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 2
date: Thu, 31 Dec 2026 20:14:56 GMT

{}
```

### 7. ListRoutingControls

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: ToggleCustomerAPI.ListRoutingControls
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-cluster/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ControlPanelArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/392e4f45-9807-769e-f069-0e7edd24d61d"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 430
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "RoutingControls": [
    {
      "ControlPanelArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/392e4f45-9807-769e-f069-0e7edd24d61d",
      "ControlPanelName": "docs-demo",
      "RoutingControlArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/392e4f45-9807-769e-f069-0e7edd24d61d/routingcontrol/f0690e7e-dd24-d61d-813e-a00f356dffe9",
      "RoutingControlName": "us-east-1-cell",
      "RoutingControlState": "On",
      "Owner": "000000000000"
    }
  ]
}
```

### 8. UpdateRoutingControlStates

Several switches at once, as one failover.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: ToggleCustomerAPI.UpdateRoutingControlStates
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 239
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-cluster/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UpdateRoutingControlStateEntries": [
    {
      "RoutingControlArn": "arn:aws:route53-recovery-control::000000000000:controlpanel/392e4f45-9807-769e-f069-0e7edd24d61d/routingcontrol/f0690e7e-dd24-d61d-813e-a00f356dffe9",
      "RoutingControlState": "Off"
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 2
date: Thu, 31 Dec 2026 20:14:56 GMT

{}
```

### 9. AWS Route53 Recovery Control Config: DeleteRoutingControl

**Request**

```http
DELETE /routingcontrol/arn%3Aaws%3Aroute53-recovery-control%3A%3A000000000000%3Acontrolpanel%2F392e4f45-9807-769e-f069-0e7edd24d61d%2Froutingcontrol%2Ff0690e7e-dd24-d61d-813e-a00f356dffe9 HTTP/1.1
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

### 10. AWS Route53 Recovery Control Config: DeleteControlPanel

**Request**

```http
DELETE /controlpanel/arn%3Aaws%3Aroute53-recovery-control%3A%3A000000000000%3Acontrolpanel%2F392e4f45-9807-769e-f069-0e7edd24d61d HTTP/1.1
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

### 11. AWS Route53 Recovery Control Config: DeleteCluster

**Request**

```http
DELETE /cluster/arn%3Aaws%3Aroute53-recovery-control%3A%3A000000000000%3Acluster%2F8c0c9051-3af0-4f78-5bc1-25186cc120e9 HTTP/1.1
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

Of 4 operations, 1 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### GetRoutingControlState

Get the state for a routing control.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: ToggleCustomerAPI.GetRoutingControlState
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-cluster/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RoutingControlArn": "arn:aws:route53-recovery-cluster:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 76
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Missing or invalid resource arn"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-getroutingcontrolstate) for a successful call.

### ListRoutingControls

List routing control names and Amazon Resource Names (ARNs), as well as the routing control state for each routing control, along with the control panel name and control panel ARN for the routing controls.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: ToggleCustomerAPI.ListRoutingControls
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-cluster/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
content-length: 22
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "RoutingControls": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### UpdateRoutingControlState

Set the state of the routing control to reroute traffic.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: ToggleCustomerAPI.UpdateRoutingControlState
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-cluster/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "RoutingControlArn": "arn:aws:route53-recovery-cluster:us-east-1:000000000000:example/example",
  "RoutingControlState": "On"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 76
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Missing or invalid resource arn"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-updateroutingcontrolstate) for a successful call.

### UpdateRoutingControlStates

Set multiple routing control states.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: ToggleCustomerAPI.UpdateRoutingControlStates
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201456Z
Content-Length: 161
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53-recovery-cluster/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UpdateRoutingControlStateEntries": [
    {
      "RoutingControlArn": "arn:aws:route53-recovery-cluster:us-east-1:000000000000:example/example",
      "RoutingControlState": "On"
    }
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.0
content-length: 76
date: Thu, 31 Dec 2026 20:14:56 GMT

{
  "__type": "ValidationException",
  "message": "Missing or invalid resource arn"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#8-updateroutingcontrolstates) for a successful call.
