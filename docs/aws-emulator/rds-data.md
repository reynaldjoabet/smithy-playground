# Amazon RDS Data API

## Wire protocol

- **Protocol:** `restJson1`
- **SDK id:** `RDS Data`
- **sigv4 signing name:** `rds-data`
- **Endpoint prefix:** `None`
- **ARN namespace:** `rds-data`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `rds-data`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ExecuteStatement`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:rds-data" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/json' \
  --data-binary '{"resourceArn":"arn:aws:rds:us-east-1:000000000000:cluster:docs-demo-data-api","secretArn":"arn:aws:secretsmanager:us-east-1:000000000000:secret:example","sql":"SELECT 1"}' \
  'https://127.0.0.1:9297/Execute'
```

## End-to-end walkthrough

Run SQL over HTTPS with the Data API: create an Aurora PostgreSQL cluster with the HTTP endpoint on and a secret with its credentials, then create a table, insert rows in a transaction and query them. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. Amazon Relational Database Service: CreateDBCluster

`EnableHttpEndpoint` turns the Data API on.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 213
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBCluster
&Version=2014-10-31
&DBClusterIdentifier=docs-demo-data-api
&Engine=aurora-postgresql
&MasterUsername=docsadmin
&MasterUserPassword=<redacted>
&EnableHttpEndpoint=true
&DatabaseName=shop
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 3409
date: Wed, 16 Dec 2026 09:58:17 GMT

<CreateDBClusterResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <CreateDBClusterResult>
    <DBCluster xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <AllocatedStorage>1</AllocatedStorage>
      <AvailabilityZones>
        <AvailabilityZone>us-east-1a</AvailabilityZone>
        <AvailabilityZone>us-east-1b</AvailabilityZone>
        <AvailabilityZone>us-east-1c</AvailabilityZone>
      </AvailabilityZones>
      <BackupRetentionPeriod>1</BackupRetentionPeriod>
      <DatabaseName>shop</DatabaseName>
      <DBClusterIdentifier>docs-demo-data-api</DBClusterIdentifier>
      <DBClusterParameterGroup>default.aurora-postgresql17</DBClusterParameterGroup>
      <DBSubnetGroup>default</DBSubnetGroup>
      <Status>creating</Status>
      <Endpoint>127.0.0.1</Endpoint>
      <ReaderEndpoint>127.0.0.1:43979</ReaderEndpoint>
      <CustomEndpoints></CustomEndpoints>
      <MultiAZ>false</MultiAZ>
      <Engine>aurora-postgresql</Engine>
      <EngineVersion>17.9</EngineVersion>
      <Port>33773</Port>
      <MasterUsername>docsadmin</MasterUsername>
      <DBClusterOptionGroupMemberships></DBClusterOptionGroupMemberships>
      <PreferredBackupWindow>07:00-07:30</PreferredBackupWindow>
      <PreferredMaintenanceWindow>mon:08:00-mon:08:30</PreferredMaintenanceWindow>
      <UpgradeRolloutOrder>second</UpgradeRolloutOrder>
      <ReadReplicaIdentifiers></ReadReplicaIdentifiers>
      <DBClusterMembers></DBClusterMembers>
      <VpcSecurityGroups>
        <VpcSecurityGroupMembership>
          <VpcSecurityGroupId>sg-5964d6082ac46f28a</VpcSecurityGroupId>
          <Status>active</Status>
        </VpcSecurityGroupMembership>
      </VpcSecurityGroups>
      <HostedZoneId>Z2R2ITUGPM61AM</HostedZoneId>
      <StorageEncrypted>false</StorageEncrypted>
      <StorageEncryptionType>sse-rds</StorageEncryptionType>
      <DbClusterResourceId>cluster-C8KUTA86QRVFECKCXC6IWZUKSJ</DbClusterResourceId>
      <DBClusterArn>arn:aws:rds:us-east-1:000000000000:cluster:docs-demo-data-api</DBClusterArn>
      <AssociatedRoles></AssociatedRoles>
      <IAMDatabaseAuthenticationEnabled>false</IAMDatabaseAuthenticationEnabled>
      <ClusterCreateTime>2026-12-16T09:58:17.160045Z</ClusterCreateTime>
      <BacktrackWindow>0</BacktrackWindow>
      <EnabledCloudwatchLogsExports></EnabledCloudwatchLogsExports>
      <PendingModifiedValues>
        <MasterUserPassword><redacted></MasterUserPassword>
      </PendingModifiedValues>
      <EngineMode>provisioned</EngineMode>
      <AutoMinorVersionUpgrade>true</AutoMinorVersionUpgrade>
      <DeletionProtection>false</DeletionProtection>
      <HttpEndpointEnabled>true</HttpEndpointEnabled>
      <ActivityStreamStatus>stopped</ActivityStreamStatus>
      <CopyTagsToSnapshot>false</CopyTagsToSnapshot>
      <CrossAccountClone>false</CrossAccountClone>
      <DomainMemberships></DomainMemberships>
      <TagList></TagList>
      <GlobalWriteForwardingRequested>false</GlobalWriteForwardingRequested>
      <NetworkType>IPV4</NetworkType>
      <MonitoringInterval>0</MonitoringInterval>
