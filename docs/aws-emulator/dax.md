# Amazon DynamoDB Accelerator (DAX)

## Wire protocol

- **Protocol:** `awsJson1_1`
- **SDK id:** `DAX`
- **sigv4 signing name:** `dax`
- **Endpoint prefix:** `dax`
- **ARN namespace:** `dax`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `dax`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `DescribeClusters`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:dax" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-amz-json-1.1' \
  -H 'X-Amz-Target: AmazonDAXV3.DescribeClusters' \
  --data-binary '{}' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create the role DAX uses to reach DynamoDB, a parameter group and a one-node cluster, look the cluster up, then delete it all. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. AWS Identity and Access Management: CreateRole

DAX calls DynamoDB with this role.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201400Z
Content-Length: 288
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRole
&Version=2010-05-08
&RoleName=docs-demo-dax
&AssumeRolePolicyDocument=%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22dax.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 820
date: Thu, 31 Dec 2026 20:14:00 GMT

<CreateRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <CreateRoleResult>
    <Role xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
      <Path>/</Path>
      <RoleName>docs-demo-dax</RoleName>
      <RoleId>AROAN7DDQNT4UYC2BHD35</RoleId>
      <Arn>arn:aws:iam::000000000000:role/docs-demo-dax</Arn>
      <CreateDate>2026-12-31T20:14:00.059Z</CreateDate>
      <AssumeRolePolicyDocument>%7B%22Version%22%3A%222012-10-17%22%2C%22Statement%22%3A%5B%7B%22Effect%22%3A%22Allow%22%2C%22Principal%22%3A%7B%22Service%22%3A%22dax.amazonaws.com%22%7D%2C%22Action%22%3A%22sts%3AAssumeRole%22%7D%5D%7D</AssumeRolePolicyDocument>
      <MaxSessionDuration>3600</MaxSessionDuration>
      <Tags></Tags>
      <RoleLastUsed></RoleLastUsed>
    </Role>
  </CreateRoleResult>
  <ResponseMetadata>
    <RequestId>8df3b2af-6c35-4cf0-aedd-68d03b8bc925</RequestId>
  </ResponseMetadata>
</CreateRoleResponse>
```

### 2. CreateParameterGroup

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.CreateParameterGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201400Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ParameterGroupName": "docs-demo",
  "Description": "docs demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 79
date: Thu, 31 Dec 2026 20:14:00 GMT

{
  "ParameterGroup": {
    "ParameterGroupName": "docs-demo",
    "Description": "docs demo"
  }
}
```

### 3. UpdateParameterGroup

