# Amazon Relational Database Service

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `RDS`
- **sigv4 signing name:** `rds`
- **Endpoint prefix:** `rds`
- **ARN namespace:** `rds`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `rds`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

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
X-Amz-Date: 20261216T095817Z
Content-Length: 225
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
content-length: 5101
date: Wed, 16 Dec 2026 09:58:17 GMT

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
        <Port>38155</Port>
        <HostedZoneId>Z2R2ITUGPM61AM</HostedZoneId>
      </Endpoint>
      <AllocatedStorage>20</AllocatedStorage>
      <InstanceCreateTime>2026-12-16T09:58:17.690357Z</InstanceCreateTime>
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
… (84 more lines)
```

### 2. DescribeDBInstances

Poll until `available`. The endpoint is then a local address and port (`127.0.0.1:<port>`) that the emulator opened for the instance.

*The emulator was asked 2 times, about two seconds apart; the last exchange is shown.*

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095817Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBInstances
&Version=2014-10-31
&DBInstanceIdentifier=docs-demo-pg
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 5140
date: Wed, 16 Dec 2026 09:58:17 GMT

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
          <Port>38155</Port>
          <HostedZoneId>Z2R2ITUGPM61AM</HostedZoneId>
        </Endpoint>
        <AllocatedStorage>20</AllocatedStorage>
        <InstanceCreateTime>2026-12-16T09:58:17.690357Z</InstanceCreateTime>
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
… (86 more lines)
```

### 3. CreateDBSnapshot

A manual snapshot starts in `creating`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 115
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBSnapshot
&Version=2014-10-31
&DBSnapshotIdentifier=docs-demo-pg-snap
&DBInstanceIdentifier=docs-demo-pg
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1574
date: Wed, 16 Dec 2026 09:58:18 GMT

<CreateDBSnapshotResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <CreateDBSnapshotResult>
    <DBSnapshot xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <DBSnapshotIdentifier>docs-demo-pg-snap</DBSnapshotIdentifier>
      <DBInstanceIdentifier>docs-demo-pg</DBInstanceIdentifier>
      <SnapshotCreateTime>2026-12-16T09:58:18.238492Z</SnapshotCreateTime>
      <Engine>postgres</Engine>
      <AllocatedStorage>20</AllocatedStorage>
      <Status>creating</Status>
      <Port>5432</Port>
      <AvailabilityZone>us-east-1a</AvailabilityZone>
      <VpcId>vpc-bcb2053b5ea151bab</VpcId>
      <InstanceCreateTime>2026-12-16T09:58:17.690357Z</InstanceCreateTime>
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
      <IAMDatabaseAuthenticationEnabled>false</IAMDatabaseAuthenticationEnabled>
      <DbiResourceId>db-OM2AD8DYBSIJAL679SPS7Z476Z</DbiResourceId>
      <TagList></TagList>
      <SnapshotTarget>region</SnapshotTarget>
      <MultiTenant>false</MultiTenant>
      <DedicatedLogVolume>false</DedicatedLogVolume>
    </DBSnapshot>
  </CreateDBSnapshotResult>
  <ResponseMetadata>
    <RequestId>9a0dc5a6-73f9-423a-9b82-4925e089db5e</RequestId>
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
X-Amz-Date: 20261216T095818Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSnapshots
&Version=2014-10-31
&DBSnapshotIdentifier=docs-demo-pg-snap
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1613
date: Wed, 16 Dec 2026 09:58:18 GMT

<DescribeDBSnapshotsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBSnapshotsResult>
    <DBSnapshots>
      <DBSnapshot xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <DBSnapshotIdentifier>docs-demo-pg-snap</DBSnapshotIdentifier>
        <DBInstanceIdentifier>docs-demo-pg</DBInstanceIdentifier>
        <SnapshotCreateTime>2026-12-16T09:58:18.238492Z</SnapshotCreateTime>
        <Engine>postgres</Engine>
        <AllocatedStorage>20</AllocatedStorage>
        <Status>creating</Status>
        <Port>5432</Port>
        <AvailabilityZone>us-east-1a</AvailabilityZone>
        <VpcId>vpc-bcb2053b5ea151bab</VpcId>
        <InstanceCreateTime>2026-12-16T09:58:17.690357Z</InstanceCreateTime>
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
        <IAMDatabaseAuthenticationEnabled>false</IAMDatabaseAuthenticationEnabled>
        <DbiResourceId>db-OM2AD8DYBSIJAL679SPS7Z476Z</DbiResourceId>
        <TagList></TagList>
        <SnapshotTarget>region</SnapshotTarget>
        <MultiTenant>false</MultiTenant>
        <DedicatedLogVolume>false</DedicatedLogVolume>
      </DBSnapshot>
    </DBSnapshots>
  </DescribeDBSnapshotsResult>
  <ResponseMetadata>
    <RequestId>2fa75b8b-fb7d-4b64-aefd-87a71d5dcd70</RequestId>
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
X-Amz-Date: 20261216T095818Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=docs-demo-pg
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 85f25318-99ce-4ef6-b1e1-0a86ae92b7cf
content-length: 308
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>FinalDBSnapshotIdentifier is required unless SkipFinalSnapshot is specified.</Message>
  </Error>
  <RequestId>85f25318-99ce-4ef6-b1e1-0a86ae92b7cf</RequestId>
</ErrorResponse>
```

### 6. DeleteDBInstance

Skipping the final snapshot deletes the instance.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=docs-demo-pg
&SkipFinalSnapshot=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 5104
date: Wed, 16 Dec 2026 09:58:18 GMT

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
        <Port>38155</Port>
        <HostedZoneId>Z2R2ITUGPM61AM</HostedZoneId>
      </Endpoint>
      <AllocatedStorage>20</AllocatedStorage>
      <InstanceCreateTime>2026-12-16T09:58:17.690357Z</InstanceCreateTime>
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

### 7. DeleteDBSnapshot

Manual snapshots outlive their instance and are deleted on their own.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBSnapshot
&Version=2014-10-31
&DBSnapshotIdentifier=docs-demo-pg-snap
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1614
date: Wed, 16 Dec 2026 09:58:18 GMT

<DeleteDBSnapshotResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DeleteDBSnapshotResult>
    <DBSnapshot xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <DBSnapshotIdentifier>docs-demo-pg-snap</DBSnapshotIdentifier>
      <DBInstanceIdentifier>docs-demo-pg</DBInstanceIdentifier>
      <SnapshotCreateTime>2026-12-16T09:58:18.238492Z</SnapshotCreateTime>
      <Engine>postgres</Engine>
      <AllocatedStorage>20</AllocatedStorage>
      <Status>deleted</Status>
      <Port>5432</Port>
      <AvailabilityZone>us-east-1a</AvailabilityZone>
      <VpcId>vpc-bcb2053b5ea151bab</VpcId>
      <InstanceCreateTime>2026-12-16T09:58:17.690357Z</InstanceCreateTime>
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
      <IAMDatabaseAuthenticationEnabled>false</IAMDatabaseAuthenticationEnabled>
      <ProcessorFeatures></ProcessorFeatures>
      <DbiResourceId>db-OM2AD8DYBSIJAL679SPS7Z476Z</DbiResourceId>
      <TagList></TagList>
      <SnapshotTarget>region</SnapshotTarget>
      <MultiTenant>false</MultiTenant>
      <DedicatedLogVolume>false</DedicatedLogVolume>
    </DBSnapshot>
  </DeleteDBSnapshotResult>
  <ResponseMetadata>
    <RequestId>fac0874b-8fd2-4412-87ea-36c924d996e4</RequestId>
  </ResponseMetadata>
</DeleteDBSnapshotResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 168 operations, 39 accepted the placeholder call, 1 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.1285* answered `501` in 1.0.1031. Operations marked *Implemented as of emulator 1.0.1031* answered `501` in 1.0.629. Operations marked *Implemented as of emulator 1.0.629* answered `501` in 1.0.595. Operations marked *Implemented as of emulator 1.0.595* answered `501` in 1.0.385 and were captured again on 2026-11-24.

### AddRoleToDBCluster

Associates an Identity and Access Management (IAM) role with a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddRoleToDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
&RoleArn=example0000000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 523513f0-5801-47d8-9c43-c99e7e2cd7bf
content-length: 401
date: Wed, 16 Dec 2026 09:58:18 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>1 validation error detected: Value &apos;example0000000000000&apos; at &apos;roleArn&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:iam::[0-9]*:role/.*</Message>
  </Error>
  <RequestId>523513f0-5801-47d8-9c43-c99e7e2cd7bf</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AddRoleToDBInstance

Associates an Amazon Web Services Identity and Access Management (IAM) role with a DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 165
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddRoleToDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
&RoleArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&FeatureName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: eb1e3640-76a1-4b86-8e3d-634fb819f583
content-length: 294
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid Role ARN: arn:aws:rds:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>eb1e3640-76a1-4b86-8e3d-634fb819f583</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AddSourceIdentifierToSubscription

Adds a source identifier to an existing RDS event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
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
x-amzn-requestid: 6fa0ded8-8b24-49b4-834d-dcdb5b7781a2
content-length: 262
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SubscriptionNotFound</Code>
    <Message>Event Subscription example not found.</Message>
  </Error>
  <RequestId>6fa0ded8-8b24-49b4-834d-dcdb5b7781a2</RequestId>
</ErrorResponse>
```

