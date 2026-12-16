# Amazon API Gateway (REST APIs)

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `API Gateway`
- **sigv4 signing name:** `apigateway`
- **Endpoint prefix:** `apigateway`
- **ARN namespace:** `apigateway`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `apigateway`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261216T095626Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: d06dab06-b58e-4a58-a578-6a0be379cf78
content-length: 299
date: Wed, 16 Dec 2026 09:56:26 GMT

{
  "id": "5tfkwckbnk",
  "name": "docs-demo",
  "createdDate": 1797414986,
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
  "rootResourceId": "de931valy1",
  "securityPolicy": "TLS_1_0",
  "apiStatus": "AVAILABLE"
}
```

### 2. GetResources

Every API starts with the root resource, `/`.

**Request**

```http
GET /restapis/5tfkwckbnk/resources HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: c13c4ff8-ecd4-49a2-be91-a0c94108cebc
content-length: 41
date: Wed, 16 Dec 2026 09:56:26 GMT

{
  "item": [
    {
      "id": "de931valy1",
      "path": "/"
    }
  ]
}
```

### 3. CreateResource

**Request**

```http
POST /restapis/5tfkwckbnk/resources/de931valy1 HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095626Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "pathPart": "orders"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: f0e40097-e6d3-4f83-a2cf-6cff4612b436
content-length: 76
date: Wed, 16 Dec 2026 09:56:26 GMT

{
  "id": "03y3p8",
  "parentId": "de931valy1",
  "pathPart": "orders",
  "path": "/orders"
}
```

### 4. PutMethod

**Request**

```http
PUT /restapis/5tfkwckbnk/resources/03y3p8/methods/GET HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095626Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "authorizationType": "NONE"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: e9f6a3e0-1489-482d-8525-a6bac6c02d78
content-length: 70
date: Wed, 16 Dec 2026 09:56:26 GMT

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
PUT /restapis/5tfkwckbnk/resources/03y3p8/methods/GET/integration HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095626Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 5862185a-0442-4c48-8586-4a45e93972db
content-length: 225
date: Wed, 16 Dec 2026 09:56:26 GMT

{
  "type": "MOCK",
  "requestTemplates": {
    "application/json": "{\"statusCode\": 200}"
  },
  "passthroughBehavior": "WHEN_NO_MATCH",
  "timeoutInMillis": 29000,
  "cacheNamespace": "03y3p8",
  "cacheKeyParameters": [],
  "responseTransferMode": "BUFFERED"
}
```

### 6. PutMethodResponse

**Request**

```http
PUT /restapis/5tfkwckbnk/resources/03y3p8/methods/GET/responses/200 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 7bdb935c-198a-42a5-b819-2049552c6aa0
content-length: 20
date: Wed, 16 Dec 2026 09:56:26 GMT

{
  "statusCode": "200"
}
```

### 7. PutIntegrationResponse

The body the mock returns.

**Request**

```http
PUT /restapis/5tfkwckbnk/resources/03y3p8/methods/GET/integration/responses/200 HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095626Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: a660750c-a827-4f25-aa27-a17476931f75
content-length: 80
date: Wed, 16 Dec 2026 09:56:26 GMT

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
POST /restapis/5tfkwckbnk/deployments HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095626Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "stageName": "prod"
}
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 103adb30-6eba-494c-9dc8-3e1d589bb8b6
content-length: 40
date: Wed, 16 Dec 2026 09:56:26 GMT

{
  "id": "6isl5t",
  "createdDate": 1797414986
}
```

### 9. TestInvokeMethod

Runs the method without an HTTP call to the stage.

**Request**

```http
POST /restapis/5tfkwckbnk/resources/03y3p8/methods/GET HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: b49ba822-baf9-43a5-8aec-faa565abbd26
content-length: 1456
date: Wed, 16 Dec 2026 09:56:26 GMT

