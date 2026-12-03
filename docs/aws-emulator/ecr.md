# Amazon Elastic Container Registry

## Wire protocol

- **Protocol:** `awsJson1_1`
- **Request routing:** `POST /` with header `X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.<OperationName>`, body is JSON with the modeled member names.
- **SDK id:** `ECR`
- **sigv4 signing name:** `ecr`
- **Endpoint prefix:** `api.ecr`
- **ARN namespace:** `ecr`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `ecr`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `DescribeRepositories`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:ecr" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DescribeRepositories' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a repository, attach a lifecycle policy, get a registry login token, then delete it. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateRepository

The repository URI points at the emulator itself (`127.0.0.1:9297/docs-demo/app`), so that is what `docker push` targets.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.CreateRepository
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "docs-demo/app",
  "imageTagMutability": "IMMUTABLE",
  "imageScanningConfiguration": {
    "scanOnPush": true
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 869ea4be-3a17-4777-bc1f-5d439ce8926f
content-length: 391
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "repository": {
    "repositoryArn": "arn:aws:ecr:us-east-1:000000000000:repository/docs-demo/app",
    "registryId": "000000000000",
    "repositoryName": "docs-demo/app",
    "repositoryUri": "000000000000.dkr.ecr.us-east-1.localhost/docs-demo/app",
    "createdAt": 1796313417.342,
    "imageTagMutability": "IMMUTABLE",
    "imageScanningConfiguration": {
      "scanOnPush": true
    },
    "encryptionConfiguration": {
      "encryptionType": "AES256"
    }
  }
}
```

### 2. PutLifecyclePolicy

A lifecycle policy expires old images.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.PutLifecyclePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 262
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "docs-demo/app",
  "lifecyclePolicyText": "{\"rules\": [{\"rulePriority\": 1, \"description\": \"keep 10\", \"selection\": {\"tagStatus\": \"any\", \"countType\": \"imageCountMoreThan\", \"countNumber\": 10}, \"action\": {\"type\": \"expire\"}}]}"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: bd22feac-77b9-4080-9125-90e7becb3128
content-length: 276
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "registryId": "000000000000",
  "repositoryName": "docs-demo/app",
  "lifecyclePolicyText": "{\"rules\":[{\"rulePriority\":1,\"description\":\"keep 10\",\"selection\":{\"tagStatus\":\"any\",\"countType\":\"imageCountMoreThan\",\"countNumber\":10},\"action\":{\"type\":\"expire\"}}]}"
}
```

### 3. DescribeRepositories

The repository and its settings.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DescribeRepositories
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryNames": [
    "docs-demo/app"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: bed75bdd-2bc7-40c4-966d-7479d1120de6
content-length: 395
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "repositories": [
    {
      "repositoryArn": "arn:aws:ecr:us-east-1:000000000000:repository/docs-demo/app",
      "registryId": "000000000000",
      "repositoryName": "docs-demo/app",
      "repositoryUri": "000000000000.dkr.ecr.us-east-1.localhost/docs-demo/app",
      "createdAt": 1796313417.342,
      "imageTagMutability": "IMMUTABLE",
      "imageScanningConfiguration": {
        "scanOnPush": true
      },
      "encryptionConfiguration": {
        "encryptionType": "AES256"
      }
    }
  ]
}
```

### 4. GetAuthorizationToken

The token (redacted here) is the base64 of `AWS:<password>` that `docker login` uses.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.GetAuthorizationToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 70621aaf-382a-4b8a-b5f2-3d115e1c88b1
content-length: 1073
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "authorizationData": [
    {
      "authorizationToken": "<redacted>",
      "expiresAt": 1796356617.346,
      "proxyEndpoint": "https://127.0.0.1:9297"
    }
  ]
}
```

### 5. DescribeImages