`404` `SubscriptionNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AddTagsToResource

Adds metadata tags to an Amazon RDS resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTagsToResource
&Version=2014-10-31
&ResourceName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b3ce4f7d-332d-4950-b2e5-7d4ba565c3ca
content-length: 252
date: Wed, 16 Dec 2026 09:58:18 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Please specify a value for parameter &apos;tags&apos;.</Message>
  </Error>
  <RequestId>b3ce4f7d-332d-4950-b2e5-7d4ba565c3ca</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ApplyPendingMaintenanceAction

Applies a pending maintenance action to a resource (for example, to a DB instance).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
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
x-amzn-requestid: 434775d8-7778-4754-9467-422a3b8f3298
content-length: 251
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Unknown resource: example</Message>
  </Error>
  <RequestId>434775d8-7778-4754-9467-422a3b8f3298</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AuthorizeDBSecurityGroupIngress

Enables ingress to a DBSecurityGroup using one of two forms of authorization.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeDBSecurityGroupIngress
&Version=2014-10-31
&DBSecurityGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 53ba0904-c63f-48b3-b2b3-c35219651bb7
content-length: 262
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSecurityGroupNotFound</Code>
    <Message>DBSecurityGroup not found: example</Message>
  </Error>
  <RequestId>53ba0904-c63f-48b3-b2b3-c35219651bb7</RequestId>
</ErrorResponse>
```

`404` `DBSecurityGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### BacktrackDBCluster

Backtracks a DB cluster to a specific time, without creating a new DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BacktrackDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
&BacktrackTo=2026-11-16T12%3A11%3A26Z
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0fecf30d-62bb-4db3-b1a0-b550e81f5aee
content-length: 262
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>Could not find specified DB Cluster</Message>
  </Error>
  <RequestId>0fecf30d-62bb-4db3-b1a0-b550e81f5aee</RequestId>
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
X-Amz-Date: 20261216T095818Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelDBCapacityReservation
&Version=2014-10-31
&DBCapacityReservationIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1964f4ba-da0e-4aef-b06b-c2aaedaa741e
content-length: 305
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBCapacityReservationNotFound</Code>
    <Message>The specified DBCapacityReservation &apos;example&apos; does not exist.</Message>
  </Error>
  <RequestId>1964f4ba-da0e-4aef-b06b-c2aaedaa741e</RequestId>
</ErrorResponse>
```

`404` `DBCapacityReservationNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CancelExportTask

Cancels an export task in progress that is exporting a snapshot or cluster to Amazon S3.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelExportTask
&Version=2014-10-31
&ExportTaskIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c7b0aaf0-264d-49e1-b1bc-d909d7084d7d
content-length: 266
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ExportTaskNotFound</Code>
    <Message>The export task example doesn&apos;t exist.</Message>
  </Error>
  <RequestId>c7b0aaf0-264d-49e1-b1bc-d909d7084d7d</RequestId>
</ErrorResponse>
```

`404` `ExportTaskNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDBClusterParameterGroup

Copies the specified DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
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
x-amzn-requestid: 0300bb99-c07f-498c-98eb-9877152ede2e
content-length: 259
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>Parameter group does not exist</Message>
  </Error>
  <RequestId>0300bb99-c07f-498c-98eb-9877152ede2e</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDBClusterSnapshot

Copies a snapshot of a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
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
x-amzn-requestid: c935be28-4c03-4af0-a3de-feb30ba7a730
content-length: 298
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterSnapshotNotFoundFault</Code>
    <Message>Requested snapshot example not found in source region us-east-1</Message>
  </Error>
  <RequestId>c935be28-4c03-4af0-a3de-feb30ba7a730</RequestId>
</ErrorResponse>
```

`404` `DBClusterSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDBParameterGroup

Copies the specified DB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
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
x-amzn-requestid: 255e1228-38d6-49e8-ae5b-63a900f28708
content-length: 259
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>Parameter group does not exist</Message>
  </Error>
  <RequestId>255e1228-38d6-49e8-ae5b-63a900f28708</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDBSnapshot

Copies the specified DB snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyDBSnapshot
&Version=2014-10-31
&SourceDBSnapshotIdentifier=example
&TargetDBSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 9586e26c-68de-4b31-9554-89c63c6adb70
content-length: 286
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSnapshotNotFound</Code>
    <Message>Requested snapshot example not found in source region us-east-1</Message>
  </Error>
  <RequestId>9586e26c-68de-4b31-9554-89c63c6adb70</RequestId>
</ErrorResponse>
```

`404` `DBSnapshotNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyOptionGroup

Copies the specified option group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyOptionGroup
&Version=2014-10-31
&SourceOptionGroupIdentifier=example
&TargetOptionGroupIdentifier=example
&TargetOptionGroupDescription=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b0de00c5-c14f-41bf-8843-b12c91de4c91
content-length: 274
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>OptionGroupNotFoundFault</Code>
    <Message>Specified OptionGroupName: example not found.</Message>
  </Error>
  <RequestId>b0de00c5-c14f-41bf-8843-b12c91de4c91</RequestId>
</ErrorResponse>
```

`404` `OptionGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateBlueGreenDeployment

Creates a blue/green deployment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateBlueGreenDeployment
&Version=2014-10-31
&BlueGreenDeploymentName=example
&Source=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1caa9166-74ed-43cc-9e75-aabb48722999
content-length: 381
date: Wed, 16 Dec 2026 09:58:18 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;source&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[A-Za-z][0-9A-Za-z-:._]*</Message>
  </Error>
  <RequestId>1caa9166-74ed-43cc-9e75-aabb48722999</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateCustomDBEngineVersion

Creates a custom DB engine version (CEV).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCustomDBEngineVersion
&Version=2014-10-31
&Engine=example
&EngineVersion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e0b648d8-d8cc-4418-8b77-8e4b56f6520a
content-length: 243
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>e0b648d8-d8cc-4418-8b77-8e4b56f6520a</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBCapacityReservation

Creates a DB capacity reservation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 201
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 54db7244-c003-44c8-9859-0f2bf3cda44f
content-length: 397
date: Wed, 16 Dec 2026 09:58:18 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;dBInstanceClass&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: db\.[0-9a-z]{2,6}\.[0-9a-z\.]{4,20}</Message>
  </Error>
  <RequestId>54db7244-c003-44c8-9859-0f2bf3cda44f</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBCluster

Creates a new Amazon Aurora DB cluster or Multi-AZ DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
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
x-amzn-requestid: 7d5f2fb4-738a-4960-b5f4-d60c8246b8ed
content-length: 243
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>7d5f2fb4-738a-4960-b5f4-d60c8246b8ed</RequestId>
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
X-Amz-Date: 20261216T095818Z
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
x-amzn-requestid: d6b09876-f911-41ae-bca5-2bf45fc6544a
content-length: 296
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid endpoint type. The valid endpoint types are: WRITER,READER,ANY</Message>
  </Error>
  <RequestId>d6b09876-f911-41ae-bca5-2bf45fc6544a</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBClusterParameterGroup

Creates a new DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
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
x-amzn-requestid: c1331e52-e736-4137-8882-01c7cc26e05a
content-length: 292
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ParameterGroupFamily example is not a valid parameter group family</Message>
  </Error>
  <RequestId>c1331e52-e736-4137-8882-01c7cc26e05a</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBClusterSnapshot

Creates a snapshot of a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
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
x-amzn-requestid: e7c9184f-a5c2-4ece-9323-f986934cf04a
content-length: 255
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster not found: example</Message>
  </Error>
  <RequestId>e7c9184f-a5c2-4ece-9323-f986934cf04a</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateDBInstance

Creates a new DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
&DBInstanceClass=example
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 349cd746-2ffd-4417-ae06-a082f78bbd38
content-length: 243
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>349cd746-2ffd-4417-ae06-a082f78bbd38</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-createdbinstance) for a successful call.

### CreateDBInstanceReadReplica

Creates a new DB instance that acts as a read replica for an existing source DB instance or Multi-AZ DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBInstanceReadReplica
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 573712a8-8ecc-4a00-a68a-2107301dc9a6
content-length: 350
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>either SourceDBInstanceIdentifier or SourceDBClusterIdentifier must be specified: a read replica replicates one source</Message>
  </Error>
  <RequestId>573712a8-8ecc-4a00-a68a-2107301dc9a6</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### CreateDBParameterGroup

Creates a new DB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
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
x-amzn-requestid: 8655f333-1892-4f96-a08d-2591ec8a2059
content-length: 292
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ParameterGroupFamily example is not a valid parameter group family</Message>
  </Error>
  <RequestId>8655f333-1892-4f96-a08d-2591ec8a2059</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateDBProxy

Creates a new DB proxy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 179
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 8b77a545-fa87-47e6-8788-70f80f9886af
content-length: 344
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>If you don&apos;t specify DefaultAuthScheme or specify this parameter as NONE, you must specify the Auth option.</Message>
  </Error>
  <RequestId>8b77a545-fa87-47e6-8788-70f80f9886af</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### CreateDBProxyEndpoint

Creates a DBProxyEndpoint .

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBProxyEndpoint
&Version=2014-10-31
&DBProxyName=example
&DBProxyEndpointName=example
&VpcSubnetIds.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9468b51d-1091-49a8-ae40-0ee6c3d8232d
content-length: 323
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidSubnet</Code>
    <Message>&apos;example&apos; is not an EC2 subnet id (expected subnet- followed by 8 or 17 hexadecimal characters)</Message>
  </Error>
  <RequestId>9468b51d-1091-49a8-ae40-0ee6c3d8232d</RequestId>
</ErrorResponse>
```