{
  "status": 200,
  "body": "{\"orders\": []}",
  "headers": {
    "Content-Type": "application/json",
    "X-Amzn-Trace-Id": "Root=1-6b22604a-55324a208687c876c53ccffc;Parent=850d4e5b56905319;Sampled=0"
  },
  "multiValueHeaders": {
    "Content-Type": [
      "application/json"
    ],
    "X-Amzn-Trace-Id": [
      "Root=1-6b22604a-55324a208687c876c53ccffc;Parent=850d4e5b56905319;Sampled=0"
    ]
  },
  "log": "Execution log for request dfe85bd7-af29-423e-939d-5a8b6666163f\nWed Dec 16 09:56:26 UTC 2026 : Starting execution for request: dfe85bd7-af29-423e-939d-5a8b6666163f\nWed Dec 16 09:56:26 UTC 2026 : HTTP Method: GET, Resource Path: /orders\nWed Dec 16 09:56:26 UTC 2026 : Method request path: {}\nWed Dec 16 09:56:26 UTC 2026 : Method request query string: {}\nWed Dec 16 09:56:26 UTC 2026 : Method request headers: {}\nWed Dec 16 09:56:26 UTC 2026 : Method request body before transformations: \nWed Dec 16 09:56:26 UTC 2026 : Endpoint request body after transformations: {\"statusCode\": 200}\nWed Dec 16 09:56:26 UTC 2026 : Endpoint response body before transformations: {\"statusCode\": 200}\nWed Dec 16 09:56:26 UTC 2026 : Method response body after transformations: {\"orders\": []}\nWed Dec 16 09:56:26 UTC 2026 : Method response headers: {Content-Type=application/json, X-Amzn-Trace-Id=Root=1-6b22604a-55324a208687c876c53ccffc;Parent=850d4e5b56905319;Sampled=0}\nWed Dec 16 09:56:26 UTC 2026 : Successfully completed execution\nWed Dec 16 09:56:26 UTC 2026 : Method completed with status: 200\n",
  "latency": 8
}
```

### 10. DeleteRestApi

**Request**

```http
DELETE /restapis/5tfkwckbnk HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 202 Accepted
content-type: application/json
x-amzn-requestid: 996868a8-e62d-43dc-99ac-18bcdd6768a5
content-length: 0
date: Wed, 16 Dec 2026 09:56:26 GMT
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 124 operations, 15 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CreateApiKey

Create an ApiKey resource.

```http
POST /apikeys HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 2e41736f-f564-4cdd-94c3-633ed40ebc4e
content-length: 165
date: Wed, 16 Dec 2026 09:56:26 GMT

{
  "id": "sld81uforx",
  "value": "eYG8SqWXZka9L6W8pthZC7LEwHSB15Ty1eGcNdUj",
  "enabled": false,
  "createdDate": 1797414986,
  "lastUpdatedDate": 1797414986,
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
X-Amz-Date: 20261216T095626Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "type": "TOKEN"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: ce65c0b8-5415-49b6-9fd9-e5f3cfe0ea48
content-length: 85
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "restApiId": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 67d83771-3f55-4fac-922d-d8ae6f0442b5
content-length: 83
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 62348fad-5709-42d2-a1cb-ff9ff8eba306
content-length: 96
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 6f4dbe53-05f6-47cd-b15b-8fdf9ab55b1e
content-length: 102
date: Wed, 16 Dec 2026 09:56:26 GMT

{
  "__type": "BadRequestException",
  "message": "properties must be a content map encoded as a JSON string"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateDocumentationVersion

Creates a documentation version

```http
POST /restapis/example/documentation/versions HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095626Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "documentationVersion": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: babe0292-a960-4ef9-b604-7ae067670cec
content-length: 96
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "domainName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 1516956a-02db-49b1-8892-3539047c0c89
content-length: 155
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: a7041319-198e-410d-bc7c-0df3d94ea771
content-length: 79
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example",
  "contentType": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 4f4379b7-1a3a-4fc3-8aea-6cc5fa04ed93
content-length: 84
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: cfe7b649-4a90-4d60-b457-6991596df15e
content-length: 82
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "pathPart": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: ac9eb062-7592-400c-b53d-fef127437f4a
content-length: 96
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: e33bd345-3834-4ca4-85a2-5027d656b723
content-length: 276
date: Wed, 16 Dec 2026 09:56:26 GMT