Cached items expire after 10 minutes instead of 5.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.UpdateParameterGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201400Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ParameterGroupName": "docs-demo",
  "ParameterNameValues": [
    {
      "ParameterName": "record-ttl-millis",
      "ParameterValue": "600000"
    }
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 79
date: Thu, 31 Dec 2026 20:14:00 GMT

{
  "ParameterGroup": {
    "ParameterGroupName": "docs-demo",
    "Description": "docs demo"
  }
}
```

### 4. CreateCluster

One node: fine for a test, but production wants three for availability.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.CreateCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201400Z
Content-Length: 247
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "docs-demo",
  "NodeType": "dax.t3.small",
  "ReplicationFactor": 1,
  "IamRoleArn": "arn:aws:iam::000000000000:role/docs-demo-dax",
  "ParameterGroupName": "docs-demo",
  "SSESpecification": {
    "Enabled": true
  },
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
content-length: 956
date: Thu, 31 Dec 2026 20:14:00 GMT

{
  "Cluster": {
    "ClusterName": "docs-demo",
    "ClusterArn": "arn:aws:dax:us-east-1:000000000000:cache/docs-demo",
    "TotalNodes": 1,
    "ActiveNodes": 0,
    "NodeType": "dax.t3.small",
    "Status": "creating",
    "ClusterDiscoveryEndpoint": {
      "Address": "docs-demo.dax-clusters.us-east-1.amazonaws.com",
      "Port": 8111,
      "URL": "dax://docs-demo.dax-clusters.us-east-1.amazonaws.com"
    },
    "Nodes": [
      {
        "NodeId": "docs-demo-a",
        "Endpoint": {
          "Address": "docs-demo-a.docs-demo.dax-clusters.us-east-1.amazonaws.com",
          "Port": 8111,
          "URL": "dax://docs-demo-a.docs-demo.dax-clusters.us-east-1.amazonaws.com"
        },
        "NodeCreateTime": 1798748040.1143682,
        "AvailabilityZone": "us-east-1a",
        "NodeStatus": "creating",
        "ParameterGroupStatus": "in-sync"
      }
    ],
    "SecurityGroups": [],
    "IamRoleArn": "arn:aws:iam::000000000000:role/docs-demo-dax",
    "ParameterGroup": {
      "ParameterGroupName": "docs-demo",
      "ParameterApplyStatus": "in-sync",
      "NodeIdsToReboot": []
    },
    "SSEDescription": {
      "Status": "ENABLED"
    },
    "ClusterEndpointEncryptionType": "NONE",
    "NetworkType": "ipv4"
  }
}
```

### 5. DescribeClusters

Clients connect to `ClusterDiscoveryEndpoint`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DescribeClusters
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201400Z
Content-Length: 30
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterNames": [
    "docs-demo"
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 641
date: Thu, 31 Dec 2026 20:14:00 GMT

{
  "Clusters": [
    {
      "ClusterName": "docs-demo",
      "ClusterArn": "arn:aws:dax:us-east-1:000000000000:cache/docs-demo",
      "TotalNodes": 1,
      "ActiveNodes": 0,
      "NodeType": "dax.t3.small",
      "Status": "creating",
      "ClusterDiscoveryEndpoint": {
        "Address": "docs-demo.dax-clusters.us-east-1.amazonaws.com",
        "Port": 8111,
        "URL": "dax://docs-demo.dax-clusters.us-east-1.amazonaws.com"
      },
      "Nodes": [],
      "SecurityGroups": [],
      "IamRoleArn": "arn:aws:iam::000000000000:role/docs-demo-dax",
      "ParameterGroup": {
        "ParameterGroupName": "docs-demo",
        "ParameterApplyStatus": "in-sync",
        "NodeIdsToReboot": []
      },
      "SSEDescription": {
        "Status": "ENABLED"
      },
      "ClusterEndpointEncryptionType": "NONE",
      "NetworkType": "ipv4"
    }
  ]
}
```

### 6. DeleteCluster

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DeleteCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201403Z
Content-Length: 27
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 956
date: Thu, 31 Dec 2026 20:14:03 GMT

{
  "Cluster": {
    "ClusterName": "docs-demo",
    "ClusterArn": "arn:aws:dax:us-east-1:000000000000:cache/docs-demo",
    "TotalNodes": 1,
    "ActiveNodes": 0,
    "NodeType": "dax.t3.small",
    "Status": "deleting",
    "ClusterDiscoveryEndpoint": {
      "Address": "docs-demo.dax-clusters.us-east-1.amazonaws.com",
      "Port": 8111,
      "URL": "dax://docs-demo.dax-clusters.us-east-1.amazonaws.com"
    },
    "Nodes": [
      {
        "NodeId": "docs-demo-a",
        "Endpoint": {
          "Address": "docs-demo-a.docs-demo.dax-clusters.us-east-1.amazonaws.com",
          "Port": 8111,
          "URL": "dax://docs-demo-a.docs-demo.dax-clusters.us-east-1.amazonaws.com"
        },
        "NodeCreateTime": 1798748040.1143682,
        "AvailabilityZone": "us-east-1a",
        "NodeStatus": "deleting",
        "ParameterGroupStatus": "in-sync"
      }
    ],
    "SecurityGroups": [],
    "IamRoleArn": "arn:aws:iam::000000000000:role/docs-demo-dax",
    "ParameterGroup": {
      "ParameterGroupName": "docs-demo",
      "ParameterApplyStatus": "in-sync",
      "NodeIdsToReboot": []
    },
    "SSEDescription": {
      "Status": "ENABLED"
    },
    "ClusterEndpointEncryptionType": "NONE",
    "NetworkType": "ipv4"
  }
}
```

### 7. DeleteParameterGroup

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DeleteParameterGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ParameterGroupName": "docs-demo"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 65
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "DeletionMessage": "Parameter group docs-demo has been deleted."
}
```

### 8. AWS Identity and Access Management: DeleteRole

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/iam/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRole
&Version=2010-05-08
&RoleName=docs-demo-dax
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 224
date: Thu, 31 Dec 2026 20:14:06 GMT

<DeleteRoleResponse xmlns="https://iam.amazonaws.com/doc/2010-05-08/">
  <DeleteRoleResult></DeleteRoleResult>
  <ResponseMetadata>
    <RequestId>f1593b38-d88f-452a-b01e-8d9f490ba879</RequestId>
  </ResponseMetadata>
</DeleteRoleResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 21 operations, 8 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### CreateCluster

Creates a DAX cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.CreateCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "example",
  "NodeType": "example",
  "ReplicationFactor": 1,
  "IamRoleArn": "arn:aws:dax:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 947
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "Cluster": {
    "ClusterName": "example",
    "ClusterArn": "arn:aws:dax:us-east-1:000000000000:cache/example",
    "TotalNodes": 1,
    "ActiveNodes": 0,
    "NodeType": "example",
    "Status": "creating",
    "ClusterDiscoveryEndpoint": {
      "Address": "example.dax-clusters.us-east-1.amazonaws.com",
      "Port": 8111,
      "URL": "dax://example.dax-clusters.us-east-1.amazonaws.com"
    },
    "Nodes": [
      {
        "NodeId": "example-a",
        "Endpoint": {
          "Address": "example-a.example.dax-clusters.us-east-1.amazonaws.com",
          "Port": 8111,
          "URL": "dax://example-a.example.dax-clusters.us-east-1.amazonaws.com"
… (21 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateParameterGroup

Creates a new parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.CreateParameterGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ParameterGroupName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 51
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "ParameterGroup": {
    "ParameterGroupName": "example"
  }
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateSubnetGroup

Creates a new subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.CreateSubnetGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
content-length: 101
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "InvalidParameterValueException",
  "message": "Some input subnets in :[example] are invalid."
}
```

