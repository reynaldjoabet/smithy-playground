# Amazon Relational Database Service

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `RDS`
- **sigv4 signing name:** `rds`
- **Endpoint prefix:** `rds`
- **ARN namespace:** `rds`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `rds`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `DescribeDBInstances`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:rds" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-www-form-urlencoded; charset=utf-8' \
  --data-binary 'Action=DescribeDBInstances&Version=2014-10-31' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a PostgreSQL instance, wait for it, snapshot it, then delete both. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateDBInstance

The instance starts in `creating`; the password is not echoed back.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155715Z
Content-Length: 225
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=docs-demo-pg
&AllocatedStorage=20
&DBInstanceClass=db.t3.micro
&Engine=postgres
&MasterUsername=app
&MasterUserPassword=<redacted>
&PubliclyAccessible=false
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 5053
date: Thu, 03 Dec 2026 15:57:15 GMT

<CreateDBInstanceResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <CreateDBInstanceResult>
    <DBInstance xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <DBInstanceIdentifier>docs-demo-pg</DBInstanceIdentifier>
      <DBInstanceClass>db.t3.micro</DBInstanceClass>
      <Engine>postgres</Engine>
      <DBInstanceStatus>creating</DBInstanceStatus>
      <MasterUsername>app</MasterUsername>
      <Endpoint>
        <Address>127.0.0.1</Address>
        <Port>39397</Port>
        <HostedZoneId>Z2R2ITUGPM61AM</HostedZoneId>
      </Endpoint>
      <AllocatedStorage>20</AllocatedStorage>
      <InstanceCreateTime>2026-12-03T15:57:15.512626Z</InstanceCreateTime>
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
          <DBParameterGroupName>default.postgres18</DBParameterGroupName>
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
… (83 more lines)
```

### 2. DescribeDBInstances

Poll until `available`. The endpoint is then a local address and port (`127.0.0.1:<port>`) that the emulator opened for the instance.

*The emulator was asked 2 times, about two seconds apart; the last exchange is shown.*

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155715Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBInstances
&Version=2014-10-31
&DBInstanceIdentifier=docs-demo-pg
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 5092
date: Thu, 03 Dec 2026 15:57:15 GMT

<DescribeDBInstancesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBInstancesResult>
    <DBInstances>
      <DBInstance xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <DBInstanceIdentifier>docs-demo-pg</DBInstanceIdentifier>
        <DBInstanceClass>db.t3.micro</DBInstanceClass>
        <Engine>postgres</Engine>
        <DBInstanceStatus>creating</DBInstanceStatus>
        <MasterUsername>app</MasterUsername>
        <Endpoint>
          <Address>127.0.0.1</Address>
          <Port>39397</Port>
          <HostedZoneId>Z2R2ITUGPM61AM</HostedZoneId>
        </Endpoint>
        <AllocatedStorage>20</AllocatedStorage>
        <InstanceCreateTime>2026-12-03T15:57:15.512626Z</InstanceCreateTime>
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
            <DBParameterGroupName>default.postgres18</DBParameterGroupName>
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
… (85 more lines)
```

### 3. CreateDBSnapshot

A manual snapshot starts in `creating`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBSnapshot
&Version=2014-10-31
&DBSnapshotIdentifier=docs-demo-pg-snap
&DBInstanceIdentifier=docs-demo-pg
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1347
date: Thu, 03 Dec 2026 15:57:16 GMT

<CreateDBSnapshotResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <CreateDBSnapshotResult>
    <DBSnapshot xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <DBSnapshotIdentifier>docs-demo-pg-snap</DBSnapshotIdentifier>
      <DBInstanceIdentifier>docs-demo-pg</DBInstanceIdentifier>
      <SnapshotCreateTime>2026-12-03T15:57:16.035262Z</SnapshotCreateTime>
      <Engine>postgres</Engine>
      <AllocatedStorage>20</AllocatedStorage>
      <Status>creating</Status>
      <Port>5432</Port>
      <AvailabilityZone>us-east-1a</AvailabilityZone>
      <InstanceCreateTime>2026-12-03T15:57:15.512626Z</InstanceCreateTime>
      <MasterUsername>app</MasterUsername>
      <EngineVersion>18.3</EngineVersion>
      <LicenseModel>postgresql-license</LicenseModel>
      <SnapshotType>manual</SnapshotType>
      <StorageThroughput>0</StorageThroughput>
      <OptionGroupName>default:postgres-18</OptionGroupName>
      <PercentProgress>0</PercentProgress>
      <StorageType>gp2</StorageType>
      <Encrypted>false</Encrypted>
      <BackupRetentionPeriod>1</BackupRetentionPeriod>
      <PreferredBackupWindow>07:00-07:30</PreferredBackupWindow>
      <DBSnapshotArn>arn:aws:rds:us-east-1:000000000000:snapshot:docs-demo-pg-snap</DBSnapshotArn>
      <DbiResourceId>db-AM1IM01Z5G8EB6LLX67K3Z0LI4</DbiResourceId>
      <TagList></TagList>
    </DBSnapshot>
  </CreateDBSnapshotResult>
  <ResponseMetadata>
    <RequestId>e9d68c88-10cc-46f5-9efa-6520a1c411fe</RequestId>
  </ResponseMetadata>
</CreateDBSnapshotResponse>
```

### 4. DescribeDBSnapshots

Poll until the snapshot is `available`.

*The emulator was asked 2 times, about two seconds apart; the last exchange is shown.*

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSnapshots
&Version=2014-10-31
&DBSnapshotIdentifier=docs-demo-pg-snap
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1386
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBSnapshotsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBSnapshotsResult>
    <DBSnapshots>
      <DBSnapshot xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <DBSnapshotIdentifier>docs-demo-pg-snap</DBSnapshotIdentifier>
        <DBInstanceIdentifier>docs-demo-pg</DBInstanceIdentifier>
        <SnapshotCreateTime>2026-12-03T15:57:16.035262Z</SnapshotCreateTime>
        <Engine>postgres</Engine>
        <AllocatedStorage>20</AllocatedStorage>
        <Status>creating</Status>
        <Port>5432</Port>
        <AvailabilityZone>us-east-1a</AvailabilityZone>
        <InstanceCreateTime>2026-12-03T15:57:15.512626Z</InstanceCreateTime>
        <MasterUsername>app</MasterUsername>
        <EngineVersion>18.3</EngineVersion>
        <LicenseModel>postgresql-license</LicenseModel>
        <SnapshotType>manual</SnapshotType>
        <StorageThroughput>0</StorageThroughput>
        <OptionGroupName>default:postgres-18</OptionGroupName>
        <PercentProgress>0</PercentProgress>
        <StorageType>gp2</StorageType>
        <Encrypted>false</Encrypted>
        <BackupRetentionPeriod>1</BackupRetentionPeriod>
        <PreferredBackupWindow>07:00-07:30</PreferredBackupWindow>
        <DBSnapshotArn>arn:aws:rds:us-east-1:000000000000:snapshot:docs-demo-pg-snap</DBSnapshotArn>
        <DbiResourceId>db-AM1IM01Z5G8EB6LLX67K3Z0LI4</DbiResourceId>
        <TagList></TagList>
      </DBSnapshot>
    </DBSnapshots>
  </DescribeDBSnapshotsResult>
  <ResponseMetadata>
    <RequestId>cbec9261-c85b-4db2-89a9-e9ee8ae9eca3</RequestId>
  </ResponseMetadata>
</DescribeDBSnapshotsResponse>
```

### 5. DeleteDBInstance

Deleting without a final-snapshot decision is refused.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=docs-demo-pg
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: eff8d06b-530a-4134-b6bc-af2f3027258c
content-length: 308
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>FinalDBSnapshotIdentifier is required unless SkipFinalSnapshot is specified.</Message>
  </Error>
  <RequestId>eff8d06b-530a-4134-b6bc-af2f3027258c</RequestId>
</ErrorResponse>
```

### 6. DeleteDBInstance

Skipping the final snapshot deletes the instance.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=docs-demo-pg
&SkipFinalSnapshot=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 5056
date: Thu, 03 Dec 2026 15:57:16 GMT

<DeleteDBInstanceResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DeleteDBInstanceResult>
    <DBInstance xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <DBInstanceIdentifier>docs-demo-pg</DBInstanceIdentifier>
      <DBInstanceClass>db.t3.micro</DBInstanceClass>
      <Engine>postgres</Engine>
      <DBInstanceStatus>deleting</DBInstanceStatus>
      <MasterUsername>app</MasterUsername>
      <Endpoint>
        <Address>127.0.0.1</Address>
        <Port>39397</Port>
        <HostedZoneId>Z2R2ITUGPM61AM</HostedZoneId>
      </Endpoint>
      <AllocatedStorage>20</AllocatedStorage>
      <InstanceCreateTime>2026-12-03T15:57:15.512626Z</InstanceCreateTime>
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
          <DBParameterGroupName>default.postgres18</DBParameterGroupName>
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
… (82 more lines)
```

### 7. DeleteDBSnapshot

Manual snapshots outlive their instance and are deleted on their own.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBSnapshot
&Version=2014-10-31
&DBSnapshotIdentifier=docs-demo-pg-snap
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1350
date: Thu, 03 Dec 2026 15:57:16 GMT

<DeleteDBSnapshotResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DeleteDBSnapshotResult>
    <DBSnapshot xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <DBSnapshotIdentifier>docs-demo-pg-snap</DBSnapshotIdentifier>
      <DBInstanceIdentifier>docs-demo-pg</DBInstanceIdentifier>
      <SnapshotCreateTime>2026-12-03T15:57:16.035262Z</SnapshotCreateTime>
      <Engine>postgres</Engine>
      <AllocatedStorage>20</AllocatedStorage>
      <Status>available</Status>
      <Port>5432</Port>
      <AvailabilityZone>us-east-1a</AvailabilityZone>
      <InstanceCreateTime>2026-12-03T15:57:15.512626Z</InstanceCreateTime>
      <MasterUsername>app</MasterUsername>
      <EngineVersion>18.3</EngineVersion>
      <LicenseModel>postgresql-license</LicenseModel>
      <SnapshotType>manual</SnapshotType>
      <StorageThroughput>0</StorageThroughput>
      <OptionGroupName>default:postgres-18</OptionGroupName>
      <PercentProgress>100</PercentProgress>
      <StorageType>gp2</StorageType>
      <Encrypted>false</Encrypted>
      <BackupRetentionPeriod>1</BackupRetentionPeriod>
      <PreferredBackupWindow>07:00-07:30</PreferredBackupWindow>
      <DBSnapshotArn>arn:aws:rds:us-east-1:000000000000:snapshot:docs-demo-pg-snap</DBSnapshotArn>
      <DbiResourceId>db-AM1IM01Z5G8EB6LLX67K3Z0LI4</DbiResourceId>
      <TagList></TagList>
    </DBSnapshot>
  </DeleteDBSnapshotResult>
  <ResponseMetadata>
    <RequestId>9b6026b4-05d0-4f55-800a-31b7f70f5c1a</RequestId>
  </ResponseMetadata>
</DeleteDBSnapshotResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 168 operations, 37 accepted the placeholder call, 5 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.1031* answered `501` in 1.0.629. Operations marked *Implemented as of emulator 1.0.629* answered `501` in 1.0.595. Operations marked *Implemented as of emulator 1.0.595* answered `501` in 1.0.385 and were captured again on 2026-11-24.

### AddRoleToDBCluster

