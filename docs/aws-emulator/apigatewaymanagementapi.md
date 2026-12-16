# Amazon API Gateway Management API (WebSocket connections)

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `ApiGatewayManagementApi`
- **sigv4 signing name:** `execute-api`
- **Endpoint prefix:** `execute-api`
- **ARN namespace:** `apigateway`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `execute-api`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `GetConnection`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:execute-api" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/prod/@connections/L0SM9cOFvHcCIhw%3D'
```

## End-to-end walkthrough

The API a backend calls to push messages to the clients of a WebSocket API. Its endpoint is the stage's URL, so every path starts with the stage, `/prod`. Create a WebSocket API and its stage with API Gateway V2, then talk to a connection id. No client is connected, so the connection is reported gone, which is what a backend sees after a client disconnects. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. AmazonApiGatewayV2: CreateApi

Routes are chosen by the `action` field of each message.

**Request**

```http
POST /v2/apis HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095628Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "docs-demo-chat",
  "protocolType": "WEBSOCKET",
  "routeSelectionExpression": "$request.body.action"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
content-length: 357
date: Wed, 16 Dec 2026 09:56:28 GMT

{
  "apiEndpoint": "wss://127.0.0.1:43315",
  "apiId": "mp67t4dbd4",
  "apiKeySelectionExpression": "$request.header.x-api-key",
  "createdDate": "2026-12-16T09:56:28.210Z",
  "disableSchemaValidation": false,
  "disableExecuteApiEndpoint": false,
  "ipAddressType": "ipv4",
  "name": "docs-demo-chat",
  "protocolType": "WEBSOCKET",
  "routeSelectionExpression": "$request.body.action",
  "tags": {}
}
```

### 2. AmazonApiGatewayV2: CreateStage

**Request**

```http
POST /v2/apis/mp67t4dbd4/stages HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095628Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "stageName": "prod",
  "autoDeploy": true
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
content-length: 387
date: Wed, 16 Dec 2026 09:56:28 GMT

{
  "autoDeploy": true,
  "createdDate": "2026-12-16T09:56:28.223Z",
  "defaultRouteSettings": {
    "dataTraceEnabled": false,
    "detailedMetricsEnabled": false,
    "loggingLevel": "OFF"
  },
  "deploymentId": "wjslhw",
  "lastDeploymentStatusMessage": "Successfully deployed stage with deployment id 'wjslhw'",
  "lastUpdatedDate": "2026-12-16T09:56:28.223Z",
  "routeSettings": {},
  "stageName": "prod",
  "stageVariables": {},
  "tags": {}
}
```

### 3. PostToConnection

The message is the body, as is.

**Request**

```http
POST /prod/@connections/L0SM9cOFvHcCIhw%3D HTTP/1.1
Content-Type: application/octet-stream
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095628Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/execute-api/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "message": "hello"
}
```

**Response**

```http
HTTP/1.1 410 Gone
content-type: application/json
x-amzn-errortype: GoneException
content-length: 2
date: Wed, 16 Dec 2026 09:56:28 GMT

{}
```

### 4. GetConnection

**Request**

```http
GET /prod/@connections/L0SM9cOFvHcCIhw%3D HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095628Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/execute-api/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 410 Gone
content-type: application/json
x-amzn-errortype: GoneException
content-length: 2
date: Wed, 16 Dec 2026 09:56:28 GMT

{}
```

### 5. DeleteConnection

**Request**

```http
DELETE /prod/@connections/L0SM9cOFvHcCIhw%3D HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095628Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/execute-api/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 410 Gone
content-type: application/json
x-amzn-errortype: GoneException
content-length: 2
date: Wed, 16 Dec 2026 09:56:28 GMT

{}
```

### 6. AmazonApiGatewayV2: DeleteApi

**Request**

```http
DELETE /v2/apis/mp67t4dbd4 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095628Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
content-type: application/json
date: Wed, 16 Dec 2026 09:56:28 GMT
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 3 operations, 0 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### DeleteConnection

Delete the connection with the provided id.

```http
DELETE /prod/@connections/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095628Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/execute-api/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/json
content-length: 23
x-amzn-errortype: ForbiddenException
date: Wed, 16 Dec 2026 09:56:28 GMT

{
  "message": "Forbidden"
}
```

`403` `ForbiddenException`: the request was refused by authorization. See [the walkthrough](#5-deleteconnection) for a successful call.

### GetConnection

Get information about the connection with the provided id.

```http
GET /prod/@connections/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095628Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/execute-api/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/json
content-length: 23
x-amzn-errortype: ForbiddenException
date: Wed, 16 Dec 2026 09:56:28 GMT

{
  "message": "Forbidden"
}
```

`403` `ForbiddenException`: the request was refused by authorization. See [the walkthrough](#4-getconnection) for a successful call.

### PostToConnection

Sends the provided data to the specified connection.

```http
POST /prod/@connections/example HTTP/1.1
Content-Type: application/octet-stream
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095628Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/execute-api/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

example
```

```http
HTTP/1.1 403 Forbidden
content-type: application/json
content-length: 23
x-amzn-errortype: ForbiddenException
date: Wed, 16 Dec 2026 09:56:28 GMT

{
  "message": "Forbidden"
}
```

`403` `ForbiddenException`: the request was refused by authorization. See [the walkthrough](#3-posttoconnection) for a successful call.