… (18 more lines)
```

### 2. Amazon Relational Database Service: CreateDBInstance

Statements run on the cluster's writer instance.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 177
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=docs-demo-data-api-1
&DBInstanceClass=db.r6g.large
&Engine=aurora-postgresql
&DBClusterIdentifier=docs-demo-data-api
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 5276
date: Wed, 16 Dec 2026 09:58:17 GMT

<CreateDBInstanceResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <CreateDBInstanceResult>
    <DBInstance xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <DBInstanceIdentifier>docs-demo-data-api-1</DBInstanceIdentifier>
      <DBInstanceClass>db.r6g.large</DBInstanceClass>
      <Engine>aurora-postgresql</Engine>
      <DBInstanceStatus>creating</DBInstanceStatus>
      <MasterUsername>docsadmin</MasterUsername>
      <DBName>shop</DBName>
      <Endpoint>
        <Address>127.0.0.1</Address>
        <Port>33185</Port>
        <HostedZoneId>Z2R2ITUGPM61AM</HostedZoneId>
      </Endpoint>
      <AllocatedStorage>1</AllocatedStorage>
      <InstanceCreateTime>2026-12-16T09:58:17.176288Z</InstanceCreateTime>
      <PreferredBackupWindow>07:00-07:30</PreferredBackupWindow>
      <BackupRetentionPeriod>1</BackupRetentionPeriod>
      <DBSecurityGroups></DBSecurityGroups>
      <VpcSecurityGroups>
        <VpcSecurityGroupMembership>
          <VpcSecurityGroupId>sg-5964d6082ac46f28a</VpcSecurityGroupId>
          <Status>active</Status>
        </VpcSecurityGroupMembership>
      </VpcSecurityGroups>
      <DBParameterGroups>
        <DBParameterGroup>
          <DBParameterGroupName>default.aurora-postgresql17</DBParameterGroupName>
          <ParameterApplyStatus>in-sync</ParameterApplyStatus>
        </DBParameterGroup>
      </DBParameterGroups>
      <AvailabilityZone>us-east-1a</AvailabilityZone>
      <DBSubnetGroup>
        <DBSubnetGroupName>default</DBSubnetGroupName>
        <DBSubnetGroupDescription>default</DBSubnetGroupDescription>
        <VpcId>vpc-00000000000000001</VpcId>
        <SubnetGroupStatus>Complete</SubnetGroupStatus>
        <Subnets>
          <Subnet>
            <SubnetIdentifier>subnet-00000000000000007</SubnetIdentifier>
            <SubnetAvailabilityZone>
              <Name>us-east-1a</Name>
            </SubnetAvailabilityZone>
            <SubnetOutpost></SubnetOutpost>
            <SubnetStatus>Active</SubnetStatus>
          </Subnet>
          <Subnet>
            <SubnetIdentifier>subnet-00000000000000009</SubnetIdentifier>
            <SubnetAvailabilityZone>
              <Name>us-east-1b</Name>
            </SubnetAvailabilityZone>
            <SubnetOutpost></SubnetOutpost>
            <SubnetStatus>Active</SubnetStatus>
          </Subnet>
          <Subnet>
            <SubnetIdentifier>subnet-0000000000000000b</SubnetIdentifier>
            <SubnetAvailabilityZone>
              <Name>us-east-1c</Name>
            </SubnetAvailabilityZone>
            <SubnetOutpost></SubnetOutpost>
… (86 more lines)
```

