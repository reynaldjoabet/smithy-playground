# Amazon Neptune

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `Neptune`
- **sigv4 signing name:** `rds`
- **Endpoint prefix:** `rds`
- **ARN namespace:** `rds`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `rds`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `DescribeDBClusters`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:rds" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-www-form-urlencoded; charset=utf-8' \
  --data-binary 'Action=DescribeDBClusters&Version=2014-10-31' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a Neptune cluster and an instance in it, add a custom endpoint, then delete them. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateDBCluster

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 160
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBCluster
&Version=2014-10-31
&DBClusterIdentifier=docs-demo
&Engine=neptune
&StorageEncrypted=true
&Tags.member.1.Key=app
&Tags.member.1.Value=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 3385
date: Wed, 16 Dec 2026 09:58:10 GMT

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
      <DBClusterIdentifier>docs-demo</DBClusterIdentifier>
      <DBClusterParameterGroup>default.neptune1.4</DBClusterParameterGroup>
      <DBSubnetGroup>default</DBSubnetGroup>
      <Status>creating</Status>
      <Endpoint>127.0.0.1</Endpoint>
      <ReaderEndpoint>127.0.0.1</ReaderEndpoint>
      <CustomEndpoints></CustomEndpoints>
      <MultiAZ>false</MultiAZ>
      <Engine>neptune</Engine>
      <EngineVersion>1.4.8.0</EngineVersion>
      <Port>9297</Port>
      <MasterUsername>admin</MasterUsername>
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
      <HostedZoneId>ZP0BK7ZP7H1ISR</HostedZoneId>
      <StorageEncrypted>true</StorageEncrypted>
      <StorageEncryptionType>sse-kms</StorageEncryptionType>
      <KmsKeyId>arn:aws:kms:us-east-1:000000000000:key/99603b35-48f3-45f7-9c6d-3ef98f70b9ff</KmsKeyId>
      <DbClusterResourceId>cluster-MPK4Q32AEAJXZIEQVNTN1B6IGC</DbClusterResourceId>
      <DBClusterArn>arn:aws:rds:us-east-1:000000000000:cluster:docs-demo</DBClusterArn>
      <AssociatedRoles></AssociatedRoles>
      <IAMDatabaseAuthenticationEnabled>false</IAMDatabaseAuthenticationEnabled>
      <ClusterCreateTime>2026-12-16T09:58:10.520277Z</ClusterCreateTime>
      <BacktrackWindow>0</BacktrackWindow>
      <EnabledCloudwatchLogsExports></EnabledCloudwatchLogsExports>
      <EngineMode>provisioned</EngineMode>
      <AutoMinorVersionUpgrade>false</AutoMinorVersionUpgrade>
      <DeletionProtection>false</DeletionProtection>
      <HttpEndpointEnabled>false</HttpEndpointEnabled>
      <ActivityStreamStatus>stopped</ActivityStreamStatus>
      <CopyTagsToSnapshot>false</CopyTagsToSnapshot>
      <CrossAccountClone>false</CrossAccountClone>
      <DomainMemberships></DomainMemberships>
      <TagList>
        <Tag>
          <Key>app</Key>
          <Value>docs-demo</Value>
        </Tag>
      </TagList>
      <GlobalWriteForwardingRequested>false</GlobalWriteForwardingRequested>
… (20 more lines)
```

### 2. CreateDBInstance

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=docs-demo-1
&DBInstanceClass=db.r5.large
&Engine=neptune
&DBClusterIdentifier=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 5187
date: Wed, 16 Dec 2026 09:58:10 GMT

<CreateDBInstanceResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <CreateDBInstanceResult>
    <DBInstance xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <DBInstanceIdentifier>docs-demo-1</DBInstanceIdentifier>
      <DBInstanceClass>db.r5.large</DBInstanceClass>
      <Engine>neptune</Engine>
      <DBInstanceStatus>creating</DBInstanceStatus>
      <MasterUsername>admin</MasterUsername>
      <Endpoint>
        <Address>127.0.0.1</Address>
        <Port>9297</Port>
        <HostedZoneId>ZP0BK7ZP7H1ISR</HostedZoneId>
      </Endpoint>
      <AllocatedStorage>1</AllocatedStorage>
      <InstanceCreateTime>2026-12-16T09:58:10.533206Z</InstanceCreateTime>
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
          <DBParameterGroupName>default.neptune1.4</DBParameterGroupName>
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
            <SubnetStatus>Active</SubnetStatus>
… (85 more lines)
```

### 3. DescribeDBClusters

Gremlin and openCypher clients connect to `Endpoint` on port 8182.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusters
&Version=2014-10-31
&DBClusterIdentifier=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 3710
date: Wed, 16 Dec 2026 09:58:10 GMT

<DescribeDBClustersResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClustersResult>
    <DBClusters>
      <DBCluster xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <AllocatedStorage>1</AllocatedStorage>
        <AvailabilityZones>
          <AvailabilityZone>us-east-1a</AvailabilityZone>
          <AvailabilityZone>us-east-1b</AvailabilityZone>
          <AvailabilityZone>us-east-1c</AvailabilityZone>
        </AvailabilityZones>
        <BackupRetentionPeriod>1</BackupRetentionPeriod>
        <DBClusterIdentifier>docs-demo</DBClusterIdentifier>
        <DBClusterParameterGroup>default.neptune1.4</DBClusterParameterGroup>
        <DBSubnetGroup>default</DBSubnetGroup>
        <Status>creating</Status>
        <Endpoint>127.0.0.1</Endpoint>
        <ReaderEndpoint>127.0.0.1</ReaderEndpoint>
        <CustomEndpoints></CustomEndpoints>
        <MultiAZ>false</MultiAZ>
        <Engine>neptune</Engine>
        <EngineVersion>1.4.8.0</EngineVersion>
        <Port>9297</Port>
        <MasterUsername>admin</MasterUsername>
        <DBClusterOptionGroupMemberships></DBClusterOptionGroupMemberships>
        <PreferredBackupWindow>07:00-07:30</PreferredBackupWindow>
        <PreferredMaintenanceWindow>mon:08:00-mon:08:30</PreferredMaintenanceWindow>
        <UpgradeRolloutOrder>second</UpgradeRolloutOrder>
        <ReadReplicaIdentifiers></ReadReplicaIdentifiers>
        <DBClusterMembers>
          <DBClusterMember>
            <DBInstanceIdentifier>docs-demo-1</DBInstanceIdentifier>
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
        <HostedZoneId>ZP0BK7ZP7H1ISR</HostedZoneId>
        <StorageEncrypted>true</StorageEncrypted>
        <StorageEncryptionType>sse-kms</StorageEncryptionType>
        <KmsKeyId>arn:aws:kms:us-east-1:000000000000:key/99603b35-48f3-45f7-9c6d-3ef98f70b9ff</KmsKeyId>
        <DbClusterResourceId>cluster-MPK4Q32AEAJXZIEQVNTN1B6IGC</DbClusterResourceId>
        <DBClusterArn>arn:aws:rds:us-east-1:000000000000:cluster:docs-demo</DBClusterArn>
        <AssociatedRoles></AssociatedRoles>
        <IAMDatabaseAuthenticationEnabled>false</IAMDatabaseAuthenticationEnabled>
        <ClusterCreateTime>2026-12-16T09:58:10.520277Z</ClusterCreateTime>
        <BacktrackWindow>0</BacktrackWindow>
        <EnabledCloudwatchLogsExports></EnabledCloudwatchLogsExports>
        <EngineMode>provisioned</EngineMode>
        <AutoMinorVersionUpgrade>false</AutoMinorVersionUpgrade>
        <DeletionProtection>false</DeletionProtection>
        <HttpEndpointEnabled>false</HttpEndpointEnabled>
        <ActivityStreamStatus>stopped</ActivityStreamStatus>
        <CopyTagsToSnapshot>false</CopyTagsToSnapshot>
        <CrossAccountClone>false</CrossAccountClone>