Associates an Identity and Access Management (IAM) role with a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddRoleToDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
&RoleArn=example0000000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5899e71c-7203-44f3-9119-dc672725cedf
content-length: 401
date: Thu, 03 Dec 2026 15:57:16 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>1 validation error detected: Value &apos;example0000000000000&apos; at &apos;roleArn&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:iam::[0-9]*:role/.*</Message>
  </Error>
  <RequestId>5899e71c-7203-44f3-9119-dc672725cedf</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AddRoleToDBInstance

Associates an Amazon Web Services Identity and Access Management (IAM) role with a DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 165
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddRoleToDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
&RoleArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&FeatureName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 22b74ce3-d85a-49b4-a1ff-4353a3ef7be9
content-length: 294
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid Role ARN: arn:aws:rds:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>22b74ce3-d85a-49b4-a1ff-4353a3ef7be9</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AddSourceIdentifierToSubscription

Adds a source identifier to an existing RDS event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddSourceIdentifierToSubscription
&Version=2014-10-31
&SubscriptionName=example
&SourceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 13507993-e49c-4a78-b7e8-e200f0fb93d5
content-length: 262
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SubscriptionNotFound</Code>
    <Message>Event Subscription example not found.</Message>
  </Error>
  <RequestId>13507993-e49c-4a78-b7e8-e200f0fb93d5</RequestId>
</ErrorResponse>
```

`404` `SubscriptionNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AddTagsToResource

Adds metadata tags to an Amazon RDS resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTagsToResource
&Version=2014-10-31
&ResourceName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2ae1d192-c98a-4c0b-b9ae-912be3904440
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Please specify a value for parameter &apos;tags&apos;.</Message>
  </Error>
  <RequestId>2ae1d192-c98a-4c0b-b9ae-912be3904440</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ApplyPendingMaintenanceAction

Applies a pending maintenance action to a resource (for example, to a DB instance).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ApplyPendingMaintenanceAction
&Version=2014-10-31
&ResourceIdentifier=example
&ApplyAction=example
&OptInType=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: beaa7337-580c-483b-bf68-2162e955ca5b
content-length: 251
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Unknown resource: example</Message>
  </Error>
  <RequestId>beaa7337-580c-483b-bf68-2162e955ca5b</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AuthorizeDBSecurityGroupIngress

Enables ingress to a DBSecurityGroup using one of two forms of authorization.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeDBSecurityGroupIngress
&Version=2014-10-31
&DBSecurityGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 91433e3b-e764-4390-96d7-c2613bdf5ea2
content-length: 262
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSecurityGroupNotFound</Code>
    <Message>DBSecurityGroup not found: example</Message>
  </Error>
  <RequestId>91433e3b-e764-4390-96d7-c2613bdf5ea2</RequestId>
</ErrorResponse>
```

`404` `DBSecurityGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### BacktrackDBCluster

Backtracks a DB cluster to a specific time, without creating a new DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BacktrackDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
&BacktrackTo=2026-11-16T12%3A11%3A26Z
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a03d3593-98cf-4ed8-b39e-8533cbee363f
content-length: 262
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>Could not find specified DB Cluster</Message>
  </Error>
  <RequestId>a03d3593-98cf-4ed8-b39e-8533cbee363f</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CancelDBCapacityReservation

Cancels a DB capacity reservation.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelDBCapacityReservation
&Version=2014-10-31
&DBCapacityReservationIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6da1e19f-3e08-465e-9f69-43a9486e42fc
content-length: 305
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBCapacityReservationNotFound</Code>
    <Message>The specified DBCapacityReservation &apos;example&apos; does not exist.</Message>
  </Error>
  <RequestId>6da1e19f-3e08-465e-9f69-43a9486e42fc</RequestId>
</ErrorResponse>
```

`404` `DBCapacityReservationNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CancelExportTask

Cancels an export task in progress that is exporting a snapshot or cluster to Amazon S3.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelExportTask
&Version=2014-10-31
&ExportTaskIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 50dd853d-df11-404f-b477-5559fd0090b1
content-length: 266
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ExportTaskNotFound</Code>
    <Message>The export task example doesn&apos;t exist.</Message>
  </Error>
  <RequestId>50dd853d-df11-404f-b477-5559fd0090b1</RequestId>
</ErrorResponse>
```

`404` `ExportTaskNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDBClusterParameterGroup

Copies the specified DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 198
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyDBClusterParameterGroup
&Version=2014-10-31
&SourceDBClusterParameterGroupIdentifier=example
&TargetDBClusterParameterGroupIdentifier=example
&TargetDBClusterParameterGroupDescription=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e0f48e7a-ff73-47a6-8ede-f800ea50da1c
content-length: 259
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>Parameter group does not exist</Message>
  </Error>
  <RequestId>e0f48e7a-ff73-47a6-8ede-f800ea50da1c</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDBClusterSnapshot

Copies a snapshot of a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyDBClusterSnapshot
&Version=2014-10-31
&SourceDBClusterSnapshotIdentifier=example
&TargetDBClusterSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ef7d6f16-58ed-45a8-b68a-ffa4cda2b480
content-length: 298
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterSnapshotNotFoundFault</Code>
    <Message>Requested snapshot example not found in source region us-east-1</Message>
  </Error>
  <RequestId>ef7d6f16-58ed-45a8-b68a-ffa4cda2b480</RequestId>
</ErrorResponse>
```

`404` `DBClusterSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDBParameterGroup

Copies the specified DB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyDBParameterGroup
&Version=2014-10-31
&SourceDBParameterGroupIdentifier=example
&TargetDBParameterGroupIdentifier=example
&TargetDBParameterGroupDescription=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f30e8572-ff84-4c8b-888e-6aeab5f87928
content-length: 259
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>Parameter group does not exist</Message>
  </Error>
  <RequestId>f30e8572-ff84-4c8b-888e-6aeab5f87928</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDBSnapshot

Copies the specified DB snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyDBSnapshot
&Version=2014-10-31
&SourceDBSnapshotIdentifier=example
&TargetDBSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1f9b3f85-61f2-49e9-ae74-efc68264e22b
content-length: 286
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSnapshotNotFound</Code>
    <Message>Requested snapshot example not found in source region us-east-1</Message>
  </Error>
  <RequestId>1f9b3f85-61f2-49e9-ae74-efc68264e22b</RequestId>
</ErrorResponse>
```

`404` `DBSnapshotNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyOptionGroup

Copies the specified option group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyOptionGroup
&Version=2014-10-31
&SourceOptionGroupIdentifier=example
&TargetOptionGroupIdentifier=example
&TargetOptionGroupDescription=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 36c2fb3c-d89d-495a-993e-8d40144f148a
content-length: 274
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>OptionGroupNotFoundFault</Code>
    <Message>Specified OptionGroupName: example not found.</Message>
  </Error>
  <RequestId>36c2fb3c-d89d-495a-993e-8d40144f148a</RequestId>
</ErrorResponse>
```

`404` `OptionGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateBlueGreenDeployment

Creates a blue/green deployment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateBlueGreenDeployment
&Version=2014-10-31
&BlueGreenDeploymentName=example
&Source=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 145c3446-e0c8-4eb5-87ec-28e84db1b93a
content-length: 381
date: Thu, 03 Dec 2026 15:57:16 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;source&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[A-Za-z][0-9A-Za-z-:._]*</Message>
  </Error>
  <RequestId>145c3446-e0c8-4eb5-87ec-28e84db1b93a</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateCustomDBEngineVersion

Creates a custom DB engine version (CEV).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCustomDBEngineVersion
&Version=2014-10-31
&Engine=example
&EngineVersion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9d6fc930-d30e-46e1-914d-aa0b81ed7760
content-length: 243
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>9d6fc930-d30e-46e1-914d-aa0b81ed7760</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBCapacityReservation

Creates a DB capacity reservation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 201
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBCapacityReservation
&Version=2014-10-31
&DBCapacityReservationName=example
&DBInstanceClass=example
&Engine=example
&CapacityPerAvailabilityZone=1
&AvailabilityZones.AvailabilityZone.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: deaf7376-4fab-4fb6-82f9-7ef8968d73bb
content-length: 397
date: Thu, 03 Dec 2026 15:57:16 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;dBInstanceClass&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: db\.[0-9a-z]{2,6}\.[0-9a-z\.]{4,20}</Message>
  </Error>
  <RequestId>deaf7376-4fab-4fb6-82f9-7ef8968d73bb</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBCluster

Creates a new Amazon Aurora DB cluster or Multi-AZ DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7d6e157b-86bf-4591-ad29-e4c4a320fd21
content-length: 243
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>7d6e157b-86bf-4591-ad29-e4c4a320fd21</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBClusterEndpoint

Creates a new custom endpoint and associates it with an Amazon Aurora DB cluster.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBClusterEndpoint
&Version=2014-10-31
&DBClusterIdentifier=example
&DBClusterEndpointIdentifier=example
&EndpointType=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 540b90c5-853f-4cd3-81f6-70acb28143b4
content-length: 296
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid endpoint type. The valid endpoint types are: WRITER,READER,ANY</Message>
  </Error>
  <RequestId>540b90c5-853f-4cd3-81f6-70acb28143b4</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBClusterParameterGroup

Creates a new DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBClusterParameterGroup
&Version=2014-10-31
&DBClusterParameterGroupName=example
&DBParameterGroupFamily=example
&Description=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c30a28ac-09fb-4724-a380-d0d4c4fb0650
content-length: 292
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ParameterGroupFamily example is not a valid parameter group family</Message>
  </Error>
  <RequestId>c30a28ac-09fb-4724-a380-d0d4c4fb0650</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBClusterSnapshot

Creates a snapshot of a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBClusterSnapshot
&Version=2014-10-31
&DBClusterSnapshotIdentifier=example
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 048f14b3-a88c-4a69-b341-b9c189830779
content-length: 255
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster not found: example</Message>
  </Error>
  <RequestId>048f14b3-a88c-4a69-b341-b9c189830779</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateDBInstance

Creates a new DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
&DBInstanceClass=example
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a70828dc-9996-421f-bdfc-13c8aad71545
content-length: 243
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>a70828dc-9996-421f-bdfc-13c8aad71545</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-createdbinstance) for a successful call.

### CreateDBInstanceReadReplica

Creates a new DB instance that acts as a read replica for an existing source DB instance or Multi-AZ DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBInstanceReadReplica
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 23bdc84e-0d86-4a96-b266-4c9e6b5d109a
content-length: 350
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>either SourceDBInstanceIdentifier or SourceDBClusterIdentifier must be specified: a read replica replicates one source</Message>
  </Error>
  <RequestId>23bdc84e-0d86-4a96-b266-4c9e6b5d109a</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### CreateDBParameterGroup

Creates a new DB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 128
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBParameterGroup
&Version=2014-10-31
&DBParameterGroupName=example
&DBParameterGroupFamily=example
&Description=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1bde4215-7c27-487d-86fd-a6738570fd9e
content-length: 292
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ParameterGroupFamily example is not a valid parameter group family</Message>
  </Error>
  <RequestId>1bde4215-7c27-487d-86fd-a6738570fd9e</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBProxy

Creates a new DB proxy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 179
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBProxy
&Version=2014-10-31
&DBProxyName=example
&EngineFamily=MYSQL
&RoleArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&VpcSubnetIds.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 814ceab9-b758-4dc4-a6eb-923a4ba59309
content-length: 323
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidSubnet</Code>
    <Message>&apos;example&apos; is not an EC2 subnet id (expected subnet- followed by 8 or 17 hexadecimal characters)</Message>
  </Error>
  <RequestId>814ceab9-b758-4dc4-a6eb-923a4ba59309</RequestId>