### 3. AWS Secrets Manager: CreateSecret

The Data API signs in with the credentials in this secret. The SDKs fill in `ClientRequestToken` themselves.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.CreateSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 172
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "Name": "docs-demo-data-api",
  "ClientRequestToken": "00000000-0000-4000-8000-00000000d0c5",
  "SecretString": "<redacted>"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: dc487ec2-6f6e-4fb7-bfe8-5a0edf9e79d3
content-length: 167
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:docs-demo-data-api-u3uzP2",
  "Name": "docs-demo-data-api",
  "VersionId": "00000000-0000-4000-8000-00000000d0c5"
}
```

### 4. ExecuteStatement

**Request**

```http
POST /Execute HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 262
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds-data/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:rds:us-east-1:000000000000:cluster:docs-demo-data-api",
  "secretArn": "arn:aws:secretsmanager:us-east-1:000000000000:secret:docs-demo-data-api-u3uzP2",
  "database": "shop",
  "sql": "CREATE TABLE orders (id text PRIMARY KEY, amount numeric(10,2))"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 49
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "numberOfRecordsUpdated": 0,
  "generatedFields": []
}
```

### 5. BeginTransaction

**Request**

```http
POST /BeginTransaction HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 190
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds-data/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:rds:us-east-1:000000000000:cluster:docs-demo-data-api",
  "secretArn": "arn:aws:secretsmanager:us-east-1:000000000000:secret:docs-demo-data-api-u3uzP2",
  "database": "shop"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 68
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "transactionId": "ee41d17714af4ebb90f910dd9bba64faf1a42eebf3784317"
}
```

### 6. BatchExecuteStatement

One statement, run once per parameter set.

**Request**

```http
POST /BatchExecute HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 540
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds-data/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:rds:us-east-1:000000000000:cluster:docs-demo-data-api",
  "secretArn": "arn:aws:secretsmanager:us-east-1:000000000000:secret:docs-demo-data-api-u3uzP2",
  "database": "shop",
  "transactionId": "ee41d17714af4ebb90f910dd9bba64faf1a42eebf3784317",
  "sql": "INSERT INTO orders (id, amount) VALUES (:id, :amount::numeric)",
  "parameterSets": [
    [
      {
        "name": "id",
        "value": {
          "stringValue": "o-41"
        }
      },
      {
        "name": "amount",
        "value": {
          "stringValue": "12.50"
        }
      }
    ],
    [
      {
        "name": "id",
        "value": {
          "stringValue": "o-42"
        }
      },
      {
        "name": "amount",
        "value": {
          "stringValue": "19.99"
        }
      }
    ]
  ]
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 65
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "updateResults": [
    {
      "generatedFields": []
    },
    {
      "generatedFields": []
    }
  ]
}
```

### 7. CommitTransaction

**Request**

```http
POST /CommitTransaction HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 239
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds-data/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:rds:us-east-1:000000000000:cluster:docs-demo-data-api",
  "secretArn": "arn:aws:secretsmanager:us-east-1:000000000000:secret:docs-demo-data-api-u3uzP2",
  "transactionId": "ee41d17714af4ebb90f910dd9bba64faf1a42eebf3784317"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 45
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "transactionStatus": "Transaction Committed"
}
```

### 8. ExecuteStatement

`formatRecordsAs` returns the rows as one JSON string.

**Request**

```http
POST /Execute HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 342
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds-data/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:rds:us-east-1:000000000000:cluster:docs-demo-data-api",
  "secretArn": "arn:aws:secretsmanager:us-east-1:000000000000:secret:docs-demo-data-api-u3uzP2",
  "database": "shop",
  "sql": "SELECT id, amount FROM orders WHERE amount > :min ORDER BY id",
  "parameters": [
    {
      "name": "min",
      "value": {
        "doubleValue": 10
      }
    }
  ],
  "formatRecordsAs": "JSON"
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/json
content-length: 129
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "numberOfRecordsUpdated": 0,
  "formattedRecords": "[{\"id\":\"o-41\",\"amount\":\"12.50\"},{\"id\":\"o-42\",\"amount\":\"19.99\"}]"
}
```

### 9. AWS Secrets Manager: DeleteSecret

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-amz-json-1.1
X-Amz-Target: secretsmanager.DeleteSecret
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/secretsmanager/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date;x-amz-target, Signature=<signature>

{
  "SecretId": "docs-demo-data-api",
  "ForceDeleteWithoutRecovery": true
}
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/x-amz-json-1.1
x-amzn-requestid: c91ad7f3-fa66-4674-b350-ac57a2220429
content-length: 146
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "ARN": "arn:aws:secretsmanager:us-east-1:000000000000:secret:docs-demo-data-api-u3uzP2",
  "Name": "docs-demo-data-api",
  "DeletionDate": 1797415097.292
}
```

