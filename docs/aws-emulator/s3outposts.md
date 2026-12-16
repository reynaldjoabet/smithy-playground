# Amazon S3 on Outposts

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `S3Outposts`
- **sigv4 signing name:** `s3-outposts`
- **Endpoint prefix:** `s3-outposts`
- **ARN namespace:** `s3-outposts`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `s3-outposts`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListEndpoints`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:s3-outposts" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/S3Outposts/ListEndpoints'
```

## End-to-end walkthrough

Look for Outposts with S3 capacity and their endpoints. The emulator's account has no Outpost, so creating an endpoint is refused. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. ListOutpostsWithS3

**Request**

```http
GET /S3Outposts/ListOutpostsWithS3 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095830Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3-outposts/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 15
date: Wed, 16 Dec 2026 09:58:30 GMT

{
  "Outposts": []
}
```

### 2. CreateEndpoint

An endpoint would connect a VPC to S3 on an Outpost.

**Request**

```http
POST /S3Outposts/CreateEndpoint HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095830Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3-outposts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "OutpostId": "op-01ac5d28a6a232904",
  "SubnetId": "subnet-00000000000000001",
  "SecurityGroupId": "sg-00000000000000001"
}
```

**Response**

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 136
date: Wed, 16 Dec 2026 09:58:30 GMT

{
  "__type": "ResourceNotFoundException",
  "Message": "The specified outpost does not exist, or does not have S3 capacity provisioned on it."
}
```

### 3. ListEndpoints

**Request**

```http
GET /S3Outposts/ListEndpoints HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095830Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3-outposts/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 16
date: Wed, 16 Dec 2026 09:58:30 GMT

{
  "Endpoints": []
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 5 operations, 2 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CreateEndpoint

Creates an endpoint and associates it with the specified Outpost.

```http
POST /S3Outposts/CreateEndpoint HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095830Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3-outposts/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "OutpostId": "example",
  "SubnetId": "example",
  "SecurityGroupId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 508
date: Wed, 16 Dec 2026 09:58:30 GMT

{
  "__type": "ValidationException",
  "message": "3 validation errors detected: Value 'example' at 'outpostId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^(op-[a-f0-9]{17}|\\d{12}|ec2)$; Value 'example' at 'subnetId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^subnet-([0-9a-f]{8}|[0-9a-f]{17})$; Value 'example' at 'securityGroupId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^sg-([0-9a-f]{8}|[0-9a-f]{17})$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createendpoint) for a successful call.

### DeleteEndpoint

Deletes an endpoint.

```http
DELETE /S3Outposts/DeleteEndpoint?endpointId=example&outpostId=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095830Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3-outposts/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 344
date: Wed, 16 Dec 2026 09:58:30 GMT

{
  "__type": "ValidationException",
  "message": "2 validation errors detected: Value 'example' at 'endpointId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^[a-zA-Z0-9]{19}$; Value 'example' at 'outpostId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^(op-[a-f0-9]{17}|\\d{12}|ec2)$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListEndpoints

Lists endpoints associated with the specified Outpost.

```http
GET /S3Outposts/ListEndpoints HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095830Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3-outposts/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 16
date: Wed, 16 Dec 2026 09:58:30 GMT

{
  "Endpoints": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListOutpostsWithS3

Lists the Outposts with S3 on Outposts capacity for your Amazon Web Services account.

```http
GET /S3Outposts/ListOutpostsWithS3 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095830Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3-outposts/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 15
date: Wed, 16 Dec 2026 09:58:30 GMT

{
  "Outposts": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListSharedEndpoints

Lists all endpoints associated with an Outpost that has been shared by Amazon Web Services Resource Access Manager (RAM).

```http
GET /S3Outposts/ListSharedEndpoints?outpostId=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095830Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3-outposts/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 214
date: Wed, 16 Dec 2026 09:58:30 GMT

{
  "__type": "ValidationException",
  "message": "1 validation error detected: Value 'example' at 'outpostId' failed to satisfy constraint: Member must satisfy regular expression pattern: ^(op-[a-f0-9]{17}|\\d{12}|ec2)$"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.