</ErrorResponse>
```

`400` `InvalidSubnet`.

### CreateDBProxyEndpoint

Creates a DBProxyEndpoint .

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBProxyEndpoint
&Version=2014-10-31
&DBProxyName=example
&DBProxyEndpointName=example
&VpcSubnetIds.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 71b379fc-921b-49ee-a67e-cb1def136e0e
content-length: 323
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidSubnet</Code>
    <Message>&apos;example&apos; is not an EC2 subnet id (expected subnet- followed by 8 or 17 hexadecimal characters)</Message>
  </Error>
  <RequestId>71b379fc-921b-49ee-a67e-cb1def136e0e</RequestId>
</ErrorResponse>
```

`400` `InvalidSubnet`.

### CreateDBSecurityGroup

Creates a new DB security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBSecurityGroup
&Version=2014-10-31
&DBSecurityGroupName=example
&DBSecurityGroupDescription=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 682
date: Thu, 03 Dec 2026 15:57:16 GMT

<CreateDBSecurityGroupResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <CreateDBSecurityGroupResult>
    <DBSecurityGroup xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <OwnerId>000000000000</OwnerId>
      <DBSecurityGroupName>example</DBSecurityGroupName>
      <DBSecurityGroupDescription>example</DBSecurityGroupDescription>
      <VpcId>vpc-bcb2053b5ea151bab</VpcId>
      <EC2SecurityGroups></EC2SecurityGroups>
      <IPRanges></IPRanges>
      <DBSecurityGroupArn>arn:aws:rds:us-east-1:000000000000:secgrp:example</DBSecurityGroupArn>
    </DBSecurityGroup>
  </CreateDBSecurityGroupResult>
  <ResponseMetadata>
    <RequestId>0472adee-d0c7-45b7-8a08-76ef73bc190d</RequestId>
  </ResponseMetadata>
</CreateDBSecurityGroupResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateDBShardGroup

Creates a new DB shard group for Aurora Limitless Database.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBShardGroup
&Version=2014-10-31
&DBShardGroupIdentifier=example
&DBClusterIdentifier=example
&MaxACU=1
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 172f1eca-137e-4083-977c-7e050934438d
content-length: 261
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>The DB cluster doesn&apos;t exist.</Message>
  </Error>
  <RequestId>172f1eca-137e-4083-977c-7e050934438d</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateDBSnapshot

Creates a snapshot of a DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBSnapshot
&Version=2014-10-31
&DBSnapshotIdentifier=example
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 9dbcf9f5-15bd-43f6-928c-878c4d72a083
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>9dbcf9f5-15bd-43f6-928c-878c4d72a083</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-createdbsnapshot) for a successful call.

### CreateDBSubnetGroup

Creates a new DB subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBSubnetGroup
&Version=2014-10-31
&DBSubnetGroupName=example
&DBSubnetGroupDescription=example
&SubnetIds.SubnetIdentifier.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c1ec3560-354b-4b8c-957b-5839ebfa2067
content-length: 323
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidSubnet</Code>
    <Message>&apos;example&apos; is not an EC2 subnet id (expected subnet- followed by 8 or 17 hexadecimal characters)</Message>
  </Error>
  <RequestId>c1ec3560-354b-4b8c-957b-5839ebfa2067</RequestId>
</ErrorResponse>
```

`400` `InvalidSubnet`.

### CreateEventSubscription

Creates an RDS event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 149
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateEventSubscription
&Version=2014-10-31
&SubscriptionName=example
&SnsTopicArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6957db26-ef6b-4199-80d2-563646dd7d02
content-length: 408
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SNSInvalidTopic</Code>
    <Message>invalid value arn:aws:rds:us-east-1:000000000000:example/example for SnsTopicArn: expected an Amazon SNS topic ARN of the form arn:aws:sns:&lt;region&gt;:&lt;account&gt;:&lt;topic name&gt;</Message>
  </Error>
  <RequestId>6957db26-ef6b-4199-80d2-563646dd7d02</RequestId>
</ErrorResponse>
```

`400` `SNSInvalidTopic`.

### CreateGlobalCluster

Creates an Aurora global database spread across multiple Amazon Web Services Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 900
date: Thu, 03 Dec 2026 15:57:16 GMT

<CreateGlobalClusterResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <CreateGlobalClusterResult>
    <GlobalCluster xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <GlobalClusterIdentifier>example</GlobalClusterIdentifier>
      <GlobalClusterResourceId>cluster-d8d114ac57c23d83</GlobalClusterResourceId>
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
    <RequestId>a684fa9b-8fbd-49cd-9cfd-990594d2cc7c</RequestId>
  </ResponseMetadata>
</CreateGlobalClusterResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateIntegration

Creates a zero-ETL integration with Amazon Redshift.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 158
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateIntegration
&Version=2014-10-31
&SourceArn=example
&TargetArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&IntegrationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bb14b505-7334-41eb-aa14-1388228efe20
content-length: 445
date: Thu, 03 Dec 2026 15:57:16 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;sourceArn&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z\-]*:rds(-[a-z]*)?:[a-z0-9\-]*:[0-9]*:(cluster|db):[a-z][a-z0-9]*(-[a-z0-9]+)*</Message>
  </Error>
  <RequestId>bb14b505-7334-41eb-aa14-1388228efe20</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateOptionGroup

Creates a new option group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateOptionGroup
&Version=2014-10-31
&OptionGroupName=example
&EngineName=example
&MajorEngineVersion=example
&OptionGroupDescription=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e9d6d867-21ba-419d-b435-477fb40904f6
content-length: 452
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>invalid value &apos;example&apos; for EngineName: valid values are db2-ae, db2-ce, db2-se, mariadb, mysql, oracle-ee, oracle-ee-cdb, oracle-se2, oracle-se2-cdb, postgres, sqlserver-ee, sqlserver-se, sqlserver-ex, sqlserver-web</Message>
  </Error>
  <RequestId>e9d6d867-21ba-419d-b435-477fb40904f6</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateTenantDatabase

Creates a tenant database in a DB instance that uses the multi-tenant configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTenantDatabase
&Version=2014-10-31
&DBInstanceIdentifier=example
&TenantDBName=example
&MasterUsername=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d33d72db-eb87-4eef-85b8-cf1697671c8e
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>d33d72db-eb87-4eef-85b8-cf1697671c8e</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteBlueGreenDeployment

Deletes a blue/green deployment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteBlueGreenDeployment
&Version=2014-10-31
&BlueGreenDeploymentIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: af0447e3-d550-4819-8870-74f25eb21de0
content-length: 275
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid blue-green deployment identifier: example</Message>
  </Error>
  <RequestId>af0447e3-d550-4819-8870-74f25eb21de0</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteCustomDBEngineVersion

Deletes a custom engine version.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCustomDBEngineVersion
&Version=2014-10-31
&Engine=example
&EngineVersion=example
```

```http
HTTP/1.1 403 Forbidden
content-type: text/xml
x-amzn-requestid: 0239d0b1-3ad1-4d19-be39-f7f35fcbb452
content-length: 318
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>The custom engine version you requested may not exist or you don&apos;t have the required permission.</Message>
  </Error>
  <RequestId>0239d0b1-3ad1-4d19-be39-f7f35fcbb452</RequestId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteDBCluster

The DeleteDBCluster action deletes a previously provisioned DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 465a1a60-baf2-4b89-980c-712f49d65233
content-length: 295
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>The source cluster could not be found or cannot be accessed: example</Message>
  </Error>
  <RequestId>465a1a60-baf2-4b89-980c-712f49d65233</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBClusterAutomatedBackup

Deletes automated backups using the DbClusterResourceId value of the source DB cluster or the Amazon Resource Name (ARN) of the automated backups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBClusterAutomatedBackup
&Version=2014-10-31
&DbClusterResourceId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: ba665fe8-fdaf-40df-ac07-55e3e7650690
content-length: 312
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DeleteDBClusterAutomatedBackup is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>ba665fe8-fdaf-40df-ac07-55e3e7650690</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteDBClusterEndpoint

Deletes a custom endpoint and removes it from an Amazon Aurora DB cluster.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBClusterEndpoint
&Version=2014-10-31
&DBClusterEndpointIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cd8c5c41-39dd-4537-a41b-d6e762148bcf
content-length: 270
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterEndpointNotFoundFault</Code>
    <Message>DBClusterEndpoint example not found</Message>
  </Error>
  <RequestId>cd8c5c41-39dd-4537-a41b-d6e762148bcf</RequestId>
</ErrorResponse>
```

`400` `DBClusterEndpointNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBClusterParameterGroup

Deletes a specified DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBClusterParameterGroup
&Version=2014-10-31
&DBClusterParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: bebcd758-6b43-4991-9968-7d2580d20410
content-length: 271
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBClusterParameterGroup not found: example</Message>
  </Error>
  <RequestId>bebcd758-6b43-4991-9968-7d2580d20410</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBClusterSnapshot

Deletes a DB cluster snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBClusterSnapshot
&Version=2014-10-31
&DBClusterSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0833deda-640f-4428-aa9a-46a58ce6bd26
content-length: 271
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterSnapshotNotFoundFault</Code>
    <Message>DBClusterSnapshot not found: example</Message>
  </Error>
  <RequestId>0833deda-640f-4428-aa9a-46a58ce6bd26</RequestId>
</ErrorResponse>
```

`404` `DBClusterSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBInstance

Deletes a previously provisioned DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 21c68ac4-e8c9-4d5a-b9ed-65042c1d9d7f
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance example not found.</Message>
  </Error>
  <RequestId>21c68ac4-e8c9-4d5a-b9ed-65042c1d9d7f</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-deletedbinstance) for a successful call.

### DeleteDBInstanceAutomatedBackup

Deletes automated backups using the DbiResourceId value of the source DB instance or the Amazon Resource Name (ARN) of the automated backups.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBInstanceAutomatedBackup
&Version=2014-10-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c0a335f4-ad3b-422e-a431-44fde4b96571
content-length: 319
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>DbiResourceId must be specified when DBInstanceAutomatedBackupsArn isn&apos;t specified</Message>
  </Error>
  <RequestId>c0a335f4-ad3b-422e-a431-44fde4b96571</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### DeleteDBParameterGroup

Deletes a specified DB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBParameterGroup
&Version=2014-10-31
&DBParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8c7e63e3-80ae-4a40-be1d-c2ffc573e599
content-length: 264
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBParameterGroup not found: example</Message>
  </Error>
  <RequestId>8c7e63e3-80ae-4a40-be1d-c2ffc573e599</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBProxy

Deletes an existing DB proxy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBProxy
&Version=2014-10-31
&DBProxyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: fbd2ed97-46a3-4f77-a6ac-693cefcc6ddb
content-length: 263
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyNotFoundFault</Code>
    <Message>DBProxy &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>fbd2ed97-46a3-4f77-a6ac-693cefcc6ddb</RequestId>
</ErrorResponse>
```

`404` `DBProxyNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBProxyEndpoint

Deletes a DBProxyEndpoint .

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBProxyEndpoint
&Version=2014-10-31
&DBProxyEndpointName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 636d818e-9843-425c-b000-d04a0a2a88ef
content-length: 279
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyEndpointNotFoundFault</Code>
    <Message>DBProxyEndpoint &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>636d818e-9843-425c-b000-d04a0a2a88ef</RequestId>
