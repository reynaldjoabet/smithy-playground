# Amazon DocumentDB Elastic Clusters

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `DocDB Elastic`
- **sigv4 signing name:** `docdb-elastic`
- **Endpoint prefix:** `None`
- **ARN namespace:** `docdb-elastic`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `docdb-elastic`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListClusters`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:docdb-elastic" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/clusters'
```

## End-to-end walkthrough

Create an elastic cluster with one shard, take a snapshot, then delete them. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateCluster

Capacity is set per shard, in vCPUs.

**Request**

```http
POST /cluster HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 181
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "clusterName": "docs-demo",
  "adminUserName": "docsadmin",
  "adminUserPassword": "<redacted>",
  "authType": "PLAIN_TEXT",
  "shardCapacity": 2,
  "shardCount": 1,
  "tags": {
    "app": "docs-demo"
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 573
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "cluster": {
    "clusterName": "docs-demo",
    "clusterArn": "arn:aws:docdb-elastic:us-east-1:000000000000:cluster/6e90f4bc-a94a-3fb2-15fd-a2e063e4d8d2",
    "status": "CREATING",
    "clusterEndpoint": "127.0.0.1:45557",
    "createTime": "2026-12-31T20:14:06.44672Z",
    "adminUserName": "docsadmin",
    "authType": "PLAIN_TEXT",
    "shardCapacity": 2,
    "shardCount": 1,
    "vpcSecurityGroupIds": [],
    "subnetIds": [],
    "preferredMaintenanceWindow": "Wed:09:30-Wed:10:00",
    "kmsKeyId": "AWS_OWNED_KMS_KEY",
    "shards": [
      {
        "shardId": "13053778-ca44-3ec8-017c-1653ab908ba2",
        "createTime": "2026-12-31T20:14:06.44672Z",
        "status": "CREATING"
      }
    ]
  }
}
```

### 2. GetCluster

**Request**

```http
GET /cluster/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Acluster%2F6e90f4bc-a94a-3fb2-15fd-a2e063e4d8d2 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 569
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "cluster": {
    "clusterName": "docs-demo",
    "clusterArn": "arn:aws:docdb-elastic:us-east-1:000000000000:cluster/6e90f4bc-a94a-3fb2-15fd-a2e063e4d8d2",
    "status": "ACTIVE",
    "clusterEndpoint": "127.0.0.1:45557",
    "createTime": "2026-12-31T20:14:06.44672Z",
    "adminUserName": "docsadmin",
    "authType": "PLAIN_TEXT",
    "shardCapacity": 2,
    "shardCount": 1,
    "vpcSecurityGroupIds": [],
    "subnetIds": [],
    "preferredMaintenanceWindow": "Wed:09:30-Wed:10:00",
    "kmsKeyId": "AWS_OWNED_KMS_KEY",
    "shards": [
      {
        "shardId": "13053778-ca44-3ec8-017c-1653ab908ba2",
        "createTime": "2026-12-31T20:14:06.44672Z",
        "status": "ACTIVE"
      }
    ]
  }
}
```

### 3. CreateClusterSnapshot

**Request**

```http
POST /cluster-snapshot HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "clusterArn": "arn:aws:docdb-elastic:us-east-1:000000000000:cluster/6e90f4bc-a94a-3fb2-15fd-a2e063e4d8d2",
  "snapshotName": "docs-demo-snap"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 513
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "snapshot": {
    "subnetIds": [],
    "snapshotName": "docs-demo-snap",
    "snapshotArn": "arn:aws:docdb-elastic:us-east-1:000000000000:cluster-snapshot/230cd586-3240-a666-6bcf-0635b1cdf14d",
    "snapshotCreationTime": "2026-12-31T20:14:06.495763Z",
    "clusterArn": "arn:aws:docdb-elastic:us-east-1:000000000000:cluster/6e90f4bc-a94a-3fb2-15fd-a2e063e4d8d2",
    "clusterCreationTime": "2026-12-31T20:14:06.44672Z",
    "status": "CREATING",
    "vpcSecurityGroupIds": [],
    "adminUserName": "docsadmin",
    "kmsKeyId": "AWS_OWNED_KMS_KEY",
    "snapshotType": "MANUAL"
  }
}
```

