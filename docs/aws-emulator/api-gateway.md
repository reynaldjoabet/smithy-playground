# Amazon API Gateway (REST APIs)

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `API Gateway`
- **sigv4 signing name:** `apigateway`
- **Endpoint prefix:** `apigateway`
- **ARN namespace:** `apigateway`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `apigateway`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `GetRestApis`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:apigateway" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/restapis'
```

## End-to-end walkthrough

Build a REST API with one `GET /orders` method answered by a mock integration, deploy it to a stage, call it through the test-invoke API, then delete it. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateRestApi

**Request**

```http
POST /restapis HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "docs-demo",
  "endpointConfiguration": {
    "types": [
      "REGIONAL"
    ]
  },
  "tags": {
    "app": "docs-demo"
  }
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 8201996b-0aa5-471b-86c0-9fbf10a45005
content-length: 299
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "id": "ps4r82l2lu",
  "name": "docs-demo",
  "createdDate": 1798748026,
  "apiKeySource": "HEADER",
  "endpointConfiguration": {
    "types": [
      "REGIONAL"
    ],
    "ipAddressType": "ipv4"
  },
  "tags": {
    "app": "docs-demo"
  },
  "disableExecuteApiEndpoint": false,
  "rootResourceId": "xq8huyifkp",
  "securityPolicy": "TLS_1_0",
  "apiStatus": "AVAILABLE"
}
```

### 2. GetResources

Every API starts with the root resource, `/`.

**Request**

```http
GET /restapis/ps4r82l2lu/resources HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 9f164f4b-4bee-4410-9abc-9b276206ca2f
content-length: 41
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "item": [
    {
      "id": "xq8huyifkp",
      "path": "/"
    }
  ]
}
```

### 3. CreateResource

**Request**

```http
POST /restapis/ps4r82l2lu/resources/xq8huyifkp HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "pathPart": "orders"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 171ae04f-7ba9-424d-9725-aaf03206447c
content-length: 76
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "id": "0u6wdj",
  "parentId": "xq8huyifkp",
  "pathPart": "orders",
  "path": "/orders"
}
```

### 4. PutMethod

**Request**

```http
PUT /restapis/ps4r82l2lu/resources/0u6wdj/methods/GET HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "authorizationType": "NONE"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 224796f3-e508-417b-bfec-1bff755725fc
content-length: 70
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "httpMethod": "GET",
  "authorizationType": "NONE",
  "apiKeyRequired": false
}
```

### 5. PutIntegration

A mock integration: API Gateway answers by itself, from a mapping template.

**Request**

```http
PUT /restapis/ps4r82l2lu/resources/0u6wdj/methods/GET/integration HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "type": "MOCK",
  "requestTemplates": {
    "application/json": "{\"statusCode\": 200}"
  }
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 9c271d59-4dbb-43d0-aebe-1bf1c6980b3c
content-length: 225
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "type": "MOCK",
  "requestTemplates": {
    "application/json": "{\"statusCode\": 200}"
  },
  "passthroughBehavior": "WHEN_NO_MATCH",
  "timeoutInMillis": 29000,
  "cacheNamespace": "0u6wdj",
  "cacheKeyParameters": [],
  "responseTransferMode": "BUFFERED"
}
```

### 6. PutMethodResponse

**Request**

```http
PUT /restapis/ps4r82l2lu/resources/0u6wdj/methods/GET/responses/200 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 78bca199-da9d-41ee-9e66-d0303304cdf9
content-length: 20
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "statusCode": "200"
}
```

### 7. PutIntegrationResponse

The body the mock returns.

**Request**

```http
PUT /restapis/ps4r82l2lu/resources/0u6wdj/methods/GET/integration/responses/200 HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "responseTemplates": {
    "application/json": "{\"orders\": []}"
  }
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 815f7296-19e4-4b4f-a9e7-033086016693
content-length: 80
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "statusCode": "200",
  "responseTemplates": {
    "application/json": "{\"orders\": []}"
  }
}
```

### 8. CreateDeployment

A snapshot of the API, served at the `prod` stage.

**Request**

```http
POST /restapis/ps4r82l2lu/deployments HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "stageName": "prod"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 2d24718d-998c-4d9a-af57-397e7592b178
content-length: 40
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "id": "q2svgg",
  "createdDate": 1798748026
}
```

### 9. TestInvokeMethod

Runs the method without an HTTP call to the stage.

**Request**

```http
POST /restapis/ps4r82l2lu/resources/0u6wdj/methods/GET HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 920158ba-39d3-456f-a713-ef966427f4c8
content-length: 1574
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "status": 200,
  "body": "{\"orders\": []}",
  "headers": {
    "Content-Type": "application/json",
    "X-Amzn-Trace-Id": "Root=1-6b36b77a-3b714b9b94f313fd1db545d3;Parent=bac0500b05a45d3d;Sampled=0"
  },
  "multiValueHeaders": {
    "X-Amzn-Trace-Id": [
      "Root=1-6b36b77a-3b714b9b94f313fd1db545d3;Parent=bac0500b05a45d3d;Sampled=0"
    ],
    "Content-Type": [
      "application/json"
    ]
  },
  "log": "Execution log for request test-invoke-request\nThu Dec 31 20:13:46 UTC 2026 : Starting execution for request: test-invoke-request\nThu Dec 31 20:13:46 UTC 2026 : HTTP Method: GET, Resource Path: /orders\nThu Dec 31 20:13:46 UTC 2026 : Method request path: {}\nThu Dec 31 20:13:46 UTC 2026 : Method request query string: {}\nThu Dec 31 20:13:46 UTC 2026 : Method request headers: {}\nThu Dec 31 20:13:46 UTC 2026 : Method request body before transformations: \nThu Dec 31 20:13:46 UTC 2026 : Endpoint request body after transformations: {\"statusCode\": 200}\nThu Dec 31 20:13:46 UTC 2026 : Received response. Status: 200, Integration latency: 1 ms\nThu Dec 31 20:13:46 UTC 2026 : Endpoint response headers: {}\nThu Dec 31 20:13:46 UTC 2026 : Endpoint response body before transformations: {\"statusCode\": 200}\nThu Dec 31 20:13:46 UTC 2026 : Method response body after transformations: {\"orders\": []}\nThu Dec 31 20:13:46 UTC 2026 : Method response headers: {Content-Type=application/json, X-Amzn-Trace-Id=Root=1-6b36b77a-3b714b9b94f313fd1db545d3;Parent=bac0500b05a45d3d;Sampled=0}\nThu Dec 31 20:13:46 UTC 2026 : Successfully completed execution\nThu Dec 31 20:13:46 UTC 2026 : Method completed with status: 200\n",
  "latency": 1
}
```

### 10. DeleteRestApi

**Request**

```http
DELETE /restapis/ps4r82l2lu HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 202 Accepted
content-type: application/json
x-amzn-requestid: ba411fad-ce52-4566-97c6-2d16d6c9f646
content-length: 0
date: Thu, 31 Dec 2026 20:13:46 GMT
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 124 operations, 15 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CreateApiKey

