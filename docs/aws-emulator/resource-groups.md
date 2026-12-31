# AWS Resource Groups

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `Resource Groups`
- **sigv4 signing name:** `resource-groups`
- **Endpoint prefix:** `resource-groups`
- **ARN namespace:** `resource-groups`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `resource-groups`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListGroups`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:resource-groups" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  --data-binary '{}' \
  'https://127.0.0.1:9297/groups-list'
```

## End-to-end walkthrough

Tag an SQS queue, create a group of every resource with that tag, list what the group holds, then delete the group and the queue. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. Amazon Simple Queue Service: CreateQueue

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.CreateQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueName": "docs-demo-orders",
  "tags": {
    "app": "docs-demo"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 05b95641-6e9f-4c00-ab75-c7351874855f
content-length: 67
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/docs-demo-orders"
}
```

### 2. CreateGroup

Membership is a tag query, evaluated whenever the group is read.

**Request**

```http
POST /groups HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 233
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Name": "docs-demo",
  "Description": "Everything tagged app docs-demo",
  "ResourceQuery": {
    "Type": "TAG_FILTERS_1_0",
    "Query": "{\"ResourceTypeFilters\":[\"AWS::AllSupported\"],\"TagFilters\":[{\"Key\":\"app\",\"Values\":[\"docs-demo\"]}]}"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 354
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "Group": {
    "GroupArn": "arn:aws:resource-groups:us-east-1:000000000000:group/docs-demo",
    "Name": "docs-demo",
    "Description": "Everything tagged app docs-demo",
    "OwnerId": "000000000000"
  },
  "ResourceQuery": {
    "Type": "TAG_FILTERS_1_0",
    "Query": "{\"ResourceTypeFilters\":[\"AWS::AllSupported\"],\"TagFilters\":[{\"Key\":\"app\",\"Values\":[\"docs-demo\"]}]}"
  },
  "Tags": {}
}
```

### 3. ListGroupResources

**Request**

```http
POST /list-group-resources HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Group": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 793
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "Resources": [
    {
      "Identifier": {
        "ResourceArn": "arn:aws:ec2:us-east-1:000000000000:instance/i-01ee636983195e867",
        "ResourceType": "AWS::EC2::Instance"
      }
    },
    {
      "Identifier": {
        "ResourceArn": "arn:aws:kms:us-east-1:000000000000:key/7300d825-1fa8-48cb-98ed-45d3872c3533",
        "ResourceType": "AWS::KMS::Key"
      }
    },
    {
      "Identifier": {
        "ResourceArn": "arn:aws:sqs:us-east-1:000000000000:docs-demo-orders",
        "ResourceType": "AWS::SQS::Queue"
      }
    }
  ],
  "ResourceIdentifiers": [
    {
      "ResourceArn": "arn:aws:ec2:us-east-1:000000000000:instance/i-01ee636983195e867",
      "ResourceType": "AWS::EC2::Instance"
    },
    {
      "ResourceArn": "arn:aws:kms:us-east-1:000000000000:key/7300d825-1fa8-48cb-98ed-45d3872c3533",
      "ResourceType": "AWS::KMS::Key"
    },
    {
      "ResourceArn": "arn:aws:sqs:us-east-1:000000000000:docs-demo-orders",
      "ResourceType": "AWS::SQS::Queue"
    }
  ],
  "QueryErrors": []
}
```

### 4. SearchResources

The same query, without a group.

**Request**

```http
POST /resources/search HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ResourceQuery": {
    "Type": "TAG_FILTERS_1_0",
    "Query": "{\"ResourceTypeFilters\":[\"AWS::AllSupported\"],\"TagFilters\":[{\"Key\":\"app\",\"Values\":[\"docs-demo\"]}]}"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 388
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "ResourceIdentifiers": [
    {
      "ResourceArn": "arn:aws:ec2:us-east-1:000000000000:instance/i-01ee636983195e867",
      "ResourceType": "AWS::EC2::Instance"
    },
    {
      "ResourceArn": "arn:aws:kms:us-east-1:000000000000:key/7300d825-1fa8-48cb-98ed-45d3872c3533",
      "ResourceType": "AWS::KMS::Key"
    },
    {
      "ResourceArn": "arn:aws:sqs:us-east-1:000000000000:docs-demo-orders",
      "ResourceType": "AWS::SQS::Queue"
    }
  ],
  "QueryErrors": []
}
```

### 5. GetGroup

**Request**

```http
POST /get-group HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Group": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 179
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "Group": {
    "GroupArn": "arn:aws:resource-groups:us-east-1:000000000000:group/docs-demo",
    "Name": "docs-demo",
    "Description": "Everything tagged app docs-demo",
    "OwnerId": "000000000000"
  }
}
```

### 6. DeleteGroup

The group only; its resources stay.

**Request**

```http
POST /delete-group HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Group": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 179
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "Group": {
    "GroupArn": "arn:aws:resource-groups:us-east-1:000000000000:group/docs-demo",
    "Name": "docs-demo",
    "Description": "Everything tagged app docs-demo",
    "OwnerId": "000000000000"
  }
}
```

### 7. Amazon Simple Queue Service: DeleteQueue

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.0
X-Amz-Target: AmazonSQS.DeleteQueue
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/sqs/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "QueueUrl": "https://127.0.0.1:9297/000000000000/docs-demo-orders"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.0
x-amzn-requestid: 2e046752-7fc9-4e71-b453-791e88072049
content-length: 2
date: Thu, 31 Dec 2026 20:14:55 GMT

{}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 23 operations, 4 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CancelTagSyncTask

Cancels the specified tag-sync task.

```http
POST /cancel-tag-sync-task HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "TaskArn": "arn:aws:resource-groups:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 333
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "1 validation error detected: Value at 'taskArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[a-z]+)*:resource-groups(-(test|beta|gamma))?:[a-z]{2,4}(-[a-z]+)+-\\d{1}:[0-9]{12}:group/[a-zA-Z0-9_\\.-]{1,150}/[a-z0-9]{26}/tag-sync-task/[a-z0-9]{26}"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### CreateGroup

