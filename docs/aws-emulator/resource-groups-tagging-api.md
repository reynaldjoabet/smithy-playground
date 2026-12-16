# AWS Resource Groups Tagging API

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `Resource Groups Tagging API`
- **sigv4 signing name:** `tagging`
- **Endpoint prefix:** `tagging`
- **ARN namespace:** `tagging`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `tagging`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `GetTagKeys`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:tagging" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: ResourceGroupsTaggingAPI_20170126.GetTagKeys' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create an SQS queue, tag it through the tagging API (which works on resources of any service), find it by its tags, then untag and delete it. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. Amazon Simple Queue Service: CreateQueue

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.CreateQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "docs-demo-tagged"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 82d9e260-575c-42df-b4b6-b0c50e29c5d5
content-length: 67
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/docs-demo-tagged"
}
```

### 2. Amazon Simple Queue Service: GetQueueAttributes

The tagging API names resources by ARN.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.GetQueueAttributes
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/docs-demo-tagged",
  "AttributeNames": [
    "QueueArn"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 942438a0-0789-45bf-9d57-4c46a7451456
content-length: 81
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "Attributes": {
    "QueueArn": "arn:aws:sqs:us-east-1:000000000000:docs-demo-tagged"
  }
}
```

### 3. TagResources

Up to 20 resources, of any services, in one call.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.TagResources
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARNList": [
    "arn:aws:sqs:us-east-1:000000000000:docs-demo-tagged"
  ],
  "Tags": {
    "app": "docs-demo",
    "team": "payments"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 25
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "FailedResourcesMap": {}
}
```

### 4. GetResources

Every resource with the tag, whatever its service.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.GetResources
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "TagFilters": [
    {
      "Key": "team",
      "Values": [
        "payments"
      ]
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 196
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "PaginationToken": "",
  "ResourceTagMappingList": [
    {
      "ResourceARN": "arn:aws:sqs:us-east-1:000000000000:docs-demo-tagged",
      "Tags": [
        {
          "Key": "app",
          "Value": "docs-demo"
        },
        {
          "Key": "team",
          "Value": "payments"
        }
      ]
    }
  ]
}
```

### 5. GetTagValues

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.GetTagValues
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 14
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Key": "team"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 47
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "PaginationToken": "",
  "TagValues": [
    "payments"
  ]
}
```

### 6. UntagResources

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.UntagResources
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARNList": [
    "arn:aws:sqs:us-east-1:000000000000:docs-demo-tagged"
  ],
  "TagKeys": [
    "team"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 25
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "FailedResourcesMap": {}
}
```

### 7. Amazon Simple Queue Service: DeleteQueue

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.DeleteQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/docs-demo-tagged"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 64c2bcf7-9c2f-4693-bb24-21a1599be8a3
content-length: 2
date: Wed, 16 Dec 2026 09:58:22 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 9 operations, 3 accepted the placeholder call, 4 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### DescribeReportCreation

Describes the status of the StartReportCreation operation.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.DescribeReportCreation
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 123
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "__type": "NotImplemented",
  "message": "operation DescribeReportCreation is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetComplianceSummary

Returns a table that shows counts of resources that are noncompliant with their tag policies.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.GetComplianceSummary
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 121
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "__type": "NotImplemented",
  "message": "operation GetComplianceSummary is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetResources

Returns all the tagged or previously tagged resources that are located in the specified Amazon Web Services Region for the account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.GetResources
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 455
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "PaginationToken": "",
  "ResourceTagMappingList": [
    {
      "ResourceARN": "arn:aws:ec2:us-east-1:000000000000:instance/i-01f8a646f4bd59cee",
      "Tags": [
        {
          "Key": "aws:autoscaling:groupName",
          "Value": "docs-demo-asg"
        },
        {
          "Key": "aws:ec2launchtemplate:id",
          "Value": "lt-00000000000000089"
        },
        {
          "Key": "aws:ec2launchtemplate:version",
          "Value": "1"
        }
      ]
    },
… (11 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetTagKeys

Returns all tag keys currently in use in the specified Amazon Web Services Region for the calling account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.GetTagKeys
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 127
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "PaginationToken": "",
  "TagKeys": [
    "app",
    "aws:autoscaling:groupName",
    "aws:ec2launchtemplate:id",
    "aws:ec2launchtemplate:version"
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetTagValues

Returns all tag values for the specified key that are used in the specified Amazon Web Services Region for the calling account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.GetTagValues
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 17
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Key": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 37
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "PaginationToken": "",
  "TagValues": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListRequiredTags

Lists the required tags for supported resource types in an Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.ListRequiredTags
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 117
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListRequiredTags is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### StartReportCreation

Generates a report that lists all tagged resources in the accounts across your organization and tells whether each resource is compliant with the effective tag policy.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.StartReportCreation
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "S3Bucket": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 120
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "__type": "NotImplemented",
  "message": "operation StartReportCreation is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### TagResources

Applies one or more tags to the specified resources.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.TagResources
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARNList": [
    "example"
  ],
  "Tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 98
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "__type": "InvalidParameterException",
  "Message": "example is not a valid AmazonResourceName (ARN)"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-tagresources) for a successful call.

### UntagResources

Removes the specified tags from the specified resources.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: ResourceGroupsTaggingAPI_20170126.UntagResources
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095822Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/tagging/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceARNList": [
    "example"
  ],
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 98
date: Wed, 16 Dec 2026 09:58:22 GMT

{
  "__type": "InvalidParameterException",
  "Message": "example is not a valid AmazonResourceName (ARN)"
}
```

`400` `InvalidParameterException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-untagresources) for a successful call.