Create an ApiKey resource.

```http
POST /apikeys HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 909f5a60-1c6e-44b4-9760-3567f67847f7
content-length: 165
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "id": "jukxii44bi",
  "value": "NqI3mHA7RzJ3aMcRiycjP08YYH7z1mG2zLVX1g9Q",
  "enabled": false,
  "createdDate": 1798748026,
  "lastUpdatedDate": 1798748026,
  "stageKeys": [],
  "tags": {}
}
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateAuthorizer

Adds a new Authorizer resource to an existing RestApi resource.

```http
POST /restapis/example/authorizers HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "type": "TOKEN"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: e402579f-f6da-4d08-8626-fe3e1474af02
content-length: 85
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "BadRequestException",
  "message": "URI is a required field in an Authorizer"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateBasePathMapping

Creates a new BasePathMapping resource.

```http
POST /domainnames/example/basepathmappings HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "restApiId": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 769f73f1-3459-45d9-8e7a-f76cd4521d34
content-length: 83
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid domain name identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateDeployment

Creates a Deployment resource, which makes a specified RestApi callable over the internet.

```http
POST /restapis/example/deployments HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: aae78121-62a3-41fc-a027-e275c4b9725e
content-length: 96
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#8-createdeployment) for a successful call.

### CreateDocumentationPart

Creates a documentation part.

```http
POST /restapis/example/documentation/parts HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "location": {
    "type": "API"
  },
  "properties": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 618816cd-9d26-4a75-b245-09a31c84ba7f
content-length: 96
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "BadRequestException",
  "message": "Documentation part properties must be a valid JSON."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateDocumentationVersion

Creates a documentation version

```http
POST /restapis/example/documentation/versions HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "documentationVersion": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 1c43323a-a13e-436f-913a-56c90334bbb6
content-length: 96
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateDomainName

Creates a new domain name.

```http
POST /domainnames HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "domainName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 71b64a4a-bd55-4203-9c38-7fbae6945235
content-length: 155
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "BadRequestException",
  "message": "domainName must be a domain name of dot-separated labels of letters, digits and inner hyphens, got \"example\""
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateDomainNameAccessAssociation

Creates a domain name access association resource between an access association source and a private custom domain name.

```http
POST /domainnameaccessassociations HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "domainNameArn": "arn:aws:apigateway:us-east-1:000000000000:example/example",
  "accessAssociationSourceType": "VPCE",
  "accessAssociationSource": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: ab97b9c6-9af4-4518-ad63-ac18ccd0dc50
content-length: 79
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid domain name ARN specified."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateModel

Adds a new Model resource to an existing RestApi resource.

```http
POST /restapis/example/models HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "contentType": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: e800bda7-f515-4702-985d-4affaf31a997
content-length: 84
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid content type specified: example"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateRequestValidator

Creates a RequestValidator of a given RestApi.

```http
POST /restapis/example/requestvalidators HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 4a24015f-e040-4282-b58e-e3d0de0a4e0b
content-length: 82
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid REST API identifier specified"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateResource

Creates a Resource resource.

```http
POST /restapis/example/resources/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "pathPart": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 9597a7aa-133f-4106-978e-47f1bffa91c9
content-length: 96
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-createresource) for a successful call.

### CreateRestApi

Creates a new RestApi resource.

```http
POST /restapis HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: cee0943b-c4f3-4fc7-b850-c253ca1c1408
content-length: 276
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "id": "gdzedtum93",
  "name": "example",
  "createdDate": 1798748026,
  "apiKeySource": "HEADER",
  "endpointConfiguration": {
    "types": [
      "EDGE"
    ],
    "ipAddressType": "ipv4"
  },
  "tags": {},
  "disableExecuteApiEndpoint": false,
  "rootResourceId": "gea544ykjs",
  "securityPolicy": "TLS_1_0",
  "apiStatus": "AVAILABLE"
}
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateStage

Creates a new Stage resource that references a pre-existing Deployment for the API.