No images have been pushed yet.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DescribeImages
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "docs-demo/app"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 842683ad-90fe-449c-a895-bb2b689e7fc2
content-length: 19
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "imageDetails": []
}
```

### 6. DeleteRepository

`force` deletes the repository even if it holds images.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DeleteRepository
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "docs-demo/app",
  "force": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1a2ee850-95d3-464a-be89-fe1ac0c5769e
content-length: 391
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "repository": {
    "repositoryArn": "arn:aws:ecr:us-east-1:000000000000:repository/docs-demo/app",
    "registryId": "000000000000",
    "repositoryName": "docs-demo/app",
    "repositoryUri": "000000000000.dkr.ecr.us-east-1.localhost/docs-demo/app",
    "createdAt": 1796313417.342,
    "imageTagMutability": "IMMUTABLE",
    "imageScanningConfiguration": {
      "scanOnPush": true
    },
    "encryptionConfiguration": {
      "encryptionType": "AES256"
    }
  }
}
```

### 7. DescribeRepositories

Now `RepositoryNotFoundException`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DescribeRepositories
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryNames": [
    "docs-demo/app"
  ]
}
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 925a0f7d-5b12-4bfc-8632-66eaf1cc4ac7
content-length: 147
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'docs-demo/app' does not exist in the registry with id '000000000000'"
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 58 operations, 13 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### BatchCheckLayerAvailability

Checks the availability of one or more image layers in a repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.BatchCheckLayerAvailability
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "layerDigests": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 6d31eb2b-9f34-434b-9d43-6bd06fef975f
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### BatchDeleteImage

Deletes a list of specified images within a repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.BatchDeleteImage
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "imageIds": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: af0fdee4-d4e7-4a2d-9690-dc683bfaa1f9
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### BatchGetImage

Gets detailed information for an image.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.BatchGetImage
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "imageIds": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 37db4ed0-31e0-4f99-bb66-b5c826986177
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### BatchGetRepositoryScanningConfiguration

Gets the scanning configuration for one or more repositories.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.BatchGetRepositoryScanningConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 31
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 63a702b3-a8be-4ab8-ae10-128d3faf1500
content-length: 147
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "scanningConfigurations": [],
  "failures": [
    {
      "repositoryName": "example",
      "failureCode": "REPOSITORY_NOT_FOUND",
      "failureReason": "REPOSITORY_NOT_FOUND"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CompleteLayerUpload

Informs Amazon ECR that the image layer upload has completed for a specified registry, repository name, and upload ID.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.CompleteLayerUpload
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "uploadId": "example",
  "layerDigests": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3386b952-1fe8-4b95-abaa-efcd8a8cd4e0
content-length: 386
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid parameter at 'uploadId' failed to satisfy constraint: 'Member must satisfy regular expression pattern: ^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$'; Invalid parameter at 'layerDigest' failed to satisfy constraint: 'Member must satisfy regular expression pattern: [a-zA-Z0-9-_+.]+:[a-fA-F0-9]+'"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### CreatePullThroughCacheRule

Creates a pull through cache rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.CreatePullThroughCacheRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ecrRepositoryPrefix": "example",
  "upstreamRegistryUrl": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fc1929a2-691e-4ea0-847c-7bf972eef131
content-length: 159
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "UnsupportedUpstreamRegistryException",
  "message": "The upstream registry URL example is invalid. Specify a valid upstream registry URL and try again"
}
```

`400` `UnsupportedUpstreamRegistryException`.

### CreateRepository

Creates a repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.CreateRepository
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: eaa3bad6-0acf-4fbf-be75-b7f6227f7e38
content-length: 372
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "repository": {
    "repositoryArn": "arn:aws:ecr:us-east-1:000000000000:repository/example",
    "registryId": "000000000000",
    "repositoryName": "example",
    "repositoryUri": "000000000000.dkr.ecr.us-east-1.localhost/example",
    "createdAt": 1796313417.357,
    "imageTagMutability": "MUTABLE",
    "imageScanningConfiguration": {
      "scanOnPush": false
    },
    "encryptionConfiguration": {
      "encryptionType": "AES256"
    }
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#1-createrepository) for a successful call.

### CreateRepositoryCreationTemplate

Creates a repository creation template.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.CreateRepositoryCreationTemplate
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "prefix": "example",
  "appliedFor": [
    "REPLICATION"
  ]
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: ae20d097-898e-42dd-884f-95dd29fc5f97
content-length: 247
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "registryId": "000000000000",
  "repositoryCreationTemplate": {
    "prefix": "example",
    "encryptionConfiguration": {
      "encryptionType": "AES256"
    },
    "imageTagMutability": "MUTABLE",
    "appliedFor": [
      "REPLICATION"
    ],
    "createdAt": 1796313417.359,
    "updatedAt": 1796313417.359
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteLifecyclePolicy

Deletes the lifecycle policy associated with the specified repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DeleteLifecyclePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 57655154-d11b-40ee-8e57-29267fddab91
content-length: 167
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "LifecyclePolicyNotFoundException",
  "message": "Lifecycle policy does not exist for the repository with name 'example' in the registry with id '000000000000'"
}
```

`400` `LifecyclePolicyNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeletePullThroughCacheRule

Deletes a pull through cache rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DeletePullThroughCacheRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ecrRepositoryPrefix": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c2db69eb-0a1c-4568-ab16-44c9c2b223fd
content-length: 175
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "PullThroughCacheRuleNotFoundException",
  "message": "A pull-through cache rule with repository prefix 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `PullThroughCacheRuleNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteRegistryPolicy

Deletes the registry permissions policy.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DeleteRegistryPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 2e137eff-a61f-4cb0-a95f-90d9ae14e6c2
content-length: 126
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RegistryPolicyNotFoundException",
  "message": "Registry policy does not exist in the registry with id '000000000000'"
}
```

`400` `RegistryPolicyNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteRepository

Deletes a repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DeleteRepository
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: ce5a65a1-41fb-4c09-84ef-ec1bd765d817
content-length: 372
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "repository": {
    "repositoryArn": "arn:aws:ecr:us-east-1:000000000000:repository/example",
    "registryId": "000000000000",
    "repositoryName": "example",
    "repositoryUri": "000000000000.dkr.ecr.us-east-1.localhost/example",
    "createdAt": 1796313417.357,
    "imageTagMutability": "MUTABLE",
    "imageScanningConfiguration": {
      "scanOnPush": false
    },
    "encryptionConfiguration": {
      "encryptionType": "AES256"
    }
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#6-deleterepository) for a successful call.

### DeleteRepositoryCreationTemplate

Deletes a repository creation template.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DeleteRepositoryCreationTemplate
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "prefix": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 14bd6164-509f-4d29-91e7-95ad67797f95
content-length: 247
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "registryId": "000000000000",
  "repositoryCreationTemplate": {
    "prefix": "example",
    "encryptionConfiguration": {
      "encryptionType": "AES256"
    },
    "imageTagMutability": "MUTABLE",
    "appliedFor": [
      "REPLICATION"
    ],
    "createdAt": 1796313417.359,
    "updatedAt": 1796313417.359
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteRepositoryPolicy

Deletes the repository policy associated with the specified repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DeleteRepositoryPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b57b43b4-33c6-4b96-8fc1-cfa9c8d4bc13
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSigningConfiguration

Deletes the registry's signing configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DeleteSigningConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 43120e7d-702b-4c36-bbe5-5eef2f4946f2
content-length: 142
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "SigningConfigurationNotFoundException",
  "message": "The signing configuration does not exist in the registry with id '000000000000'"
}
```

`400` `SigningConfigurationNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeregisterPullTimeUpdateExclusion

Removes a principal from the pull time update exclusion list for a registry.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DeregisterPullTimeUpdateExclusion
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "principalArn": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5b0c1922-4958-43dc-b496-49926490c26f
content-length: 242
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid parameter at 'principalArn' failed to satisfy constraint: 'Member must satisfy regular expression pattern: ^arn:aws(-[a-z]+)*:iam::[0-9]{12}:(role|user)/[\\w+=,.@-]+(/[\\w+=,.@-]+)*$'"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### DescribeImageReplicationStatus

Returns the replication status for a specified image.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DescribeImageReplicationStatus
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "imageId": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: fddd3d0e-9b15-4751-8229-1e88b1bc1373
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeImageScanFindings

Returns the scan findings for the specified image.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DescribeImageScanFindings
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "imageId": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3c37d2c3-633a-4b29-98e3-c2920d033945
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeImageSigningStatus

Returns the signing status for a specified image.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DescribeImageSigningStatus
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "imageId": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: e0d41365-ecfc-47ac-a9c7-7fe3018b1406
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeImages

Returns metadata about the images in a repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DescribeImages
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 836d17c3-4dbb-402c-95e5-e0e661134ad9
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-describeimages) for a successful call.