… (30 more lines)
```

### 4. CreateDBClusterEndpoint

A reader endpoint over chosen instances, for example for analytics.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBClusterEndpoint
&Version=2014-10-31
&DBClusterIdentifier=docs-demo
&DBClusterEndpointIdentifier=docs-demo-analytics
&EndpointType=READER
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 842
date: Wed, 16 Dec 2026 09:58:10 GMT

<CreateDBClusterEndpointResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <CreateDBClusterEndpointResult>
    <DBClusterEndpointIdentifier>docs-demo-analytics</DBClusterEndpointIdentifier>
    <DBClusterIdentifier>docs-demo</DBClusterIdentifier>
    <DBClusterEndpointResourceIdentifier>cluster-endpoint-Z95V8JNU4EC9WIO9YYK820MLNA</DBClusterEndpointResourceIdentifier>
    <Endpoint>127.0.0.1</Endpoint>
    <Status>creating</Status>
    <EndpointType>CUSTOM</EndpointType>
    <CustomEndpointType>READER</CustomEndpointType>
    <StaticMembers></StaticMembers>
    <ExcludedMembers></ExcludedMembers>
    <DBClusterEndpointArn>arn:aws:rds:us-east-1:000000000000:cluster-endpoint:docs-demo-analytics</DBClusterEndpointArn>
  </CreateDBClusterEndpointResult>
  <ResponseMetadata>
    <RequestId>13ccab37-a94d-4c6c-a17c-d409529f0e79</RequestId>
  </ResponseMetadata>
</CreateDBClusterEndpointResponse>
```

### 5. DescribeDBClusterEndpoints

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095810Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterEndpoints
&Version=2014-10-31
&DBClusterIdentifier=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1369
date: Wed, 16 Dec 2026 09:58:10 GMT

<DescribeDBClusterEndpointsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClusterEndpointsResult>
    <DBClusterEndpoints>
      <DBClusterEndpointList xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <DBClusterEndpointIdentifier>docs-demo-analytics</DBClusterEndpointIdentifier>
        <DBClusterIdentifier>docs-demo</DBClusterIdentifier>
        <DBClusterEndpointResourceIdentifier>cluster-endpoint-Z95V8JNU4EC9WIO9YYK820MLNA</DBClusterEndpointResourceIdentifier>
        <Endpoint>127.0.0.1</Endpoint>
        <Status>creating</Status>
        <EndpointType>CUSTOM</EndpointType>
        <CustomEndpointType>READER</CustomEndpointType>
        <StaticMembers></StaticMembers>
        <ExcludedMembers></ExcludedMembers>
        <DBClusterEndpointArn>arn:aws:rds:us-east-1:000000000000:cluster-endpoint:docs-demo-analytics</DBClusterEndpointArn>
      </DBClusterEndpointList>
      <DBClusterEndpointList>
        <DBClusterIdentifier>docs-demo</DBClusterIdentifier>
        <Endpoint>127.0.0.1</Endpoint>
        <Status>creating</Status>
        <EndpointType>WRITER</EndpointType>
      </DBClusterEndpointList>
      <DBClusterEndpointList>
        <DBClusterIdentifier>docs-demo</DBClusterIdentifier>
        <Endpoint>127.0.0.1</Endpoint>
        <Status>creating</Status>
        <EndpointType>READER</EndpointType>
      </DBClusterEndpointList>
    </DBClusterEndpoints>
  </DescribeDBClusterEndpointsResult>
  <ResponseMetadata>
    <RequestId>d1d5913c-e62a-4469-afc9-f744bed32a6d</RequestId>
  </ResponseMetadata>
</DescribeDBClusterEndpointsResponse>
```

### 6. DeleteDBClusterEndpoint

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBClusterEndpoint
&Version=2014-10-31
&DBClusterEndpointIdentifier=docs-demo-analytics
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 842
date: Wed, 16 Dec 2026 09:58:11 GMT

<DeleteDBClusterEndpointResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DeleteDBClusterEndpointResult>
    <DBClusterEndpointIdentifier>docs-demo-analytics</DBClusterEndpointIdentifier>
    <DBClusterIdentifier>docs-demo</DBClusterIdentifier>
    <DBClusterEndpointResourceIdentifier>cluster-endpoint-Z95V8JNU4EC9WIO9YYK820MLNA</DBClusterEndpointResourceIdentifier>
    <Endpoint>127.0.0.1</Endpoint>
    <Status>deleting</Status>
    <EndpointType>CUSTOM</EndpointType>
    <CustomEndpointType>READER</CustomEndpointType>
    <StaticMembers></StaticMembers>
    <ExcludedMembers></ExcludedMembers>
    <DBClusterEndpointArn>arn:aws:rds:us-east-1:000000000000:cluster-endpoint:docs-demo-analytics</DBClusterEndpointArn>
  </DeleteDBClusterEndpointResult>
  <ResponseMetadata>
    <RequestId>19372d70-d224-4d6c-8130-7fb53180771d</RequestId>
  </ResponseMetadata>
</DeleteDBClusterEndpointResponse>
```

### 7. DeleteDBInstance

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=docs-demo-1
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 5235
date: Wed, 16 Dec 2026 09:58:11 GMT

<DeleteDBInstanceResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DeleteDBInstanceResult>
    <DBInstance xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <DBInstanceIdentifier>docs-demo-1</DBInstanceIdentifier>
      <DBInstanceClass>db.r5.large</DBInstanceClass>
      <Engine>neptune</Engine>
      <DBInstanceStatus>deleting</DBInstanceStatus>
      <MasterUsername>admin</MasterUsername>
      <Endpoint>
        <Address>127.0.0.1</Address>
        <Port>9297</Port>
        <HostedZoneId>ZP0BK7ZP7H1ISR</HostedZoneId>
      </Endpoint>
      <AllocatedStorage>1</AllocatedStorage>
      <InstanceCreateTime>2026-12-16T09:58:10.533206Z</InstanceCreateTime>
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
          <DBParameterGroupName>default.neptune1.4</DBParameterGroupName>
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
            <SubnetStatus>Active</SubnetStatus>