`400` `InvalidSubnet`.

### CreateDBSecurityGroup

Creates a new DB security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBSecurityGroup
&Version=2014-10-31
&DBSecurityGroupName=example
&DBSecurityGroupDescription=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 682
date: Wed, 16 Dec 2026 09:58:18 GMT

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
    <RequestId>d7c6b15e-72e9-431b-bc00-02438692172a</RequestId>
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
X-Amz-Date: 20261216T095818Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBShardGroup
&Version=2014-10-31
&DBShardGroupIdentifier=example
&DBClusterIdentifier=example
&MaxACU=1
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c4b5bb35-fea6-45b3-a42b-b054cc1e3165
content-length: 261
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>The DB cluster doesn&apos;t exist.</Message>
  </Error>
  <RequestId>c4b5bb35-fea6-45b3-a42b-b054cc1e3165</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateDBSnapshot

Creates a snapshot of a DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBSnapshot
&Version=2014-10-31
&DBSnapshotIdentifier=example
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6c3584b1-f149-4427-a052-f3e53dd11bea
content-length: 252
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>6c3584b1-f149-4427-a052-f3e53dd11bea</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-createdbsnapshot) for a successful call.

### CreateDBSubnetGroup

Creates a new DB subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateDBSubnetGroup
&Version=2014-10-31
&DBSubnetGroupName=example
&DBSubnetGroupDescription=example
&SubnetIds.SubnetIdentifier.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3853e57f-518d-438d-8ce6-330001c2d67d
content-length: 323
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidSubnet</Code>
    <Message>&apos;example&apos; is not an EC2 subnet id (expected subnet- followed by 8 or 17 hexadecimal characters)</Message>
  </Error>
  <RequestId>3853e57f-518d-438d-8ce6-330001c2d67d</RequestId>
</ErrorResponse>
```

`400` `InvalidSubnet`.

### CreateEventSubscription

Creates an RDS event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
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
x-amzn-requestid: fbf15e08-96e7-4912-a837-25f6edbefcd3
content-length: 408
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SNSInvalidTopic</Code>
    <Message>invalid value arn:aws:rds:us-east-1:000000000000:example/example for SnsTopicArn: expected an Amazon SNS topic ARN of the form arn:aws:sns:&lt;region&gt;:&lt;account&gt;:&lt;topic name&gt;</Message>
  </Error>
  <RequestId>fbf15e08-96e7-4912-a837-25f6edbefcd3</RequestId>
</ErrorResponse>
```

`400` `SNSInvalidTopic`.

### CreateGlobalCluster

Creates an Aurora global database spread across multiple Amazon Web Services Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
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
date: Wed, 16 Dec 2026 09:58:18 GMT

<CreateGlobalClusterResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <CreateGlobalClusterResult>
    <GlobalCluster xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <GlobalClusterIdentifier>example</GlobalClusterIdentifier>
      <GlobalClusterResourceId>cluster-307fb05520aeb90e</GlobalClusterResourceId>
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
    <RequestId>40c9ccd8-f057-45f6-a468-3eaf4d0d1322</RequestId>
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
X-Amz-Date: 20261216T095818Z
Content-Length: 158
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateIntegration
&Version=2014-10-31
&SourceArn=example
&TargetArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&IntegrationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 65705f32-d238-4987-beec-bb514860e4c7
content-length: 445
date: Wed, 16 Dec 2026 09:58:18 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;sourceArn&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z\-]*:rds(-[a-z]*)?:[a-z0-9\-]*:[0-9]*:(cluster|db):[a-z][a-z0-9]*(-[a-z0-9]+)*</Message>
  </Error>
  <RequestId>65705f32-d238-4987-beec-bb514860e4c7</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateOptionGroup

Creates a new option group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 0cb592f9-753a-4145-ab96-60c11b1346ab
content-length: 243
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>0cb592f9-753a-4145-ab96-60c11b1346ab</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateTenantDatabase

Creates a tenant database in a DB instance that uses the multi-tenant configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTenantDatabase
&Version=2014-10-31
&DBInstanceIdentifier=example
&TenantDBName=example
&MasterUsername=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c84a34c1-dff1-4060-b529-ca6a01479b8d
content-length: 252
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>c84a34c1-dff1-4060-b529-ca6a01479b8d</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteBlueGreenDeployment

Deletes a blue/green deployment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteBlueGreenDeployment
&Version=2014-10-31
&BlueGreenDeploymentIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cfc89bf3-0cb3-4ad5-9cc7-dd361c9c1fb6
content-length: 275
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid blue-green deployment identifier: example</Message>
  </Error>
  <RequestId>cfc89bf3-0cb3-4ad5-9cc7-dd361c9c1fb6</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteCustomDBEngineVersion

Deletes a custom engine version.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCustomDBEngineVersion
&Version=2014-10-31
&Engine=example
&EngineVersion=example
```

```http
HTTP/1.1 403 Forbidden
content-type: text/xml
x-amzn-requestid: 49bb7367-63a3-4ec8-a4e2-952796b1ce15
content-length: 318
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>The custom engine version you requested may not exist or you don&apos;t have the required permission.</Message>
  </Error>
  <RequestId>49bb7367-63a3-4ec8-a4e2-952796b1ce15</RequestId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteDBCluster

The DeleteDBCluster action deletes a previously provisioned DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 5e0da95b-3179-4587-80e1-aa982b18444f
content-length: 295
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>The source cluster could not be found or cannot be accessed: example</Message>
  </Error>
  <RequestId>5e0da95b-3179-4587-80e1-aa982b18444f</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBClusterAutomatedBackup

Deletes automated backups using the DbClusterResourceId value of the source DB cluster or the Amazon Resource Name (ARN) of the automated backups.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBClusterAutomatedBackup
&Version=2014-10-31
&DbClusterResourceId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 89ea7195-6d48-43b4-a1c5-a3816f609254
content-length: 344
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterAutomatedBackupNotFoundFault</Code>
    <Message>The DB cluster automated backups weren&apos;t found for the following DB cluster resource id: example.</Message>
  </Error>
  <RequestId>89ea7195-6d48-43b4-a1c5-a3816f609254</RequestId>
</ErrorResponse>
```

`404` `DBClusterAutomatedBackupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBClusterEndpoint

Deletes a custom endpoint and removes it from an Amazon Aurora DB cluster.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBClusterEndpoint
&Version=2014-10-31
&DBClusterEndpointIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ba460e10-bea3-47bb-a502-6a394d743bd5
content-length: 270
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterEndpointNotFoundFault</Code>
    <Message>DBClusterEndpoint example not found</Message>
  </Error>
  <RequestId>ba460e10-bea3-47bb-a502-6a394d743bd5</RequestId>
</ErrorResponse>
```

`400` `DBClusterEndpointNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBClusterParameterGroup

Deletes a specified DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBClusterParameterGroup
&Version=2014-10-31
&DBClusterParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8719e947-7891-4e26-abb4-ef0b31069426
content-length: 271
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBClusterParameterGroup not found: example</Message>
  </Error>
  <RequestId>8719e947-7891-4e26-abb4-ef0b31069426</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBClusterSnapshot

Deletes a DB cluster snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBClusterSnapshot
&Version=2014-10-31
&DBClusterSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e5102abb-ce45-4cb5-b144-4982799ace6d
content-length: 271
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterSnapshotNotFoundFault</Code>
    <Message>DBClusterSnapshot not found: example</Message>
  </Error>
  <RequestId>e5102abb-ce45-4cb5-b144-4982799ace6d</RequestId>
</ErrorResponse>
```

`404` `DBClusterSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBInstance

Deletes a previously provisioned DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f9f2c02c-2eb9-4d72-aaf9-5063f63a5caf
content-length: 252
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance example not found.</Message>
  </Error>
  <RequestId>f9f2c02c-2eb9-4d72-aaf9-5063f63a5caf</RequestId>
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
X-Amz-Date: 20261216T095818Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBInstanceAutomatedBackup
&Version=2014-10-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d5ee2980-f5f7-40cb-9b15-5cfb37260f3f
content-length: 319
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>DbiResourceId must be specified when DBInstanceAutomatedBackupsArn isn&apos;t specified</Message>
  </Error>
  <RequestId>d5ee2980-f5f7-40cb-9b15-5cfb37260f3f</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### DeleteDBParameterGroup

Deletes a specified DB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBParameterGroup
&Version=2014-10-31
&DBParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 61920dc3-550b-4875-b0b5-9d8032bcb67d
content-length: 264
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBParameterGroup not found: example</Message>
  </Error>
  <RequestId>61920dc3-550b-4875-b0b5-9d8032bcb67d</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBProxy

Deletes an existing DB proxy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBProxy
&Version=2014-10-31
&DBProxyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 87387bb6-346c-4cab-bba1-3a3899cb233e
content-length: 263
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyNotFoundFault</Code>
    <Message>DBProxy &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>87387bb6-346c-4cab-bba1-3a3899cb233e</RequestId>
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
X-Amz-Date: 20261216T095818Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBProxyEndpoint
&Version=2014-10-31
&DBProxyEndpointName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2dc6a71a-bd39-47c3-a185-075fe3cbf889
content-length: 279
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyEndpointNotFoundFault</Code>
    <Message>DBProxyEndpoint &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>2dc6a71a-bd39-47c3-a185-075fe3cbf889</RequestId>