### 10. Amazon Relational Database Service: DeleteDBInstance

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=docs-demo-data-api-1
&SkipFinalSnapshot=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 5324
date: Wed, 16 Dec 2026 09:58:17 GMT

<DeleteDBInstanceResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DeleteDBInstanceResult>
    <DBInstance xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <DBInstanceIdentifier>docs-demo-data-api-1</DBInstanceIdentifier>
      <DBInstanceClass>db.r6g.large</DBInstanceClass>
      <Engine>aurora-postgresql</Engine>
      <DBInstanceStatus>deleting</DBInstanceStatus>
      <MasterUsername>docsadmin</MasterUsername>
      <DBName>shop</DBName>
      <Endpoint>
        <Address>127.0.0.1</Address>
        <Port>33185</Port>
        <HostedZoneId>Z2R2ITUGPM61AM</HostedZoneId>
      </Endpoint>
      <AllocatedStorage>1</AllocatedStorage>
      <InstanceCreateTime>2026-12-16T09:58:17.176288Z</InstanceCreateTime>
      <PreferredBackupWindow>07:00-07:30</PreferredBackupWindow>
      <BackupRetentionPeriod>1</BackupRetentionPeriod>
      <DBSecurityGroups></DBSecurityGroups>
      <VpcSecurityGroups>
        <VpcSecurityGroupMembership>
          <VpcSecurityGroupId>sg-5964d6082ac46f28a</VpcSecurityGroupId>
          <Status>active</Status>
        </VpcSecurityGroupMembership>
      </VpcSecurityGroups>
      <DBParameterGroups>
        <DBParameterGroup>
          <DBParameterGroupName>default.aurora-postgresql17</DBParameterGroupName>
          <ParameterApplyStatus>in-sync</ParameterApplyStatus>
        </DBParameterGroup>
      </DBParameterGroups>
      <AvailabilityZone>us-east-1a</AvailabilityZone>
      <DBSubnetGroup>
        <DBSubnetGroupName>default</DBSubnetGroupName>
        <DBSubnetGroupDescription>default</DBSubnetGroupDescription>
        <VpcId>vpc-00000000000000001</VpcId>
        <SubnetGroupStatus>Complete</SubnetGroupStatus>
        <Subnets>
          <Subnet>
            <SubnetIdentifier>subnet-00000000000000007</SubnetIdentifier>
            <SubnetAvailabilityZone>
              <Name>us-east-1a</Name>
            </SubnetAvailabilityZone>
            <SubnetOutpost></SubnetOutpost>
            <SubnetStatus>Active</SubnetStatus>
          </Subnet>
          <Subnet>
            <SubnetIdentifier>subnet-00000000000000009</SubnetIdentifier>
            <SubnetAvailabilityZone>
              <Name>us-east-1b</Name>
            </SubnetAvailabilityZone>
            <SubnetOutpost></SubnetOutpost>
            <SubnetStatus>Active</SubnetStatus>
          </Subnet>
          <Subnet>
            <SubnetIdentifier>subnet-0000000000000000b</SubnetIdentifier>
            <SubnetAvailabilityZone>
              <Name>us-east-1c</Name>
            </SubnetAvailabilityZone>
            <SubnetOutpost></SubnetOutpost>