… (86 more lines)
```

### 8. DeleteDBCluster

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBCluster
&Version=2014-10-31
&DBClusterIdentifier=docs-demo
&SkipFinalSnapshot=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 3792
date: Wed, 16 Dec 2026 09:58:11 GMT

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
      <DBClusterIdentifier>docs-demo</DBClusterIdentifier>
      <DBClusterParameterGroup>default.neptune1.4</DBClusterParameterGroup>
      <DBSubnetGroup>default</DBSubnetGroup>
      <Status>available</Status>
      <EarliestRestorableTime>2026-12-16T09:58:10.520277Z</EarliestRestorableTime>
      <Endpoint>127.0.0.1</Endpoint>
      <ReaderEndpoint>127.0.0.1</ReaderEndpoint>
      <CustomEndpoints>
        <member>127.0.0.1</member>
      </CustomEndpoints>
      <MultiAZ>false</MultiAZ>
      <Engine>neptune</Engine>
      <EngineVersion>1.4.8.0</EngineVersion>
      <LatestRestorableTime>2026-12-16T09:58:11.617524Z</LatestRestorableTime>
      <Port>9297</Port>
      <MasterUsername>admin</MasterUsername>
      <DBClusterOptionGroupMemberships></DBClusterOptionGroupMemberships>
      <PreferredBackupWindow>07:00-07:30</PreferredBackupWindow>
      <PreferredMaintenanceWindow>mon:08:00-mon:08:30</PreferredMaintenanceWindow>
      <UpgradeRolloutOrder>second</UpgradeRolloutOrder>
      <ReadReplicaIdentifiers></ReadReplicaIdentifiers>
      <DBClusterMembers>
        <DBClusterMember>
          <DBInstanceIdentifier>docs-demo-1</DBInstanceIdentifier>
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
      <HostedZoneId>ZP0BK7ZP7H1ISR</HostedZoneId>
      <StorageEncrypted>true</StorageEncrypted>
      <StorageEncryptionType>sse-kms</StorageEncryptionType>
      <KmsKeyId>arn:aws:kms:us-east-1:000000000000:key/99603b35-48f3-45f7-9c6d-3ef98f70b9ff</KmsKeyId>
      <DbClusterResourceId>cluster-MPK4Q32AEAJXZIEQVNTN1B6IGC</DbClusterResourceId>
      <DBClusterArn>arn:aws:rds:us-east-1:000000000000:cluster:docs-demo</DBClusterArn>
      <AssociatedRoles></AssociatedRoles>
      <IAMDatabaseAuthenticationEnabled>false</IAMDatabaseAuthenticationEnabled>
      <ClusterCreateTime>2026-12-16T09:58:10.520277Z</ClusterCreateTime>
      <BacktrackWindow>0</BacktrackWindow>
      <EnabledCloudwatchLogsExports></EnabledCloudwatchLogsExports>
      <EngineMode>provisioned</EngineMode>
      <AutoMinorVersionUpgrade>false</AutoMinorVersionUpgrade>
      <DeletionProtection>false</DeletionProtection>
      <HttpEndpointEnabled>false</HttpEndpointEnabled>
… (31 more lines)
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 71 operations, 16 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AddRoleToDBCluster

Associates an Identity and Access Management (IAM) role with an Neptune DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddRoleToDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
&RoleArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 382fd00b-1b1f-4706-ac45-a139040b93f0
content-length: 431
date: Wed, 16 Dec 2026 09:58:11 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>1 validation error detected: Value &apos;arn:aws:rds:us-east-1:000000000000:example/example&apos; at &apos;roleArn&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:iam::[0-9]*:role/.*</Message>
  </Error>
  <RequestId>382fd00b-1b1f-4706-ac45-a139040b93f0</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AddSourceIdentifierToSubscription

Adds a source identifier to an existing event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddSourceIdentifierToSubscription
&Version=2014-10-31
&SubscriptionName=example
&SourceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 118b5cd6-a15f-4a8a-ab14-efbdc1737cb2
content-length: 262
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SubscriptionNotFound</Code>
    <Message>Event Subscription example not found.</Message>
  </Error>
  <RequestId>118b5cd6-a15f-4a8a-ab14-efbdc1737cb2</RequestId>
</ErrorResponse>
```

`404` `SubscriptionNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AddTagsToResource

Adds metadata tags to an Amazon Neptune resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTagsToResource
&Version=2014-10-31
&ResourceName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5134f4db-2331-4881-8095-4e226764f45d
content-length: 252
date: Wed, 16 Dec 2026 09:58:11 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Please specify a value for parameter &apos;tags&apos;.</Message>
  </Error>
  <RequestId>5134f4db-2331-4881-8095-4e226764f45d</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ApplyPendingMaintenanceAction

Applies a pending maintenance action to a resource (for example, to a DB instance).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ApplyPendingMaintenanceAction
&Version=2014-10-31
&ResourceIdentifier=example
&ApplyAction=example
&OptInType=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e1084ee5-1580-4aa6-ab78-952af4d1e347
content-length: 251
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Unknown resource: example</Message>
  </Error>
  <RequestId>e1084ee5-1580-4aa6-ab78-952af4d1e347</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CopyDBClusterParameterGroup

Copies the specified DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 198
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyDBClusterParameterGroup
&Version=2014-10-31
&SourceDBClusterParameterGroupIdentifier=example
&TargetDBClusterParameterGroupIdentifier=example
&TargetDBClusterParameterGroupDescription=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ff993bc6-ea58-4423-b810-2def5a13d315
content-length: 259
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>Parameter group does not exist</Message>
  </Error>
  <RequestId>ff993bc6-ea58-4423-b810-2def5a13d315</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDBClusterSnapshot

Copies a snapshot of a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyDBClusterSnapshot
&Version=2014-10-31
&SourceDBClusterSnapshotIdentifier=example
&TargetDBClusterSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6099bf91-f229-432f-b26c-e4ead550eb15
content-length: 298
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterSnapshotNotFoundFault</Code>
    <Message>Requested snapshot example not found in source region us-east-1</Message>
  </Error>
  <RequestId>6099bf91-f229-432f-b26c-e4ead550eb15</RequestId>
</ErrorResponse>
```