Creates a resource group with the specified name and description.

```http
POST /groups HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 18
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Name": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 109
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "One or more parameters are missing: resourceQuery, configuration"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### DeleteGroup

Deletes the specified resource group.

```http
POST /delete-group HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 109
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "the request must name the group to delete, in Group or GroupName"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-deletegroup) for a successful call.

### GetAccountSettings

Retrieves the current status of optional features in Resource Groups.

```http
POST /get-account-settings HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 108
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "AccountSettings": {
    "GroupLifecycleEventsDesiredStatus": "INACTIVE",
    "GroupLifecycleEventsStatus": "INACTIVE"
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetGroup

Returns information about a specified resource group.

```http
POST /get-group HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 106
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "the request must name the group to get, in Group or GroupName"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-getgroup) for a successful call.

### GetGroupConfiguration

Retrieves the service configuration associated with the specified resource group.

```http
POST /get-group-configuration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 113
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "the request must name the group whose configuration to get, in Group"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetGroupQuery

Retrieves the resource query associated with the specified resource group.

```http
POST /get-group-query HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 118
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "the request must name the group whose query to get, in Group or GroupName"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTagSyncTask

Returns information about a specified tag-sync task.

```http
POST /get-tag-sync-task HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "TaskArn": "arn:aws:resource-groups:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 333
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "1 validation error detected: Value at 'taskArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[a-z]+)*:resource-groups(-(test|beta|gamma))?:[a-z]{2,4}(-[a-z]+)+-\\d{1}:[0-9]{12}:group/[a-zA-Z0-9_\\.-]{1,150}/[a-z0-9]{26}/tag-sync-task/[a-z0-9]{26}"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GetTags

Returns a list of tags that are associated with a resource group, specified by an Amazon resource name (ARN).

```http
GET /resources/arn%3Aaws%3Aresource-groups%3Aus-east-1%3A000000000000%3Aexample%2Fexample/tags HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 328
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "1 validation error detected: Value at 'arn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[a-z]+)*:resource-groups(-(test|beta|gamma))?:[a-z]{2,4}(-[a-z]+)+-\\d{1}:[0-9]{12}:group/([a-zA-Z0-9_\\.-]{1,300}|[a-zA-Z0-9_\\.-]{1,150}/[a-z0-9]{26})"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### GroupResources

Adds the specified resources to the specified group.