… (87 more lines)
```

### 11. Amazon Relational Database Service: DeleteDBCluster

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBCluster
&Version=2014-10-31
&DBClusterIdentifier=docs-demo-data-api
&SkipFinalSnapshot=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 3650
date: Wed, 16 Dec 2026 09:58:17 GMT

<DeleteDBClusterResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DeleteDBClusterResult>
    <DBCluster xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <AllocatedStorage>1</AllocatedStorage>
      <AvailabilityZones>
        <AvailabilityZone>us-east-1a</AvailabilityZone>
        <AvailabilityZone>us-east-1b</AvailabilityZone>
        <AvailabilityZone>us-east-1c</AvailabilityZone>
      </AvailabilityZones>
      <BackupRetentionPeriod>1</BackupRetentionPeriod>
      <DatabaseName>shop</DatabaseName>
      <DBClusterIdentifier>docs-demo-data-api</DBClusterIdentifier>
      <DBClusterParameterGroup>default.aurora-postgresql17</DBClusterParameterGroup>
      <DBSubnetGroup>default</DBSubnetGroup>
      <Status>creating</Status>
      <Endpoint>127.0.0.1</Endpoint>
      <ReaderEndpoint>127.0.0.1:43979</ReaderEndpoint>
      <CustomEndpoints></CustomEndpoints>
      <MultiAZ>false</MultiAZ>
      <Engine>aurora-postgresql</Engine>
      <EngineVersion>17.9</EngineVersion>
      <Port>33773</Port>
      <MasterUsername>docsadmin</MasterUsername>
      <DBClusterOptionGroupMemberships></DBClusterOptionGroupMemberships>
      <PreferredBackupWindow>07:00-07:30</PreferredBackupWindow>
      <PreferredMaintenanceWindow>mon:08:00-mon:08:30</PreferredMaintenanceWindow>
      <UpgradeRolloutOrder>second</UpgradeRolloutOrder>
      <ReadReplicaIdentifiers></ReadReplicaIdentifiers>
      <DBClusterMembers>
        <DBClusterMember>
          <DBInstanceIdentifier>docs-demo-data-api-1</DBInstanceIdentifier>
          <IsClusterWriter>true</IsClusterWriter>
          <DBClusterParameterGroupStatus>in-sync</DBClusterParameterGroupStatus>
          <PromotionTier>1</PromotionTier>
        </DBClusterMember>
      </DBClusterMembers>
      <VpcSecurityGroups>
        <VpcSecurityGroupMembership>
          <VpcSecurityGroupId>sg-5964d6082ac46f28a</VpcSecurityGroupId>
          <Status>active</Status>
        </VpcSecurityGroupMembership>
      </VpcSecurityGroups>
      <HostedZoneId>Z2R2ITUGPM61AM</HostedZoneId>
      <StorageEncrypted>false</StorageEncrypted>
      <StorageEncryptionType>sse-rds</StorageEncryptionType>
      <DbClusterResourceId>cluster-C8KUTA86QRVFECKCXC6IWZUKSJ</DbClusterResourceId>
      <DBClusterArn>arn:aws:rds:us-east-1:000000000000:cluster:docs-demo-data-api</DBClusterArn>
      <AssociatedRoles></AssociatedRoles>
      <IAMDatabaseAuthenticationEnabled>false</IAMDatabaseAuthenticationEnabled>
      <ClusterCreateTime>2026-12-16T09:58:17.160045Z</ClusterCreateTime>
      <BacktrackWindow>0</BacktrackWindow>
      <EnabledCloudwatchLogsExports></EnabledCloudwatchLogsExports>
      <PendingModifiedValues>
        <MasterUserPassword><redacted></MasterUserPassword>
      </PendingModifiedValues>
      <EngineMode>provisioned</EngineMode>
      <AutoMinorVersionUpgrade>true</AutoMinorVersionUpgrade>
      <DeletionProtection>false</DeletionProtection>
      <HttpEndpointEnabled>true</HttpEndpointEnabled>
      <ActivityStreamStatus>stopped</ActivityStreamStatus>
… (25 more lines)
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 6 operations, 0 accepted the placeholder call, 1 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### BatchExecuteStatement

Runs a batch SQL statement over an array of data.

```http
POST /BatchExecute HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds-data/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:rds-data:us-east-1:000000000000:example/example",
  "secretArn": "arn:aws:rds-data:us-east-1:000000000000:example/example",
  "sql": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 121
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "__type": "ValidationException",
  "message": "Invalid cluster arn: arn:aws:rds-data:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-batchexecutestatement) for a successful call.