### 4. GetClusterSnapshot

**Request**

```http
GET /cluster-snapshot/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Acluster-snapshot%2F230cd586-3240-a666-6bcf-0635b1cdf14d HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 511
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "snapshot": {
    "subnetIds": [],
    "snapshotName": "docs-demo-snap",
    "snapshotArn": "arn:aws:docdb-elastic:us-east-1:000000000000:cluster-snapshot/230cd586-3240-a666-6bcf-0635b1cdf14d",
    "snapshotCreationTime": "2026-12-31T20:14:06.495763Z",
    "clusterArn": "arn:aws:docdb-elastic:us-east-1:000000000000:cluster/6e90f4bc-a94a-3fb2-15fd-a2e063e4d8d2",
    "clusterCreationTime": "2026-12-31T20:14:06.44672Z",
    "status": "ACTIVE",
    "vpcSecurityGroupIds": [],
    "adminUserName": "docsadmin",
    "kmsKeyId": "AWS_OWNED_KMS_KEY",
    "snapshotType": "MANUAL"
  }
}
```

### 5. DeleteClusterSnapshot

**Request**

```http
DELETE /cluster-snapshot/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Acluster-snapshot%2F230cd586-3240-a666-6bcf-0635b1cdf14d HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 513
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "snapshot": {
    "subnetIds": [],
    "snapshotName": "docs-demo-snap",
    "snapshotArn": "arn:aws:docdb-elastic:us-east-1:000000000000:cluster-snapshot/230cd586-3240-a666-6bcf-0635b1cdf14d",
    "snapshotCreationTime": "2026-12-31T20:14:06.495763Z",
    "clusterArn": "arn:aws:docdb-elastic:us-east-1:000000000000:cluster/6e90f4bc-a94a-3fb2-15fd-a2e063e4d8d2",
    "clusterCreationTime": "2026-12-31T20:14:06.44672Z",
    "status": "DELETING",
    "vpcSecurityGroupIds": [],
    "adminUserName": "docsadmin",
    "kmsKeyId": "AWS_OWNED_KMS_KEY",
    "snapshotType": "MANUAL"
  }
}
```

### 6. DeleteCluster

**Request**

```http
DELETE /cluster/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Acluster%2F6e90f4bc-a94a-3fb2-15fd-a2e063e4d8d2 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 573
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "cluster": {
    "clusterName": "docs-demo",
    "clusterArn": "arn:aws:docdb-elastic:us-east-1:000000000000:cluster/6e90f4bc-a94a-3fb2-15fd-a2e063e4d8d2",
    "status": "DELETING",
    "clusterEndpoint": "127.0.0.1:45557",
    "createTime": "2026-12-31T20:14:06.44672Z",
    "adminUserName": "docsadmin",
    "authType": "PLAIN_TEXT",
    "shardCapacity": 2,
    "shardCount": 1,
    "vpcSecurityGroupIds": [],
    "subnetIds": [],
    "preferredMaintenanceWindow": "Wed:09:30-Wed:10:00",
    "kmsKeyId": "AWS_OWNED_KMS_KEY",
    "shards": [
      {
        "shardId": "13053778-ca44-3ec8-017c-1653ab908ba2",
        "createTime": "2026-12-31T20:14:06.44672Z",
        "status": "DELETING"
      }
    ]
  }
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 19 operations, 3 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### ApplyPendingMaintenanceAction

The type of pending maintenance action to be applied to the resource.

```http
POST /pending-action HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "applyAction": "example",
  "optInType": "IMMEDIATE"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 178
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Unable to find the cluster",
  "resourceId": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "resourceType": "Cluster"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyClusterSnapshot

Copies a snapshot of an elastic cluster.

```http
POST /cluster-snapshot/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample/copy HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "targetSnapshotName": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 180
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Unable to find the snapshot",
  "resourceId": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "resourceType": "Snapshot"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateCluster

Creates a new Amazon DocumentDB elastic cluster and returns its cluster structure.

```http
POST /cluster HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "clusterName": "example",
  "authType": "PLAIN_TEXT",
  "adminUserName": "example",
  "adminUserPassword": "<redacted>",
  "shardCapacity": 1,
  "shardCount": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 116
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ValidationException",
  "message": "Invalid Input - '1'. ShardCapacity must be a power of 2 within [2, 64]."
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-createcluster) for a successful call.