`404` `DBClusterSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDBParameterGroup

Copies the specified DB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyDBParameterGroup
&Version=2014-10-31
&SourceDBParameterGroupIdentifier=example
&TargetDBParameterGroupIdentifier=example
&TargetDBParameterGroupDescription=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e6e712e4-fb57-45db-be42-e9c491507c82
content-length: 259
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>Parameter group does not exist</Message>
  </Error>
  <RequestId>e6e712e4-fb57-45db-be42-e9c491507c82</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateDBCluster

Creates a new Amazon Neptune DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8bd89338-52c0-4324-b81b-f47cc833633c
content-length: 243
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>8bd89338-52c0-4324-b81b-f47cc833633c</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-createdbcluster) for a successful call.

### CreateDBClusterEndpoint

Creates a new custom endpoint and associates it with an Amazon Neptune DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBClusterEndpoint
&Version=2014-10-31
&DBClusterIdentifier=example
&DBClusterEndpointIdentifier=example
&EndpointType=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fe0831d4-238e-4449-8e30-8767417cd10e
content-length: 296
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid endpoint type. The valid endpoint types are: WRITER,READER,ANY</Message>
  </Error>
  <RequestId>fe0831d4-238e-4449-8e30-8767417cd10e</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-createdbclusterendpoint) for a successful call.

### CreateDBClusterParameterGroup

Creates a new DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBClusterParameterGroup
&Version=2014-10-31
&DBClusterParameterGroupName=example
&DBParameterGroupFamily=example
&Description=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7e9b1c2c-a1cc-415f-ba76-5a2729294600
content-length: 292
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ParameterGroupFamily example is not a valid parameter group family</Message>
  </Error>
  <RequestId>7e9b1c2c-a1cc-415f-ba76-5a2729294600</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBClusterSnapshot

Creates a snapshot of a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBClusterSnapshot
&Version=2014-10-31
&DBClusterSnapshotIdentifier=example
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b60e6d39-733b-472e-aadd-5e768910edde
content-length: 255
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster not found: example</Message>
  </Error>
  <RequestId>b60e6d39-733b-472e-aadd-5e768910edde</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateDBInstance

Creates a new DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
&DBInstanceClass=example
&Engine=example
&DBClusterIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 163ccb3e-834a-4411-9080-ab40dce66ad7
content-length: 243
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>163ccb3e-834a-4411-9080-ab40dce66ad7</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createdbinstance) for a successful call.

### CreateDBParameterGroup

Creates a new DB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 128
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBParameterGroup
&Version=2014-10-31
&DBParameterGroupName=example
&DBParameterGroupFamily=example
&Description=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c4a05b3a-69d3-46c7-b338-67dfc96c4372
content-length: 292
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ParameterGroupFamily example is not a valid parameter group family</Message>
  </Error>
  <RequestId>c4a05b3a-69d3-46c7-b338-67dfc96c4372</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBSubnetGroup

Creates a new DB subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBSubnetGroup
&Version=2014-10-31
&DBSubnetGroupName=example
&DBSubnetGroupDescription=example
&SubnetIds.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7b5a5398-78a9-4813-9234-e718c270ec8a
content-length: 323
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidSubnet</Code>
    <Message>&apos;example&apos; is not an EC2 subnet id (expected subnet- followed by 8 or 17 hexadecimal characters)</Message>
  </Error>
  <RequestId>7b5a5398-78a9-4813-9234-e718c270ec8a</RequestId>
</ErrorResponse>
```

`400` `InvalidSubnet`.

### CreateEventSubscription

Creates an event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 149
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateEventSubscription
&Version=2014-10-31
&SubscriptionName=example
&SnsTopicArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 762a9908-7081-433d-8e1f-30375e0d798f
content-length: 408
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SNSInvalidTopic</Code>
    <Message>invalid value arn:aws:rds:us-east-1:000000000000:example/example for SnsTopicArn: expected an Amazon SNS topic ARN of the form arn:aws:sns:&lt;region&gt;:&lt;account&gt;:&lt;topic name&gt;</Message>
  </Error>
  <RequestId>762a9908-7081-433d-8e1f-30375e0d798f</RequestId>
</ErrorResponse>
```

`400` `SNSInvalidTopic`.

### CreateGlobalCluster

Creates a Neptune global database spread across multiple Amazon Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 900
date: Wed, 16 Dec 2026 09:58:11 GMT

<CreateGlobalClusterResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <CreateGlobalClusterResult>
    <GlobalCluster xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <GlobalClusterIdentifier>example</GlobalClusterIdentifier>
      <GlobalClusterResourceId>cluster-4104fdf40a76afbc</GlobalClusterResourceId>
      <GlobalClusterArn>arn:aws:rds::000000000000:global-cluster:example</GlobalClusterArn>
      <Status>available</Status>
      <EngineLifecycleSupport>open-source-rds-extended-support</EngineLifecycleSupport>
      <StorageEncrypted>false</StorageEncrypted>
      <StorageEncryptionType>sse-rds</StorageEncryptionType>
      <DeletionProtection>false</DeletionProtection>
      <GlobalClusterMembers></GlobalClusterMembers>
      <Endpoint>127.0.0.1</Endpoint>
      <TagList></TagList>
    </GlobalCluster>
  </CreateGlobalClusterResult>
  <ResponseMetadata>
    <RequestId>d5d11efb-fe3c-40c1-812b-312b0896da54</RequestId>
  </ResponseMetadata>
</CreateGlobalClusterResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteDBCluster

The DeleteDBCluster action deletes a previously provisioned DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6f70da8b-64b4-47ff-8470-815c833c56e4
content-length: 295
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>The source cluster could not be found or cannot be accessed: example</Message>
  </Error>
  <RequestId>6f70da8b-64b4-47ff-8470-815c833c56e4</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#8-deletedbcluster) for a successful call.

### DeleteDBClusterEndpoint

Deletes a custom endpoint and removes it from an Amazon Neptune DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBClusterEndpoint
&Version=2014-10-31
&DBClusterEndpointIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 699a47a4-5277-4f6a-b87d-dfaa0d009fa5
content-length: 270
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterEndpointNotFoundFault</Code>
    <Message>DBClusterEndpoint example not found</Message>
  </Error>
  <RequestId>699a47a4-5277-4f6a-b87d-dfaa0d009fa5</RequestId>
</ErrorResponse>
```

`400` `DBClusterEndpointNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-deletedbclusterendpoint) for a successful call.

### DeleteDBClusterParameterGroup

Deletes a specified DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBClusterParameterGroup
&Version=2014-10-31
&DBClusterParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6ad2fa0a-f76e-40dc-ae8b-9db79b1bcb85
content-length: 271
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBClusterParameterGroup not found: example</Message>
  </Error>
  <RequestId>6ad2fa0a-f76e-40dc-ae8b-9db79b1bcb85</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBClusterSnapshot

Deletes a DB cluster snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBClusterSnapshot
&Version=2014-10-31
&DBClusterSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 72527c15-11fd-45cc-9818-045f240b4bde
content-length: 271
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterSnapshotNotFoundFault</Code>
    <Message>DBClusterSnapshot not found: example</Message>
  </Error>
  <RequestId>72527c15-11fd-45cc-9818-045f240b4bde</RequestId>
</ErrorResponse>
```

`404` `DBClusterSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBInstance

The DeleteDBInstance action deletes a previously provisioned DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a6ea6b5e-47f7-477e-94c7-08d3065e6069
content-length: 252
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance example not found.</Message>
  </Error>
  <RequestId>a6ea6b5e-47f7-477e-94c7-08d3065e6069</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-deletedbinstance) for a successful call.

### DeleteDBParameterGroup

Deletes a specified DBParameterGroup.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBParameterGroup
&Version=2014-10-31
&DBParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f27881f6-b0f5-430f-aa7d-e5fc20325c99
content-length: 264
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBParameterGroup not found: example</Message>
  </Error>
  <RequestId>f27881f6-b0f5-430f-aa7d-e5fc20325c99</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBSubnetGroup

Deletes a DB subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBSubnetGroup
&Version=2014-10-31
&DBSubnetGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b0722306-73f1-493d-9dc9-dda73862df96
content-length: 282
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSubnetGroupNotFoundFault</Code>
    <Message>DB subnet group &apos;example&apos; does not exist.</Message>
  </Error>
  <RequestId>b0722306-73f1-493d-9dc9-dda73862df96</RequestId>
</ErrorResponse>
```