### BeginTransaction

Starts a SQL transaction.

```http
POST /BeginTransaction HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds-data/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:rds-data:us-east-1:000000000000:example/example",
  "secretArn": "arn:aws:rds-data:us-east-1:000000000000:example/example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 121
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "__type": "ValidationException",
  "message": "Invalid cluster arn: arn:aws:rds-data:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-begintransaction) for a successful call.

### CommitTransaction

Ends a SQL transaction started with the BeginTransaction operation and commits the changes.

```http
POST /CommitTransaction HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 169
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds-data/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:rds-data:us-east-1:000000000000:example/example",
  "secretArn": "arn:aws:rds-data:us-east-1:000000000000:example/example",
  "transactionId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 121
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "__type": "ValidationException",
  "message": "Invalid cluster arn: arn:aws:rds-data:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-committransaction) for a successful call.

### ExecuteSql

Runs one or more SQL statements.

```http
POST /ExecuteSql HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 188
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds-data/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "dbClusterOrInstanceArn": "arn:aws:rds-data:us-east-1:000000000000:example/example",
  "awsSecretStoreArn": "arn:aws:rds-data:us-east-1:000000000000:example/example",
  "sqlStatements": "example"
}
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/json
x-amzn-errortype: NotImplemented
content-length: 111
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "__type": "NotImplemented",
  "message": "operation ExecuteSql is scaffolded but not implemented in this emulator"
}
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ExecuteStatement

Runs a SQL statement against a database.

```http
POST /Execute HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds-data/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:rds-data:us-east-1:000000000000:example/example",
  "secretArn": "arn:aws:rds-data:us-east-1:000000000000:example/example",
  "sql": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 121
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "__type": "ValidationException",
  "message": "Invalid cluster arn: arn:aws:rds-data:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-executestatement) for a successful call.

### RollbackTransaction

Performs a rollback of a transaction.

```http
POST /RollbackTransaction HTTP/1.1
Content-Type: application/json
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 169
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds-data/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

{
  "resourceArn": "arn:aws:rds-data:us-east-1:000000000000:example/example",
  "secretArn": "arn:aws:rds-data:us-east-1:000000000000:example/example",
  "transactionId": "example"
}
```

```http
HTTP/1.1 400 Bad Request
content-type: application/json
x-amzn-errortype: ValidationException
content-length: 121
date: Wed, 16 Dec 2026 09:58:17 GMT

{
  "__type": "ValidationException",
  "message": "Invalid cluster arn: arn:aws:rds-data:us-east-1:000000000000:example/example"
}
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.