</ErrorResponse>
```

`404` `DBProxyEndpointNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBSecurityGroup

Deletes a DB security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBSecurityGroup
&Version=2014-10-31
&DBSecurityGroupName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 267
date: Thu, 03 Dec 2026 15:57:16 GMT

<DeleteDBSecurityGroupResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DeleteDBSecurityGroupResult></DeleteDBSecurityGroupResult>
  <ResponseMetadata>
    <RequestId>0bb20006-55ba-4c45-abff-ff72da0c793d</RequestId>
  </ResponseMetadata>
</DeleteDBSecurityGroupResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteDBShardGroup

Deletes an Aurora Limitless Database DB shard group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBShardGroup
&Version=2014-10-31
&DBShardGroupIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: df3cfaab-dc41-45ab-b008-b44a21069c77
content-length: 272
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBShardGroupNotFound</Code>
    <Message>DB shard group not found or can not be accessed</Message>
  </Error>
  <RequestId>df3cfaab-dc41-45ab-b008-b44a21069c77</RequestId>
</ErrorResponse>
```

`404` `DBShardGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBSnapshot

Deletes a DB snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBSnapshot
&Version=2014-10-31
&DBSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b40b099c-fdd0-41c8-b201-8deb523ac5f2
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSnapshotNotFound</Code>
    <Message>DBSnapshot not found: example</Message>
  </Error>
  <RequestId>b40b099c-fdd0-41c8-b201-8deb523ac5f2</RequestId>
</ErrorResponse>
```

`404` `DBSnapshotNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-deletedbsnapshot) for a successful call.

### DeleteDBSubnetGroup

Deletes a DB subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBSubnetGroup
&Version=2014-10-31
&DBSubnetGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 91e49673-ed03-486b-9c7d-43b74ed16d8f
content-length: 282
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSubnetGroupNotFoundFault</Code>
    <Message>DB subnet group &apos;example&apos; does not exist.</Message>
  </Error>
  <RequestId>91e49673-ed03-486b-9c7d-43b74ed16d8f</RequestId>
</ErrorResponse>
```

`404` `DBSubnetGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteEventSubscription

Deletes an RDS event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteEventSubscription
&Version=2014-10-31
&SubscriptionName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ee413706-f626-4ceb-b211-c4fa16cbc159
content-length: 262
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SubscriptionNotFound</Code>
    <Message>Event Subscription example not found.</Message>
  </Error>
  <RequestId>ee413706-f626-4ceb-b211-c4fa16cbc159</RequestId>
</ErrorResponse>
```

`404` `SubscriptionNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteGlobalCluster

Deletes a global database cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 900
date: Thu, 03 Dec 2026 15:57:16 GMT

<DeleteGlobalClusterResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DeleteGlobalClusterResult>
    <GlobalCluster xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <GlobalClusterIdentifier>example</GlobalClusterIdentifier>
      <GlobalClusterResourceId>cluster-d8d114ac57c23d83</GlobalClusterResourceId>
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
    <RequestId>fc9ffe62-f62a-417d-b287-c139d8f76f80</RequestId>
  </ResponseMetadata>
</DeleteGlobalClusterResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteIntegration

Deletes a zero-ETL integration with Amazon Redshift.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteIntegration
&Version=2014-10-31
&IntegrationIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 46236839-9043-45bb-9b9b-37b07a49ebf5
content-length: 461
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>IntegrationNotFoundFault</Code>
    <Message>Integration with identifier arn:aws:rds:us-east-1:000000000000:integration:example could not be found. The integration might have been deleted, or you provided an incorrect identifier. Check the integration identifier and try again.</Message>
  </Error>
  <RequestId>46236839-9043-45bb-9b9b-37b07a49ebf5</RequestId>
</ErrorResponse>
```

`404` `IntegrationNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteOptionGroup

Deletes an existing option group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteOptionGroup
&Version=2014-10-31
&OptionGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 08e947bc-4e26-4267-bfdb-580f0f7178aa
content-length: 274
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>OptionGroupNotFoundFault</Code>
    <Message>Specified OptionGroupName: example not found.</Message>
  </Error>
  <RequestId>08e947bc-4e26-4267-bfdb-580f0f7178aa</RequestId>
</ErrorResponse>
```

`404` `OptionGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTenantDatabase

Deletes a tenant database from your DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTenantDatabase
&Version=2014-10-31
&DBInstanceIdentifier=example
&TenantDBName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 33d89b07-9982-4379-a8b6-7f9d354ceacb
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>33d89b07-9982-4379-a8b6-7f9d354ceacb</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeregisterDBProxyTargets

Remove the association between one or more DBProxyTarget data structures and a DBProxyTargetGroup .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterDBProxyTargets
&Version=2014-10-31
&DBProxyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f2cae685-10e8-4530-b4f9-5fa32da44178
content-length: 277
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Missing DB instance or DB cluster identifier.</Message>
  </Error>
  <RequestId>f2cae685-10e8-4530-b4f9-5fa32da44178</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### DescribeAccountAttributes

Lists all of the attributes for a customer account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountAttributes
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2472
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeAccountAttributesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeAccountAttributesResult>
    <AccountQuotas>
      <AccountQuota xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <AccountQuotaName>DBInstances</AccountQuotaName>
        <Used>0</Used>
        <Max>40</Max>
      </AccountQuota>
      <AccountQuota>
        <AccountQuotaName>ReservedDBInstances</AccountQuotaName>
        <Used>0</Used>
        <Max>40</Max>
      </AccountQuota>
      <AccountQuota>
        <AccountQuotaName>AllocatedStorage</AccountQuotaName>
        <Used>0</Used>
        <Max>100000</Max>
      </AccountQuota>
      <AccountQuota>
        <AccountQuotaName>DBSecurityGroups</AccountQuotaName>