`404` `DBSubnetGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteEventSubscription

Deletes an event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteEventSubscription
&Version=2014-10-31
&SubscriptionName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 18ad17de-b501-448d-9aeb-9a56cda86549
content-length: 262
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SubscriptionNotFound</Code>
    <Message>Event Subscription example not found.</Message>
  </Error>
  <RequestId>18ad17de-b501-448d-9aeb-9a56cda86549</RequestId>
</ErrorResponse>
```

`404` `SubscriptionNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteGlobalCluster

Deletes a global database.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 900
date: Wed, 16 Dec 2026 09:58:11 GMT

<DeleteGlobalClusterResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DeleteGlobalClusterResult>
    <GlobalCluster xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <GlobalClusterIdentifier>example</GlobalClusterIdentifier>
      <GlobalClusterResourceId>cluster-4104fdf40a76afbc</GlobalClusterResourceId>
      <GlobalClusterArn>arn:aws:rds::000000000000:global-cluster:example</GlobalClusterArn>
      <Status>available</Status>
      <EngineLifecycleSupport>open-source-rds-extended-support</EngineLifecycleSupport>
      <StorageEncrypted>false</StorageEncrypted>
      <StorageEncryptionType>sse-rds</StorageEncryptionType>
      <DeletionProtection>false</DeletionProtection>
      <GlobalClusterMembers></GlobalClusterMembers>
      <Endpoint>127.0.0.1</Endpoint>
      <TagList></TagList>
    </GlobalCluster>
  </DeleteGlobalClusterResult>
  <ResponseMetadata>
    <RequestId>69127777-e158-42b3-a274-bbe1aebc4d83</RequestId>
  </ResponseMetadata>
</DeleteGlobalClusterResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBClusterEndpoints

Returns information about endpoints for an Amazon Neptune DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterEndpoints
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1369
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeDBClusterEndpointsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClusterEndpointsResult>
    <DBClusterEndpoints>
      <DBClusterEndpointList xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <DBClusterEndpointIdentifier>docs-demo-analytics</DBClusterEndpointIdentifier>
        <DBClusterIdentifier>docs-demo</DBClusterIdentifier>
        <DBClusterEndpointResourceIdentifier>cluster-endpoint-Z95V8JNU4EC9WIO9YYK820MLNA</DBClusterEndpointResourceIdentifier>
        <Endpoint>127.0.0.1</Endpoint>
        <Status>deleting</Status>
        <EndpointType>CUSTOM</EndpointType>
        <CustomEndpointType>READER</CustomEndpointType>
        <StaticMembers></StaticMembers>
        <ExcludedMembers></ExcludedMembers>
        <DBClusterEndpointArn>arn:aws:rds:us-east-1:000000000000:cluster-endpoint:docs-demo-analytics</DBClusterEndpointArn>
      </DBClusterEndpointList>
      <DBClusterEndpointList>
        <DBClusterIdentifier>docs-demo</DBClusterIdentifier>
        <Endpoint>127.0.0.1</Endpoint>
        <Status>deleting</Status>
        <EndpointType>WRITER</EndpointType>
… (13 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBClusterParameterGroups

Returns a list of DBClusterParameterGroup descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterParameterGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 11385
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeDBClusterParameterGroupsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClusterParameterGroupsResult>
    <DBClusterParameterGroups>
      <DBClusterParameterGroup xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <DBClusterParameterGroupName>default.aurora-mysql5.7</DBClusterParameterGroupName>
        <DBParameterGroupFamily>aurora-mysql5.7</DBParameterGroupFamily>
        <Description>Default cluster parameter group for aurora-mysql5.7</Description>
        <DBClusterParameterGroupArn>arn:aws:rds:us-east-1:000000000000:cluster-pg:default.aurora-mysql5.7</DBClusterParameterGroupArn>
      </DBClusterParameterGroup>
      <DBClusterParameterGroup>
        <DBClusterParameterGroupName>default.aurora-mysql8.0</DBClusterParameterGroupName>
        <DBParameterGroupFamily>aurora-mysql8.0</DBParameterGroupFamily>
        <Description>Default cluster parameter group for aurora-mysql8.0</Description>
        <DBClusterParameterGroupArn>arn:aws:rds:us-east-1:000000000000:cluster-pg:default.aurora-mysql8.0</DBClusterParameterGroupArn>
      </DBClusterParameterGroup>
      <DBClusterParameterGroup>
        <DBClusterParameterGroupName>default.aurora-postgresql11</DBClusterParameterGroupName>
        <DBParameterGroupFamily>aurora-postgresql11</DBParameterGroupFamily>
        <Description>Default cluster parameter group for aurora-postgresql11</Description>
        <DBClusterParameterGroupArn>arn:aws:rds:us-east-1:000000000000:cluster-pg:default.aurora-postgresql11</DBClusterParameterGroupArn>
… (157 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBClusterParameters

Returns the detailed parameter list for a particular DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterParameters
&Version=2014-10-31
&DBClusterParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 367ffcc4-dca4-4434-80ee-2446b64898c1
content-length: 271
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBClusterParameterGroup not found: example</Message>
  </Error>
  <RequestId>367ffcc4-dca4-4434-80ee-2446b64898c1</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBClusterSnapshotAttributes

Returns a list of DB cluster snapshot attribute names and values for a manual DB cluster snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterSnapshotAttributes
&Version=2014-10-31
&DBClusterSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1625880d-2d8d-4198-b056-8eaca5c1896e
content-length: 271
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterSnapshotNotFoundFault</Code>
    <Message>DBClusterSnapshot not found: example</Message>
  </Error>
  <RequestId>1625880d-2d8d-4198-b056-8eaca5c1896e</RequestId>
</ErrorResponse>
```