`400` `InvalidParameterValueException`: the placeholder values failed the operation's input validation.

### DecreaseReplicationFactor

Removes one or more nodes from a DAX cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DecreaseReplicationFactor
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "example",
  "NewReplicationFactor": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "InvalidClusterStateFault",
  "message": "Cluster is not in the available state."
}
```

`400` `InvalidClusterStateFault`: the placeholder values failed the operation's input validation.

### DeleteCluster

Deletes a previously provisioned DAX cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DeleteCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 103
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "InvalidClusterStateFault",
  "message": "Node example-a is not in a valid state to be deleted."
}
```

`400` `InvalidClusterStateFault`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-deletecluster) for a successful call.

### DeleteParameterGroup

Deletes the specified parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DeleteParameterGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ParameterGroupName": "example"
}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 63
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "DeletionMessage": "Parameter group example has been deleted."
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteSubnetGroup

Deletes a subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DeleteSubnetGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SubnetGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 86
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "SubnetGroupNotFoundFault",
  "message": "Subnet Group example does not exist."
}
```

`400` `SubnetGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeClusters

Returns information about all provisioned DAX clusters if no cluster identifier is specified, or about a specific DAX cluster if a cluster identifier is supplied.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DescribeClusters
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 640
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "Clusters": [
    {
      "ClusterName": "example",
      "ClusterArn": "arn:aws:dax:us-east-1:000000000000:cache/example",
      "TotalNodes": 1,
      "ActiveNodes": 0,
      "NodeType": "example",
      "Status": "creating",
      "ClusterDiscoveryEndpoint": {
        "Address": "example.dax-clusters.us-east-1.amazonaws.com",
        "Port": 8111,
        "URL": "dax://example.dax-clusters.us-east-1.amazonaws.com"
      },
      "Nodes": [],
      "SecurityGroups": [],
      "IamRoleArn": "arn:aws:dax:us-east-1:000000000000:example/example",
      "ParameterGroup": {
        "ParameterGroupName": "default.dax1.0",
        "ParameterApplyStatus": "in-sync",
… (10 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDefaultParameters

Returns the default system parameter information for the DAX caching software.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DescribeDefaultParameters
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 633
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "Parameters": [
    {
      "ParameterName": "query-ttl-millis",
      "ParameterType": "DEFAULT",
      "ParameterValue": "300000",
      "NodeTypeSpecificValues": [],
      "Description": "Duration in milliseconds for queries to remain cached",
      "Source": "user",
      "DataType": "integer",
      "AllowedValues": "0-",
      "IsModifiable": "TRUE",
      "ChangeType": "IMMEDIATE"
    },
    {
      "ParameterName": "record-ttl-millis",
      "ParameterType": "DEFAULT",
      "ParameterValue": "300000",
      "NodeTypeSpecificValues": [],
      "Description": "Duration in milliseconds for records to remain valid in cache (Default: 0 = infinite)",
… (8 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeEvents

Returns events related to DAX clusters and parameter groups.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DescribeEvents
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 1161
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "Events": [
    {
      "SourceName": "docs-demo",
      "SourceType": "PARAMETER_GROUP",
      "Message": "Parameter group created.",
      "Date": 1798748040.1093247
    },
    {
      "SourceName": "docs-demo",
      "SourceType": "PARAMETER_GROUP",
      "Message": "Parameter group modified.",
      "Date": 1798748040.112026
    },
    {
      "SourceName": "docs-demo",
      "SourceType": "CLUSTER",
      "Message": "Cluster created.",
      "Date": 1798748040.1143682
    },
… (44 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeParameterGroups

Returns a list of parameter group descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DescribeParameterGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 112
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "ParameterGroups": [
    {
      "ParameterGroupName": "default.dax1.0",
      "Description": "Default parameter group for dax1.0"
    }
  ]
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeParameters

Returns the detailed parameter list for a particular parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DescribeParameters
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 32
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ParameterGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 90
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ParameterGroupNotFoundFault",
  "message": "CacheParameterGroupnot found: example"
}
```

`400` `ParameterGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeSubnetGroups

Returns a list of subnet group descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.DescribeSubnetGroups
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 2
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{}
```

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
content-length: 19
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "SubnetGroups": []
}
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### IncreaseReplicationFactor

Adds one or more nodes to a DAX cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.IncreaseReplicationFactor
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "example",
  "NewReplicationFactor": 1
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "InvalidClusterStateFault",
  "message": "Cluster is not in the available state."
}
```

`400` `InvalidClusterStateFault`: the placeholder values failed the operation's input validation.

### ListTags

List all of the tags for a DAX cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.ListTags
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 26
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 85
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "InvalidARNFault",
  "message": "Input ARN string does not have 7 components."
}
```

`400` `InvalidARNFault`: the placeholder values failed the operation's input validation.

### RebootNode

Reboots a single node of a DAX cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.RebootNode
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "example",
  "NodeId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "InvalidClusterStateFault",
  "message": "Cluster is not in the available state."
}
```

`400` `InvalidClusterStateFault`: the placeholder values failed the operation's input validation.

### TagResource

Associates a set of tags with a DAX resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.TagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceName": "example",
  "Tags": [
    {}
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 85
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "InvalidARNFault",
  "message": "Input ARN string does not have 7 components."
}
```

`400` `InvalidARNFault`: the placeholder values failed the operation's input validation.

### UntagResource

Removes the association of tags from a DAX resource.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.UntagResource
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ResourceName": "example",
  "TagKeys": [
    "example"
  ]
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 85
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "InvalidARNFault",
  "message": "Input ARN string does not have 7 components."
}
```

`400` `InvalidARNFault`: the placeholder values failed the operation's input validation.

### UpdateCluster

Modifies the settings for a DAX cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.UpdateCluster
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 25
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "ClusterName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 88
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "InvalidClusterStateFault",
  "message": "Cluster is not in the available state."
}
```

`400` `InvalidClusterStateFault`: the placeholder values failed the operation's input validation.

### UpdateParameterGroup

Modifies the parameters of a parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.UpdateParameterGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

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
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "ParameterGroupNotFoundFault",
  "message": "ParameterGroup not found: example"
}
```

`400` `ParameterGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-updateparametergroup) for a successful call.

### UpdateSubnetGroup

Modifies an existing subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: AmazonDAXV3.UpdateSubnetGroup
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201406Z
Content-Length: 29
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/dax/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SubnetGroupName": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/x-amz-json-1.1
content-length: 86
date: Thu, 31 Dec 2026 20:14:06 GMT

{
  "__type": "SubnetGroupNotFoundFault",
  "message": "Subnet Group example does not exist."
}
```

`400` `SubnetGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
