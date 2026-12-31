# Amazon MemoryDB

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `MemoryDB`
- **sigv4 signing name:** `memorydb`
- **Endpoint prefix:** `memory-db`
- **ARN namespace:** `memorydb`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `memorydb`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `DescribeClusters`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:memorydb" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: AmazonMemoryDB.DescribeClusters' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a user and an access control list, a one-shard cluster that uses them, look the cluster up, then delete it all. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateUser

A Redis ACL user: the access string allows every key and command.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.CreateUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserName": "docs-demo",
  "AccessString": "on ~* &* +@all",
  "AuthenticationMode": {
    "Type": "password",
    "Passwords": [
      "<redacted>"
    ]
  }
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 240
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "User": {
    "Name": "docs-demo",
    "Status": "active",
    "AccessString": "on ~* &* +@all",
    "ACLNames": [],
    "MinimumEngineVersion": "6.2",
    "Authentication": {
      "Type": "password",
      "PasswordCount": 1
    },
    "ARN": "arn:aws:memorydb:us-east-1:000000000000:user/docs-demo"
  }
}
```

### 2. CreateACL

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.CreateACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ACLName": "docs-demo",
  "UserNames": [
    "docs-demo"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 179
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "ACL": {
    "Name": "docs-demo",
    "Status": "creating",
    "UserNames": [
      "docs-demo"
    ],
    "MinimumEngineVersion": "6.2",
    "Clusters": [],
    "ARN": "arn:aws:memorydb:us-east-1:000000000000:acl/docs-demo"
  }
}
```

### 3. CreateCluster

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.CreateCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "docs-demo",
  "NodeType": "db.t4g.small",
  "ACLName": "docs-demo",
  "NumShards": 1,
  "NumReplicasPerShard": 0,
  "TLSEnabled": true,
  "Tags": [
    {
      "Key": "app",
      "Value": "docs-demo"
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 661
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "Cluster": {
    "Name": "docs-demo",
    "Status": "creating",
    "NumberOfShards": 1,
    "Shards": [
      {
        "Name": "0001",
        "Status": "available",
        "Slots": "0-16383",
        "Nodes": [
          {
            "Name": "docs-demo-0001-001",
            "Status": "available",
            "AvailabilityZone": "us-east-1a",
            "CreateTime": 1798748087.221299,
            "Endpoint": {
              "Address": "127.0.168.137",
              "Port": 6379
            }
          }
        ],
        "NumberOfNodes": 1
      }
    ],
    "AvailabilityMode": "singleaz",
    "ClusterEndpoint": {
      "Address": "127.0.168.137",
      "Port": 6379
    },
    "NodeType": "db.t4g.small",
    "Engine": "valkey",
    "EngineVersion": "7.3",
    "ParameterGroupName": "default.memorydb-valkey7",
    "SecurityGroups": [],
    "TLSEnabled": true,
    "ARN": "arn:aws:memorydb:us-east-1:000000000000:cluster/docs-demo",
    "ACLName": "docs-demo"
  }
}
```

### 4. DescribeClusters

Clients connect to `ClusterEndpoint`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeClusters
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "docs-demo",
  "ShowShardDetails": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 664
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "Clusters": [
    {
      "Name": "docs-demo",
      "Status": "creating",
      "NumberOfShards": 1,
      "Shards": [
        {
          "Name": "0001",
          "Status": "available",
          "Slots": "0-16383",
          "Nodes": [
            {
              "Name": "docs-demo-0001-001",
              "Status": "available",
              "AvailabilityZone": "us-east-1a",
              "CreateTime": 1798748087.221299,
              "Endpoint": {
                "Address": "127.0.168.137",
                "Port": 6379
              }
            }
          ],
          "NumberOfNodes": 1
        }
      ],
      "AvailabilityMode": "singleaz",
      "ClusterEndpoint": {
        "Address": "127.0.168.137",
        "Port": 6379
      },
      "NodeType": "db.t4g.small",
      "Engine": "valkey",
      "EngineVersion": "7.3",
      "ParameterGroupName": "default.memorydb-valkey7",
      "SecurityGroups": [],
      "TLSEnabled": true,
      "ARN": "arn:aws:memorydb:us-east-1:000000000000:cluster/docs-demo",
      "ACLName": "docs-demo"
    }
  ]
}
```

### 5. DeleteCluster

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DeleteCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 661
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "Cluster": {
    "Name": "docs-demo",
    "Status": "deleting",
    "NumberOfShards": 1,
    "Shards": [
      {
        "Name": "0001",
        "Status": "available",
        "Slots": "0-16383",
        "Nodes": [
          {
            "Name": "docs-demo-0001-001",
            "Status": "available",
            "AvailabilityZone": "us-east-1a",
            "CreateTime": 1798748087.221299,
            "Endpoint": {
              "Address": "127.0.168.137",
              "Port": 6379
            }
          }
        ],
        "NumberOfNodes": 1
      }
    ],
    "AvailabilityMode": "singleaz",
    "ClusterEndpoint": {
      "Address": "127.0.168.137",
      "Port": 6379
    },
    "NodeType": "db.t4g.small",
    "Engine": "valkey",
    "EngineVersion": "7.3",
    "ParameterGroupName": "default.memorydb-valkey7",
    "SecurityGroups": [],
    "TLSEnabled": true,
    "ARN": "arn:aws:memorydb:us-east-1:000000000000:cluster/docs-demo",
    "ACLName": "docs-demo"
  }
}
```

### 6. DeleteACL

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DeleteACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 23
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ACLName": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 179
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "ACL": {
    "Name": "docs-demo",
    "Status": "deleting",
    "UserNames": [
      "docs-demo"
    ],
    "MinimumEngineVersion": "6.2",
    "Clusters": [],
    "ARN": "arn:aws:memorydb:us-east-1:000000000000:acl/docs-demo"
  }
}
```