</ErrorResponse>
```

`404` `DBProxyEndpointNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBSecurityGroup

Deletes a DB security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBSecurityGroup
&Version=2014-10-31
&DBSecurityGroupName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 267
date: Wed, 16 Dec 2026 09:58:18 GMT

<DeleteDBSecurityGroupResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DeleteDBSecurityGroupResult></DeleteDBSecurityGroupResult>
  <ResponseMetadata>
    <RequestId>459e7926-89a9-471c-b3a9-4471b818628a</RequestId>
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
X-Amz-Date: 20261216T095818Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBShardGroup
&Version=2014-10-31
&DBShardGroupIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f27138c8-cbbf-415b-8903-116cc520abbd
content-length: 272
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBShardGroupNotFound</Code>
    <Message>DB shard group not found or can not be accessed</Message>
  </Error>
  <RequestId>f27138c8-cbbf-415b-8903-116cc520abbd</RequestId>
</ErrorResponse>
```

`404` `DBShardGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteDBSnapshot

Deletes a DB snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBSnapshot
&Version=2014-10-31
&DBSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 71c330b2-7c46-40b4-ae8a-66046c78d80b
content-length: 252
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSnapshotNotFound</Code>
    <Message>DBSnapshot not found: example</Message>
  </Error>
  <RequestId>71c330b2-7c46-40b4-ae8a-66046c78d80b</RequestId>
</ErrorResponse>
```

`404` `DBSnapshotNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-deletedbsnapshot) for a successful call.

### DeleteDBSubnetGroup

Deletes a DB subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095818Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteDBSubnetGroup
&Version=2014-10-31
&DBSubnetGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c0bd1bde-a621-461b-9e8a-53c64f0b5046
content-length: 282
date: Wed, 16 Dec 2026 09:58:18 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSubnetGroupNotFoundFault</Code>
    <Message>DB subnet group &apos;example&apos; does not exist.</Message>
  </Error>
  <RequestId>c0bd1bde-a621-461b-9e8a-53c64f0b5046</RequestId>
</ErrorResponse>
```

`404` `DBSubnetGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteEventSubscription

Deletes an RDS event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteEventSubscription
&Version=2014-10-31
&SubscriptionName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a18688b4-0fa7-4461-935e-971bf869e548
content-length: 262
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SubscriptionNotFound</Code>
    <Message>Event Subscription example not found.</Message>
  </Error>
  <RequestId>a18688b4-0fa7-4461-935e-971bf869e548</RequestId>
</ErrorResponse>
```

`404` `SubscriptionNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteGlobalCluster

Deletes a global database cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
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
date: Wed, 16 Dec 2026 09:58:19 GMT

<DeleteGlobalClusterResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DeleteGlobalClusterResult>
    <GlobalCluster xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
      <GlobalClusterIdentifier>example</GlobalClusterIdentifier>
      <GlobalClusterResourceId>cluster-307fb05520aeb90e</GlobalClusterResourceId>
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
    <RequestId>34192618-aa6d-4d7b-b115-2657b75f497c</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteIntegration
&Version=2014-10-31
&IntegrationIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: cacb5074-3353-4978-9351-f45e6fc61b54
content-length: 461
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>IntegrationNotFoundFault</Code>
    <Message>Integration with identifier arn:aws:rds:us-east-1:000000000000:integration:example could not be found. The integration might have been deleted, or you provided an incorrect identifier. Check the integration identifier and try again.</Message>
  </Error>
  <RequestId>cacb5074-3353-4978-9351-f45e6fc61b54</RequestId>
</ErrorResponse>
```

`404` `IntegrationNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteOptionGroup

Deletes an existing option group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteOptionGroup
&Version=2014-10-31
&OptionGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8793ef71-7187-455c-93ec-f8c6a76695e5
content-length: 274
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>OptionGroupNotFoundFault</Code>
    <Message>Specified OptionGroupName: example not found.</Message>
  </Error>
  <RequestId>8793ef71-7187-455c-93ec-f8c6a76695e5</RequestId>
</ErrorResponse>
```

`404` `OptionGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTenantDatabase

Deletes a tenant database from your DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTenantDatabase
&Version=2014-10-31
&DBInstanceIdentifier=example
&TenantDBName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 5fa42d5f-095f-4b19-99da-f91aea874e9d
content-length: 252
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>5fa42d5f-095f-4b19-99da-f91aea874e9d</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeregisterDBProxyTargets

Remove the association between one or more DBProxyTarget data structures and a DBProxyTargetGroup .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterDBProxyTargets
&Version=2014-10-31
&DBProxyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cf537108-6de0-495e-8925-e1ae18ce86c1
content-length: 277
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Missing DB instance or DB cluster identifier.</Message>
  </Error>
  <RequestId>cf537108-6de0-495e-8925-e1ae18ce86c1</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### DescribeAccountAttributes

Lists all of the attributes for a customer account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountAttributes
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2472
date: Wed, 16 Dec 2026 09:58:19 GMT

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
X-Amz-Date: 20261216T095819Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeBlueGreenDeployments
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 340
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeBlueGreenDeploymentsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeBlueGreenDeploymentsResult>
    <BlueGreenDeployments></BlueGreenDeployments>
  </DescribeBlueGreenDeploymentsResult>
  <ResponseMetadata>
    <RequestId>dbbfb270-fd14-4129-8042-cf9182b02257</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCertificates
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1622
date: Wed, 16 Dec 2026 09:58:19 GMT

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
X-Amz-Date: 20261216T095819Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBCapacityReservations
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 352
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBCapacityReservationsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBCapacityReservationsResult>
    <DBCapacityReservations></DBCapacityReservations>
  </DescribeDBCapacityReservationsResult>
  <ResponseMetadata>
    <RequestId>fefbb602-e298-440c-848b-8498e3a78596</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterAutomatedBackups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 370
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBClusterAutomatedBackupsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClusterAutomatedBackupsResult>
    <DBClusterAutomatedBackups></DBClusterAutomatedBackups>
  </DescribeDBClusterAutomatedBackupsResult>
  <ResponseMetadata>
    <RequestId>745305e7-46e8-4194-9b62-585f97fc3d4a</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterBacktracks
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1ebc4d70-cce7-48a4-822f-28cb681875cd
content-length: 262
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>Could not find specified DB Cluster</Message>
  </Error>
  <RequestId>1ebc4d70-cce7-48a4-822f-28cb681875cd</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterEndpoints
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 328
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBClusterEndpointsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClusterEndpointsResult>
    <DBClusterEndpoints></DBClusterEndpoints>
  </DescribeDBClusterEndpointsResult>
  <ResponseMetadata>
    <RequestId>2d0a1b85-6558-4f31-9c2c-37623e630e00</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterParameterGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 11385
date: Wed, 16 Dec 2026 09:58:19 GMT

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
X-Amz-Date: 20261216T095819Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterParameters
&Version=2014-10-31
&DBClusterParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e6bf8251-756f-4084-ae0e-b805c72f2a10
content-length: 271
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBClusterParameterGroup not found: example</Message>
  </Error>
  <RequestId>e6bf8251-756f-4084-ae0e-b805c72f2a10</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBClusterSnapshotAttributes

Returns a list of DB cluster snapshot attribute names and values for a manual DB cluster snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterSnapshotAttributes
&Version=2014-10-31
&DBClusterSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: bcabb119-5af4-4355-8b9f-46c5eb3ee383
content-length: 271
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterSnapshotNotFoundFault</Code>
    <Message>DBClusterSnapshot not found: example</Message>
  </Error>
  <RequestId>bcabb119-5af4-4355-8b9f-46c5eb3ee383</RequestId>
</ErrorResponse>
```

`404` `DBClusterSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBClusterSnapshots

Returns information about DB cluster snapshots.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusterSnapshots
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 328
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBClusterSnapshotsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClusterSnapshotsResult>
    <DBClusterSnapshots></DBClusterSnapshots>
  </DescribeDBClusterSnapshotsResult>
  <ResponseMetadata>
    <RequestId>f9ae21be-10a6-4ce0-a15b-350130eba577</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBClusters
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 280
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBClustersResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBClustersResult>
    <DBClusters></DBClusters>
  </DescribeDBClustersResult>
  <ResponseMetadata>
    <RequestId>2228a850-6825-4598-b471-faf54f6672c1</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBEngineVersions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 629792
date: Wed, 16 Dec 2026 09:58:19 GMT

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

### DescribeDBInstanceAutomatedBackups

Displays backups for both current and deleted instances.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBInstanceAutomatedBackups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 376
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBInstanceAutomatedBackupsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBInstanceAutomatedBackupsResult>
    <DBInstanceAutomatedBackups></DBInstanceAutomatedBackups>
  </DescribeDBInstanceAutomatedBackupsResult>
  <ResponseMetadata>
    <RequestId>c2c30858-0795-47ab-a3fc-8a5b174e3da4</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBInstances
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 286
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBInstancesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBInstancesResult>
    <DBInstances></DBInstances>
  </DescribeDBInstancesResult>
  <ResponseMetadata>
    <RequestId>7b53091c-5996-45e3-b1c0-4cac5c89a74d</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBLogFiles
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d1e89f87-caea-4120-ae37-fbf863393d5b
content-length: 252
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>d1e89f87-caea-4120-ae37-fbf863393d5b</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBMajorEngineVersions

Describes the properties of specific major versions of DB engines.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBMajorEngineVersions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 20431
date: Wed, 16 Dec 2026 09:58:19 GMT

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
X-Amz-Date: 20261216T095819Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBParameterGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 23795
date: Wed, 16 Dec 2026 09:58:19 GMT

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
X-Amz-Date: 20261216T095819Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBParameters
&Version=2014-10-31
&DBParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 3ef8b4a6-542b-4c13-a779-19654e6bc042
content-length: 264
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBParameterGroup not found: example</Message>
  </Error>
  <RequestId>3ef8b4a6-542b-4c13-a779-19654e6bc042</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBProxies

Returns information about DB proxies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBProxies
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 274
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBProxiesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBProxiesResult>
    <DBProxies></DBProxies>
  </DescribeDBProxiesResult>
  <ResponseMetadata>
    <RequestId>4ef1a862-ca48-470e-a8dc-5e8be9ffa23a</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBProxyEndpoints
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 316
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBProxyEndpointsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBProxyEndpointsResult>
    <DBProxyEndpoints></DBProxyEndpoints>
  </DescribeDBProxyEndpointsResult>
  <ResponseMetadata>
    <RequestId>9732a9c3-7573-434d-9110-03050ac12512</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBProxyTargetGroups
&Version=2014-10-31
&DBProxyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ac66744a-3470-4d31-9984-33d56b5ed06a
content-length: 263
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyNotFoundFault</Code>
    <Message>DBProxy &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>ac66744a-3470-4d31-9984-33d56b5ed06a</RequestId>
</ErrorResponse>
```

`404` `DBProxyNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBProxyTargets

Returns information about DBProxyTarget objects.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBProxyTargets
&Version=2014-10-31
&DBProxyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ac31a20d-f699-47c9-8768-a19408174821
content-length: 263
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyNotFoundFault</Code>
    <Message>DBProxy &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>ac31a20d-f699-47c9-8768-a19408174821</RequestId>
</ErrorResponse>
```

`404` `DBProxyNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBRecommendations

Describes the recommendations to resolve the issues for your DB instances, DB clusters, and DB parameter groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBRecommendations
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 322
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBRecommendationsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBRecommendationsResult>
    <DBRecommendations></DBRecommendations>
  </DescribeDBRecommendationsResult>
  <ResponseMetadata>
    <RequestId>6eced6e8-f656-4096-ab09-6fdcc0ca70f4</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSecurityGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 316
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBSecurityGroupsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBSecurityGroupsResult>
    <DBSecurityGroups></DBSecurityGroups>
  </DescribeDBSecurityGroupsResult>
  <ResponseMetadata>
    <RequestId>e345895e-8ea4-48ac-9440-15b415078f2e</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBShardGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 298
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBShardGroupsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBShardGroupsResult>
    <DBShardGroups></DBShardGroups>
  </DescribeDBShardGroupsResult>
  <ResponseMetadata>
    <RequestId>3b25160e-3863-4796-a672-833a048d852d</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSnapshotAttributes
&Version=2014-10-31
&DBSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4ab4d150-a1fc-46c7-8369-dc955bf59d78
content-length: 252
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSnapshotNotFound</Code>
    <Message>DBSnapshot not found: example</Message>
  </Error>
  <RequestId>4ab4d150-a1fc-46c7-8369-dc955bf59d78</RequestId>
</ErrorResponse>
```

`404` `DBSnapshotNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeDBSnapshotTenantDatabases

Describes the tenant databases that exist in a DB snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSnapshotTenantDatabases
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 370
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBSnapshotTenantDatabasesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBSnapshotTenantDatabasesResult>
    <DBSnapshotTenantDatabases></DBSnapshotTenantDatabases>
  </DescribeDBSnapshotTenantDatabasesResult>
  <ResponseMetadata>
    <RequestId>43a97c6a-0bea-4ebe-8527-553ba9995f96</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSnapshots
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 286
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeDBSnapshotsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeDBSnapshotsResult>
    <DBSnapshots></DBSnapshots>
  </DescribeDBSnapshotsResult>
  <ResponseMetadata>
    <RequestId>62bfc65d-9902-46cb-a4b8-98e0bc4dcec5</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeDBSubnetGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2042
date: Wed, 16 Dec 2026 09:58:19 GMT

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
X-Amz-Date: 20261216T095819Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEngineDefaultClusterParameters
&Version=2014-10-31
&DBParameterGroupFamily=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 795b3770-71b4-405e-8789-4792f4609b79
content-length: 292
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ParameterGroupFamily example is not a valid parameter group family</Message>
  </Error>
  <RequestId>795b3770-71b4-405e-8789-4792f4609b79</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeEngineDefaultParameters

Returns the default engine and system parameter information for the specified database engine.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEngineDefaultParameters
&Version=2014-10-31
&DBParameterGroupFamily=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 12bcd9dc-3348-4e8c-be2c-776cb104cc6b
content-length: 292
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ParameterGroupFamily example is not a valid parameter group family</Message>
  </Error>
  <RequestId>12bcd9dc-3348-4e8c-be2c-776cb104cc6b</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeEventCategories

Displays a list of categories for all event source types, or, if specified, for a specified source type.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEventCategories
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 3874
date: Wed, 16 Dec 2026 09:58:19 GMT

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
X-Amz-Date: 20261216T095819Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEventSubscriptions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 336
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeEventSubscriptionsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeEventSubscriptionsResult>
    <EventSubscriptionsList></EventSubscriptionsList>
  </DescribeEventSubscriptionsResult>
  <ResponseMetadata>
    <RequestId>dd2d862d-6853-4ae6-bbfa-c18ff5118deb</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 5880