{
  "id": "8lnht7n99m",
  "name": "example",
  "createdDate": 1797414986,
  "apiKeySource": "HEADER",
  "endpointConfiguration": {
    "types": [
      "EDGE"
    ],
    "ipAddressType": "ipv4"
  },
  "tags": {},
  "disableExecuteApiEndpoint": false,
  "rootResourceId": "kewcdyieer",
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
X-Amz-Date: 20261216T095626Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "stageName": "example",
  "deploymentId": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 2575dd47-4e19-4264-b637-692d94ae954b
content-length: 96
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: 150467be-d917-4bfc-ac3d-d6ebc663007c
content-length: 61
date: Wed, 16 Dec 2026 09:56:26 GMT

{
  "id": "6qqr9hoih7",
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
X-Amz-Date: 20261216T095626Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "keyId": "example",
  "keyType": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 0ca3178a-31cf-41cd-b111-bca7d85ec50a
content-length: 108
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 0067ae0d-327a-4101-9bc6-16d4df147107
content-length: 88
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 141a441f-391d-49aa-a3f5-0a21ec8aa108
content-length: 79
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 659944f1-15ca-4482-a1f3-167bde164811
content-length: 96
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 0d91c8c6-3469-41d6-80e4-a841907d4f09
content-length: 83
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: c1cf84c2-6e19-4bd4-9ec7-18ff387fb5e9
content-length: 82
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 02ef1dba-4e2e-46e7-8aad-730ab74d3153
content-length: 82
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 86d80833-2e2d-4cd6-8453-32e799007665
content-length: 96
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 52d74559-108d-40ec-b667-7b11ce2cfddc
content-length: 82
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: c6a918e3-7a9b-4a0f-a3f0-c0879b6ff79a
content-length: 83
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 1c5a1b45-1e17-4f38-9cf4-bc6a5489bd85
content-length: 98
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 2e001967-4e36-4739-949d-b21855bd83f0
content-length: 96
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: f4a212b9-6349-41bf-ad8f-37b0dc7a9799
content-length: 80
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 6ef32c06-a039-446c-a6ab-01a4f94954bb
content-length: 195
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 9c3433ce-51ab-4956-86bc-7575dfef5b46
content-length: 80
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c6c12ed3-e03b-4327-bc61-4e99c504ab1c
content-length: 195
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 40df4175-c8d2-4d54-a596-3778768af82f
content-length: 96
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 0aeb9896-d924-4097-ba7e-aa0cdd524bb8
content-length: 96
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: f4e66a76-1a1a-4e15-a360-f4f6c9b03740
content-length: 80
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 92454a85-737a-41fc-ab00-b4db98603b7c
content-length: 96
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: d6366fc4-ef0a-4afa-9d46-6771e676b2d2
content-length: 77
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 19147829-e450-419d-a827-e7012e5f667c
content-length: 74
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: cafdd20e-8e25-45e8-85d9-7c4aeb073df6
content-length: 79
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 20367042-a492-44c3-8319-fd2e0c3f274b
content-length: 80
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 2c4e2584-2e48-42c8-8a86-980bceb495b4
content-length: 77
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 15c76dd2-34bd-4e90-b820-b512b914bb05
content-length: 77
date: Wed, 16 Dec 2026 09:56:26 GMT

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
X-Amz-Date: 20261216T095626Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 201 Created
content-type: application/json
x-amzn-requestid: d65e1298-acb4-4d98-8401-fe9c4dd5c992
content-length: 1162
date: Wed, 16 Dec 2026 09:56:27 GMT

{
  "clientCertificateId": "antq0n",
  "pemEncodedCertificate": "-----BEGIN CERTIFICATE-----\r\nMIICrjCCAZagAwIBAgIUT4Vggbk3a7qfIM/wMUYif2c8I3IwDQYJKoZIhvcNAQEL\r\nBQAwETEPMA0GA1UEAwwGYW50cTBuMB4XDTI2MTIxNjA5NTYyNloXDTI3MTIxNjA5\r\nNTYyNlowETEPMA0GA1UEAwwGYW50cTBuMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A\r\nMIIBCgKCAQEArc8dLOAqnQElJTPPlXY7Ll1W37WVG+YoDTQw0rFWcP/MSz6mQ19D\r\n96qyxca1hAOdDbAZamgSWv4sQTvhZgcuMFTUDzibr496NUGRPXOG9lcq/E6g24Fd\r\nJWr/I8R9Mai+wFYln6qivyONrIsqjuskqcrRg22Frz3cBFG1SZUSEyHEjn1B6IYV\r\nfuSxRitXf6KW4FDlEavQxcFyTX9t8F8KA5HZkr7PbynqqGGPTW5qW1DE/4OMKYI6\r\npJoc8JkfhsJV85PDo+p4xwcNBpYTNfnJGmmbLGj+W5qyg5m7ZcmkBfAhXNoAY6/X\r\np+NqJU9qOLJ3JMfqOFXMBmqQBU06hhsDrQIDAQABMA0GCSqGSIb3DQEBCwUAA4IB\r\nAQBFkISRvH6hLrJ/Sh4rTG7igoKn5M8ZfHUVTTCWtXi5qZY4fT/YK2OnUzOo3Bxo\r\ncquzuFAacUGLsok9p/mxI2vAZpmH+TtQ5z5qLYg5GhmDM8DGevWqc2SxUA6w6KNZ\r\nJKIhAUdO7hxUgWIIQtJRvHOdaxNVJ/TazdiK1wsdLilLMnaXXDDqSfL4JRgFfCXX\r\nkAiP+X4OHBZisea7wEgOHqOZ5d2+AjfjnQG3BX3j2F5cwo7UbZs9QbzSj+Lc9FOF\r\nrQiKj/ojT4ow8CPZoHmFq+3P6VwUefL+y0jDpZJcATJF3N0bUz+u3fGKy6HdBfqX\r\nctWYq8Yf1wtsnnqNyer2wqdM\r\n-----END CERTIFICATE-----\r\n",
  "createdDate": 1797414986,
  "expirationDate": 1828950986,
  "tags": {}
}
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### GetAccount

Gets information about the current Account resource.

```http
GET /account HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 79b98e94-8235-452e-8a7c-c588b27428d6
content-length: 106
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 7e4bb220-6235-41af-8b62-bfd2ce34f5a7
content-length: 79
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 00deeaf3-b33c-41a6-8b1d-c820e77d5d1c
content-length: 125
date: Wed, 16 Dec 2026 09:56:27 GMT

{
  "item": [
    {
      "id": "sld81uforx",
      "enabled": false,
      "createdDate": 1797414986,
      "lastUpdatedDate": 1797414986,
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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 33ce9290-5a60-465b-9f84-2af214a0fd30
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 964d0ed9-f4a9-499b-a18c-b5b7cee30fa1
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: d9242b3c-68fd-4072-b36d-8910f8b07249
content-length: 83
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 7a2fa33a-9792-4b93-bc90-7cc4a09b045f
content-length: 83
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 2c865513-8cda-42d7-99fb-4d108950d2c7
content-length: 82
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 2c6eb8c0-03eb-45c2-99ca-252a4880f998
content-length: 1173
date: Wed, 16 Dec 2026 09:56:27 GMT

{
  "item": [
    {
      "clientCertificateId": "antq0n",
      "pemEncodedCertificate": "-----BEGIN CERTIFICATE-----\r\nMIICrjCCAZagAwIBAgIUT4Vggbk3a7qfIM/wMUYif2c8I3IwDQYJKoZIhvcNAQEL\r\nBQAwETEPMA0GA1UEAwwGYW50cTBuMB4XDTI2MTIxNjA5NTYyNloXDTI3MTIxNjA5\r\nNTYyNlowETEPMA0GA1UEAwwGYW50cTBuMIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8A\r\nMIIBCgKCAQEArc8dLOAqnQElJTPPlXY7Ll1W37WVG+YoDTQw0rFWcP/MSz6mQ19D\r\n96qyxca1hAOdDbAZamgSWv4sQTvhZgcuMFTUDzibr496NUGRPXOG9lcq/E6g24Fd\r\nJWr/I8R9Mai+wFYln6qivyONrIsqjuskqcrRg22Frz3cBFG1SZUSEyHEjn1B6IYV\r\nfuSxRitXf6KW4FDlEavQxcFyTX9t8F8KA5HZkr7PbynqqGGPTW5qW1DE/4OMKYI6\r\npJoc8JkfhsJV85PDo+p4xwcNBpYTNfnJGmmbLGj+W5qyg5m7ZcmkBfAhXNoAY6/X\r\np+NqJU9qOLJ3JMfqOFXMBmqQBU06hhsDrQIDAQABMA0GCSqGSIb3DQEBCwUAA4IB\r\nAQBFkISRvH6hLrJ/Sh4rTG7igoKn5M8ZfHUVTTCWtXi5qZY4fT/YK2OnUzOo3Bxo\r\ncquzuFAacUGLsok9p/mxI2vAZpmH+TtQ5z5qLYg5GhmDM8DGevWqc2SxUA6w6KNZ\r\nJKIhAUdO7hxUgWIIQtJRvHOdaxNVJ/TazdiK1wsdLilLMnaXXDDqSfL4JRgFfCXX\r\nkAiP+X4OHBZisea7wEgOHqOZ5d2+AjfjnQG3BX3j2F5cwo7UbZs9QbzSj+Lc9FOF\r\nrQiKj/ojT4ow8CPZoHmFq+3P6VwUefL+y0jDpZJcATJF3N0bUz+u3fGKy6HdBfqX\r\nctWYq8Yf1wtsnnqNyer2wqdM\r\n-----END CERTIFICATE-----\r\n",
      "createdDate": 1797414986,
      "expirationDate": 1828950986,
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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: e9e67e3f-d05a-4c35-aa9b-e9be38d287a2
content-length: 82
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: efe222d0-2bd1-4bb9-b5fb-aa24eafcb1b0
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 91695883-e064-4786-a703-1866992bcf46
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 5ff6c00f-22bf-4220-8c19-ba783a86e5f6
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 0c0081cb-9b6b-4706-911f-bf8f8961693b
content-length: 82
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 4ba9ed19-d5fb-4225-aad4-324559ece62e
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 89fec111-9dc1-40a0-8e49-081ad02180e0
content-length: 83
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 3550ba2d-f970-497a-817e-798990f7458d
content-length: 11
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: b8e7aff7-9889-4492-ada4-1e763dc0cc5d
content-length: 11
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 53f000b9-6c30-4952-a0f7-6941587e497f
content-length: 79
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 9ed632e8-095e-487a-a959-2498e4e91635
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 42522b6c-6d46-404d-b96c-71b681e40733
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: eba60fab-7452-4771-9fbc-81e24c43adae
content-length: 80
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: cb9f23dc-132f-4718-bb73-a293838176b7
content-length: 195
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: a9ad8191-0d9e-49f2-aa6c-0b32bffcafc8
content-length: 80
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 734f4c50-5d2a-425d-aa09-cb1021af47f5
content-length: 195
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 80932f5a-96f5-4a17-9c9e-1be3114ebc36
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 9baca7de-c7ad-4293-9aec-673f3d340f2a
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 3e1fc6d5-74f5-445b-9031-5b9cad6ce500
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: f81261d8-9962-435b-8b8d-5bd4c74fe063
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: ac49c741-e5d7-49db-88be-aae5c456a6fb
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: ecd3ed7e-f34d-481c-9949-fa4c4ad42429
content-length: 80
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 248318ba-57da-4c46-a13b-cc6dcd725993
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: e9fdccd4-6bf3-4c77-818b-d49a5ff1adb2
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: e70e220a-9596-4494-aba7-53bd8da31ec6
content-length: 287
date: Wed, 16 Dec 2026 09:56:27 GMT

{
  "item": [
    {
      "id": "8lnht7n99m",
      "name": "example",
      "createdDate": 1797414986,
      "apiKeySource": "HEADER",
      "endpointConfiguration": {
        "types": [
          "EDGE"
        ],
        "ipAddressType": "ipv4"
      },
      "tags": {},
      "disableExecuteApiEndpoint": false,
      "rootResourceId": "kewcdyieer",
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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: a35537a2-8e29-4fd0-b408-bcebb121c9e2
content-length: 77
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: e2302193-d238-43be-8f59-0dee6f4af208
content-length: 73
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: ed48318e-9dcb-4d56-ab1b-8325d5b2855d
content-length: 1884
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 5d9bb895-43e0-436e-9cbd-11fc100af8a1
content-length: 77
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 3b14521d-7037-43ef-8f51-7d262dd810d2
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 081617af-3533-4f67-9e7d-8b901ceb2018
content-length: 81
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: ea04c9dc-af1e-4f55-a4da-235db45c18b3
content-length: 74
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 477f77b7-d20a-4a96-a14f-1a390d7a49c0
content-length: 74
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 90bf2ec6-c00a-40e4-a680-387082d62907
content-length: 79
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 5349c558-1b08-4612-8cf8-306a7d6ee91e
content-length: 11
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: fdca617e-6fa8-4a47-ab81-7e812ca379e5
content-length: 72
date: Wed, 16 Dec 2026 09:56:27 GMT

{
  "item": [
    {
      "id": "6qqr9hoih7",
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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 115776a1-490c-429c-931b-8aa6a30cd0bd
content-length: 80
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: 1011f36d-5e94-4f16-a7cd-0f1914db2844
content-length: 11
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

example
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 0965aa3e-3c5e-4c63-8a71-98774119c540
content-length: 75
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

example
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 4a4a3fda-12fe-459b-8d89-fcb4bc1420d0
content-length: 90
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

example
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 76a614d4-0579-42f0-a357-087992d1e3ee
content-length: 84
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 8004db13-9ac8-444e-bc04-5ecb2d744efe
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Content-Length: 15
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "type": "HTTP"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: fe1f7dea-f1cf-4c2d-98d8-bd32354cff26
content-length: 80
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: d31e7934-e391-4d55-82db-2ce15df69b15
content-length: 195
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "authorizationType": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: e5ea7581-92c5-4138-9291-49a46bea3995
content-length: 135
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: 60c76e19-3592-45d8-b589-8ff5edf762e4
content-length: 195
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Content-Length: 7
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

example
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 52d2a7ca-6599-4933-a11b-4f410b85592b
content-length: 84
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: ca99ea1e-d5f6-4fe7-9f5e-60840596e3b2
content-length: 79
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 0952aac0-f06e-4e87-ba81-0d20ebc1af78
content-length: 81
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 63fc70b0-49ab-4e6b-a50a-ca8f34fe45f8
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 23291cde-f261-4d08-beaf-f5ee8b4030de
content-length: 80
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
x-amzn-requestid: 1e7ea116-1133-497c-9c16-6c9b9d7db9cd
content-length: 81
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
x-amzn-requestid: af29f71c-69dc-48df-98cb-fb35dc71f06e
content-length: 106
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 33afe2c4-6f1b-44be-9045-6d5483a32c6f
content-length: 79
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 80a29e7a-ad87-4a99-a667-437f1aed2cee
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: bc944593-2687-41e9-bfcb-742b04591773
content-length: 83
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 0732a34f-dc5a-480f-8924-bb76c14aa2cd
content-length: 82
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: eb546d12-2225-4578-9a86-ff5f73861f38
content-length: 82
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 2082c15f-9a4f-4965-b7ab-2a0e55f1706e
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 9d43a45e-d346-4091-9588-a9de32d82665
content-length: 82
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: a5898086-adfa-4599-b5ec-e0ce1e96d890
content-length: 83
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: b66de04c-7440-48fb-8d33-5b30bff49ed8
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 347df4c5-e1e4-4cb8-870b-19beda0dc578
content-length: 80
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: c0c205c0-960a-4437-b375-09e18a925d8a
content-length: 195
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 92f9061a-7502-430b-a2de-ad6c32898849
content-length: 80
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
x-amzn-requestid: a7471212-2299-4a89-9f24-088de0d5d11d
content-length: 195
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 02991ef2-f8e9-4f63-aeab-1811e3f07668
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 72284991-e4bc-4094-82e5-a1f5edfc9c9b
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: d6311dbf-6255-4aca-b2a4-0dcf7e968358
content-length: 80
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 087165f6-1acc-47c2-a2ce-1d23f29e5438
content-length: 96
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 16e314ee-b476-4371-98d8-96c0d596c41f
content-length: 77
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: 9c0f92fc-b46c-4b24-8cdd-12b8ff03e99d
content-length: 74
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: cf6ddadc-89de-43e1-a790-2871a5b5502c
content-length: 74
date: Wed, 16 Dec 2026 09:56:27 GMT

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
X-Amz-Date: 20261216T095627Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/apigateway/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
x-amzn-requestid: b30ab948-65db-4c4b-9c96-bed4f3e5d6d4
content-length: 80
date: Wed, 16 Dec 2026 09:56:27 GMT

{
  "__type": "NotFoundException",
  "message": "Invalid Vpc Link identifier specified"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