`404` `DBClusterSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBClusterSnapshots

Returns information about DB cluster snapshots.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterSnapshots
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 328
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeDBClusterSnapshotsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClusterSnapshotsResult>
    <DBClusterSnapshots></DBClusterSnapshots>
  </DescribeDBClusterSnapshotsResult>
  <ResponseMetadata>
    <RequestId>5621beab-2cd6-478a-917a-ef556f41566b</RequestId>
  </ResponseMetadata>
</DescribeDBClusterSnapshotsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBClusters

Returns information about provisioned DB clusters, and supports pagination.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusters
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 3883
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeDBClustersResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClustersResult>
    <DBClusters>
      <DBCluster xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <AllocatedStorage>1</AllocatedStorage>
        <AvailabilityZones>
          <AvailabilityZone>us-east-1a</AvailabilityZone>
          <AvailabilityZone>us-east-1b</AvailabilityZone>
          <AvailabilityZone>us-east-1c</AvailabilityZone>
        </AvailabilityZones>
        <BackupRetentionPeriod>1</BackupRetentionPeriod>
        <DBClusterIdentifier>docs-demo</DBClusterIdentifier>
        <DBClusterParameterGroup>default.neptune1.4</DBClusterParameterGroup>
        <DBSubnetGroup>default</DBSubnetGroup>
        <Status>deleting</Status>
        <EarliestRestorableTime>2026-12-16T09:58:10.520277Z</EarliestRestorableTime>
        <Endpoint>127.0.0.1</Endpoint>
        <ReaderEndpoint>127.0.0.1</ReaderEndpoint>
        <CustomEndpoints>
          <member>127.0.0.1</member>
… (74 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBEngineVersions

Returns a list of the available DB engines.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBEngineVersions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 629792
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeDBEngineVersionsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBEngineVersionsResult>
    <Marker>bmVwdHVuZS8xLjQuMS4w</Marker>
    <DBEngineVersions>
      <DBEngineVersion xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <Engine>aurora-mysql</Engine>
        <MajorEngineVersion>5.7</MajorEngineVersion>
        <EngineVersion>5.7.mysql_aurora.2.11.1</EngineVersion>
        <DBParameterGroupFamily>aurora-mysql5.7</DBParameterGroupFamily>
        <DBEngineDescription>Aurora MySQL</DBEngineDescription>
        <DBEngineVersionDescription>Aurora (MySQL 5.7) 2.11.1</DBEngineVersionDescription>
        <ValidUpgradeTarget>
          <UpgradeTarget>
            <Engine>aurora-mysql</Engine>
            <EngineVersion>5.7.mysql_aurora.2.11.2</EngineVersion>
            <Description>Aurora (MySQL 5.7) 2.11.2</Description>
            <AutoUpgrade>false</AutoUpgrade>
            <IsMajorVersionUpgrade>false</IsMajorVersionUpgrade>
            <SupportedEngineModes>
              <member>provisioned</member>
… (15402 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBInstances

Returns information about provisioned instances, and supports pagination.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBInstances
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 5274
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeDBInstancesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBInstancesResult>
    <DBInstances>
      <DBInstance xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <DBInstanceIdentifier>docs-demo-1</DBInstanceIdentifier>
        <DBInstanceClass>db.r5.large</DBInstanceClass>
        <Engine>neptune</Engine>
        <DBInstanceStatus>deleting</DBInstanceStatus>
        <MasterUsername>admin</MasterUsername>
        <Endpoint>
          <Address>127.0.0.1</Address>
          <Port>9297</Port>
          <HostedZoneId>ZP0BK7ZP7H1ISR</HostedZoneId>
        </Endpoint>
        <AllocatedStorage>1</AllocatedStorage>
        <InstanceCreateTime>2026-12-16T09:58:10.533206Z</InstanceCreateTime>
        <PreferredBackupWindow>07:00-07:30</PreferredBackupWindow>
        <BackupRetentionPeriod>1</BackupRetentionPeriod>
        <DBSecurityGroups></DBSecurityGroups>
        <VpcSecurityGroups>
… (128 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBParameterGroups

Returns a list of DBParameterGroup descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBParameterGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 23795
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeDBParameterGroupsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBParameterGroupsResult>
    <DBParameterGroups>
      <DBParameterGroup xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <DBParameterGroupName>default.aurora-mysql5.7</DBParameterGroupName>
        <DBParameterGroupFamily>aurora-mysql5.7</DBParameterGroupFamily>
        <Description>Default parameter group for aurora-mysql5.7</Description>
        <DBParameterGroupArn>arn:aws:rds:us-east-1:000000000000:pg:default.aurora-mysql5.7</DBParameterGroupArn>
      </DBParameterGroup>
      <DBParameterGroup>
        <DBParameterGroupName>default.aurora-mysql8.0</DBParameterGroupName>
        <DBParameterGroupFamily>aurora-mysql8.0</DBParameterGroupFamily>
        <Description>Default parameter group for aurora-mysql8.0</Description>
        <DBParameterGroupArn>arn:aws:rds:us-east-1:000000000000:pg:default.aurora-mysql8.0</DBParameterGroupArn>
      </DBParameterGroup>
      <DBParameterGroup>
        <DBParameterGroupName>default.aurora-postgresql11</DBParameterGroupName>
        <DBParameterGroupFamily>aurora-postgresql11</DBParameterGroupFamily>
        <Description>Default parameter group for aurora-postgresql11</Description>
        <DBParameterGroupArn>arn:aws:rds:us-east-1:000000000000:pg:default.aurora-postgresql11</DBParameterGroupArn>
… (397 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBParameters

Returns the detailed parameter list for a particular DB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBParameters
&Version=2014-10-31
&DBParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b00aaeac-b1c3-4e80-9871-f0b5f2a8366c
content-length: 264
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBParameterGroup not found: example</Message>
  </Error>
  <RequestId>b00aaeac-b1c3-4e80-9871-f0b5f2a8366c</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBSubnetGroups

Returns a list of DBSubnetGroup descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSubnetGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2042
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeDBSubnetGroupsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBSubnetGroupsResult>
    <DBSubnetGroups>
      <DBSubnetGroup xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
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
… (49 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeEngineDefaultClusterParameters

Returns the default engine and system parameter information for the cluster database engine.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEngineDefaultClusterParameters
&Version=2014-10-31
&DBParameterGroupFamily=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bbe5daa6-22d0-4248-8da1-411d018c555d
content-length: 292
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ParameterGroupFamily example is not a valid parameter group family</Message>
  </Error>
  <RequestId>bbe5daa6-22d0-4248-8da1-411d018c555d</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeEngineDefaultParameters

Returns the default engine and system parameter information for the specified database engine.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEngineDefaultParameters
&Version=2014-10-31
&DBParameterGroupFamily=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b734e1ec-4042-4034-bd98-5db9a4b1b23e
content-length: 292
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ParameterGroupFamily example is not a valid parameter group family</Message>
  </Error>
  <RequestId>b734e1ec-4042-4034-bd98-5db9a4b1b23e</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeEventCategories

Displays a list of categories for all event source types, or, if specified, for a specified source type.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEventCategories
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 3874
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeEventCategoriesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeEventCategoriesResult>
    <EventCategoriesMapList>
      <EventCategoriesMap xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <SourceType>db-snapshot</SourceType>
        <EventCategories>
          <EventCategory>notification</EventCategory>
          <EventCategory>creation</EventCategory>
          <EventCategory>deletion</EventCategory>
          <EventCategory>restoration</EventCategory>
        </EventCategories>
      </EventCategoriesMap>
      <EventCategoriesMap>
        <SourceType>db-parameter-group</SourceType>
        <EventCategories>
          <EventCategory>configuration change</EventCategory>
        </EventCategories>
      </EventCategoriesMap>
      <EventCategoriesMap>
        <SourceType>db-instance</SourceType>
… (98 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeEventSubscriptions

Lists all the subscription descriptions for a customer account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEventSubscriptions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 336
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeEventSubscriptionsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeEventSubscriptionsResult>
    <EventSubscriptionsList></EventSubscriptionsList>
  </DescribeEventSubscriptionsResult>
  <ResponseMetadata>
    <RequestId>d983450e-7e44-4178-8616-0dd6f5937769</RequestId>
  </ResponseMetadata>
</DescribeEventSubscriptionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeEvents

Returns events related to DB instances, DB security groups, DB snapshots, and DB parameter groups for the past 14 days.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2860
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeEventsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeEventsResult>
    <Events>
      <Event xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <SourceIdentifier>docs-demo</SourceIdentifier>
        <SourceType>db-cluster</SourceType>
        <Message>DB cluster created</Message>
        <EventCategories>
          <EventCategory>creation</EventCategory>
        </EventCategories>
        <Date>2026-12-16T09:56:52.443Z</Date>
        <SourceArn>arn:aws:rds:us-east-1:000000000000:cluster:docs-demo</SourceArn>
      </Event>
      <Event>
        <SourceIdentifier>docs-demo-1</SourceIdentifier>
        <SourceType>db-instance</SourceType>
        <Message>DB instance created</Message>
        <EventCategories>
          <EventCategory>creation</EventCategory>
        </EventCategories>
… (69 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeGlobalClusters

Returns information about Neptune global database clusters.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeGlobalClusters
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 304
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeGlobalClustersResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeGlobalClustersResult>
    <GlobalClusters></GlobalClusters>
  </DescribeGlobalClustersResult>
  <ResponseMetadata>
    <RequestId>41409a63-fd56-466f-946d-2769443f3be3</RequestId>
  </ResponseMetadata>
</DescribeGlobalClustersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeOrderableDBInstanceOptions

Returns a list of orderable DB instance options for the specified engine.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeOrderableDBInstanceOptions
&Version=2014-10-31
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8c202590-ed95-453e-9187-83fa1299837f
content-length: 243
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>8c202590-ed95-453e-9187-83fa1299837f</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribePendingMaintenanceActions

Returns a list of resources (for example, DB instances) that have at least one pending maintenance action.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePendingMaintenanceActions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 370
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribePendingMaintenanceActionsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribePendingMaintenanceActionsResult>
    <PendingMaintenanceActions></PendingMaintenanceActions>
  </DescribePendingMaintenanceActionsResult>
  <ResponseMetadata>
    <RequestId>b9b5984f-917e-4f1b-840f-c502c87a39e3</RequestId>
  </ResponseMetadata>
</DescribePendingMaintenanceActionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeServerlessV2PlatformVersions

Describes the properties of specific platform versions for Neptune Serverless.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServerlessV2PlatformVersions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2844
date: Wed, 16 Dec 2026 09:58:11 GMT

<DescribeServerlessV2PlatformVersionsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeServerlessV2PlatformVersionsResult>
    <ServerlessV2PlatformVersions>
      <member xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <ServerlessV2PlatformVersion>2</ServerlessV2PlatformVersion>
        <ServerlessV2PlatformVersionDescription>Aurora Serverless v2 platform version 2</ServerlessV2PlatformVersionDescription>
        <Engine>aurora-mysql</Engine>
        <ServerlessV2FeaturesSupport>
          <MinCapacity>0.5</MinCapacity>
          <MaxCapacity>256.0</MaxCapacity>
        </ServerlessV2FeaturesSupport>
        <Status>enabled</Status>
        <IsDefault>false</IsDefault>
      </member>
      <member>
        <ServerlessV2PlatformVersion>3</ServerlessV2PlatformVersion>
        <ServerlessV2PlatformVersionDescription>Aurora Serverless v2 platform version 3</ServerlessV2PlatformVersionDescription>
        <Engine>aurora-mysql</Engine>
        <ServerlessV2FeaturesSupport>
          <MinCapacity>0.0</MinCapacity>
… (55 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeValidDBInstanceModifications

You can call DescribeValidDBInstanceModifications to learn what modifications you can make to your DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeValidDBInstanceModifications
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ef34a253-187e-4b62-8d6b-c351cc575a2d
content-length: 252
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>ef34a253-187e-4b62-8d6b-c351cc575a2d</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### FailoverDBCluster

Forces a failover for a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=FailoverDBCluster
&Version=2014-10-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8b53c9da-81c2-407d-a3a4-a53246f6fb9f
content-length: 267
date: Wed, 16 Dec 2026 09:58:11 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Please specify a value for parameter &apos;dBClusterIdentifier&apos;.</Message>
  </Error>
  <RequestId>8b53c9da-81c2-407d-a3a4-a53246f6fb9f</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### FailoverGlobalCluster

Initiates the failover process for a Neptune global database.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=FailoverGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
&TargetDbClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ea980deb-a52e-4b51-a366-26c5e5e1dccc
content-length: 275
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalClusterNotFoundFault</Code>
    <Message>Global cluster &apos;example&apos; not found</Message>
  </Error>
  <RequestId>ea980deb-a52e-4b51-a366-26c5e5e1dccc</RequestId>
</ErrorResponse>
```