```http
POST /restapis/example/stages HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "stageName": "example",
  "deploymentId": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 6c86a6bb-f2eb-41f0-8c8e-3940e827a247
content-length: 96
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateUsagePlan

Creates a usage plan with the throttle and quota limits, as well as the associated API stages, specified in the payload.

```http
POST /usageplans HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 8a4d9f47-edb4-4ffa-a424-8036a02754ca
content-length: 57
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "id": "yx4ut8",
  "name": "example",
  "apiStages": [],
  "tags": {}
}
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateUsagePlanKey

Creates a usage plan key for adding an existing API key to a usage plan.

```http
POST /usageplans/example/keys HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "keyId": "example",
  "keyType": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 4db2cb24-abf5-4d85-935e-4d6fe6921d12
content-length: 108
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid Usage Plan key type specified. Must be one of [API_KEY]"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateVpcLink

Creates a VPC link, under the caller's account in a selected region, in an asynchronous operation that typically takes 2-4 minutes to complete and become operational.

```http
POST /vpclinks HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "targetArns": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 6f4aa756-de35-4f16-b34c-9ed833db2ad3
content-length: 88
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid ARN. ARN is not well formed example"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteApiKey

Deletes the ApiKey resource.

```http
DELETE /apikeys/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 5c9886d9-ce40-4190-b902-757f247f20f1
content-length: 79
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API Key identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteAuthorizer

Deletes an existing Authorizer resource.

```http
DELETE /restapis/example/authorizers/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 28b228be-d393-4f1d-bb0d-6694da9314d5
content-length: 96
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteBasePathMapping

Deletes the BasePathMapping resource.

```http
DELETE /domainnames/example/basepathmappings/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: f9e4abb1-fb9b-4c4b-ab5b-02b9bda72d6b
content-length: 83
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid domain name identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteClientCertificate

Deletes the ClientCertificate resource.

```http
DELETE /clientcertificates/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 6c434e74-76e0-480c-9189-43ad15789218
content-length: 82
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid client certificate id specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDeployment

Deletes a Deployment resource.

```http
DELETE /restapis/example/deployments/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 431c504e-d12e-4540-baf5-7f62cc22e847
content-length: 82
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Deployment identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDocumentationPart

Deletes a documentation part

```http
DELETE /restapis/example/documentation/parts/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 98af3ed5-424b-4ac3-a2c8-b2ca563eb626
content-length: 96
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDocumentationVersion

Deletes a documentation version.

```http
DELETE /restapis/example/documentation/versions/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 5b846c24-c7ee-49cb-ad2b-377ea8e1b4e8
content-length: 82
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Documentation version specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDomainName

Deletes the DomainName resource.

```http
DELETE /domainnames/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: a694535c-850e-451b-8288-a9f0507e8bec
content-length: 83
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid domain name identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDomainNameAccessAssociation

Deletes the DomainNameAccessAssociation resource.

```http
DELETE /domainnameaccessassociations/arn%3Aaws%3Aapigateway%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: fda84667-2a86-4f0d-9b42-f4ad739030d9
content-length: 98
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid domain name access association ARN specified."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteGatewayResponse

Clears any customization of a GatewayResponse of a specified response type on the given RestApi and resets it with the default settings.

```http
DELETE /restapis/example/gatewayresponses/DEFAULT_4XX HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 11ac5668-1727-4e59-93ad-7db42562b790
content-length: 96
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteIntegration

Represents a delete integration.

```http
DELETE /restapis/example/resources/example/methods/example/integration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 50b84b8f-e7d2-433e-ab11-23936e335c10
content-length: 80
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Resource identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteIntegrationResponse

Represents a delete integration response.

```http
DELETE /restapis/example/resources/example/methods/example/integration/responses/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 2a782c8a-4644-4c04-ae49-1caf5bb90f74
content-length: 195
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'statusCode' failed to satisfy constraint: Member must satisfy regular expression pattern: [1-5]\\d\\d"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteMethod

Deletes an existing Method resource.

```http
DELETE /restapis/example/resources/example/methods/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: cef41ff2-6d12-4231-8056-55930f6d9f28
content-length: 80
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Resource identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteMethodResponse

Deletes an existing MethodResponse resource.

```http
DELETE /restapis/example/resources/example/methods/example/responses/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 915a4051-bb20-4ccf-aac5-b8608fa53013
content-length: 195
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'statusCode' failed to satisfy constraint: Member must satisfy regular expression pattern: [1-5]\\d\\d"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### DeleteModel

Deletes a model.

```http
DELETE /restapis/example/models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: fa4c1c56-837b-43f2-8764-25cc46be5751
content-length: 96
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteRequestValidator

Deletes a RequestValidator of a given RestApi.

```http
DELETE /restapis/example/requestvalidators/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: b0e72a01-8923-44f8-b7a7-cf4986d5114d
content-length: 96
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteResource

Deletes a Resource resource.

```http
DELETE /restapis/example/resources/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 41eb0eeb-87d6-4acf-9975-286cb601b460
content-length: 80
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Resource identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteRestApi

Deletes the specified API.

```http
DELETE /restapis/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 72cb3679-837f-45ac-b3ab-440f80af9bfe
content-length: 96
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#10-deleterestapi) for a successful call.

### DeleteStage

Deletes a Stage resource.

```http
DELETE /restapis/example/stages/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: da5683dc-b1f5-428b-973e-456349cdaa90
content-length: 77
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid stage identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUsagePlan

Deletes a usage plan of a given plan Id.

```http
DELETE /usageplans/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: d4657675-203b-4afd-846e-1e0f912b6589
content-length: 74
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Usage Plan ID specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUsagePlanKey

Deletes a usage plan key and remove the underlying API key from the associated usage plan.

```http
DELETE /usageplans/example/keys/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: a9efca45-bc12-4bb4-a21f-6dc9b0e61113
content-length: 79
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API Key identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteVpcLink

Deletes an existing VpcLink of a specified identifier.

```http
DELETE /vpclinks/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 221abb51-5aa9-4227-b6ae-d223f5326c57
content-length: 80
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Vpc Link identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### FlushStageAuthorizersCache

Flushes all authorizer cache entries on a stage.

```http
DELETE /restapis/example/stages/example/cache/authorizers HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 6a94d49a-62cd-41b4-ada9-08a6bcd355f8
content-length: 77
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid stage identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### FlushStageCache

Flushes a stage's cache.

```http
DELETE /restapis/example/stages/example/cache/data HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 94256713-b59a-4f68-897d-6d48fd68fa22
content-length: 77
date: Thu, 31 Dec 2026 20:13:46 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid stage identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GenerateClientCertificate

Generates a ClientCertificate resource.

```http
POST /clientcertificates HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201346Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 029c3163-edf1-474f-81ce-1e2a94929fd8
content-length: 1286
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "clientCertificateId": "zg1poq",
  "pemEncodedCertificate": "-----BEGIN CERTIFICATE-----\r\nMIIDCDCCAfCgAwIBAgIUOedI/KDeShHKYfZK1vaohyc4aJwwDQYJKoZIhvcNAQEL\r\nBQAwETEPMA0GA1UEAwwGemcxcG9xMB4XDTI2MTIzMTIwMTM0NloXDTI3MTIzMTIw\r\nMTM0NlowETEPMA0GA1UEAwwGemcxcG9xMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A\r\nMIIBCgKCAQEAyZNIp8d53p0508DwQcNafH9GoT7VvsZFK9Pi1tE/NDwUc7oo01jr\r\nNGk+4iEvp8AAkPLYix9m+bJSrPSvPYtaFxydaPbotHKQWOjl/HBeCgws3Fdsvcod\r\n5T6kubex4N/nxBcl1XfmJALroyrzsgNr8GcCaJZLNlyoR8vQcUeNQRfCNnwUJ9FU\r\nLrw1fMogDVBLLuzEwAGlGqpsNW4fULuYXkNVkaeIaEOldVkUuVYBGUGFeSq0RbMU\r\nW4SDrbc0Ss3klXzr5krhKJO49tuAWmUIsNauubVoBLtl5Ew/cT5sn9N0PomAv3Pl\r\nqUcqvwnpa7pRB0KsdptEo6QKTjHYCPRHaQIDAQABo1gwVjAPBgNVHQ8BAf8EBQMD\r\nB6AAMBMGA1UdJQQMMAoGCCsGAQUFBwMCMB0GA1UdDgQWBBTfMTkgWMwG+8NL+US3\r\nW60XPdAghzAPBgNVHRMBAf8EBTADAQEAMA0GCSqGSIb3DQEBCwUAA4IBAQAU0IXB\r\n1xYn9G6ha64UJcupBZjp02BgAFd6kMKxLZMHQGwxq57wUdl+9vR1WfjM4ptQfSiq\r\nS9cOLS7tNEorxIzIz7y1tiCm4EGoWQ4UibzPr34GIkSS8bRYyrBOw6wVyVIEmglk\r\nxv/hQOJxhX1rXGDIkKkjUlBXt8fN+3dtmT3RJUkQBCzA77tlUxbsypU3jFJ2PtwN\r\n9PxlMn0P1Kqz5+o+01B/jMGQd8KcS2qFL2C20pEH2Q8eTEZFz0nh9mpYOnOT18X5\r\nXVTijm3WqgFTJWUWElEbKtc3/O5+OomVHYBkLlrJ7VdlluQnzwRgJfjMMDjB21tl\r\nqIs2tYOLRVp58pb4\r\n-----END CERTIFICATE-----",
  "createdDate": 1798748026,
  "expirationDate": 1830284026,
  "tags": {}
}
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### GetAccount

Gets information about the current Account resource.

```http
GET /account HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 17670bca-0576-48cb-8aed-b83db65d7028
content-length: 106
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "throttleSettings": {
    "burstLimit": 5000,
    "rateLimit": 10000.0
  },
  "features": [
    "UsagePlans"
  ],
  "apiKeyVersion": "4"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetApiKey

Gets information about the current ApiKey resource.