… (84 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeBlueGreenDeployments

Describes one or more blue/green deployments.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeBlueGreenDeployments
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 340
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeBlueGreenDeploymentsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeBlueGreenDeploymentsResult>
    <BlueGreenDeployments></BlueGreenDeployments>
  </DescribeBlueGreenDeploymentsResult>
  <ResponseMetadata>
    <RequestId>e33ad6dc-6a01-4041-a90b-cfc8926fddc5</RequestId>
  </ResponseMetadata>
</DescribeBlueGreenDeploymentsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCertificates

Lists the set of certificate authority (CA) certificates provided by Amazon RDS for this Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCertificates
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1622
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeCertificatesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeCertificatesResult>
    <DefaultCertificateForNewLaunches>rds-ca-rsa2048-g1</DefaultCertificateForNewLaunches>
    <Certificates>
      <Certificate xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <CertificateIdentifier>rds-ca-ecc384-g1</CertificateIdentifier>
        <CertificateType>CA</CertificateType>
        <Thumbprint>2ee3dcc06e50192559b13929e73484354f23387d</Thumbprint>
        <ValidFrom>2021-05-24T22:06:59Z</ValidFrom>
        <ValidTill>2121-05-24T23:06:59Z</ValidTill>
        <CertificateArn>arn:aws:rds:us-east-1::cert:rds-ca-ecc384-g1</CertificateArn>
        <CustomerOverride>false</CustomerOverride>
      </Certificate>
      <Certificate>
        <CertificateIdentifier>rds-ca-rsa4096-g1</CertificateIdentifier>
        <CertificateType>CA</CertificateType>
        <Thumbprint>19da4f2af579a8ae1f6a0fa77aa5befd874b4cab</Thumbprint>
        <ValidFrom>2021-05-24T22:03:20Z</ValidFrom>
        <ValidTill>2121-05-24T23:03:20Z</ValidTill>
        <CertificateArn>arn:aws:rds:us-east-1::cert:rds-ca-rsa4096-g1</CertificateArn>
… (17 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBCapacityReservations

Describes one or more DB capacity reservations.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBCapacityReservations
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 352
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBCapacityReservationsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBCapacityReservationsResult>
    <DBCapacityReservations></DBCapacityReservations>
  </DescribeDBCapacityReservationsResult>
  <ResponseMetadata>
    <RequestId>0b7616c4-250e-4db9-bbea-65e7c66d3b4b</RequestId>
  </ResponseMetadata>
</DescribeDBCapacityReservationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBClusterAutomatedBackups

Displays backups for both current and deleted DB clusters.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterAutomatedBackups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 370
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBClusterAutomatedBackupsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClusterAutomatedBackupsResult>
    <DBClusterAutomatedBackups></DBClusterAutomatedBackups>
  </DescribeDBClusterAutomatedBackupsResult>
  <ResponseMetadata>
    <RequestId>c0dc188b-713d-473f-8107-67df3b5f2d8d</RequestId>
  </ResponseMetadata>
</DescribeDBClusterAutomatedBackupsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBClusterBacktracks

Returns information about backtracks for a DB cluster.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterBacktracks
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 69ed8043-15d7-48b3-8a09-e17723c3a11e
content-length: 262
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>Could not find specified DB Cluster</Message>
  </Error>
  <RequestId>69ed8043-15d7-48b3-8a09-e17723c3a11e</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBClusterEndpoints

Returns information about endpoints for an Amazon Aurora DB cluster.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterEndpoints
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 328
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBClusterEndpointsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClusterEndpointsResult>
    <DBClusterEndpoints></DBClusterEndpoints>
  </DescribeDBClusterEndpointsResult>
  <ResponseMetadata>
    <RequestId>20859081-48be-4a21-bd7d-f330e881bbd6</RequestId>
  </ResponseMetadata>
</DescribeDBClusterEndpointsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBClusterParameterGroups

Returns a list of DBClusterParameterGroup descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterParameterGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 11385
date: Thu, 03 Dec 2026 15:57:16 GMT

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
X-Amz-Date: 20261203T155716Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterParameters
&Version=2014-10-31
&DBClusterParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6b5249fe-d077-40a4-8db4-89053f469d18
content-length: 271
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBClusterParameterGroup not found: example</Message>
  </Error>
  <RequestId>6b5249fe-d077-40a4-8db4-89053f469d18</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBClusterSnapshotAttributes

Returns a list of DB cluster snapshot attribute names and values for a manual DB cluster snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterSnapshotAttributes
&Version=2014-10-31
&DBClusterSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 50e7354f-a558-4a61-a333-ef1b1c319bdf
content-length: 271
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterSnapshotNotFoundFault</Code>
    <Message>DBClusterSnapshot not found: example</Message>
  </Error>
  <RequestId>50e7354f-a558-4a61-a333-ef1b1c319bdf</RequestId>
</ErrorResponse>
```

`404` `DBClusterSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBClusterSnapshots

Returns information about DB cluster snapshots.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterSnapshots
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 328
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBClusterSnapshotsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClusterSnapshotsResult>
    <DBClusterSnapshots></DBClusterSnapshots>
  </DescribeDBClusterSnapshotsResult>
  <ResponseMetadata>
    <RequestId>59caf94e-29fd-44a3-8168-906f9819ec3c</RequestId>
  </ResponseMetadata>
</DescribeDBClusterSnapshotsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBClusters

Describes existing Amazon Aurora DB clusters and Multi-AZ DB clusters.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusters
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 280
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBClustersResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClustersResult>
    <DBClusters></DBClusters>
  </DescribeDBClustersResult>
  <ResponseMetadata>
    <RequestId>c7cff386-59ad-4d37-874c-224e10a2ae90</RequestId>
  </ResponseMetadata>
</DescribeDBClustersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBEngineVersions

Describes the properties of specific versions of DB engines.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBEngineVersions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 527286
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBEngineVersionsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBEngineVersionsResult>
    <Marker>bmVwdHVuZS8xLjQuOC4w</Marker>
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
… (13173 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBInstanceAutomatedBackups

Displays backups for both current and deleted instances.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBInstanceAutomatedBackups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 376
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBInstanceAutomatedBackupsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBInstanceAutomatedBackupsResult>
    <DBInstanceAutomatedBackups></DBInstanceAutomatedBackups>
  </DescribeDBInstanceAutomatedBackupsResult>
  <ResponseMetadata>
    <RequestId>b5b22302-e9ad-4cf4-9c05-c308b104ebcd</RequestId>
  </ResponseMetadata>
</DescribeDBInstanceAutomatedBackupsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBInstances

Describes provisioned RDS instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBInstances
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 286
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBInstancesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBInstancesResult>
    <DBInstances></DBInstances>
  </DescribeDBInstancesResult>
  <ResponseMetadata>
    <RequestId>eea04c32-b939-4bee-b71f-b4a40615d0f6</RequestId>
  </ResponseMetadata>
</DescribeDBInstancesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#2-describedbinstances) for a successful call.

### DescribeDBLogFiles

Returns a list of DB log files for the DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBLogFiles
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4ea55f12-b0a1-4f6b-9485-02f8e6f699c7
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>4ea55f12-b0a1-4f6b-9485-02f8e6f699c7</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBMajorEngineVersions

Describes the properties of specific major versions of DB engines.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBMajorEngineVersions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 20431
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBMajorEngineVersionsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBMajorEngineVersionsResult>
    <DBMajorEngineVersions>
      <DBMajorEngineVersion xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <Engine>aurora-mysql</Engine>
        <MajorEngineVersion>5.7</MajorEngineVersion>
        <SupportedEngineLifecycles>
          <SupportedEngineLifecycle>
            <LifecycleSupportName>open-source-rds-standard-support</LifecycleSupportName>
            <LifecycleSupportStartDate>2018-02-06T00:00:00Z</LifecycleSupportStartDate>
            <LifecycleSupportEndDate>2024-10-31T23:59:59.999Z</LifecycleSupportEndDate>
          </SupportedEngineLifecycle>
          <SupportedEngineLifecycle>
            <LifecycleSupportName>open-source-rds-extended-support</LifecycleSupportName>
            <LifecycleSupportStartDate>2024-11-01T00:00:00Z</LifecycleSupportStartDate>
            <LifecycleSupportEndDate>2029-06-30T23:59:59.999Z</LifecycleSupportEndDate>
          </SupportedEngineLifecycle>
        </SupportedEngineLifecycles>
      </DBMajorEngineVersion>
      <DBMajorEngineVersion>
… (481 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBParameterGroups

Returns a list of DBParameterGroup descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBParameterGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 23795
date: Thu, 03 Dec 2026 15:57:16 GMT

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
X-Amz-Date: 20261203T155716Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBParameters
&Version=2014-10-31
&DBParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c01f439c-32c1-4e40-9e2c-a9378fd0a79e
content-length: 264
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBParameterGroup not found: example</Message>
  </Error>
  <RequestId>c01f439c-32c1-4e40-9e2c-a9378fd0a79e</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBProxies

Returns information about DB proxies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBProxies
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 274
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBProxiesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBProxiesResult>
    <DBProxies></DBProxies>
  </DescribeDBProxiesResult>
  <ResponseMetadata>
    <RequestId>634c2d8b-5a72-421d-8106-a1be7051c273</RequestId>
  </ResponseMetadata>
</DescribeDBProxiesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBProxyEndpoints

Returns information about DB proxy endpoints.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBProxyEndpoints
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 316
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBProxyEndpointsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBProxyEndpointsResult>
    <DBProxyEndpoints></DBProxyEndpoints>
  </DescribeDBProxyEndpointsResult>
  <ResponseMetadata>
    <RequestId>53edf431-ce70-42a8-ac5b-4c966f0e9386</RequestId>
  </ResponseMetadata>
</DescribeDBProxyEndpointsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBProxyTargetGroups

Returns information about DB proxy target groups, represented by DBProxyTargetGroup data structures.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBProxyTargetGroups
&Version=2014-10-31
&DBProxyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d6c4aa4b-30f2-4ef9-abea-58711bd7a328
content-length: 263
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyNotFoundFault</Code>
    <Message>DBProxy &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>d6c4aa4b-30f2-4ef9-abea-58711bd7a328</RequestId>
</ErrorResponse>
```

`404` `DBProxyNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBProxyTargets

Returns information about DBProxyTarget objects.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBProxyTargets
&Version=2014-10-31
&DBProxyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: dd9bbf47-19e4-4aec-bc00-c34ac7571f95
content-length: 263
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyNotFoundFault</Code>
    <Message>DBProxy &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>dd9bbf47-19e4-4aec-bc00-c34ac7571f95</RequestId>
</ErrorResponse>
```

`404` `DBProxyNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBRecommendations

Describes the recommendations to resolve the issues for your DB instances, DB clusters, and DB parameter groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBRecommendations
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 322
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBRecommendationsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBRecommendationsResult>
    <DBRecommendations></DBRecommendations>
  </DescribeDBRecommendationsResult>
  <ResponseMetadata>
    <RequestId>fa3bd1f9-52f1-4102-a2eb-990007445396</RequestId>
  </ResponseMetadata>
</DescribeDBRecommendationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBSecurityGroups

Returns a list of DBSecurityGroup descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSecurityGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 316
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBSecurityGroupsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBSecurityGroupsResult>
    <DBSecurityGroups></DBSecurityGroups>
  </DescribeDBSecurityGroupsResult>
  <ResponseMetadata>
    <RequestId>c9e3aa3e-e7d8-4d6b-a306-35f50b431a6f</RequestId>
  </ResponseMetadata>
</DescribeDBSecurityGroupsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBShardGroups

Describes existing Aurora Limitless Database DB shard groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBShardGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 298
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBShardGroupsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBShardGroupsResult>
    <DBShardGroups></DBShardGroups>
  </DescribeDBShardGroupsResult>
  <ResponseMetadata>
    <RequestId>6023f0a9-00d8-49f8-8094-199c9af97725</RequestId>
  </ResponseMetadata>
</DescribeDBShardGroupsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBSnapshotAttributes

Returns a list of DB snapshot attribute names and values for a manual DB snapshot.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSnapshotAttributes
&Version=2014-10-31
&DBSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8eec8c7e-ef65-4119-be44-c1f730fe18b3
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSnapshotNotFound</Code>
    <Message>DBSnapshot not found: example</Message>
  </Error>
  <RequestId>8eec8c7e-ef65-4119-be44-c1f730fe18b3</RequestId>
</ErrorResponse>
```

`404` `DBSnapshotNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBSnapshotTenantDatabases

Describes the tenant databases that exist in a DB snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSnapshotTenantDatabases
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 370
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBSnapshotTenantDatabasesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBSnapshotTenantDatabasesResult>
    <DBSnapshotTenantDatabases></DBSnapshotTenantDatabases>
  </DescribeDBSnapshotTenantDatabasesResult>
  <ResponseMetadata>
    <RequestId>94fd628b-8572-4db2-8897-ba866e49d30a</RequestId>
  </ResponseMetadata>
</DescribeDBSnapshotTenantDatabasesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeDBSnapshots

Returns information about DB snapshots.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSnapshots
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 286
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeDBSnapshotsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBSnapshotsResult>
    <DBSnapshots></DBSnapshots>
  </DescribeDBSnapshotsResult>
  <ResponseMetadata>
    <RequestId>5ce358ce-cfea-4acb-855b-f89eed4ea991</RequestId>
  </ResponseMetadata>
</DescribeDBSnapshotsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#4-describedbsnapshots) for a successful call.

### DescribeDBSubnetGroups

Returns a list of DBSubnetGroup descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSubnetGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2042
date: Thu, 03 Dec 2026 15:57:16 GMT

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
X-Amz-Date: 20261203T155716Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEngineDefaultClusterParameters
&Version=2014-10-31
&DBParameterGroupFamily=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 07d16812-7c9c-4a01-9c1f-9b18600e6ae9
content-length: 292
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ParameterGroupFamily example is not a valid parameter group family</Message>
  </Error>
  <RequestId>07d16812-7c9c-4a01-9c1f-9b18600e6ae9</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeEngineDefaultParameters

Returns the default engine and system parameter information for the specified database engine.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEngineDefaultParameters
&Version=2014-10-31
&DBParameterGroupFamily=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 07a95236-04b4-46d2-ab5d-55af20d7e15f
content-length: 292
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ParameterGroupFamily example is not a valid parameter group family</Message>
  </Error>
  <RequestId>07a95236-04b4-46d2-ab5d-55af20d7e15f</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeEventCategories

Displays a list of categories for all event source types, or, if specified, for a specified source type.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEventCategories
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 3874
date: Thu, 03 Dec 2026 15:57:16 GMT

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
X-Amz-Date: 20261203T155716Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEventSubscriptions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 336
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeEventSubscriptionsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeEventSubscriptionsResult>
    <EventSubscriptionsList></EventSubscriptionsList>
  </DescribeEventSubscriptionsResult>
  <ResponseMetadata>
    <RequestId>0f3a5f6b-bac7-429d-ac10-74851894fcee</RequestId>
  </ResponseMetadata>
</DescribeEventSubscriptionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeEvents

Returns events related to DB instances, DB clusters, DB parameter groups, DB security groups, DB snapshots, DB cluster snapshots, and RDS Proxies for the past 14 days.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1634
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeEventsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeEventsResult>
    <Events>
      <Event xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <SourceIdentifier>docs-demo-pg</SourceIdentifier>
        <SourceType>db-instance</SourceType>
        <Message>DB instance created</Message>
        <EventCategories>
          <EventCategory>creation</EventCategory>
        </EventCategories>
        <Date>2026-12-03T15:57:15.515Z</Date>
        <SourceArn>arn:aws:rds:us-east-1:000000000000:db:docs-demo-pg</SourceArn>
      </Event>
      <Event>
        <SourceIdentifier>docs-demo-pg-snap</SourceIdentifier>
        <SourceType>db-snapshot</SourceType>
        <Message>Creating manual snapshot</Message>
        <EventCategories>
          <EventCategory>creation</EventCategory>
        </EventCategories>
… (29 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeExportTasks

Returns information about a snapshot or cluster export to Amazon S3.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeExportTasks
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 286
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeExportTasksResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeExportTasksResult>
    <ExportTasks></ExportTasks>
  </DescribeExportTasksResult>
  <ResponseMetadata>
    <RequestId>7ccabda5-a671-470e-9dd7-f3f51f6348b9</RequestId>
  </ResponseMetadata>
</DescribeExportTasksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeGlobalClusters

Returns information about Aurora global database clusters.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeGlobalClusters
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 304
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeGlobalClustersResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeGlobalClustersResult>
    <GlobalClusters></GlobalClusters>
  </DescribeGlobalClustersResult>
  <ResponseMetadata>
    <RequestId>71adb060-6ff3-4f6a-87c4-f9aa6d8a5d3a</RequestId>
  </ResponseMetadata>
</DescribeGlobalClustersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeIntegrations

Describe one or more zero-ETL integrations with Amazon Redshift.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIntegrations
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 292
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeIntegrationsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeIntegrationsResult>
    <Integrations></Integrations>
  </DescribeIntegrationsResult>
  <ResponseMetadata>
    <RequestId>22f2fef4-9d84-42da-9cce-21c794489a32</RequestId>
  </ResponseMetadata>
</DescribeIntegrationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeOptionGroupOptions

Describes all available options for the specified engine.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeOptionGroupOptions
&Version=2014-10-31
&EngineName=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: da2e7bde-009a-4816-85a0-702dae1085ba
content-length: 308
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DescribeOptionGroupOptions is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>da2e7bde-009a-4816-85a0-702dae1085ba</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeOptionGroups

Describes the available option groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeOptionGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 17285
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeOptionGroupsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeOptionGroupsResult>
    <OptionGroupsList>
      <OptionGroup xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <OptionGroupName>default:db2-ae-11-5</OptionGroupName>
        <OptionGroupDescription>Default option group for db2-ae 11.5</OptionGroupDescription>
        <EngineName>db2-ae</EngineName>
        <MajorEngineVersion>11.5</MajorEngineVersion>
        <Options></Options>
        <AllowsVpcAndNonVpcInstanceMemberships>true</AllowsVpcAndNonVpcInstanceMemberships>
        <OptionGroupArn>arn:aws:rds:us-east-1:000000000000:og:default:db2-ae-11-5</OptionGroupArn>
      </OptionGroup>
      <OptionGroup>
        <OptionGroupName>default:db2-ae-12-1</OptionGroupName>
        <OptionGroupDescription>Default option group for db2-ae 12.1</OptionGroupDescription>
        <EngineName>db2-ae</EngineName>
        <MajorEngineVersion>12.1</MajorEngineVersion>
        <Options></Options>
        <AllowsVpcAndNonVpcInstanceMemberships>true</AllowsVpcAndNonVpcInstanceMemberships>
        <OptionGroupArn>arn:aws:rds:us-east-1:000000000000:og:default:db2-ae-12-1</OptionGroupArn>
… (331 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeOrderableDBInstanceOptions

Describes the orderable DB instance options for a specified DB engine.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeOrderableDBInstanceOptions
&Version=2014-10-31
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 832beeee-7427-4b1f-9849-e374325882b3
content-length: 243
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>832beeee-7427-4b1f-9849-e374325882b3</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribePendingMaintenanceActions

Returns a list of resources (for example, DB instances) that have at least one pending maintenance action.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePendingMaintenanceActions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 370
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribePendingMaintenanceActionsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribePendingMaintenanceActionsResult>
    <PendingMaintenanceActions></PendingMaintenanceActions>
  </DescribePendingMaintenanceActionsResult>
  <ResponseMetadata>
    <RequestId>d4b0174a-6f68-4bbd-b055-f1e0aa4df630</RequestId>
  </ResponseMetadata>
</DescribePendingMaintenanceActionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeReservedDBInstances

Returns information about reserved DB instances for this account, or about a specified reserved DB instance.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedDBInstances
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 334
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeReservedDBInstancesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeReservedDBInstancesResult>
    <ReservedDBInstances></ReservedDBInstances>
  </DescribeReservedDBInstancesResult>
  <ResponseMetadata>
    <RequestId>13ae2c9d-d826-439f-9fc4-d8e95e2aa421</RequestId>
  </ResponseMetadata>
</DescribeReservedDBInstancesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeReservedDBInstancesOfferings

Lists available reserved DB instance offerings.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedDBInstancesOfferings
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 63766
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeReservedDBInstancesOfferingsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeReservedDBInstancesOfferingsResult>
    <Marker>MzdlYTg5YjQtNGZhYi1hOTY5LWI2YWQtMGM5YzU5NzdlMzZh</Marker>
    <ReservedDBInstancesOfferings>
      <ReservedDBInstancesOffering xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <ReservedDBInstancesOfferingId>86a3283a-582d-c7c9-2a04-f73184adbf6e</ReservedDBInstancesOfferingId>
        <DBInstanceClass>db.t3.micro</DBInstanceClass>
        <Duration>31536000</Duration>
        <FixedPrice>50.04</FixedPrice>
        <UsagePrice>0.0</UsagePrice>
        <CurrencyCode>USD</CurrencyCode>
        <ProductDescription>aurora-mysql</ProductDescription>
        <OfferingType>Partial Upfront</OfferingType>
        <MultiAZ>false</MultiAZ>
        <RecurringCharges>
          <RecurringCharge>
            <RecurringChargeAmount>0.00571</RecurringChargeAmount>
            <RecurringChargeFrequency>Hourly</RecurringChargeFrequency>
          </RecurringCharge>
        </RecurringCharges>
… (1690 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeServerlessV2PlatformVersions

Describes the properties of specific platform versions for Aurora Serverless v2.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServerlessV2PlatformVersions
&Version=2014-10-31
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 2db6d3b0-dfb6-4bca-9f55-7380aaf9211e
content-length: 318
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DescribeServerlessV2PlatformVersions is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>2db6d3b0-dfb6-4bca-9f55-7380aaf9211e</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeSourceRegions

Returns a list of the source Amazon Web Services Regions where the current Amazon Web Services Region can create a read replica, copy a DB snapshot from, or replicate automated backups from.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSourceRegions
&Version=2014-10-31
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: de6a588f-acb8-4475-8ade-ca22a6809716
content-length: 303
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DescribeSourceRegions is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>de6a588f-acb8-4475-8ade-ca22a6809716</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeTenantDatabases

Describes the tenant databases in a DB instance that uses the multi-tenant configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTenantDatabases
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 310
date: Thu, 03 Dec 2026 15:57:16 GMT

<DescribeTenantDatabasesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeTenantDatabasesResult>
    <TenantDatabases></TenantDatabases>
  </DescribeTenantDatabasesResult>
  <ResponseMetadata>
    <RequestId>98588481-721a-4f04-9c20-f9eb6f2bbfd1</RequestId>
  </ResponseMetadata>
</DescribeTenantDatabasesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeValidDBInstanceModifications

You can call DescribeValidDBInstanceModifications to learn what modifications you can make to your DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeValidDBInstanceModifications
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f00e7491-94ce-4fac-b00d-5ec9f087dc4a
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>f00e7491-94ce-4fac-b00d-5ec9f087dc4a</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisableHttpEndpoint

Disables the HTTP endpoint for the specified DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableHttpEndpoint
&Version=2014-10-31
&ResourceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1b152e5d-02ed-446d-b399-efd6c822febe
content-length: 299
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid resource name: arn:aws:rds:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>1b152e5d-02ed-446d-b399-efd6c822febe</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DownloadDBLogFilePortion

Downloads all or a portion of the specified log file, up to 1 MB in size.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DownloadDBLogFilePortion
&Version=2014-10-31
&DBInstanceIdentifier=example
&LogFileName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2937e70f-ce84-4ff3-9a54-7d1ada6bbb94
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>2937e70f-ce84-4ff3-9a54-7d1ada6bbb94</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableHttpEndpoint

Enables the HTTP endpoint for the DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableHttpEndpoint
&Version=2014-10-31
&ResourceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a20d2f68-9f87-4b46-9fca-c836792688c1
content-length: 299
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid resource name: arn:aws:rds:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>a20d2f68-9f87-4b46-9fca-c836792688c1</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### FailoverDBCluster

Forces a failover for a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=FailoverDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 02118291-5607-4d84-97b8-59716da8d000
content-length: 295
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>The source cluster could not be found or cannot be accessed: example</Message>
  </Error>
  <RequestId>02118291-5607-4d84-97b8-59716da8d000</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### FailoverGlobalCluster

Promotes the specified secondary DB cluster to be the primary DB cluster in the global database cluster to fail over or switch over a global database.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 113
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=FailoverGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
&TargetDbClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ae34f304-279f-4383-bec5-d622439f2358
content-length: 275
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalClusterNotFoundFault</Code>
    <Message>Global cluster &apos;example&apos; not found</Message>
  </Error>
  <RequestId>ae34f304-279f-4383-bec5-d622439f2358</RequestId>
</ErrorResponse>
```

`404` `GlobalClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListTagsForResource

Lists all tags on an Amazon RDS resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTagsForResource
&Version=2014-10-31
&ResourceName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f6aa3548-247f-4c57-90e4-2202490bd472
content-length: 256
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid resource name: example</Message>
  </Error>
  <RequestId>f6aa3548-247f-4c57-90e4-2202490bd472</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyActivityStream

Changes the audit policy state of a database activity stream to either locked (default) or unlocked.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyActivityStream
&Version=2014-10-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0c5cb03b-f05b-415c-996a-2b58a5f31896
content-length: 291
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter ResourceArn must be provided and must not be blank.</Message>
  </Error>
  <RequestId>0c5cb03b-f05b-415c-996a-2b58a5f31896</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyCertificates

Override the system-default Secure Sockets Layer/Transport Layer Security (SSL/TLS) certificate for Amazon RDS for new DB instances, or remove the override.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCertificates
&Version=2014-10-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c38d2d9b-4738-4fa7-8dce-d8b92c3ae5ff
content-length: 388
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Specify either CertificateIdentifier, to override the default certificate for new DB instances, or RemoveCustomerOverride, to remove an override that is set</Message>
  </Error>
  <RequestId>c38d2d9b-4738-4fa7-8dce-d8b92c3ae5ff</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyCurrentDBClusterCapacity

Set the capacity of an Aurora Serverless v1 DB cluster to a specific value.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCurrentDBClusterCapacity
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 322f136f-ae89-4efa-8855-25541e5c887c
content-length: 255
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster example not found.</Message>
  </Error>
  <RequestId>322f136f-ae89-4efa-8855-25541e5c887c</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyCustomDBEngineVersion

Modifies the status of a custom engine version (CEV).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCustomDBEngineVersion
&Version=2014-10-31
&Engine=example
&EngineVersion=example
```

```http
HTTP/1.1 403 Forbidden
content-type: text/xml
x-amzn-requestid: 94f68052-d823-4031-bf19-30566cc38a2f
content-length: 318
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>The custom engine version you requested may not exist or you don&apos;t have the required permission.</Message>
  </Error>
  <RequestId>94f68052-d823-4031-bf19-30566cc38a2f</RequestId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ModifyDBCapacityReservation

Modifies a DB capacity reservation.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBCapacityReservation
&Version=2014-10-31
&DBCapacityReservationIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 156dcf6b-8452-43c5-bc58-f8f1982fb9da
content-length: 263
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>No modifications were requested</Message>
  </Error>
  <RequestId>156dcf6b-8452-43c5-bc58-f8f1982fb9da</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyDBCluster

Modifies the settings of an Amazon Aurora DB cluster or a Multi-AZ DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 9c810389-f32a-4edb-a5e8-19c56113403e
content-length: 246
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster not found</Message>
  </Error>
  <RequestId>9c810389-f32a-4edb-a5e8-19c56113403e</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDBClusterEndpoint

Modifies the properties of an endpoint in an Amazon Aurora DB cluster.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBClusterEndpoint
&Version=2014-10-31
&DBClusterEndpointIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7b362896-b338-45e5-b004-093f710c4948
content-length: 263
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>No modifications were requested</Message>
  </Error>
  <RequestId>7b362896-b338-45e5-b004-093f710c4948</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyDBClusterParameterGroup

Modifies the parameters of a DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBClusterParameterGroup
&Version=2014-10-31
&DBClusterParameterGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d5642513-b3d1-4c0c-9593-621282b9a8a1
content-length: 258
date: Thu, 03 Dec 2026 15:57:16 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Please specify a value for parameter &apos;parameters&apos;.</Message>
  </Error>
  <RequestId>d5642513-b3d1-4c0c-9593-621282b9a8a1</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyDBClusterSnapshotAttribute

Adds an attribute and values to, or removes an attribute and values from, a manual DB cluster snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBClusterSnapshotAttribute
&Version=2014-10-31
&DBClusterSnapshotIdentifier=example
&AttributeName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 66e40e95-3205-4b41-9ed4-06df8c87eaab
content-length: 320
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationException</Code>
    <Message>invalid value &apos;example&apos; for AttributeName: the only valid value is &apos;restore&apos;</Message>
  </Error>
  <RequestId>66e40e95-3205-4b41-9ed4-06df8c87eaab</RequestId>
</ErrorResponse>
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ModifyDBInstance

Modifies settings for a DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d0880efe-741b-4b81-aa01-a4ca9300be2a
content-length: 253
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DB instance not found: example</Message>
  </Error>
  <RequestId>d0880efe-741b-4b81-aa01-a4ca9300be2a</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDBParameterGroup

Modifies the parameters of a DB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBParameterGroup
&Version=2014-10-31
&DBParameterGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5a87c4b7-0dcc-4b69-a8cf-f6ea81eb12d6
content-length: 258
date: Thu, 03 Dec 2026 15:57:16 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Please specify a value for parameter &apos;parameters&apos;.</Message>
  </Error>
  <RequestId>5a87c4b7-0dcc-4b69-a8cf-f6ea81eb12d6</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyDBProxy

Changes the settings for an existing DB proxy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBProxy
&Version=2014-10-31
&DBProxyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d535fbd6-ed5e-4c1b-b7e1-05731658d754
content-length: 263
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyNotFoundFault</Code>
    <Message>DBProxy &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>d535fbd6-ed5e-4c1b-b7e1-05731658d754</RequestId>
</ErrorResponse>
```

`404` `DBProxyNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDBProxyEndpoint

Changes the settings for an existing DB proxy endpoint.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBProxyEndpoint
&Version=2014-10-31
&DBProxyEndpointName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b291113c-b47a-4589-97cf-3147ee85d2b0
content-length: 279
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyEndpointNotFoundFault</Code>
    <Message>DBProxyEndpoint &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>b291113c-b47a-4589-97cf-3147ee85d2b0</RequestId>
</ErrorResponse>
```

`404` `DBProxyEndpointNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDBProxyTargetGroup

Modifies the properties of a DBProxyTargetGroup .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBProxyTargetGroup
&Version=2014-10-31
&TargetGroupName=example
&DBProxyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 41616a93-0d38-4af6-b38c-87fd60e7ba1d
content-length: 263
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyNotFoundFault</Code>
    <Message>DBProxy &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>41616a93-0d38-4af6-b38c-87fd60e7ba1d</RequestId>
</ErrorResponse>
```

`404` `DBProxyNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDBRecommendation

Updates the recommendation status and recommended action status for the specified recommendation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBRecommendation
&Version=2014-10-31
&RecommendationId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 6d761666-d4e5-445a-b1b9-31b3e9ba998f
content-length: 304
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation ModifyDBRecommendation is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>6d761666-d4e5-445a-b1b9-31b3e9ba998f</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ModifyDBShardGroup

Modifies the settings of an Aurora Limitless Database DB shard group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBShardGroup
&Version=2014-10-31
&DBShardGroupIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d5e69291-0f82-4975-8c12-4c5d748e8ea8
content-length: 310
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBShardGroupNotFound</Code>
    <Message>The DB shard group with requested identifier in requested account doesn&apos;t exist.</Message>
  </Error>
  <RequestId>d5e69291-0f82-4975-8c12-4c5d748e8ea8</RequestId>
</ErrorResponse>
```

`404` `DBShardGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDBSnapshot

Updates a manual DB snapshot with a new engine version.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBSnapshot
&Version=2014-10-31
&DBSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b6a474ce-b3b9-4770-a76d-fba634cf7d87
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSnapshotNotFound</Code>
    <Message>DBSnapshot not found: example</Message>
  </Error>
  <RequestId>b6a474ce-b3b9-4770-a76d-fba634cf7d87</RequestId>
</ErrorResponse>
```

`404` `DBSnapshotNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDBSnapshotAttribute

Adds an attribute and values to, or removes an attribute and values from, a manual DB snapshot.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBSnapshotAttribute
&Version=2014-10-31
&DBSnapshotIdentifier=example
&AttributeName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d0cf4beb-2f57-4c1b-b6a4-dbba635af617
content-length: 320
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationException</Code>
    <Message>invalid value &apos;example&apos; for AttributeName: the only valid value is &apos;restore&apos;</Message>
  </Error>
  <RequestId>d0cf4beb-2f57-4c1b-b6a4-dbba635af617</RequestId>
</ErrorResponse>
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ModifyDBSubnetGroup

Modifies an existing DB subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBSubnetGroup
&Version=2014-10-31
&DBSubnetGroupName=example
&SubnetIds.SubnetIdentifier.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: dff92083-b4f1-4507-b073-27783b801fa5
content-length: 323
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidSubnet</Code>
    <Message>&apos;example&apos; is not an EC2 subnet id (expected subnet- followed by 8 or 17 hexadecimal characters)</Message>
  </Error>
  <RequestId>dff92083-b4f1-4507-b073-27783b801fa5</RequestId>
</ErrorResponse>
```

`400` `InvalidSubnet`.

### ModifyEventSubscription

Modifies an existing RDS event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyEventSubscription
&Version=2014-10-31
&SubscriptionName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 699c6def-5ef5-40a1-8576-84f0157f513f
content-length: 262
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SubscriptionNotFound</Code>
    <Message>Event Subscription example not found.</Message>
  </Error>
  <RequestId>699c6def-5ef5-40a1-8576-84f0157f513f</RequestId>
</ErrorResponse>
```

`404` `SubscriptionNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyGlobalCluster

Modifies a setting for an Amazon Aurora global database cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 22d3993f-8b8b-4285-908d-18108f4241cb
content-length: 275
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalClusterNotFoundFault</Code>
    <Message>Global cluster &apos;example&apos; not found</Message>
  </Error>
  <RequestId>22d3993f-8b8b-4285-908d-18108f4241cb</RequestId>
</ErrorResponse>
```

`404` `GlobalClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyIntegration

Modifies a zero-ETL integration with Amazon Redshift.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIntegration
&Version=2014-10-31
&IntegrationIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7717ca2d-876b-4f8a-89eb-a969b567903f
content-length: 263
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>No modifications were requested</Message>
  </Error>
  <RequestId>7717ca2d-876b-4f8a-89eb-a969b567903f</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyOptionGroup

Modifies an existing option group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyOptionGroup
&Version=2014-10-31
&OptionGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c043ff16-5d0b-4e7d-9839-6a958ceec4f9
content-length: 282
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>At least one option must be added, modified, or removed.</Message>
  </Error>
  <RequestId>c043ff16-5d0b-4e7d-9839-6a958ceec4f9</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyTenantDatabase

Modifies an existing tenant database in a DB instance.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTenantDatabase
&Version=2014-10-31
&DBInstanceIdentifier=example
&TenantDBName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: fff804ad-ed3c-48a2-a299-85f2ac5c1abe
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>fff804ad-ed3c-48a2-a299-85f2ac5c1abe</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PromoteReadReplica

Promotes a read replica DB instance to a standalone DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PromoteReadReplica
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a4850430-7e37-46a8-8344-4863173b9c89
content-length: 253
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DB Instance not found: example</Message>
  </Error>
  <RequestId>a4850430-7e37-46a8-8344-4863173b9c89</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PromoteReadReplicaDBCluster

Promotes a read replica DB cluster to a standalone DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PromoteReadReplicaDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1627706e-f6e5-42b5-a034-380c3dca138b
content-length: 295
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>The source cluster could not be found or cannot be accessed: example</Message>
  </Error>
  <RequestId>1627706e-f6e5-42b5-a034-380c3dca138b</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PurchaseReservedDBInstancesOffering

Purchases a reserved DB instance offering.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PurchaseReservedDBInstancesOffering
&Version=2014-10-31
&ReservedDBInstancesOfferingId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e8f0a6fb-3fe4-4a9c-bc5e-3175839d38bb
content-length: 283
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ReservedDBInstanceOfferingId must be in valid UUID format</Message>
  </Error>
  <RequestId>e8f0a6fb-3fe4-4a9c-bc5e-3175839d38bb</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RebootDBCluster

You might need to reboot your DB cluster, usually for maintenance reasons.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebootDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 63503fe6-bc13-454a-9709-c4a025647542
content-length: 295
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>The source cluster could not be found or cannot be accessed: example</Message>
  </Error>
  <RequestId>63503fe6-bc13-454a-9709-c4a025647542</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RebootDBInstance

You might need to reboot your DB instance, usually for maintenance reasons.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebootDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 57c231a6-659c-457f-abbf-63ff354c5761
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>57c231a6-659c-457f-abbf-63ff354c5761</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RebootDBShardGroup

You might need to reboot your DB shard group, usually for maintenance reasons.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebootDBShardGroup
&Version=2014-10-31
&DBShardGroupIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2e4f0cbd-ccfb-4435-8622-65fdc1dccb7f
content-length: 272
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBShardGroupNotFound</Code>
    <Message>DB shard group not found or can not be accessed</Message>
  </Error>
  <RequestId>2e4f0cbd-ccfb-4435-8622-65fdc1dccb7f</RequestId>
</ErrorResponse>
```

`404` `DBShardGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RegisterDBProxyTargets

Associate one or more DBProxyTarget data structures with a DBProxyTargetGroup .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterDBProxyTargets
&Version=2014-10-31
&DBProxyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c55bd3dc-3fce-464d-a077-c6e645d5ec66
content-length: 277
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Missing DB instance or DB cluster identifier.</Message>
  </Error>
  <RequestId>c55bd3dc-3fce-464d-a077-c6e645d5ec66</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RemoveFromGlobalCluster

Detaches an Aurora secondary cluster from an Aurora global database cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveFromGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
&DbClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 9bc2e5f2-c4f5-434e-b063-2b6a85a12b25
content-length: 275
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalClusterNotFoundFault</Code>
    <Message>Global cluster &apos;example&apos; not found</Message>
  </Error>
  <RequestId>9bc2e5f2-c4f5-434e-b063-2b6a85a12b25</RequestId>
</ErrorResponse>
```

`404` `GlobalClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveRoleFromDBCluster

Removes the asssociation of an Amazon Web Services Identity and Access Management (IAM) role from a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveRoleFromDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
&RoleArn=example0000000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0258700d-ec1f-4ebf-9aeb-81a8d134152d
content-length: 401
date: Thu, 03 Dec 2026 15:57:16 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>1 validation error detected: Value &apos;example0000000000000&apos; at &apos;roleArn&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:iam::[0-9]*:role/.*</Message>
  </Error>
  <RequestId>0258700d-ec1f-4ebf-9aeb-81a8d134152d</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RemoveRoleFromDBInstance

Disassociates an Amazon Web Services Identity and Access Management (IAM) role from a DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveRoleFromDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
&RoleArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&FeatureName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4ddccf29-bffd-46db-8a7a-8b4e2ace338b
content-length: 294
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid Role ARN: arn:aws:rds:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>4ddccf29-bffd-46db-8a7a-8b4e2ace338b</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RemoveSourceIdentifierFromSubscription

Removes a source identifier from an existing RDS event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveSourceIdentifierFromSubscription
&Version=2014-10-31
&SubscriptionName=example
&SourceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ded766d8-3e82-46f7-a319-a88ba8e86796
content-length: 262
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SubscriptionNotFound</Code>
    <Message>Event Subscription example not found.</Message>
  </Error>
  <RequestId>ded766d8-3e82-46f7-a319-a88ba8e86796</RequestId>
</ErrorResponse>
```

`404` `SubscriptionNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveTagsFromResource

Removes metadata tags from an Amazon RDS resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTagsFromResource
&Version=2014-10-31
&ResourceName=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b21b2d57-c44c-4330-bb92-fe62539f5ead
content-length: 256
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid resource name: example</Message>
  </Error>
  <RequestId>b21b2d57-c44c-4330-bb92-fe62539f5ead</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ResetDBClusterParameterGroup

Modifies the parameters of a DB cluster parameter group to the default value.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetDBClusterParameterGroup
&Version=2014-10-31
&DBClusterParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0798f4d6-3d17-49a8-b032-6ae8e710cc1a
content-length: 271
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBClusterParameterGroup not found: example</Message>
  </Error>
  <RequestId>0798f4d6-3d17-49a8-b032-6ae8e710cc1a</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ResetDBParameterGroup

Modifies the parameters of a DB parameter group to the engine/system default value.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetDBParameterGroup
&Version=2014-10-31
&DBParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: de915264-8284-49d2-a775-dec8db8000de
content-length: 264
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBParameterGroup not found: example</Message>
  </Error>
  <RequestId>de915264-8284-49d2-a775-dec8db8000de</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RestoreDBClusterFromS3

Creates an Amazon Aurora DB cluster from MySQL data stored in an Amazon S3 bucket.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 266
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreDBClusterFromS3
&Version=2014-10-31
&DBClusterIdentifier=example
&Engine=example
&MasterUsername=example
&SourceEngine=example
&SourceEngineVersion=example
&S3BucketName=example
&S3IngestionRoleArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f284b00f-7c78-4fad-8825-8f791088d06a
content-length: 295
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>You can&apos;t restore to example from an S3 backup of example.</Message>
  </Error>
  <RequestId>f284b00f-7c78-4fad-8825-8f791088d06a</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RestoreDBClusterFromSnapshot

Creates a new DB cluster from a DB snapshot or DB cluster snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreDBClusterFromSnapshot
&Version=2014-10-31
&DBClusterIdentifier=example
&SnapshotIdentifier=example
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2c97c21e-537b-4cf3-9cb9-5cfcf00ea016
content-length: 243
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>2c97c21e-537b-4cf3-9cb9-5cfcf00ea016</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RestoreDBClusterToPointInTime

Restores a DB cluster to an arbitrary point in time.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreDBClusterToPointInTime
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2587df05-a30d-4303-a0d4-729aaffc1119
content-length: 362
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>either SourceDBClusterIdentifier or SourceDbClusterResourceId must be specified: a point-in-time restore reads a source DB cluster</Message>
  </Error>
  <RequestId>2587df05-a30d-4303-a0d4-729aaffc1119</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RestoreDBInstanceFromDBSnapshot

Creates a new DB instance from a DB snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreDBInstanceFromDBSnapshot
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 06743711-9535-47cc-b06b-b962c52b7eca
content-length: 324
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>DBSnapshotIdentifier must be specified when DBClusterSnapshotIdentifier isn&apos;t specified</Message>
  </Error>
  <RequestId>06743711-9535-47cc-b06b-b962c52b7eca</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RestoreDBInstanceFromS3

Amazon Relational Database Service (Amazon RDS) supports importing MySQL databases by using backup files.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 269
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreDBInstanceFromS3
&Version=2014-10-31
&DBInstanceIdentifier=example
&DBInstanceClass=example
&Engine=example
&SourceEngine=example
&SourceEngineVersion=example
&S3BucketName=example
&S3IngestionRoleArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 81a0e1b6-9427-4518-ab09-8a6d69cdd748
content-length: 295
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>You can&apos;t restore to example from an S3 backup of example.</Message>
  </Error>
  <RequestId>81a0e1b6-9427-4518-ab09-8a6d69cdd748</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RestoreDBInstanceToPointInTime

Restores a DB instance to an arbitrary point in time.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreDBInstanceToPointInTime
&Version=2014-10-31
&TargetDBInstanceIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 44ab34a9-28c2-4ebd-b00f-aba457a1ec65
content-length: 313
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>If UseLatestRestoreTime is not true, the RestoreTime parameter must be specified.</Message>
  </Error>
  <RequestId>44ab34a9-28c2-4ebd-b00f-aba457a1ec65</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RevokeDBSecurityGroupIngress

Revokes ingress from a DBSecurityGroup for previously authorized IP ranges or EC2 or VPC security groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeDBSecurityGroupIngress
&Version=2014-10-31
&DBSecurityGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 66c7e90c-1d62-4d98-a17f-18146fe54546
content-length: 262
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSecurityGroupNotFound</Code>
    <Message>DBSecurityGroup not found: example</Message>
  </Error>
  <RequestId>66c7e90c-1d62-4d98-a17f-18146fe54546</RequestId>
</ErrorResponse>
```

`404` `DBSecurityGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StartActivityStream

Starts a database activity stream to monitor activity on the database.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartActivityStream
&Version=2014-10-31
&ResourceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Mode=sync
&KmsKeyId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 60973f51-2367-4f5f-b4ab-948678b9aa4b
content-length: 336
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>KMSKeyNotAccessibleFault</Code>
    <Message>The specified KMS key [example] does not exist, is not enabled or you do not have permissions to access it.</Message>
  </Error>
  <RequestId>60973f51-2367-4f5f-b4ab-948678b9aa4b</RequestId>
</ErrorResponse>
```

`400` `KMSKeyNotAccessibleFault`.

### StartDBCluster

Starts an Amazon Aurora DB cluster that was stopped using the Amazon Web Services console, the stop-db-cluster CLI command, or the StopDBCluster operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a4903dc8-2242-4f0e-b1fd-62d561f9c4cd
content-length: 255
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster example not found.</Message>
  </Error>
  <RequestId>a4903dc8-2242-4f0e-b1fd-62d561f9c4cd</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StartDBInstance

Starts an Amazon RDS DB instance that was stopped using the Amazon Web Services console, the stop-db-instance CLI command, or the StopDBInstance operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 41c1954f-dca1-436c-aaf7-88d2410920ef
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance example not found.</Message>
  </Error>
  <RequestId>41c1954f-dca1-436c-aaf7-88d2410920ef</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StartDBInstanceAutomatedBackupsReplication

Enables replication of automated backups to a different Amazon Web Services Region.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartDBInstanceAutomatedBackupsReplication
&Version=2014-10-31
&SourceDBInstanceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b98c892f-f12a-42be-8475-85cad55c6934
content-length: 351
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter SourceDBInstanceArn must name the ARN of a DB instance; got arn:aws:rds:us-east-1:000000000000:example/example.</Message>
  </Error>
  <RequestId>b98c892f-f12a-42be-8475-85cad55c6934</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### StartExportTask

Starts an export of DB snapshot or DB cluster data to Amazon S3.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 255
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartExportTask
&Version=2014-10-31
&ExportTaskIdentifier=example
&SourceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&S3BucketName=example
&IamRoleArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&KmsKeyId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3c6ede68-a04e-4bd1-a4dd-b5a499440861
content-length: 283
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>KMSKeyNotAccessibleFault</Code>
    <Message>The KMS key example doesn&apos;t exist or is disabled.</Message>
  </Error>
  <RequestId>3c6ede68-a04e-4bd1-a4dd-b5a499440861</RequestId>
</ErrorResponse>
```

`400` `KMSKeyNotAccessibleFault`.

### StopActivityStream

Stops a database activity stream that was started using the Amazon Web Services console, the start-activity-stream CLI command, or the StartActivityStream operation.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopActivityStream
&Version=2014-10-31
&ResourceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 19e185e7-e84e-4626-8b98-35dd20b37f6d
content-length: 299
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid resource name: arn:aws:rds:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>19e185e7-e84e-4626-8b98-35dd20b37f6d</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### StopDBCluster

Stops an Amazon Aurora DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: da0508bc-2791-4137-9573-91964ba86430
content-length: 255
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster example not found.</Message>
  </Error>
  <RequestId>da0508bc-2791-4137-9573-91964ba86430</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StopDBInstance

Stops an Amazon RDS DB instance temporarily.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4e3d2c7d-a8be-4e9f-9f5e-4b28d0058b52
content-length: 252
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance example not found.</Message>
  </Error>
  <RequestId>4e3d2c7d-a8be-4e9f-9f5e-4b28d0058b52</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StopDBInstanceAutomatedBackupsReplication

Stops automated backup replication for a DB instance.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopDBInstanceAutomatedBackupsReplication
&Version=2014-10-31
&SourceDBInstanceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6e3c8068-c816-440c-9da1-209eafae8bfc
content-length: 351
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter SourceDBInstanceArn must name the ARN of a DB instance; got arn:aws:rds:us-east-1:000000000000:example/example.</Message>
  </Error>
  <RequestId>6e3c8068-c816-440c-9da1-209eafae8bfc</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### SwitchoverBlueGreenDeployment

Switches over a blue/green deployment.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SwitchoverBlueGreenDeployment
&Version=2014-10-31
&BlueGreenDeploymentIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1c962ed4-c63f-48bb-93a0-b9e49506591c
content-length: 275
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid blue-green deployment identifier: example</Message>
  </Error>
  <RequestId>1c962ed4-c63f-48bb-93a0-b9e49506591c</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### SwitchoverGlobalCluster

Switches over the specified secondary DB cluster to be the new primary DB cluster in the global database cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SwitchoverGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
&TargetDbClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 90a9b3ad-d4e2-44b6-a9bf-1ad8905d347b
content-length: 275
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalClusterNotFoundFault</Code>
    <Message>Global cluster &apos;example&apos; not found</Message>
  </Error>
  <RequestId>90a9b3ad-d4e2-44b6-a9bf-1ad8905d347b</RequestId>
</ErrorResponse>
```

`404` `GlobalClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SwitchoverReadReplica

Switches over an Oracle standby database in an Oracle Data Guard environment, making it the new primary database.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155716Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SwitchoverReadReplica
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 9c9cb504-4009-4ece-b7ee-66d15233bfb8
content-length: 266
date: Thu, 03 Dec 2026 15:57:16 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>The DB instance wasn&apos;t found: example.</Message>
  </Error>
  <RequestId>9c9cb504-4009-4ece-b7ee-66d15233bfb8</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/rds/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with a form-encoded body: `Action` names the operation, `Version` the API version, and every input member is a flattened key such as `Tags.member.1.Key`.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon Relational Database Service answers in AWS: XML wrapped in `<OperationResponse><OperationResult>`. Errors captured on this page are an XML document rooted at `<ErrorResponse>`.

### Local endpoints

Where AWS returns a regional hostname, the emulator returns a local address: the DB instance endpoint (`DescribeDBInstances` → `Endpoint`) is `127.0.0.1:<port>`, a port the emulator opened for that resource. Those addresses are local to the emulator; the [Docker setup](README.md#running-the-emulator-in-docker) publishes only port 9297, so from your machine only the API endpoint is reachable.