`404` `GlobalClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListTagsForResource

Lists all tags on an Amazon Neptune resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTagsForResource
&Version=2014-10-31
&ResourceName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ec9d09c6-1a7e-4ff1-b103-77ac3d7434e4
content-length: 256
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid resource name: example</Message>
  </Error>
  <RequestId>ec9d09c6-1a7e-4ff1-b103-77ac3d7434e4</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyDBCluster

Modify a setting for a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 775f9fb8-e5ac-43b4-8f8e-19a5552685bb
content-length: 246
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster not found</Message>
  </Error>
  <RequestId>775f9fb8-e5ac-43b4-8f8e-19a5552685bb</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDBClusterEndpoint

Modifies the properties of an endpoint in an Amazon Neptune DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBClusterEndpoint
&Version=2014-10-31
&DBClusterEndpointIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4ddcdbb2-3c4c-4d94-b6b8-19035cb78e6b
content-length: 263
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>No modifications were requested</Message>
  </Error>
  <RequestId>4ddcdbb2-3c4c-4d94-b6b8-19035cb78e6b</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyDBClusterParameterGroup

Modifies the parameters of a DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBClusterParameterGroup
&Version=2014-10-31
&DBClusterParameterGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2bc9d105-8318-40ab-a40b-cb8d2e54c69b
content-length: 258
date: Wed, 16 Dec 2026 09:58:11 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Please specify a value for parameter &apos;parameters&apos;.</Message>
  </Error>
  <RequestId>2bc9d105-8318-40ab-a40b-cb8d2e54c69b</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyDBClusterSnapshotAttribute

Adds an attribute and values to, or removes an attribute and values from, a manual DB cluster snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBClusterSnapshotAttribute
&Version=2014-10-31
&DBClusterSnapshotIdentifier=example
&AttributeName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e33847ca-bed4-41e0-8f71-c8af2cb70114
content-length: 320
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationException</Code>
    <Message>invalid value &apos;example&apos; for AttributeName: the only valid value is &apos;restore&apos;</Message>
  </Error>
  <RequestId>e33847ca-bed4-41e0-8f71-c8af2cb70114</RequestId>
</ErrorResponse>
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ModifyDBInstance

Modifies settings for a DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4defdb68-39d8-4e8c-8dc8-c4e07930c231
content-length: 253
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DB instance not found: example</Message>
  </Error>
  <RequestId>4defdb68-39d8-4e8c-8dc8-c4e07930c231</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDBParameterGroup

Modifies the parameters of a DB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBParameterGroup
&Version=2014-10-31
&DBParameterGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5ed7c467-23cf-47fd-880f-7cf5aa94c779
content-length: 258
date: Wed, 16 Dec 2026 09:58:11 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Please specify a value for parameter &apos;parameters&apos;.</Message>
  </Error>
  <RequestId>5ed7c467-23cf-47fd-880f-7cf5aa94c779</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyDBSubnetGroup

Modifies an existing DB subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBSubnetGroup
&Version=2014-10-31
&DBSubnetGroupName=example
&SubnetIds.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 46a3fc7f-4136-418f-8b7c-b037684474be
content-length: 323
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidSubnet</Code>
    <Message>&apos;example&apos; is not an EC2 subnet id (expected subnet- followed by 8 or 17 hexadecimal characters)</Message>
  </Error>
  <RequestId>46a3fc7f-4136-418f-8b7c-b037684474be</RequestId>
</ErrorResponse>
```