```http
GET /apikeys/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 13aa988c-44a6-4347-a835-5949c120ce94
content-length: 79
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API Key identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetApiKeys

Gets information about the current ApiKeys resource.

```http
GET /apikeys HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: fee60577-dc0b-46d4-9eea-c25e5757adc8
content-length: 125
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "item": [
    {
      "id": "jukxii44bi",
      "enabled": false,
      "createdDate": 1798748026,
      "lastUpdatedDate": 1798748026,
      "stageKeys": [],
      "tags": {}
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetAuthorizer

Describe an existing Authorizer resource.

```http
GET /restapis/example/authorizers/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 3d8ab5e5-3fa0-4004-9573-fa6aa8a8675a
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetAuthorizers

Describe an existing Authorizers resource.

```http
GET /restapis/example/authorizers HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 1993a680-d7fd-4aed-a6a7-b68efbf8d155
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetBasePathMapping

Describe a BasePathMapping resource.

```http
GET /domainnames/example/basepathmappings/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 541cd1b4-cebd-4783-b61a-23be206c248b
content-length: 83
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid domain name identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetBasePathMappings

Represents a collection of BasePathMapping resources.

```http
GET /domainnames/example/basepathmappings HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 4341c201-06a4-413c-add2-0774c2c95607
content-length: 83
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid domain name identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetClientCertificate

Gets information about the current ClientCertificate resource.

```http
GET /clientcertificates/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 81a1fbd4-b5e6-4a96-b596-c22f94d3394f
content-length: 82
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid client certificate id specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetClientCertificates

Gets a collection of ClientCertificate resources.

```http
GET /clientcertificates HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 96c9efe8-ad95-45e0-9403-9df8fcfa27b8
content-length: 1297
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "item": [
    {
      "clientCertificateId": "zg1poq",
      "pemEncodedCertificate": "-----BEGIN CERTIFICATE-----\r\nMIIDCDCCAfCgAwIBAgIUOedI/KDeShHKYfZK1vaohyc4aJwwDQYJKoZIhvcNAQEL\r\nBQAwETEPMA0GA1UEAwwGemcxcG9xMB4XDTI2MTIzMTIwMTM0NloXDTI3MTIzMTIw\r\nMTM0NlowETEPMA0GA1UEAwwGemcxcG9xMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A\r\nMIIBCgKCAQEAyZNIp8d53p0508DwQcNafH9GoT7VvsZFK9Pi1tE/NDwUc7oo01jr\r\nNGk+4iEvp8AAkPLYix9m+bJSrPSvPYtaFxydaPbotHKQWOjl/HBeCgws3Fdsvcod\r\n5T6kubex4N/nxBcl1XfmJALroyrzsgNr8GcCaJZLNlyoR8vQcUeNQRfCNnwUJ9FU\r\nLrw1fMogDVBLLuzEwAGlGqpsNW4fULuYXkNVkaeIaEOldVkUuVYBGUGFeSq0RbMU\r\nW4SDrbc0Ss3klXzr5krhKJO49tuAWmUIsNauubVoBLtl5Ew/cT5sn9N0PomAv3Pl\r\nqUcqvwnpa7pRB0KsdptEo6QKTjHYCPRHaQIDAQABo1gwVjAPBgNVHQ8BAf8EBQMD\r\nB6AAMBMGA1UdJQQMMAoGCCsGAQUFBwMCMB0GA1UdDgQWBBTfMTkgWMwG+8NL+US3\r\nW60XPdAghzAPBgNVHRMBAf8EBTADAQEAMA0GCSqGSIb3DQEBCwUAA4IBAQAU0IXB\r\n1xYn9G6ha64UJcupBZjp02BgAFd6kMKxLZMHQGwxq57wUdl+9vR1WfjM4ptQfSiq\r\nS9cOLS7tNEorxIzIz7y1tiCm4EGoWQ4UibzPr34GIkSS8bRYyrBOw6wVyVIEmglk\r\nxv/hQOJxhX1rXGDIkKkjUlBXt8fN+3dtmT3RJUkQBCzA77tlUxbsypU3jFJ2PtwN\r\n9PxlMn0P1Kqz5+o+01B/jMGQd8KcS2qFL2C20pEH2Q8eTEZFz0nh9mpYOnOT18X5\r\nXVTijm3WqgFTJWUWElEbKtc3/O5+OomVHYBkLlrJ7VdlluQnzwRgJfjMMDjB21tl\r\nqIs2tYOLRVp58pb4\r\n-----END CERTIFICATE-----",
      "createdDate": 1798748026,
      "expirationDate": 1830284026,
      "tags": {}
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetDeployment

Gets information about a Deployment resource.

```http
GET /restapis/example/deployments/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: af5e6f44-584c-4e00-bc0e-609a2ec0ba7d
content-length: 82
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Deployment identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDeployments

Gets information about a Deployments collection.

```http
GET /restapis/example/deployments HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 1bf4d4f7-6b92-410d-980d-cabef2e6ad62
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDocumentationPart

Gets a documentation part.

```http
GET /restapis/example/documentation/parts/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 156e4bad-312a-4ee7-81b5-40ca7801de5a
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDocumentationParts

Gets documentation parts.

```http
GET /restapis/example/documentation/parts HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 7a578d33-0c04-453d-955b-1219d06c50d3
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDocumentationVersion

Gets a documentation version.

```http
GET /restapis/example/documentation/versions/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 95b1a9b2-b1d1-4f3e-a6c3-131671a70b23
content-length: 82
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Documentation version specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDocumentationVersions

Gets documentation versions.

```http
GET /restapis/example/documentation/versions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 75855b9f-5ece-45fa-baf2-15ff56994dd0
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDomainName

Represents a domain name that is contained in a simpler, more intuitive URL that can be called.

```http
GET /domainnames/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: c4fa8050-2c0d-49df-a385-5a56f22a8b0f
content-length: 83
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid domain name identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDomainNameAccessAssociations

Represents a collection on DomainNameAccessAssociations resources.

```http
GET /domainnameaccessassociations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 06774634-7441-41e4-966c-80ca7f82131d
content-length: 11
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "item": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetDomainNames

Represents a collection of DomainName resources.

```http
GET /domainnames HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 3cb632e6-2d93-4e1e-8096-52ec608e95da
content-length: 11
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "item": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetExport

Exports a deployed version of a RestApi in a specified format.

```http
GET /restapis/example/stages/example/exports/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: ac84962f-4b99-4d22-8e14-e73eeffb6823
content-length: 79
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "BadRequestException",
  "message": "No API exporter for type 'example'"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetGatewayResponse

Gets a GatewayResponse of a specified response type on the given RestApi.

```http
GET /restapis/example/gatewayresponses/DEFAULT_4XX HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 7b78e622-ea27-4072-acca-de05e7f5a550
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetGatewayResponses

Gets the GatewayResponses collection on the given RestApi.

```http
GET /restapis/example/gatewayresponses HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 0c29a904-c620-4f51-a1fa-d9fa9deaebf5
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetIntegration

Get the integration settings.

```http
GET /restapis/example/resources/example/methods/example/integration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: d6bf1280-cd84-4143-8601-6ef0f33aeacc
content-length: 80
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Resource identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetIntegrationResponse

Represents a get integration response.

```http
GET /restapis/example/resources/example/methods/example/integration/responses/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 8a71508c-9280-4e13-b5fd-7f48bd42afe0
content-length: 195
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'statusCode' failed to satisfy constraint: Member must satisfy regular expression pattern: [1-5]\\d\\d"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetMethod

Describe an existing Method resource.

```http
GET /restapis/example/resources/example/methods/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 905a7cb1-13cb-467b-b18f-87475d6d971e
content-length: 80
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Resource identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetMethodResponse

Describes a MethodResponse resource.

```http
GET /restapis/example/resources/example/methods/example/responses/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 07eb9f58-4dd3-4a40-9705-2239f1929867
content-length: 195
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'statusCode' failed to satisfy constraint: Member must satisfy regular expression pattern: [1-5]\\d\\d"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### GetModel

Describes an existing model defined for a RestApi resource.

```http
GET /restapis/example/models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: a1f9b799-fbe5-44d7-bdcf-ec9af1c8a586
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetModelTemplate

Generates a sample mapping template that can be used to transform a payload into the structure of a model.

```http
GET /restapis/example/models/example/default_template HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 1b437852-a79f-4fc6-928b-f90145cbe060
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetModels

Describes existing Models defined for a RestApi resource.

```http
GET /restapis/example/models HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 3b96f551-3f45-445a-ac15-6f6449d84214
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRequestValidator

Gets a RequestValidator of a given RestApi.

```http
GET /restapis/example/requestvalidators/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 3997aecb-7eac-4695-b058-227adb48c059
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRequestValidators

Gets the RequestValidators collection of a given RestApi.

```http
GET /restapis/example/requestvalidators HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: ce100d7f-649d-497c-ba98-a252320ccde3
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResource

Lists information about a resource.

```http
GET /restapis/example/resources/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: d93a46e7-cbca-4e7e-b99e-eb811880f026
content-length: 80
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Resource identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResources

Lists information about a collection of Resource resources.

```http
GET /restapis/example/resources HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: dbd86e09-6e60-4a55-b46f-f1dc1e63d83f
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#2-getresources) for a successful call.

### GetRestApi

Lists the RestApi resource in the collection.

```http
GET /restapis/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: dfac1910-ffb7-4d49-becf-d137ab0c62fe
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRestApis

Lists the RestApis resources for your collection.

```http
GET /restapis HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 69842b9b-3f8e-4b00-b2ac-bfccade254e3
content-length: 287
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "item": [
    {
      "id": "gdzedtum93",
      "name": "example",
      "createdDate": 1798748026,
      "apiKeySource": "HEADER",
      "endpointConfiguration": {
        "types": [
          "EDGE"
        ],
        "ipAddressType": "ipv4"
      },
      "tags": {},
      "disableExecuteApiEndpoint": false,
      "rootResourceId": "gea544ykjs",
      "securityPolicy": "TLS_1_0",
      "apiStatus": "AVAILABLE"
    }
  ]
… (1 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetSdk

Generates a client SDK for a RestApi and Stage.

```http
GET /restapis/example/stages/example/sdks/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 2f5f97d3-44e2-495b-8466-fcf0da398243
content-length: 77
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid stage identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetSdkType

Gets an SDK type.

```http
GET /sdktypes/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: d9042185-e373-4fea-9cbd-86480814ae05
content-length: 73
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "No SDK generator for 'example'"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetSdkTypes

Gets SDK types

```http
GET /sdktypes HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 5e6499eb-11f9-45b5-b41c-3b045d0c6962
content-length: 1884
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "item": [
    {
      "id": "java",
      "friendlyName": "Java SDK",
      "description": "Java SDK generator for API Gateway APIs",
      "configurationProperties": [
        {
          "name": "service.name",
          "friendlyName": "Service Name",
          "description": "Name of the service which is used to derive the Java interface name for your client",
          "required": true
        },
        {
          "name": "java.package-name",
          "friendlyName": "Java Package Name",
          "description": "Name of the Java package your code will be generated under",
          "required": true
        },
        {
… (58 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetStage

Gets information about a Stage resource.

```http
GET /restapis/example/stages/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: d80cfff6-2a80-45af-b342-8b4192f4bd54
content-length: 77
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid stage identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetStages

Gets information about one or more Stage resources.

```http
GET /restapis/example/stages HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: fc2e77fe-90f0-4bb9-b975-41069edb7817
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetTags

Gets the Tags collection for a given resource.

```http
GET /tags/arn%3Aaws%3Aapigateway%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 00d06204-e8eb-4c95-a232-d3956028f53d
content-length: 81
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid ARN specified in the request"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetUsage

Gets the usage data of a usage plan in a specified time interval.

```http
GET /usageplans/example/usage?startDate=example&endDate=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: e4460db9-6ded-475a-bb5d-98bd49efccf3
content-length: 74
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Usage Plan ID specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetUsagePlan

Gets a usage plan of a given plan identifier.

```http
GET /usageplans/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: d100756e-3521-4f77-a81b-df09e502d03a
content-length: 74
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Usage Plan ID specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetUsagePlanKey

Gets a usage plan key of a given key identifier.

```http
GET /usageplans/example/keys/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: a75f24b6-b0c7-4fae-a155-8d6f07e3440b
content-length: 79
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API Key identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetUsagePlanKeys

Gets all the usage plan keys representing the API keys added to a specified usage plan.

```http
GET /usageplans/example/keys HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 4e45d59f-d885-412c-8145-1fc090fbedd3
content-length: 11
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "item": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetUsagePlans

Gets all the usage plans of the caller's account.

```http
GET /usageplans HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 64d39437-15cd-449a-b349-1aceb995edc7
content-length: 68
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "item": [
    {
      "id": "yx4ut8",
      "name": "example",
      "apiStages": [],
      "tags": {}
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetVpcLink

Gets a specified VPC link under the caller's account in a region.

```http
GET /vpclinks/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 63cc9568-de65-4286-9e8b-d0d13269f3a7
content-length: 80
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Vpc Link identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetVpcLinks

Gets the VpcLinks collection under the caller's account in a selected region.

```http
GET /vpclinks HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: d4c4d96b-ec64-4e23-9940-1e8fae8bb644
content-length: 11
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "item": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ImportApiKeys

Import API keys from an external source, such as a CSV-formatted file.

```http
POST /apikeys?mode=import&format=csv HTTP/1.1
Content-Type: application/octet-stream
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

example
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: e4038045-43d3-4874-ab1f-a09aa0d50d09
content-length: 75
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "BadRequestException",
  "message": "Missing required column 'Key' "
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ImportDocumentationParts

Imports documentation parts

```http
PUT /restapis/example/documentation/parts HTTP/1.1
Content-Type: application/octet-stream
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

example
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 65cb1dfb-19db-41df-839b-7f6071e81eca
content-length: 90
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "BadRequestException",
  "message": "Unable to build importer with provided input."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ImportRestApi

A feature of the API Gateway control service for creating a new API from an external API definition file.

```http
POST /restapis?mode=import HTTP/1.1
Content-Type: application/octet-stream
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

example
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 0fa53532-49c2-4f88-9a64-9eadcd815dfd
content-length: 84
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "BadRequestException",
  "message": "Unable to determine OAS/Swagger version"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### PutGatewayResponse

Creates a customization of a GatewayResponse of a specified response type and status code on the given RestApi.

```http
PUT /restapis/example/gatewayresponses/DEFAULT_4XX HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 83070bb5-7373-4798-9fb7-298d0da5593c
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutIntegration

Sets up a method's integration.

```http
PUT /restapis/example/resources/example/methods/example/integration HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Content-Length: 15
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "type": "HTTP"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: faac8777-4566-43be-9f2a-b557c1985885
content-length: 80
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Resource identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-putintegration) for a successful call.

### PutIntegrationResponse

Represents a put integration.

```http
PUT /restapis/example/resources/example/methods/example/integration/responses/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 0dd284dd-6bed-4932-88ce-aebe6e0be7c6
content-length: 195
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'statusCode' failed to satisfy constraint: Member must satisfy regular expression pattern: [1-5]\\d\\d"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-putintegrationresponse) for a successful call.

### PutMethod

Add a method to an existing Resource resource.

```http
PUT /restapis/example/resources/example/methods/example HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "authorizationType": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 419c5a22-fedb-4fbb-af28-6ff3b736ab4b
content-length: 135
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid HttpMethod specified. Valid options are GET,PUT,POST,DELETE,PATCH,OPTIONS,HEAD,ANY"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-putmethod) for a successful call.

### PutMethodResponse

Adds a MethodResponse to an existing Method resource.

```http
PUT /restapis/example/resources/example/methods/example/responses/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: f6c80db4-37e8-4250-b9f1-5e525c4db177
content-length: 195
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'statusCode' failed to satisfy constraint: Member must satisfy regular expression pattern: [1-5]\\d\\d"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-putmethodresponse) for a successful call.

### PutRestApi

A feature of the API Gateway control service for updating an existing API with an input of external API definitions.

```http
PUT /restapis/example HTTP/1.1
Content-Type: application/octet-stream
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

example
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: aca1e809-f8a1-47f1-9e15-c793e4eca123
content-length: 84
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "BadRequestException",
  "message": "Unable to determine OAS/Swagger version"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### RejectDomainNameAccessAssociation

Rejects a domain name access association with a private custom domain name.

```http
POST /rejectdomainnameaccessassociations?domainNameAccessAssociationArn=arn%3Aaws%3Aapigateway%3Aus-east-1%3A000000000000%3Aexample%2Fexample&domainNameArn=arn%3Aaws%3Aapigateway%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: fc8040f3-8d25-4d38-9a2e-36a7903033cb
content-length: 79
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid domain name ARN specified."
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### TagResource

Adds or updates a tag on a given resource.

```http
PUT /tags/arn%3Aaws%3Aapigateway%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 778f399e-0e74-47c5-8938-b186d3e67c83
content-length: 81
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid ARN specified in the request"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### TestInvokeAuthorizer

Simulate the execution of an Authorizer in your RestApi with headers, parameters, and an incoming request body.

```http
POST /restapis/example/authorizers/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: cb8e89d9-0c25-4d24-9d1e-ca1db4cc3960
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TestInvokeMethod

Simulate the invocation of a Method in your RestApi with headers, parameters, and an incoming request body.

```http
POST /restapis/example/resources/example/methods/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: f3224583-5d10-40b8-9cc7-6006ce2aec75
content-length: 80
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Resource identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#9-testinvokemethod) for a successful call.

### UntagResource

Removes a tag from a given resource.

```http
DELETE /tags/arn%3Aaws%3Aapigateway%3Aus-east-1%3A000000000000%3Aexample%2Fexample?tagKeys=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 88677ac4-49ca-42f9-9ece-8a332caddf85
content-length: 81
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "BadRequestException",
  "message": "Invalid ARN specified in the request"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateAccount

Changes information about the current Account resource.

```http
PATCH /account HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 39f09f54-72dc-40b9-95f9-8222b9ee4e02
content-length: 106
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "throttleSettings": {
    "burstLimit": 5000,
    "rateLimit": 10000.0
  },
  "features": [
    "UsagePlans"
  ],
  "apiKeyVersion": "4"
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### UpdateApiKey

Changes information about an ApiKey resource.

```http
PATCH /apikeys/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: e8a5c1de-6251-4045-a65a-e3103651e6da
content-length: 79
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API Key identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateAuthorizer

Updates an existing Authorizer resource.

```http
PATCH /restapis/example/authorizers/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: b3565f21-64fc-4399-8819-4a33dbbcea76
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateBasePathMapping

Changes information about the BasePathMapping resource.

```http
PATCH /domainnames/example/basepathmappings/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 362cbe8a-890b-42a1-873a-59bb2ca2f00c
content-length: 83
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid domain name identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateClientCertificate

Changes information about an ClientCertificate resource.

```http
PATCH /clientcertificates/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 8243b6d2-525d-4b3f-b652-45eb2496207c
content-length: 82
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid client certificate id specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDeployment

Changes information about a Deployment resource.

```http
PATCH /restapis/example/deployments/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 1e659589-0c6a-4ffb-91c0-c71fcdbea6ce
content-length: 82
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Deployment identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDocumentationPart

Updates a documentation part.

```http
PATCH /restapis/example/documentation/parts/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: b0f9256f-2591-42b6-97c3-2e9488f120a2
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDocumentationVersion

Updates a documentation version.

```http
PATCH /restapis/example/documentation/versions/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: a4920c06-26eb-4c1b-bdf6-3ca4f0130df8
content-length: 82
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Documentation version specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDomainName

Changes information about the DomainName resource.

```http
PATCH /domainnames/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 80943296-aa69-4015-982c-c50374326227
content-length: 83
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid domain name identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateGatewayResponse

Updates a GatewayResponse of a specified response type on the given RestApi.

```http
PATCH /restapis/example/gatewayresponses/DEFAULT_4XX HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 470271e4-93ec-4888-9c01-462ba982dc99
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateIntegration

Represents an update integration.

```http
PATCH /restapis/example/resources/example/methods/example/integration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: b73bb532-0037-4fd4-ae84-34e971e8975a
content-length: 80
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Resource identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateIntegrationResponse

Represents an update integration response.

```http
PATCH /restapis/example/resources/example/methods/example/integration/responses/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: fd49f152-263c-45d2-843b-9e743610ff14
content-length: 195
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'statusCode' failed to satisfy constraint: Member must satisfy regular expression pattern: [1-5]\\d\\d"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateMethod

Updates an existing Method resource.

```http
PATCH /restapis/example/resources/example/methods/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: a4eaa7a2-2075-44c9-8779-d4ace8036eea
content-length: 80
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Resource identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateMethodResponse

Updates an existing MethodResponse resource.

```http
PATCH /restapis/example/resources/example/methods/example/responses/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 7d26e654-4010-449e-bb7f-30221b921876
content-length: 195
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'statusCode' failed to satisfy constraint: Member must satisfy regular expression pattern: [1-5]\\d\\d"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateModel

Changes information about a model.

```http
PATCH /restapis/example/models/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 99646749-0884-401b-ae8e-5e689d3bb87e
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateRequestValidator

Updates a RequestValidator of a given RestApi.

```http
PATCH /restapis/example/requestvalidators/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 8ccd98a3-c161-429b-8fd7-098dfb880b8b
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateResource

Changes information about a Resource resource.

```http
PATCH /restapis/example/resources/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 974c432f-c73f-4fc7-a4e3-b37efec74220
content-length: 80
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Resource identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateRestApi

Changes information about the specified API.

```http
PATCH /restapis/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 1fc58414-93ab-45dd-b86c-a8213b5fc6d5
content-length: 96
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid API identifier specified 000000000000:example"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateStage

Changes information about a Stage resource.

```http
PATCH /restapis/example/stages/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: d064b5a9-53c8-4f10-a99b-69f7be2d9886
content-length: 77
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid stage identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateUsage

Grants a temporary extension to the remaining quota of a usage plan associated with a specified API key.

```http
PATCH /usageplans/example/keys/example/usage HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 12259b3e-3cb0-4ced-b1a3-a14c95859231
content-length: 74
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Usage Plan ID specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateUsagePlan

Updates a usage plan of a given plan Id.

```http
PATCH /usageplans/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: dc932e09-ee9f-4473-b0e2-da0ec83b40d3
content-length: 74
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Usage Plan ID specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateVpcLink

Updates an existing VpcLink of a specified identifier.

```http
PATCH /vpclinks/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201347Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 8fcd41ab-6eea-4a54-b4bf-815986bf6a9b
content-length: 80
date: Thu, 31 Dec 2026 20:13:47 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Vpc Link identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