date: Wed, 16 Dec 2026 09:58:19 GMT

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
… (159 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeExportTasks

Returns information about a snapshot or cluster export to Amazon S3.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeExportTasks
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 286
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeExportTasksResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeExportTasksResult>
    <ExportTasks></ExportTasks>
  </DescribeExportTasksResult>
  <ResponseMetadata>
    <RequestId>0974a26d-e67a-446f-a9fd-a3d16f78950e</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeGlobalClusters
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 304
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeGlobalClustersResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeGlobalClustersResult>
    <GlobalClusters></GlobalClusters>
  </DescribeGlobalClustersResult>
  <ResponseMetadata>
    <RequestId>5dcf37da-4776-4f1b-99f5-13bc5fe8f97b</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeIntegrations
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 292
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeIntegrationsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeIntegrationsResult>
    <Integrations></Integrations>
  </DescribeIntegrationsResult>
  <ResponseMetadata>
    <RequestId>8a9b3224-7eab-4aa5-8bbc-ac583e3f4604</RequestId>
  </ResponseMetadata>
</DescribeIntegrationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeOptionGroupOptions

Describes all available options for the specified engine.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeOptionGroupOptions
&Version=2014-10-31
&EngineName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5fd1a61a-573a-4daf-a8ef-e7027dced00e
content-length: 243
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>5fd1a61a-573a-4daf-a8ef-e7027dced00e</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeOptionGroups

Describes the available option groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeOptionGroups
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 17285
date: Wed, 16 Dec 2026 09:58:19 GMT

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
X-Amz-Date: 20261216T095819Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeOrderableDBInstanceOptions
&Version=2014-10-31
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 50ed0654-1266-4ea3-a842-e658eb5957a7
content-length: 243
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>50ed0654-1266-4ea3-a842-e658eb5957a7</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribePendingMaintenanceActions

Returns a list of resources (for example, DB instances) that have at least one pending maintenance action.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePendingMaintenanceActions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 370
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribePendingMaintenanceActionsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribePendingMaintenanceActionsResult>
    <PendingMaintenanceActions></PendingMaintenanceActions>
  </DescribePendingMaintenanceActionsResult>
  <ResponseMetadata>
    <RequestId>2696762e-580f-4a4e-9246-e75733e930b8</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedDBInstances
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 334
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeReservedDBInstancesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeReservedDBInstancesResult>
    <ReservedDBInstances></ReservedDBInstances>
  </DescribeReservedDBInstancesResult>
  <ResponseMetadata>
    <RequestId>b64eae62-13bc-4d2b-bf53-142e4785f987</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedDBInstancesOfferings
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 63785
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeReservedDBInstancesOfferingsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeReservedDBInstancesOfferingsResult>
    <Marker>MzdlYTg5YjQtNGZhYi1hOTY5LWI2YWQtMGM5YzU5NzdlMzZh</Marker>
    <ReservedDBInstancesOfferings>
      <ReservedDBInstancesOffering xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <ReservedDBInstancesOfferingId>86a3283a-582d-c7c9-2a04-f73184adbf6e</ReservedDBInstancesOfferingId>
        <DBInstanceClass>db.t3.micro</DBInstanceClass>
        <Duration>31536000</Duration>
        <FixedPrice>60.04</FixedPrice>
        <UsagePrice>0.0</UsagePrice>
        <CurrencyCode>USD</CurrencyCode>
        <ProductDescription>aurora-mysql</ProductDescription>
        <OfferingType>Partial Upfront</OfferingType>
        <MultiAZ>false</MultiAZ>
        <RecurringCharges>
          <RecurringCharge>
            <RecurringChargeAmount>0.00685</RecurringChargeAmount>
            <RecurringChargeFrequency>Hourly</RecurringChargeFrequency>
          </RecurringCharge>
        </RecurringCharges>
… (1690 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeServerlessV2PlatformVersions

Describes the properties of specific platform versions for Aurora Serverless v2.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServerlessV2PlatformVersions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2844
date: Wed, 16 Dec 2026 09:58:19 GMT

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

### DescribeSourceRegions

Returns a list of the source Amazon Web Services Regions where the current Amazon Web Services Region can create a read replica, copy a DB snapshot from, or replicate automated backups from.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSourceRegions
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 8806
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeSourceRegionsResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeSourceRegionsResult>
    <SourceRegions>
      <SourceRegion xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
        <RegionName>af-south-1</RegionName>
        <Endpoint>https://rds.af-south-1.amazonaws.com</Endpoint>
        <Status>available</Status>
        <SupportsDBInstanceAutomatedBackupsReplication>false</SupportsDBInstanceAutomatedBackupsReplication>
      </SourceRegion>
      <SourceRegion>
        <RegionName>ap-east-1</RegionName>
        <Endpoint>https://rds.ap-east-1.amazonaws.com</Endpoint>
        <Status>available</Status>
        <SupportsDBInstanceAutomatedBackupsReplication>false</SupportsDBInstanceAutomatedBackupsReplication>
      </SourceRegion>
      <SourceRegion>
        <RegionName>ap-east-2</RegionName>
        <Endpoint>https://rds.ap-east-2.amazonaws.com</Endpoint>
        <Status>available</Status>
        <SupportsDBInstanceAutomatedBackupsReplication>false</SupportsDBInstanceAutomatedBackupsReplication>
… (193 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTenantDatabases

Describes the tenant databases in a DB instance that uses the multi-tenant configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTenantDatabases
&Version=2014-10-31
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 310
date: Wed, 16 Dec 2026 09:58:19 GMT

<DescribeTenantDatabasesResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <DescribeTenantDatabasesResult>
    <TenantDatabases></TenantDatabases>
  </DescribeTenantDatabasesResult>
  <ResponseMetadata>
    <RequestId>9c234278-14f5-47e8-9a20-639591872bd0</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeValidDBInstanceModifications
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 692646e2-0255-4c23-8460-814486e049f3
content-length: 252
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>692646e2-0255-4c23-8460-814486e049f3</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisableHttpEndpoint

Disables the HTTP endpoint for the specified DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableHttpEndpoint
&Version=2014-10-31
&ResourceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7241be03-8373-4535-9680-6532316f39ea
content-length: 299
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid resource name: arn:aws:rds:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>7241be03-8373-4535-9680-6532316f39ea</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DownloadDBLogFilePortion

Downloads all or a portion of the specified log file, up to 1 MB in size.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DownloadDBLogFilePortion
&Version=2014-10-31
&DBInstanceIdentifier=example
&LogFileName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2556e94d-b9a9-4898-954e-ae2a9db163ce
content-length: 252
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>2556e94d-b9a9-4898-954e-ae2a9db163ce</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableHttpEndpoint

Enables the HTTP endpoint for the DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableHttpEndpoint
&Version=2014-10-31
&ResourceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6bde3aaf-635c-4298-a84a-f593c5710d61
content-length: 299
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid resource name: arn:aws:rds:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>6bde3aaf-635c-4298-a84a-f593c5710d61</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### FailoverDBCluster

Forces a failover for a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=FailoverDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 020b98f5-2b56-4200-ad0a-06f6d949a01e
content-length: 295
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>The source cluster could not be found or cannot be accessed: example</Message>
  </Error>
  <RequestId>020b98f5-2b56-4200-ad0a-06f6d949a01e</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### FailoverGlobalCluster

Promotes the specified secondary DB cluster to be the primary DB cluster in the global database cluster to fail over or switch over a global database.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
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
x-amzn-requestid: d0117625-bc23-4550-ac76-d839b4c8b3b5
content-length: 275
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalClusterNotFoundFault</Code>
    <Message>Global cluster &apos;example&apos; not found</Message>
  </Error>
  <RequestId>d0117625-bc23-4550-ac76-d839b4c8b3b5</RequestId>
</ErrorResponse>
```

`404` `GlobalClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListTagsForResource

Lists all tags on an Amazon RDS resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTagsForResource
&Version=2014-10-31
&ResourceName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6108c4bb-f92a-4044-aeeb-54570cec737a
content-length: 256
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid resource name: example</Message>
  </Error>
  <RequestId>6108c4bb-f92a-4044-aeeb-54570cec737a</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyActivityStream
&Version=2014-10-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a566d02a-99f4-4e64-a508-36004d21c33c
content-length: 291
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter ResourceArn must be provided and must not be blank.</Message>
  </Error>
  <RequestId>a566d02a-99f4-4e64-a508-36004d21c33c</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyCertificates

Override the system-default Secure Sockets Layer/Transport Layer Security (SSL/TLS) certificate for Amazon RDS for new DB instances, or remove the override.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCertificates
&Version=2014-10-31
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fa4a5ba8-d2c5-41f3-8eff-1b530fef99a1
content-length: 388
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Specify either CertificateIdentifier, to override the default certificate for new DB instances, or RemoveCustomerOverride, to remove an override that is set</Message>
  </Error>
  <RequestId>fa4a5ba8-d2c5-41f3-8eff-1b530fef99a1</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCurrentDBClusterCapacity
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 01c21450-d159-429e-b055-4629e8eedbda
content-length: 255
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster example not found.</Message>
  </Error>
  <RequestId>01c21450-d159-429e-b055-4629e8eedbda</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyCustomDBEngineVersion

Modifies the status of a custom engine version (CEV).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCustomDBEngineVersion
&Version=2014-10-31
&Engine=example
&EngineVersion=example
```

```http
HTTP/1.1 403 Forbidden
content-type: text/xml
x-amzn-requestid: 60c39969-d262-4e6c-ac24-6d814e8cf627
content-length: 318
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>The custom engine version you requested may not exist or you don&apos;t have the required permission.</Message>
  </Error>
  <RequestId>60c39969-d262-4e6c-ac24-6d814e8cf627</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBCapacityReservation
&Version=2014-10-31
&DBCapacityReservationIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 705f914b-3e8f-41d9-9f05-ece4273d7f72
content-length: 263
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>No modifications were requested</Message>
  </Error>
  <RequestId>705f914b-3e8f-41d9-9f05-ece4273d7f72</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyDBCluster

Modifies the settings of an Amazon Aurora DB cluster or a Multi-AZ DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 7a742640-ca27-4865-b568-91f3286bb4d4
content-length: 246
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster not found</Message>
  </Error>
  <RequestId>7a742640-ca27-4865-b568-91f3286bb4d4</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBClusterEndpoint
&Version=2014-10-31
&DBClusterEndpointIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 588e1a74-7834-441b-b0e4-1c2ea3df68ca
content-length: 263
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>No modifications were requested</Message>
  </Error>
  <RequestId>588e1a74-7834-441b-b0e4-1c2ea3df68ca</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyDBClusterParameterGroup

Modifies the parameters of a DB cluster parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBClusterParameterGroup
&Version=2014-10-31
&DBClusterParameterGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f60c3048-1c5f-4e15-a682-a2fdcb1b6f0b
content-length: 258
date: Wed, 16 Dec 2026 09:58:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Please specify a value for parameter &apos;parameters&apos;.</Message>
  </Error>
  <RequestId>f60c3048-1c5f-4e15-a682-a2fdcb1b6f0b</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyDBClusterSnapshotAttribute

Adds an attribute and values to, or removes an attribute and values from, a manual DB cluster snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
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
x-amzn-requestid: 88dad686-9ceb-4b6b-9bf6-7bd8a50cf294
content-length: 320
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationException</Code>
    <Message>invalid value &apos;example&apos; for AttributeName: the only valid value is &apos;restore&apos;</Message>
  </Error>
  <RequestId>88dad686-9ceb-4b6b-9bf6-7bd8a50cf294</RequestId>
</ErrorResponse>
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ModifyDBInstance

Modifies settings for a DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b6a38935-aa55-4cfb-af81-3f0b9cdcdc88
content-length: 253
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DB instance not found: example</Message>
  </Error>
  <RequestId>b6a38935-aa55-4cfb-af81-3f0b9cdcdc88</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDBParameterGroup

Modifies the parameters of a DB parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBParameterGroup
&Version=2014-10-31
&DBParameterGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 196187d0-daaf-499d-b6d0-590a921aa373
content-length: 258
date: Wed, 16 Dec 2026 09:58:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Please specify a value for parameter &apos;parameters&apos;.</Message>
  </Error>
  <RequestId>196187d0-daaf-499d-b6d0-590a921aa373</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyDBProxy

Changes the settings for an existing DB proxy.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBProxy
&Version=2014-10-31
&DBProxyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8d52ccc3-3f28-48e3-b8b7-447d9907abeb
content-length: 263
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyNotFoundFault</Code>
    <Message>DBProxy &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>8d52ccc3-3f28-48e3-b8b7-447d9907abeb</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBProxyEndpoint
&Version=2014-10-31
&DBProxyEndpointName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e7f9cee8-eaca-4e8c-a338-a4319ec1d37a
content-length: 279
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyEndpointNotFoundFault</Code>
    <Message>DBProxyEndpoint &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>e7f9cee8-eaca-4e8c-a338-a4319ec1d37a</RequestId>
</ErrorResponse>
```

`404` `DBProxyEndpointNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDBProxyTargetGroup

Modifies the properties of a DBProxyTargetGroup .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBProxyTargetGroup
&Version=2014-10-31
&TargetGroupName=example
&DBProxyName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 30390970-aacc-4569-ab33-6138d0af7397
content-length: 263
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBProxyNotFoundFault</Code>
    <Message>DBProxy &apos;example&apos; not found.</Message>
  </Error>
  <RequestId>30390970-aacc-4569-ab33-6138d0af7397</RequestId>
</ErrorResponse>
```

`404` `DBProxyNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyDBRecommendation

Updates the recommendation status and recommended action status for the specified recommendation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBRecommendation
&Version=2014-10-31
&RecommendationId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: d4b4015d-a064-42dc-bb7c-1ea331f4729a
content-length: 304
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation ModifyDBRecommendation is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>d4b4015d-a064-42dc-bb7c-1ea331f4729a</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ModifyDBShardGroup

Modifies the settings of an Aurora Limitless Database DB shard group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBShardGroup
&Version=2014-10-31
&DBShardGroupIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 14d73fb3-defc-4347-827c-ba19f209bafe
content-length: 310
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBShardGroupNotFound</Code>
    <Message>The DB shard group with requested identifier in requested account doesn&apos;t exist.</Message>
  </Error>
  <RequestId>14d73fb3-defc-4347-827c-ba19f209bafe</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBSnapshot
&Version=2014-10-31
&DBSnapshotIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2b5c4a3e-bbdf-45df-8321-eee7b0af8054
content-length: 264
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSnapshotNotFound</Code>
    <Message>Could not find snapshot with name example</Message>
  </Error>
  <RequestId>2b5c4a3e-bbdf-45df-8321-eee7b0af8054</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBSnapshotAttribute
&Version=2014-10-31
&DBSnapshotIdentifier=example
&AttributeName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b4145558-c9a4-48d3-b37c-ccee72af2006
content-length: 320
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationException</Code>
    <Message>invalid value &apos;example&apos; for AttributeName: the only valid value is &apos;restore&apos;</Message>
  </Error>
  <RequestId>b4145558-c9a4-48d3-b37c-ccee72af2006</RequestId>
</ErrorResponse>
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ModifyDBSubnetGroup

Modifies an existing DB subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 108
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyDBSubnetGroup
&Version=2014-10-31
&DBSubnetGroupName=example
&SubnetIds.SubnetIdentifier.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: aaf47a19-469a-4a0e-9a0c-5cbd67a725c7
content-length: 323
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidSubnet</Code>
    <Message>&apos;example&apos; is not an EC2 subnet id (expected subnet- followed by 8 or 17 hexadecimal characters)</Message>
  </Error>
  <RequestId>aaf47a19-469a-4a0e-9a0c-5cbd67a725c7</RequestId>
</ErrorResponse>
```

`400` `InvalidSubnet`.

### ModifyEventSubscription

Modifies an existing RDS event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyEventSubscription
&Version=2014-10-31
&SubscriptionName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 77dffecd-d60a-468c-affb-7ee22c426f07
content-length: 262
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SubscriptionNotFound</Code>
    <Message>Event Subscription example not found.</Message>
  </Error>
  <RequestId>77dffecd-d60a-468c-affb-7ee22c426f07</RequestId>
</ErrorResponse>
```

`404` `SubscriptionNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyGlobalCluster

Modifies a setting for an Amazon Aurora global database cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyGlobalCluster
&Version=2014-10-31
&GlobalClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a4ee3191-d824-4aa5-a200-80df4a1c3340
content-length: 275
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalClusterNotFoundFault</Code>
    <Message>Global cluster &apos;example&apos; not found</Message>
  </Error>
  <RequestId>a4ee3191-d824-4aa5-a200-80df4a1c3340</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIntegration
&Version=2014-10-31
&IntegrationIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e83e5ce7-e526-4da5-8101-5f75f158e99f
content-length: 263
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>No modifications were requested</Message>
  </Error>
  <RequestId>e83e5ce7-e526-4da5-8101-5f75f158e99f</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyOptionGroup

Modifies an existing option group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyOptionGroup
&Version=2014-10-31
&OptionGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9185db2d-4266-483c-8239-015c2bbcaed3
content-length: 282
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>At least one option must be added, modified, or removed.</Message>
  </Error>
  <RequestId>9185db2d-4266-483c-8239-015c2bbcaed3</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTenantDatabase
&Version=2014-10-31
&DBInstanceIdentifier=example
&TenantDBName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 69c59771-55f7-445c-a8a8-d9dec8d0ff59
content-length: 252
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>69c59771-55f7-445c-a8a8-d9dec8d0ff59</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PromoteReadReplica

Promotes a read replica DB instance to a standalone DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PromoteReadReplica
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c3a2077a-00c6-4da8-8ed6-d486f30f139f
content-length: 253
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DB Instance not found: example</Message>
  </Error>
  <RequestId>c3a2077a-00c6-4da8-8ed6-d486f30f139f</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PromoteReadReplicaDBCluster

Promotes a read replica DB cluster to a standalone DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PromoteReadReplicaDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 3e7e0b42-091b-4c66-93f6-0667857b4aba
content-length: 295
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>The source cluster could not be found or cannot be accessed: example</Message>
  </Error>
  <RequestId>3e7e0b42-091b-4c66-93f6-0667857b4aba</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PurchaseReservedDBInstancesOffering
&Version=2014-10-31
&ReservedDBInstancesOfferingId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e24a25d6-01c5-48aa-8acc-7374b949d6cb
content-length: 283
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>ReservedDBInstanceOfferingId must be in valid UUID format</Message>
  </Error>
  <RequestId>e24a25d6-01c5-48aa-8acc-7374b949d6cb</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RebootDBCluster

You might need to reboot your DB cluster, usually for maintenance reasons.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebootDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 03c87fd4-1e7d-4348-af2f-8a51643fbb23
content-length: 295
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>The source cluster could not be found or cannot be accessed: example</Message>
  </Error>
  <RequestId>03c87fd4-1e7d-4348-af2f-8a51643fbb23</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RebootDBInstance

You might need to reboot your DB instance, usually for maintenance reasons.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebootDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 5de6cb1d-934d-4187-90ed-8dbd21b0f5d0
content-length: 252
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance not found: example</Message>
  </Error>
  <RequestId>5de6cb1d-934d-4187-90ed-8dbd21b0f5d0</RequestId>
</ErrorResponse>
```

`404` `DBInstanceNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RebootDBShardGroup

You might need to reboot your DB shard group, usually for maintenance reasons.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebootDBShardGroup
&Version=2014-10-31
&DBShardGroupIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1aed0f74-c082-417b-83dc-5af8816eb8d0
content-length: 272
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBShardGroupNotFound</Code>
    <Message>DB shard group not found or can not be accessed</Message>
  </Error>
  <RequestId>1aed0f74-c082-417b-83dc-5af8816eb8d0</RequestId>
</ErrorResponse>
```

`404` `DBShardGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RegisterDBProxyTargets

Associate one or more DBProxyTarget data structures with a DBProxyTargetGroup .

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterDBProxyTargets
&Version=2014-10-31
&DBProxyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2bbc5ea1-397e-4df3-9c64-bb1921e84706
content-length: 277
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Missing DB instance or DB cluster identifier.</Message>
  </Error>
  <RequestId>2bbc5ea1-397e-4df3-9c64-bb1921e84706</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RemoveFromGlobalCluster

Detaches an Aurora secondary cluster from an Aurora global database cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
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
x-amzn-requestid: 2d0ea466-7777-4498-92af-2a8bf330c810
content-length: 275
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalClusterNotFoundFault</Code>
    <Message>Global cluster &apos;example&apos; not found</Message>
  </Error>
  <RequestId>2d0ea466-7777-4498-92af-2a8bf330c810</RequestId>
</ErrorResponse>
```

`404` `GlobalClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveRoleFromDBCluster

Removes the asssociation of an Amazon Web Services Identity and Access Management (IAM) role from a DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 106
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveRoleFromDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
&RoleArn=example0000000000000
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3afb8d89-216a-4db3-83d9-7c130cb17779
content-length: 401
date: Wed, 16 Dec 2026 09:58:19 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>1 validation error detected: Value &apos;example0000000000000&apos; at &apos;roleArn&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:aws[a-z-]*:iam::[0-9]*:role/.*</Message>
  </Error>
  <RequestId>3afb8d89-216a-4db3-83d9-7c130cb17779</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RemoveRoleFromDBInstance

Disassociates an Amazon Web Services Identity and Access Management (IAM) role from a DB instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveRoleFromDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
&RoleArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&FeatureName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3445b466-b704-4cc7-95dd-a2091f00f721
content-length: 294
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid Role ARN: arn:aws:rds:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>3445b466-b704-4cc7-95dd-a2091f00f721</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RemoveSourceIdentifierFromSubscription

Removes a source identifier from an existing RDS event notification subscription.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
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
x-amzn-requestid: dbe20138-5cee-4ebf-8b3a-f69f56ba24af
content-length: 262
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>SubscriptionNotFound</Code>
    <Message>Event Subscription example not found.</Message>
  </Error>
  <RequestId>dbe20138-5cee-4ebf-8b3a-f69f56ba24af</RequestId>
</ErrorResponse>
```

`404` `SubscriptionNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveTagsFromResource

Removes metadata tags from an Amazon RDS resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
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
x-amzn-requestid: 8903ba14-2c48-4e75-8f55-960c1ed1360d
content-length: 256
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid resource name: example</Message>
  </Error>
  <RequestId>8903ba14-2c48-4e75-8f55-960c1ed1360d</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ResetDBClusterParameterGroup

Modifies the parameters of a DB cluster parameter group to the default value.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetDBClusterParameterGroup
&Version=2014-10-31
&DBClusterParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 455beba7-9296-4c89-b3da-c9a47cd8d4e0
content-length: 271
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBClusterParameterGroup not found: example</Message>
  </Error>
  <RequestId>455beba7-9296-4c89-b3da-c9a47cd8d4e0</RequestId>
</ErrorResponse>
```

`404` `DBParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ResetDBParameterGroup

Modifies the parameters of a DB parameter group to the engine/system default value.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetDBParameterGroup
&Version=2014-10-31
&DBParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 28862d43-3f9e-4f63-bcb0-3e368353c23c
content-length: 264
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBParameterGroupNotFound</Code>
    <Message>DBParameterGroup not found: example</Message>
  </Error>
  <RequestId>28862d43-3f9e-4f63-bcb0-3e368353c23c</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 266
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 75dd0d5c-154c-4d73-b0da-e95f60c1e323
content-length: 295
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>You can&apos;t restore to example from an S3 backup of example.</Message>
  </Error>
  <RequestId>75dd0d5c-154c-4d73-b0da-e95f60c1e323</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RestoreDBClusterFromSnapshot

Creates a new DB cluster from a DB snapshot or DB cluster snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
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
x-amzn-requestid: 7030d480-9a56-4763-b290-8b37b70e4528
content-length: 243
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid DB engine</Message>
  </Error>
  <RequestId>7030d480-9a56-4763-b290-8b37b70e4528</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreDBClusterToPointInTime
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b42dfe34-3c5a-4ed0-b387-9b2cfa100bad
content-length: 362
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>either SourceDBClusterIdentifier or SourceDbClusterResourceId must be specified: a point-in-time restore reads a source DB cluster</Message>
  </Error>
  <RequestId>b42dfe34-3c5a-4ed0-b387-9b2cfa100bad</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RestoreDBInstanceFromDBSnapshot

Creates a new DB instance from a DB snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreDBInstanceFromDBSnapshot
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 50d48772-94cb-4cbf-aa57-af46c6559f01
content-length: 324
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>DBSnapshotIdentifier must be specified when DBClusterSnapshotIdentifier isn&apos;t specified</Message>
  </Error>
  <RequestId>50d48772-94cb-4cbf-aa57-af46c6559f01</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 269
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: c4998e03-6f22-4709-b11c-82aff6796b79
content-length: 295
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>You can&apos;t restore to example from an S3 backup of example.</Message>
  </Error>
  <RequestId>c4998e03-6f22-4709-b11c-82aff6796b79</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestoreDBInstanceToPointInTime
&Version=2014-10-31
&TargetDBInstanceIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 60c05bde-07ba-4650-a739-a32d070975bd
content-length: 313
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>If UseLatestRestoreTime is not true, the RestoreTime parameter must be specified.</Message>
  </Error>
  <RequestId>60c05bde-07ba-4650-a739-a32d070975bd</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RevokeDBSecurityGroupIngress

Revokes ingress from a DBSecurityGroup for previously authorized IP ranges or EC2 or VPC security groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 82
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeDBSecurityGroupIngress
&Version=2014-10-31
&DBSecurityGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: daec41e7-5d55-47ab-8628-feaf1da6f7f8
content-length: 262
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBSecurityGroupNotFound</Code>
    <Message>DBSecurityGroup not found: example</Message>
  </Error>
  <RequestId>daec41e7-5d55-47ab-8628-feaf1da6f7f8</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 147
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartActivityStream
&Version=2014-10-31
&ResourceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Mode=sync
&KmsKeyId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 67235e95-1d54-42c4-b3ab-65afc2bb7299
content-length: 336
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>KMSKeyNotAccessibleFault</Code>
    <Message>The specified KMS key [example] does not exist, is not enabled or you do not have permissions to access it.</Message>
  </Error>
  <RequestId>67235e95-1d54-42c4-b3ab-65afc2bb7299</RequestId>
</ErrorResponse>
```

`400` `KMSKeyNotAccessibleFault`.

### StartDBCluster

Starts an Amazon Aurora DB cluster that was stopped using the Amazon Web Services console, the stop-db-cluster CLI command, or the StopDBCluster operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f468d7d0-29dd-48eb-b91d-65c5fbef4962
content-length: 255
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster example not found.</Message>
  </Error>
  <RequestId>f468d7d0-29dd-48eb-b91d-65c5fbef4962</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StartDBInstance

Starts an Amazon RDS DB instance that was stopped using the Amazon Web Services console, the stop-db-instance CLI command, or the StopDBInstance operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f9141a26-cd02-4fc8-b79c-d85df4b48c6f
content-length: 252
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance example not found.</Message>
  </Error>
  <RequestId>f9141a26-cd02-4fc8-b79c-d85df4b48c6f</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartDBInstanceAutomatedBackupsReplication
&Version=2014-10-31
&SourceDBInstanceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1dba7145-79b2-4780-a355-e6230e7fdc81
content-length: 351
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter SourceDBInstanceArn must name the ARN of a DB instance; got arn:aws:rds:us-east-1:000000000000:example/example.</Message>
  </Error>
  <RequestId>1dba7145-79b2-4780-a355-e6230e7fdc81</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### StartExportTask

Starts an export of DB snapshot or DB cluster data to Amazon S3.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 255
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: bbafb819-ee10-4102-b831-816686d83d33
content-length: 283
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>KMSKeyNotAccessibleFault</Code>
    <Message>The KMS key example doesn&apos;t exist or is disabled.</Message>
  </Error>
  <RequestId>bbafb819-ee10-4102-b831-816686d83d33</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopActivityStream
&Version=2014-10-31
&ResourceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 02e788da-827c-4c42-8425-6e6a97bc88f0
content-length: 299
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid resource name: arn:aws:rds:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>02e788da-827c-4c42-8425-6e6a97bc88f0</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### StopDBCluster

Stops an Amazon Aurora DB cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopDBCluster
&Version=2014-10-31
&DBClusterIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ce695a21-5c55-4101-8d7d-3eadc7637036
content-length: 255
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBClusterNotFoundFault</Code>
    <Message>DBCluster example not found.</Message>
  </Error>
  <RequestId>ce695a21-5c55-4101-8d7d-3eadc7637036</RequestId>
</ErrorResponse>
```

`404` `DBClusterNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### StopDBInstance

Stops an Amazon RDS DB instance temporarily.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopDBInstance
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 5276f9f1-f14b-4cbc-91cc-4991dabfa710
content-length: 252
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>DBInstance example not found.</Message>
  </Error>
  <RequestId>5276f9f1-f14b-4cbc-91cc-4991dabfa710</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopDBInstanceAutomatedBackupsReplication
&Version=2014-10-31
&SourceDBInstanceArn=arn%3Aaws%3Ards%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 510b5054-095c-49d4-99d0-9919cdb5254d
content-length: 351
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter SourceDBInstanceArn must name the ARN of a DB instance; got arn:aws:rds:us-east-1:000000000000:example/example.</Message>
  </Error>
  <RequestId>510b5054-095c-49d4-99d0-9919cdb5254d</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SwitchoverBlueGreenDeployment
&Version=2014-10-31
&BlueGreenDeploymentIdentifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 15bae8dd-caf7-415b-bb1d-c32a59291051
content-length: 275
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid blue-green deployment identifier: example</Message>
  </Error>
  <RequestId>15bae8dd-caf7-415b-bb1d-c32a59291051</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### SwitchoverGlobalCluster

Switches over the specified secondary DB cluster to be the new primary DB cluster in the global database cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095819Z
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
x-amzn-requestid: c342ab78-36e4-4c4e-a4f9-3fde71144272
content-length: 275
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalClusterNotFoundFault</Code>
    <Message>Global cluster &apos;example&apos; not found</Message>
  </Error>
  <RequestId>c342ab78-36e4-4c4e-a4f9-3fde71144272</RequestId>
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
X-Amz-Date: 20261216T095819Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/rds/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SwitchoverReadReplica
&Version=2014-10-31
&DBInstanceIdentifier=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e675a0e0-94e5-498a-8432-863b097cc23a
content-length: 266
date: Wed, 16 Dec 2026 09:58:19 GMT

<ErrorResponse xmlns="http://rds.amazonaws.com/doc/2014-10-31/">
  <Error>
    <Type>Sender</Type>
    <Code>DBInstanceNotFound</Code>
    <Message>The DB instance wasn&apos;t found: example.</Message>
  </Error>
  <RequestId>e675a0e0-94e5-498a-8432-863b097cc23a</RequestId>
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