### 7. DeleteUser

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DeleteUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 24
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserName": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 242
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "User": {
    "Name": "docs-demo",
    "Status": "deleting",
    "AccessString": "on ~* &* +@all",
    "ACLNames": [],
    "MinimumEngineVersion": "6.2",
    "Authentication": {
      "Type": "password",
      "PasswordCount": 1
    },
    "ARN": "arn:aws:memorydb:us-east-1:000000000000:user/docs-demo"
  }
}
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 45 operations, 9 accepted the placeholder call, 14 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### BatchUpdateCluster

Apply the service update to a list of clusters supplied.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.BatchUpdateCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 28
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterNames": [
    "example"
  ]
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 119
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation BatchUpdateCluster is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CopySnapshot

Makes a copy of an existing snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.CopySnapshot
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SourceSnapshotName": "example",
  "TargetSnapshotName": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 113
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation CopySnapshot is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateACL

Creates an Access Control List.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.CreateACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ACLName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 164
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "ACL": {
    "Name": "example",
    "Status": "creating",
    "UserNames": [],
    "MinimumEngineVersion": "6.2",
    "Clusters": [],
    "ARN": "arn:aws:memorydb:us-east-1:000000000000:acl/example"
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateCluster

Creates a cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.CreateCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "example",
  "NodeType": "example",
  "ACLName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 84
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "Invalid node type specified."
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-createcluster) for a successful call.

### CreateMultiRegionCluster

Creates a new multi-Region cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.CreateMultiRegionCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MultiRegionClusterNameSuffix": "example",
  "NodeType": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 125
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation CreateMultiRegionCluster is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateParameterGroup

Creates a new MemoryDB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.CreateParameterGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ParameterGroupName": "example",
  "Family": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 123
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "ParameterGroupFamily example is not a valid parameter group family."
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### CreateSnapshot

Creates a copy of an entire cluster at a specific moment in time.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.CreateSnapshot
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "example",
  "SnapshotName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 72
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "ClusterNotFoundFault",
  "message": "Cluster not found: example"
}
```

`400` `ClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateSubnetGroup

Creates a subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.CreateSubnetGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SubnetGroupName": "example",
  "SubnetIds": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 81
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "InvalidSubnet",
  "message": "The specified subnet is not valid: example"
}
```

`400` `InvalidSubnet`.

### CreateUser

Creates a MemoryDB user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.CreateUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserName": "example",
  "AuthenticationMode": {},
  "AccessString": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 122
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "AuthenticationMode.Type must be one of iam, password — got \"\"."
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-createuser) for a successful call.

### DeleteACL

Deletes an Access Control List.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DeleteACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ACLName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 121
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "InvalidACLStateFault",
  "message": "ACL example is in status creating and cannot be deleted; it must be active."
}
```

`400` `InvalidACLStateFault`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-deleteacl) for a successful call.

### DeleteCluster

Deletes a cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DeleteCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 78
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "ClusterNotFoundFault",
  "message": "Specified cluster does not exist"
}
```

`400` `ClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-deletecluster) for a successful call.

### DeleteMultiRegionCluster

Deletes an existing multi-Region cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DeleteMultiRegionCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MultiRegionClusterName": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 125
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation DeleteMultiRegionCluster is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteParameterGroup

Deletes the specified parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DeleteParameterGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ParameterGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 79
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "ParameterGroupNotFoundFault",
  "message": "Parameter Group not found."
}
```

`400` `ParameterGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSnapshot

Deletes an existing snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DeleteSnapshot
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SnapshotName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 83
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "SnapshotNotFoundFault",
  "message": "Snapshot with name example not found"
}
```

`400` `SnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSubnetGroup

Deletes a subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DeleteSubnetGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SubnetGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 81
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "SubnetGroupNotFoundFault",
  "message": "Subnet group example not found."
}
```

`400` `SubnetGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUser

Deletes a user.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DeleteUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 66
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "UserNotFoundFault",
  "message": "User example not found."
}
```

`400` `UserNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-deleteuser) for a successful call.

### DescribeACLs

Returns a list of ACLs.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeACLs
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 339
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "ACLs": [
    {
      "Name": "example",
      "Status": "creating",
      "UserNames": [],
      "MinimumEngineVersion": "6.2",
      "Clusters": [],
      "ARN": "arn:aws:memorydb:us-east-1:000000000000:acl/example"
    },
    {
      "Name": "open-access",
      "Status": "active",
      "UserNames": [
        "default"
      ],
      "MinimumEngineVersion": "6.2",
      "Clusters": [],
      "ARN": "arn:aws:memorydb:us-east-1:000000000000:acl/open-access"
    }
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeClusters

Returns information about all provisioned clusters if no cluster identifier is specified, or about a specific cluster if a cluster name is supplied.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeClusters
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 15
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "Clusters": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeEngineVersions

Returns a list of the available Redis OSS engine versions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeEngineVersions
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 579
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "EngineVersions": [
    {
      "Engine": "redis",
      "EngineVersion": "6.2",
      "EnginePatchVersion": "6.2.6",
      "ParameterGroupFamily": "memorydb_redis6"
    },
    {
      "Engine": "redis",
      "EngineVersion": "7.0",
      "EnginePatchVersion": "7.0.7",
      "ParameterGroupFamily": "memorydb_redis7"
    },
    {
      "Engine": "redis",
      "EngineVersion": "7.1",
      "EnginePatchVersion": "7.1.1",
      "ParameterGroupFamily": "memorydb_redis7"
    },
… (14 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeEvents

Returns events related to clusters, security groups, and parameter groups.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 924
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "Events": [
    {
      "SourceName": "example",
      "SourceType": "acl",
      "Message": "Create ACL example operation completed.",
      "Date": 1798748087.74729
    },
    {
      "SourceName": "docs-demo",
      "SourceType": "user",
      "Message": "Delete user docs-demo operation completed.",
      "Date": 1798748087.7422926
    },
    {
      "SourceName": "docs-demo",
      "SourceType": "acl",
      "Message": "Delete ACL docs-demo operation completed.",
      "Date": 1798748087.7396588
    },
… (26 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeMultiRegionClusters

Returns details about one or more multi-Region clusters.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeMultiRegionClusters
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 128
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation DescribeMultiRegionClusters is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeMultiRegionParameterGroups

Returns a list of multi-region parameter groups.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeMultiRegionParameterGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 135
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation DescribeMultiRegionParameterGroups is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeMultiRegionParameters

Returns the detailed parameter list for a particular multi-region parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeMultiRegionParameters
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MultiRegionParameterGroupName": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 130
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation DescribeMultiRegionParameters is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeParameterGroups

Returns a list of parameter group descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeParameterGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 1441
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "ParameterGroups": [
    {
      "Name": "default.memorydb-redis6",
      "Family": "memorydb_redis6",
      "Description": "Default parameter group for memorydb_redis6",
      "ARN": "arn:aws:memorydb:us-east-1:000000000000:parametergroup/default.memorydb-redis6"
    },
    {
      "Name": "default.memorydb-redis7",
      "Family": "memorydb_redis7",
      "Description": "Default parameter group for memorydb_redis7",
      "ARN": "arn:aws:memorydb:us-east-1:000000000000:parametergroup/default.memorydb-redis7"
    },
    {
      "Name": "default.memorydb-redis7.search",
      "Family": "memorydb_redis7",
      "Description": "Customized default parameter group for memorydb_redis7 with search-enabled yes",
      "ARN": "arn:aws:memorydb:us-east-1:000000000000:parametergroup/default.memorydb-redis7.search"
    },
… (20 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeParameters

Returns the detailed parameter list for a particular parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeParameters
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ParameterGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 79
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "ParameterGroupNotFoundFault",
  "message": "Parameter Group not found."
}
```

`400` `ParameterGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeReservedNodes

Returns information about reserved nodes for this account, or about a specified reserved node.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeReservedNodes
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 122
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation DescribeReservedNodes is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeReservedNodesOfferings

Lists available reserved node offerings.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeReservedNodesOfferings
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 131
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation DescribeReservedNodesOfferings is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeServiceUpdates

Returns details of the service updates.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeServiceUpdates
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 123
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation DescribeServiceUpdates is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeSnapshots

Returns information about cluster snapshots.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeSnapshots
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 16
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "Snapshots": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSubnetGroups

Returns a list of subnet group descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeSubnetGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 19
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "SubnetGroups": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeUsers

Returns a list of users.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.DescribeUsers
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 237
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "Users": [
    {
      "Name": "default",
      "Status": "active",
      "AccessString": "on ~* &* +@all",
      "ACLNames": [
        "open-access"
      ],
      "MinimumEngineVersion": "6.2",
      "Authentication": {
        "Type": "no-password"
      },
      "ARN": "arn:aws:memorydb:us-east-1:000000000000:user/default"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### FailoverShard

Used to failover a shard.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.FailoverShard
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "example",
  "ShardName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 77
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "ClusterNotFoundFault",
  "message": "Cluster example does not exist."
}
```

`400` `ClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListAllowedMultiRegionClusterUpdates

Lists the allowed updates for a multi-Region cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.ListAllowedMultiRegionClusterUpdates
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MultiRegionClusterName": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 137
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListAllowedMultiRegionClusterUpdates is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListAllowedNodeTypeUpdates

Lists all available node types that you can scale to from your cluster's current node type.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.ListAllowedNodeTypeUpdates
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 127
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation ListAllowedNodeTypeUpdates is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListTags

Lists all tags currently on a named resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.ListTags
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:memorydb:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 90
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "InvalidARNFault",
  "message": "Resource Type is either not supported or invalid."
}
```

`400` `InvalidARNFault`: the placeholder values failed the operation's input validation.

### PurchaseReservedNodesOffering

Allows you to purchase a reserved node offering.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.PurchaseReservedNodesOffering
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ReservedNodesOfferingId": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 130
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation PurchaseReservedNodesOffering is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ResetParameterGroup

Modifies the parameters of a parameter group to the engine or system default value.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.ResetParameterGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ParameterGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 134
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "InvalidParameterCombinationException",
  "message": "Must specify either ResetAllParameters or a list of parameters to reset."
}
```

`400` `InvalidParameterCombinationException`: the placeholder values failed the operation's input validation.

### TagResource

Use this operation to add tags to a resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:memorydb:us-east-1:000000000000:example/example",
  "Tags": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 91
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "A tag key may not be null or empty."
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### UntagResource

Use this operation to remove tags on a resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceArn": "arn:aws:memorydb:us-east-1:000000000000:example/example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 90
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "InvalidARNFault",
  "message": "Resource Type is either not supported or invalid."
}
```

`400` `InvalidARNFault`: the placeholder values failed the operation's input validation.

### UpdateACL

Changes the list of users that belong to the Access Control List.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.UpdateACL
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 21
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ACLName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 123
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "InvalidParameterCombinationException",
  "message": "Please specify the list of user names to be added or removed."
}
```

`400` `InvalidParameterCombinationException`: the placeholder values failed the operation's input validation.

### UpdateCluster

Modifies the settings for a cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.UpdateCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 64
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "ClusterNotFoundFault",
  "message": "Cluster not found."
}
```

`400` `ClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateMultiRegionCluster

Updates the configuration of an existing multi-Region cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.UpdateMultiRegionCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "MultiRegionClusterName": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/x-amz-json-1.1
content-length: 125
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "NotImplemented",
  "message": "operation UpdateMultiRegionCluster is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateParameterGroup

Updates the parameters of a parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.UpdateParameterGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ParameterGroupName": "example",
  "ParameterNameValues": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 86
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "ParameterGroupNotFoundFault",
  "message": "ParameterGroup not found: example"
}
```

`400` `ParameterGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateSubnetGroup

Updates a subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.UpdateSubnetGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SubnetGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "No modifications were requested."
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### UpdateUser

Changes user password(s) and/or access string.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonMemoryDB.UpdateUser
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201447Z
Content-Length: 22
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/memorydb/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "UserName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 66
date: Thu, 31 Dec 2026 20:14:47 GMT

{
  "__type": "UserNotFoundFault",
  "message": "User example not found."
}
```

`400` `UserNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