```http
POST /group-resources HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Group": "example",
  "ResourceArns": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 262
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "1 validation error detected: Value at 'resourceArns.1.member' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[a-z]+)*:[a-z0-9\\-]*:([a-z]{2,4}(-[a-z]+)+-\\d{1})?:([0-9]{12})?:.+"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### ListGroupResources

Returns a list of Amazon resource names (ARNs) of the resources that are members of a specified resource group.

```http
POST /list-group-resources HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 107
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "the request must name the group to list, in Group or GroupName"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-listgroupresources) for a successful call.

### ListGroupingStatuses

Returns the status of the last grouping or ungrouping action for each resource in the specified application group.

```http
POST /list-grouping-statuses HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 19
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Group": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 77
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "NotFoundException",
  "Message": "The specified group does not exist"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListGroups

Returns a list of existing Resource Groups in your account.

```http
POST /groups-list HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 35
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "GroupIdentifiers": [],
  "Groups": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagSyncTasks

Returns a list of tag-sync tasks.

```http
POST /list-tag-sync-tasks HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 19
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "TagSyncTasks": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PutGroupConfiguration

Attaches a service configuration to the specified group.

```http
POST /put-group-configuration HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 116
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "the request must name the group whose configuration to update, in Group"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### SearchResources

Returns a list of Amazon Web Services resource identifiers that matches the specified query.

```http
POST /resources/search HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ResourceQuery": {
    "Type": "TAG_FILTERS_1_0",
    "Query": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 103
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "Query not valid: Query format not valid: check JSON syntax"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-searchresources) for a successful call.

### StartTagSyncTask

Creates a new tag-sync task to onboard and sync resources tagged with a specific tag key-value pair to an application.

```http
POST /start-tag-sync-task HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Group": "example",
  "RoleArn": "arn:aws:resource-groups:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 234
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "1 validation error detected: Value at 'roleArn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:(aws[a-zA-Z-]*)?:iam::\\d{12}:role/?[a-zA-Z_0-9+=,.@\\-_/]+"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### Tag

Adds tags to a resource group with the specified Amazon resource name (ARN).

```http
PUT /resources/arn%3Aaws%3Aresource-groups%3Aus-east-1%3A000000000000%3Aexample%2Fexample/tags HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 328
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "1 validation error detected: Value at 'arn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[a-z]+)*:resource-groups(-(test|beta|gamma))?:[a-z]{2,4}(-[a-z]+)+-\\d{1}:[0-9]{12}:group/([a-zA-Z0-9_\\.-]{1,300}|[a-zA-Z0-9_\\.-]{1,150}/[a-z0-9]{26})"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UngroupResources

Removes the specified resources from the specified group.

```http
POST /ungroup-resources HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Group": "example",
  "ResourceArns": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 262
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "1 validation error detected: Value at 'resourceArns.1.member' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[a-z]+)*:[a-z0-9\\-]*:([a-z]{2,4}(-[a-z]+)+-\\d{1})?:([0-9]{12})?:.+"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### Untag

Deletes tags from a specified resource group.

```http
PATCH /resources/arn%3Aaws%3Aresource-groups%3Aus-east-1%3A000000000000%3Aexample%2Fexample/tags HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 20
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "Keys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 328
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "1 validation error detected: Value at 'arn' failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws(-[a-z]+)*:resource-groups(-(test|beta|gamma))?:[a-z]{2,4}(-[a-z]+)+-\\d{1}:[0-9]{12}:group/([a-zA-Z0-9_\\.-]{1,300}|[a-zA-Z0-9_\\.-]{1,150}/[a-z0-9]{26})"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateAccountSettings

Turns on or turns off optional features in Resource Groups.

```http
POST /update-account-settings HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 108
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "AccountSettings": {
    "GroupLifecycleEventsDesiredStatus": "INACTIVE",
    "GroupLifecycleEventsStatus": "INACTIVE"
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### UpdateGroup

Updates the description for an existing group.

```http
POST /update-group HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 109
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "the request must name the group to update, in Group or GroupName"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.

### UpdateGroupQuery

Updates the resource query of a group.

```http
POST /update-group-query HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/resource-groups/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "ResourceQuery": {
    "Type": "TAG_FILTERS_1_0",
    "Query": "example"
  }
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: BadRequestException
content-length: 121
date: Thu, 31 Dec 2026 20:14:55 GMT

{
  "__type": "BadRequestException",
  "Message": "the request must name the group whose query to update, in Group or GroupName"
}
```

`400` `BadRequestException`: the placeholder values failed the operation's input validation.