### DescribePullThroughCacheRules

Returns the pull through cache rules for a registry.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DescribePullThroughCacheRules
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 51cbce2e-24b2-42af-9d11-61838782e39b
content-length: 28
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "pullThroughCacheRules": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeRegistry

Describes the settings for a registry.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DescribeRegistry
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8fa7b97e-4fa4-472a-a417-f0bf6a46a1bb
content-length: 69
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "registryId": "000000000000",
  "replicationConfiguration": {
    "rules": []
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeRepositories

Describes image repositories in a registry.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DescribeRepositories
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: feada8a0-343a-4cbb-a915-3312abdef919
content-length: 19
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "repositories": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#3-describerepositories) for a successful call.

### DescribeRepositoryCreationTemplates

Returns details about the repository creation templates in a registry.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.DescribeRepositoryCreationTemplates
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c877a167-f36a-45b3-9fa7-9fb97122f8a4
content-length: 62
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "registryId": "000000000000",
  "repositoryCreationTemplates": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetAccountSetting

Retrieves the account setting value for the specified setting name.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.GetAccountSetting
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 58f26415-48d0-405d-aaa7-c1ae08976b06
content-length: 148
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid parameter at 'name' failed to satisfy constraint: 'Invalid account setting name provided'"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetAuthorizationToken

Retrieves an authorization token.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.GetAuthorizationToken
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 11a5cde7-3048-44cd-86de-e595b7b09f80
content-length: 1073
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "authorizationData": [
    {
      "authorizationToken": "<redacted>",
      "expiresAt": 1796356617.381,
      "proxyEndpoint": "https://127.0.0.1:9297"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#4-getauthorizationtoken) for a successful call.

### GetDownloadUrlForLayer

Retrieves the pre-signed Amazon S3 download URL corresponding to an image layer.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.GetDownloadUrlForLayer
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "layerDigest": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 57e3d682-ff1f-4b6b-991c-eb3a17c46ec3
content-length: 195
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid parameter at 'layerDigest' failed to satisfy constraint: 'Member must satisfy regular expression pattern: [a-zA-Z0-9-_+.]+:[a-fA-F0-9]+'"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### GetLifecyclePolicy

Retrieves the lifecycle policy for the specified repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.GetLifecyclePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b8470f81-60b8-4b2c-ad00-60e2137df200
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetLifecyclePolicyPreview

Retrieves the results of the lifecycle policy preview request for the specified repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.GetLifecyclePolicyPreview
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: c3a0b2e9-a714-41a2-80d5-715735db38d4
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRegistryPolicy

Retrieves the permissions policy for a registry.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.GetRegistryPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 388a2c19-9ffa-45c7-8de8-b3473ef027f8
content-length: 126
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RegistryPolicyNotFoundException",
  "message": "Registry policy does not exist in the registry with id '000000000000'"
}
```

`400` `RegistryPolicyNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRegistryScanningConfiguration

Retrieves the scanning configuration for a registry.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.GetRegistryScanningConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 21060ba0-e10d-4815-93c3-acd5c876c2dd
content-length: 85
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "registryId": "000000000000",
  "scanningConfiguration": {
    "scanType": "BASIC",
    "rules": []
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetRepositoryPolicy

Retrieves the repository policy for the specified repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.GetRepositoryPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 909bf016-39a2-4a71-88aa-21315fb212e9
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetSigningConfiguration

Retrieves the registry's signing configuration, which defines rules for automatically signing images using Amazon Web Services Signer.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.GetSigningConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 93c2011a-420b-4546-b9ce-aeec36433b61
content-length: 142
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "SigningConfigurationNotFoundException",
  "message": "The signing configuration does not exist in the registry with id '000000000000'"
}
```

`400` `SigningConfigurationNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### InitiateLayerUpload

Notifies Amazon ECR that you intend to upload an image layer.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.InitiateLayerUpload
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 836587c6-ae42-492f-8981-016f45bf2995
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListImageReferrers

Lists the artifacts associated with a specified subject image.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.ListImageReferrers
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "subjectId": {
    "imageDigest": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 48ea5df7-cfb5-47dd-995e-6187726c0a0c
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListImages

Lists all the image IDs for the specified repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.ListImages
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5cf6036f-fb13-4c0f-8fc5-a09916e1c80d
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListPullTimeUpdateExclusions

Lists the IAM principals that are excluded from having their image pull times recorded.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.ListPullTimeUpdateExclusions
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4f732dce-eff4-44a0-8b5a-ddad054c74a5
content-length: 31
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "pullTimeUpdateExclusions": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

List the tags for an Amazon ECR resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.ListTagsForResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "resourceArn": "arn:aws:ecr:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: dd6f94db-240f-42eb-ba73-05cd910e6557
content-length: 213
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "resourceArn 'arn:aws:ecr:us-east-1:000000000000:example/example' is not a valid Amazon ECR repository ARN; the only supported resource is an Amazon ECR repository"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutAccountSetting

Allows you to change the basic scan type version or registry policy scope.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.PutAccountSetting
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "name": "example",
  "value": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: b7d32754-d6f8-4642-bb65-744fab241c93
content-length: 148
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid parameter at 'name' failed to satisfy constraint: 'Invalid account setting name provided'"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutImage

Creates or updates the image manifest and tags associated with an image.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.PutImage
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "imageManifest": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 220c2fc3-6420-4788-9e67-044624842fc4
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutImageScanningConfiguration

The PutImageScanningConfiguration API is being deprecated, in favor of specifying the image scanning configuration at the registry level.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.PutImageScanningConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "imageScanningConfiguration": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: d3a0311e-e150-4b5f-85e5-ff14de869c86
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutImageTagMutability

Updates the image tag mutability settings for the specified repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.PutImageTagMutability
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "imageTagMutability": "MUTABLE"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 3596f9ae-37fc-496a-b245-01196a82b75b
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PutLifecyclePolicy

Creates or updates the lifecycle policy for the specified repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.PutLifecyclePolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 153
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "lifecyclePolicyText": "example000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 39fd8bee-03fc-4eb8-ac4c-f26e55e9b7fe
content-length: 208
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid parameter at 'LifecyclePolicyText' failed to satisfy constraint: 'Lifecycle policy parsing failure: Could not map policyString into LifecyclePolicy.'"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-putlifecyclepolicy) for a successful call.

### PutRegistryPolicy

Creates or updates the permissions policy for your registry.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.PutRegistryPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "policyText": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 4fdc318c-e792-4d0a-8a1f-0a76f1a686f1
content-length: 149
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid parameter at 'PolicyText' failed to satisfy constraint: 'Invalid registry policy provided'"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutRegistryScanningConfiguration

Creates or updates the scanning configuration for your private registry.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.PutRegistryScanningConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: 09ff098b-159d-490e-b3a3-24e6ba54b4be
content-length: 65
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "registryScanningConfiguration": {
    "scanType": "BASIC",
    "rules": []
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutReplicationConfiguration

Creates or updates the replication configuration for a registry.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.PutReplicationConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "replicationConfiguration": {
    "rules": [
      {
        "destinations": [
          {}
        ]
      }
    ]
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 177390d8-0703-4424-a400-ae1c85fe65e8
content-length: 198
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid parameter at 'replicationConfiguration.rules.1.member.destinations.1.member.region' failed to satisfy constraint: 'Member must not be null'"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### PutSigningConfiguration

Creates or updates the registry's signing configuration, which defines rules for automatically signing images with Amazon Web Services Signer.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.PutSigningConfiguration
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "signingConfiguration": {
    "rules": [
      {
        "signingProfileArn": "example"
      }
    ]
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 1a71e8c5-beeb-40b0-87a3-734372f3ef7f
content-length: 177
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid parameter at 'signingProfileArn' failed to satisfy constraint: 'The signing profile ARN 'example' must be well formed'"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### RegisterPullTimeUpdateExclusion

Adds an IAM principal to the pull time update exclusion list for a registry.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.RegisterPullTimeUpdateExclusion
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "principalArn": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: f8415b02-1472-4712-9f23-22792d7698ff
content-length: 242
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid parameter at 'principalArn' failed to satisfy constraint: 'Member must satisfy regular expression pattern: ^arn:aws(-[a-z]+)*:iam::[0-9]{12}:(role|user)/[\\w+=,.@-]+(/[\\w+=,.@-]+)*$'"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### SetRepositoryPolicy

Applies a repository policy to the specified repository to control access permissions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.SetRepositoryPolicy
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "policyText": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9904adc7-2736-4984-a120-359de8de984a
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StartImageScan

Starts a basic image vulnerability scan.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.StartImageScan
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "imageId": {}
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 521d83bf-32c1-491d-a3bc-df7223ae1cde
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StartLifecyclePolicyPreview

Starts a preview of a lifecycle policy for the specified repository.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.StartLifecyclePolicyPreview
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 9e1ed7be-1f3a-48e2-930a-c55d5b8b2227
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagResource

Adds specified tags to a resource with the specified ARN.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "resourceArn": "arn:aws:ecr:us-east-1:000000000000:example/example",
  "tags": [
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
x-amzn-requestid: 1262bc6b-0e11-4d43-8b6c-6b4dfd0caab9
content-length: 213
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "resourceArn 'arn:aws:ecr:us-east-1:000000000000:example/example' is not a valid Amazon ECR repository ARN; the only supported resource is an Amazon ECR repository"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UntagResource

Deletes specified tags from a resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "resourceArn": "arn:aws:ecr:us-east-1:000000000000:example/example",
  "tagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 8627b98e-8123-4201-9c3e-db1fb8cfae35
content-length: 213
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "resourceArn 'arn:aws:ecr:us-east-1:000000000000:example/example' is not a valid Amazon ECR repository ARN; the only supported resource is an Amazon ECR repository"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### UpdateImageStorageClass

Transitions an image between storage classes.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.UpdateImageStorageClass
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "imageId": {},
  "targetStorageClass": "STANDARD"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5d3f7525-75a2-4980-88ae-660b6950cd2d
content-length: 141
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "RepositoryNotFoundException",
  "message": "The repository with name 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `RepositoryNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdatePullThroughCacheRule

Updates an existing pull through cache rule.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.UpdatePullThroughCacheRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ecrRepositoryPrefix": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 62cc15fa-65dc-41aa-92f7-8bbef4c38aac
content-length: 175
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "PullThroughCacheRuleNotFoundException",
  "message": "A pull-through cache rule with repository prefix 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `PullThroughCacheRuleNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateRepositoryCreationTemplate

Updates an existing repository creation template.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.UpdateRepositoryCreationTemplate
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "prefix": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 5e98246a-7994-4166-84e6-d64588c244ad
content-length: 155
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "TemplateNotFoundException",
  "message": "A repository creation template with prefix 'example' is not found in the registry with id '000000000000'"
}
```

`400` `TemplateNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UploadLayerPart

Uploads an image layer part to Amazon ECR.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.UploadLayerPart
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "repositoryName": "example",
  "uploadId": "example",
  "partFirstByte": 0,
  "partLastByte": 0,
  "layerPartBlob": "ZXhhbXBsZQ=="
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 13d6f668-97e2-418e-8573-4086875f836e
content-length: 240
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "InvalidParameterException",
  "message": "Invalid parameter at 'uploadId' failed to satisfy constraint: 'Member must satisfy regular expression pattern: ^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$'"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation.

### ValidatePullThroughCacheRule

Validates an existing pull through cache rule for an upstream registry that requires authentication.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonEC2ContainerRegistry_V20150921.ValidatePullThroughCacheRule
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155657Z
Content-Length: 33
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ecr/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ecrRepositoryPrefix": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
x-amzn-requestid: 75125c90-7e5d-4f4b-825a-5772039e264b
content-length: 175
date: Thu, 03 Dec 2026 15:56:57 GMT

{
  "__type": "PullThroughCacheRuleNotFoundException",
  "message": "A pull-through cache rule with repository prefix 'example' does not exist in the registry with id '000000000000'"
}
```

`400` `PullThroughCacheRuleNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/ecr/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with the operation named in the `X-Amz-Target` header and a JSON body of the input's member names.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon Elastic Container Registry answers in AWS: a JSON body. Errors captured on this page are a JSON body with `__type`, `message`.