`400` `InvalidSubnet`.

### ModifyEventSubscription

Modifies an existing event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyEventSubscription
&Version=2014-10-31
&SubscriptionName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4a0a9ca6-0900-450a-a140-a871e7463c74
content-length: 262
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SubscriptionNotFound</Code>
    <Message>Event Subscription example not found.</Message>
  </Error>
  <RequestId>4a0a9ca6-0900-450a-a140-a871e7463c74</RequestId>
</ErrorResponse>
```

`404` `SubscriptionNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyGlobalCluster

Modify a setting for an Amazon Neptune global cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2a9e42b7-3da3-4234-9167-8c152a198901
content-length: 275
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalClusterNotFoundFault</Code>
    <Message>Global cluster &apos;example&apos; not found</Message>
  </Error>
  <RequestId>2a9e42b7-3da3-4234-9167-8c152a198901</RequestId>
</ErrorResponse>
```

`404` `GlobalClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PromoteReadReplicaDBCluster

Not supported.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PromoteReadReplicaDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 312a2472-ea45-42e3-8257-c470fe88d795
content-length: 295
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>The source cluster could not be found or cannot be accessed: example</Message>
  </Error>
  <RequestId>312a2472-ea45-42e3-8257-c470fe88d795</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RebootDBInstance

You might need to reboot your DB instance, usually for maintenance reasons.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebootDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8bb8bc46-d33d-4649-8dfc-e3df7a09ffc1
content-length: 252
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>8bb8bc46-d33d-4649-8dfc-e3df7a09ffc1</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveFromGlobalCluster

Detaches a Neptune DB cluster from a Neptune global database.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveFromGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
&DbClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0998a447-700c-46a8-82f2-923019ce4858
content-length: 275
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalClusterNotFoundFault</Code>
    <Message>Global cluster &apos;example&apos; not found</Message>
  </Error>
  <RequestId>0998a447-700c-46a8-82f2-923019ce4858</RequestId>
</ErrorResponse>
```

`404` `GlobalClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveRoleFromDBCluster

Disassociates an Identity and Access Management (IAM) role from a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveRoleFromDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
&RoleArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5fb48e50-53df-419f-b598-9a6834a8d8c3
content-length: 431
date: Wed, 16 Dec 2026 09:58:11 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>1 validation error detected: Value &apos;arn:aws:rds:us-east-1:000000000000:example/example&apos; at &apos;roleArn&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:iam::[0-9]*:role/.*</Message>
  </Error>
  <RequestId>5fb48e50-53df-419f-b598-9a6834a8d8c3</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RemoveSourceIdentifierFromSubscription

Removes a source identifier from an existing event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveSourceIdentifierFromSubscription
&Version=2014-10-31
&SubscriptionName=example
&SourceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d753fcd1-ae2a-4731-b6f1-c2727dcad74b
content-length: 262
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SubscriptionNotFound</Code>
    <Message>Event Subscription example not found.</Message>
  </Error>
  <RequestId>d753fcd1-ae2a-4731-b6f1-c2727dcad74b</RequestId>
</ErrorResponse>
```

`404` `SubscriptionNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveTagsFromResource

Removes metadata tags from an Amazon Neptune resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTagsFromResource
&Version=2014-10-31
&ResourceName=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c025dcc6-1a49-4651-8617-333136bf2aee
content-length: 256
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid resource name: example</Message>
  </Error>
  <RequestId>c025dcc6-1a49-4651-8617-333136bf2aee</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ResetDBClusterParameterGroup

Modifies the parameters of a DB cluster parameter group to the default value.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetDBClusterParameterGroup
&Version=2014-10-31
&DBClusterParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e6a5342f-1cec-4fb8-8252-0cf0516fa630
content-length: 271
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBClusterParameterGroup not found: example</Message>
  </Error>
  <RequestId>e6a5342f-1cec-4fb8-8252-0cf0516fa630</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ResetDBParameterGroup

Modifies the parameters of a DB parameter group to the engine/system default value.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetDBParameterGroup
&Version=2014-10-31
&DBParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c7dee550-0a8e-4201-b047-9d19454ec776
content-length: 264
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBParameterGroup not found: example</Message>
  </Error>
  <RequestId>c7dee550-0a8e-4201-b047-9d19454ec776</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RestoreDBClusterFromSnapshot

Creates a new DB cluster from a DB snapshot or DB cluster snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreDBClusterFromSnapshot
&Version=2014-10-31
&DBClusterIdentifier=example
&SnapshotIdentifier=example
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 49281ef5-8a9a-4e80-8ad9-f58714d74dfd
content-length: 243
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>49281ef5-8a9a-4e80-8ad9-f58714d74dfd</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RestoreDBClusterToPointInTime

Restores a DB cluster to an arbitrary point in time.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 117
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreDBClusterToPointInTime
&Version=2014-10-31
&DBClusterIdentifier=example
&SourceDBClusterIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 494b04db-e8bf-4091-8e56-56324f7fb666
content-length: 324
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>RestoreToTime must be specified if the UseLatestRestorableTime parameter isn&apos;t provided</Message>
  </Error>
  <RequestId>494b04db-e8bf-4091-8e56-56324f7fb666</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### StartDBCluster

Starts an Amazon Neptune DB cluster that was stopped using the Amazon console, the Amazon CLI stop-db-cluster command, or the StopDBCluster API.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 04934064-3cd9-45e5-9362-256224d5bee5
content-length: 255
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster example not found.</Message>
  </Error>
  <RequestId>04934064-3cd9-45e5-9362-256224d5bee5</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StopDBCluster

Stops an Amazon Neptune DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 43547bca-96d9-42aa-9a7b-772eef74ecfb
content-length: 255
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster example not found.</Message>
  </Error>
  <RequestId>43547bca-96d9-42aa-9a7b-772eef74ecfb</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SwitchoverGlobalCluster

Switches over the specified secondary DB cluster to be the new primary DB cluster in the global database cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095811Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SwitchoverGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
&TargetDbClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 3b289863-f4a1-4400-b194-fc600ae34312
content-length: 275
date: Wed, 16 Dec 2026 09:58:11 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalClusterNotFoundFault</Code>
    <Message>Global cluster &apos;example&apos; not found</Message>
  </Error>
  <RequestId>3b289863-f4a1-4400-b194-fc600ae34312</RequestId>
</ErrorResponse>
```

`404` `GlobalClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