### CreateClusterSnapshot

Creates a snapshot of an elastic cluster.

```http
POST /cluster-snapshot HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "clusterArn": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "snapshotName": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 178
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Unable to find the cluster",
  "resourceId": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "resourceType": "Cluster"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-createclustersnapshot) for a successful call.

### DeleteCluster

Delete an elastic cluster.

```http
DELETE /cluster/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException
content-length: 178
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Unable to find the cluster",
  "resourceId": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "resourceType": "Cluster"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-deletecluster) for a successful call.

### DeleteClusterSnapshot

Delete an elastic cluster snapshot.

```http
DELETE /cluster-snapshot/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException
content-length: 180
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Unable to find the snapshot",
  "resourceId": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "resourceType": "Snapshot"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-deleteclustersnapshot) for a successful call.

### GetCluster

Returns information about a specific elastic cluster.

```http
GET /cluster/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException
content-length: 178
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Unable to find the cluster",
  "resourceId": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "resourceType": "Cluster"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#2-getcluster) for a successful call.

### GetClusterSnapshot

Returns information about a specific elastic cluster snapshot

```http
GET /cluster-snapshot/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException
content-length: 180
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Unable to find the snapshot",
  "resourceId": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "resourceType": "Snapshot"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-getclustersnapshot) for a successful call.

### GetPendingMaintenanceAction

Retrieves all maintenance actions that are pending.

```http
GET /pending-action/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException
content-length: 178
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Unable to find the cluster",
  "resourceId": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "resourceType": "Cluster"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListClusterSnapshots

Returns information about snapshots for a specified elastic cluster.

```http
GET /cluster-snapshots HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 16
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "snapshots": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListClusters

Returns information about provisioned Amazon DocumentDB elastic clusters.

```http
GET /clusters HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 15
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "clusters": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListPendingMaintenanceActions

Retrieves a list of all maintenance actions that are pending.

```http
GET /pending-actions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 40
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "resourcePendingMaintenanceActions": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Lists all tags on a elastic cluster resource

```http
GET /tags/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 65
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "NotFoundException",
  "message": "Resource was not found"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RestoreClusterFromSnapshot

Restores an elastic cluster from a snapshot.

```http
POST /cluster-snapshot/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample/restore HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "clusterName": "example"
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: ResourceNotFoundException
content-length: 180
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Unable to find the snapshot",
  "resourceId": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "resourceType": "Snapshot"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StartCluster

Restarts the stopped elastic cluster that is specified by clusterARN.

```http
POST /cluster/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample/start HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException
content-length: 178
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Unable to find the cluster",
  "resourceId": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "resourceType": "Cluster"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StopCluster

Stops the running elastic cluster that is specified by clusterArn.

```http
POST /cluster/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample/stop HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException
content-length: 178
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Unable to find the cluster",
  "resourceId": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "resourceType": "Cluster"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TagResource

Adds metadata tags to an elastic cluster resource

```http
POST /tags/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "tags": {
    "example": "example"
  }
}
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 65
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "NotFoundException",
  "message": "Resource was not found"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UntagResource

Removes metadata tags from an elastic cluster resource

```http
DELETE /tags/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample?tagKeys=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/json
x-amzn-errortype: NotFoundException
content-length: 65
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "NotFoundException",
  "message": "Resource was not found"
}
```

`404` `NotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateCluster

Modifies an elastic cluster.

```http
PUT /cluster/arn%3Aaws%3Adocdb-elastic%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/docdb-elastic/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/x-amz-json-1.1
x-amzn-errortype: ResourceNotFoundException
content-length: 178
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ResourceNotFoundException",
  "message": "Unable to find the cluster",
  "resourceId": "arn:aws:docdb-elastic:us-east-1:000000000000:example/example",
  "resourceType": "Cluster"
}
```

`404` `ResourceNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
