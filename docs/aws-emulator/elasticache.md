# Amazon ElastiCache

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `ElastiCache`
- **sigv4 signing name:** `elasticache`
- **Endpoint prefix:** `elasticache`
- **ARN namespace:** `elasticache`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `elasticache`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `DescribeCacheClusters`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:elasticache" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-www-form-urlencoded; charset=utf-8' \
  --data-binary 'Action=DescribeCacheClusters&Version=2015-02-02' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a cache subnet group and a Redis cluster, inspect them, and delete them. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateCacheSubnetGroup

A subnet group says which subnets the cache nodes may be placed in.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 227
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=docs-demo
&CacheSubnetGroupDescription=docs%20demo
&SubnetIds.SubnetIdentifier.1=subnet-00000000000000007
&SubnetIds.SubnetIdentifier.2=subnet-00000000000000009
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1129
date: Wed, 16 Dec 2026 09:57:47 GMT

<CreateCacheSubnetGroupResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <CreateCacheSubnetGroupResult>
    <CacheSubnetGroup xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
      <CacheSubnetGroupName>docs-demo</CacheSubnetGroupName>
      <CacheSubnetGroupDescription>docs demo</CacheSubnetGroupDescription>
      <VpcId>vpc-00000000000000001</VpcId>
      <Subnets>
        <Subnet>
          <SubnetIdentifier>subnet-00000000000000007</SubnetIdentifier>
          <SubnetAvailabilityZone>
            <Name>us-east-1a</Name>
          </SubnetAvailabilityZone>
          <SupportedNetworkTypes>
            <member>ipv4</member>
          </SupportedNetworkTypes>
        </Subnet>
        <Subnet>
          <SubnetIdentifier>subnet-00000000000000009</SubnetIdentifier>
          <SubnetAvailabilityZone>
            <Name>us-east-1b</Name>
          </SubnetAvailabilityZone>
          <SupportedNetworkTypes>
            <member>ipv4</member>
          </SupportedNetworkTypes>
        </Subnet>
      </Subnets>
      <ARN>arn:aws:elasticache:us-east-1:000000000000:subnetgroup:docs-demo</ARN>
      <SupportedNetworkTypes>
        <member>ipv4</member>
      </SupportedNetworkTypes>
    </CacheSubnetGroup>
  </CreateCacheSubnetGroupResult>
  <ResponseMetadata>
    <RequestId>3e7a18e4-24a2-41f6-ba3c-a6640eacf6b9</RequestId>
  </ResponseMetadata>
</CreateCacheSubnetGroupResponse>
```

### 2. CreateCacheCluster

The cluster starts in `creating`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 164
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheCluster
&Version=2015-02-02
&CacheClusterId=docs-demo-redis
&NumCacheNodes=1
&CacheNodeType=cache.t3.micro
&Engine=redis
&CacheSubnetGroupName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1833
date: Wed, 16 Dec 2026 09:57:47 GMT

<CreateCacheClusterResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <CreateCacheClusterResult>
    <CacheCluster xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
      <CacheClusterId>docs-demo-redis</CacheClusterId>
      <ClientDownloadLandingPage>https://127.0.0.1:9297/elasticache/home#client-download:</ClientDownloadLandingPage>
      <CacheNodeType>cache.t3.micro</CacheNodeType>
      <Engine>redis</Engine>
      <EngineVersion>7.1.0</EngineVersion>
      <CacheClusterStatus>creating</CacheClusterStatus>
      <NumCacheNodes>1</NumCacheNodes>
      <PreferredAvailabilityZone>us-east-1a</PreferredAvailabilityZone>
      <CacheClusterCreateTime>2026-12-16T09:57:47.514789Z</CacheClusterCreateTime>
      <PreferredMaintenanceWindow>sun:23:00-mon:01:30</PreferredMaintenanceWindow>
      <PendingModifiedValues></PendingModifiedValues>
      <CacheSecurityGroups></CacheSecurityGroups>
      <CacheParameterGroup>
        <CacheParameterGroupName>default.redis7</CacheParameterGroupName>
        <ParameterApplyStatus>in-sync</ParameterApplyStatus>
        <CacheNodeIdsToReboot></CacheNodeIdsToReboot>
      </CacheParameterGroup>
      <CacheSubnetGroupName>docs-demo</CacheSubnetGroupName>
      <AutoMinorVersionUpgrade>true</AutoMinorVersionUpgrade>
      <SnapshotRetentionLimit>0</SnapshotRetentionLimit>
      <AuthTokenEnabled>false</AuthTokenEnabled>
      <TransitEncryptionEnabled>false</TransitEncryptionEnabled>
      <AtRestEncryptionEnabled>false</AtRestEncryptionEnabled>
      <ARN>arn:aws:elasticache:us-east-1:000000000000:cluster:docs-demo-redis</ARN>
      <ReplicationGroupLogDeliveryEnabled>false</ReplicationGroupLogDeliveryEnabled>
      <LogDeliveryConfigurations></LogDeliveryConfigurations>
      <NetworkType>ipv4</NetworkType>
      <IpDiscovery>ipv4</IpDiscovery>
      <DeleteProtection>false</DeleteProtection>
    </CacheCluster>
  </CreateCacheClusterResult>
  <ResponseMetadata>
    <RequestId>12a934eb-9ded-4382-ac1c-87a15cdd4e01</RequestId>
  </ResponseMetadata>
</CreateCacheClusterResponse>
```

### 3. DescribeCacheClusters

Poll until `available`. The node's endpoint is a local address and port the emulator opened for it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheClusters
&Version=2015-02-02
&CacheClusterId=docs-demo-redis
&ShowCacheNodeInfo=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1876
date: Wed, 16 Dec 2026 09:57:47 GMT

<DescribeCacheClustersResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeCacheClustersResult>
    <CacheClusters>
      <CacheCluster xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <CacheClusterId>docs-demo-redis</CacheClusterId>
        <ClientDownloadLandingPage>https://127.0.0.1:9297/elasticache/home#client-download:</ClientDownloadLandingPage>
        <CacheNodeType>cache.t3.micro</CacheNodeType>
        <Engine>redis</Engine>
        <EngineVersion>7.1.0</EngineVersion>
        <CacheClusterStatus>creating</CacheClusterStatus>
        <NumCacheNodes>1</NumCacheNodes>
        <PreferredAvailabilityZone>us-east-1a</PreferredAvailabilityZone>
        <CacheClusterCreateTime>2026-12-16T09:57:47.514789Z</CacheClusterCreateTime>
        <PreferredMaintenanceWindow>sun:23:00-mon:01:30</PreferredMaintenanceWindow>
        <PendingModifiedValues></PendingModifiedValues>
        <CacheSecurityGroups></CacheSecurityGroups>
        <CacheParameterGroup>
          <CacheParameterGroupName>default.redis7</CacheParameterGroupName>
          <ParameterApplyStatus>in-sync</ParameterApplyStatus>
          <CacheNodeIdsToReboot></CacheNodeIdsToReboot>
        </CacheParameterGroup>
        <CacheSubnetGroupName>docs-demo</CacheSubnetGroupName>
        <AutoMinorVersionUpgrade>true</AutoMinorVersionUpgrade>
        <SnapshotRetentionLimit>0</SnapshotRetentionLimit>
        <AuthTokenEnabled>false</AuthTokenEnabled>
        <TransitEncryptionEnabled>false</TransitEncryptionEnabled>
        <AtRestEncryptionEnabled>false</AtRestEncryptionEnabled>
        <ARN>arn:aws:elasticache:us-east-1:000000000000:cluster:docs-demo-redis</ARN>
        <ReplicationGroupLogDeliveryEnabled>false</ReplicationGroupLogDeliveryEnabled>
        <LogDeliveryConfigurations></LogDeliveryConfigurations>
        <NetworkType>ipv4</NetworkType>
        <IpDiscovery>ipv4</IpDiscovery>
        <DeleteProtection>false</DeleteProtection>
      </CacheCluster>
    </CacheClusters>
  </DescribeCacheClustersResult>
  <ResponseMetadata>
    <RequestId>f6cbb1dc-695f-416e-888c-3304f81b1429</RequestId>
  </ResponseMetadata>
</DescribeCacheClustersResponse>
```

### 4. DescribeCacheClusters

An unknown id answers `CacheClusterNotFound`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheClusters
&Version=2015-02-02
&CacheClusterId=nope
```

**Response**

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 66fd0c20-080b-44fe-9fcb-c5b4eaf75df2
content-length: 261
date: Wed, 16 Dec 2026 09:57:47 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: nope</Message>
  </Error>
  <RequestId>66fd0c20-080b-44fe-9fcb-c5b4eaf75df2</RequestId>
</ErrorResponse>
```

### 5. DeleteCacheCluster

Deletion moves the cluster to `deleting`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095750Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheCluster
&Version=2015-02-02
&CacheClusterId=docs-demo-redis
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1930
date: Wed, 16 Dec 2026 09:57:50 GMT

<DeleteCacheClusterResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DeleteCacheClusterResult>
    <CacheCluster xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
      <CacheClusterId>docs-demo-redis</CacheClusterId>
      <ConfigurationEndpoint>
        <Address>127.0.135.253</Address>
        <Port>34813</Port>
      </ConfigurationEndpoint>
      <ClientDownloadLandingPage>https://127.0.0.1:9297/elasticache/home#client-download:</ClientDownloadLandingPage>
      <CacheNodeType>cache.t3.micro</CacheNodeType>
      <Engine>redis</Engine>
      <EngineVersion>7.1.0</EngineVersion>
      <CacheClusterStatus>deleting</CacheClusterStatus>
      <NumCacheNodes>1</NumCacheNodes>
      <PreferredAvailabilityZone>us-east-1a</PreferredAvailabilityZone>
      <CacheClusterCreateTime>2026-12-16T09:57:47.514789Z</CacheClusterCreateTime>
      <PreferredMaintenanceWindow>sun:23:00-mon:01:30</PreferredMaintenanceWindow>
      <PendingModifiedValues></PendingModifiedValues>
      <CacheSecurityGroups></CacheSecurityGroups>
      <CacheParameterGroup>
        <CacheParameterGroupName>default.redis7</CacheParameterGroupName>
        <ParameterApplyStatus>in-sync</ParameterApplyStatus>
        <CacheNodeIdsToReboot></CacheNodeIdsToReboot>
      </CacheParameterGroup>
      <CacheSubnetGroupName>docs-demo</CacheSubnetGroupName>
      <AutoMinorVersionUpgrade>true</AutoMinorVersionUpgrade>
      <SnapshotRetentionLimit>0</SnapshotRetentionLimit>
      <AuthTokenEnabled>false</AuthTokenEnabled>
      <TransitEncryptionEnabled>false</TransitEncryptionEnabled>
      <AtRestEncryptionEnabled>false</AtRestEncryptionEnabled>
      <ARN>arn:aws:elasticache:us-east-1:000000000000:cluster:docs-demo-redis</ARN>
      <ReplicationGroupLogDeliveryEnabled>false</ReplicationGroupLogDeliveryEnabled>
      <LogDeliveryConfigurations></LogDeliveryConfigurations>
      <NetworkType>ipv4</NetworkType>
      <IpDiscovery>ipv4</IpDiscovery>
      <DeleteProtection>false</DeleteProtection>
    </CacheCluster>
  </DeleteCacheClusterResult>
  <ResponseMetadata>
    <RequestId>849dc834-0d0e-49ce-a4fe-1cbeedec4eba</RequestId>
  </ResponseMetadata>
</DeleteCacheClusterResponse>
```

### 6. DescribeCacheClusters

Poll until the cluster is gone, so the subnet group is free.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheClusters
&Version=2015-02-02
&CacheClusterId=docs-demo-redis
```

**Response**

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 36bc3941-a5d4-4bde-a20e-b4efea7c48d0
content-length: 272
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: docs-demo-redis</Message>
  </Error>
  <RequestId>36bc3941-a5d4-4bde-a20e-b4efea7c48d0</RequestId>
</ErrorResponse>
```

### 7. DeleteCacheSubnetGroup

Remove the subnet group.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 279
date: Wed, 16 Dec 2026 09:57:53 GMT

<DeleteCacheSubnetGroupResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DeleteCacheSubnetGroupResult></DeleteCacheSubnetGroupResult>
  <ResponseMetadata>
    <RequestId>f55c84cd-0eec-41ea-aba0-d56ae8095c29</RequestId>
  </ResponseMetadata>
</DeleteCacheSubnetGroupResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 77 operations, 17 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.1285* answered `501` in 1.0.1031. Operations marked *Implemented as of emulator 1.0.595* answered `501` in 1.0.385 and were captured again on 2026-11-24.

### AddTagsToResource

A tag is a key-value pair where the key and value are case-sensitive.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTagsToResource
&Version=2015-02-02
&ResourceName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d914dd9c-0d1d-43bb-bb4e-638d1006b751
content-length: 234
date: Wed, 16 Dec 2026 09:57:53 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter Tags must be provided.</Message>
  </Error>
  <RequestId>d914dd9c-0d1d-43bb-bb4e-638d1006b751</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AuthorizeCacheSecurityGroupIngress

Allows network ingress to a cache security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeCacheSecurityGroupIngress
&Version=2015-02-02
&CacheSecurityGroupName=example
&EC2SecurityGroupName=example
&EC2SecurityGroupOwnerId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ac016ad1-f840-4a2a-8faf-f79c5c1febfa
content-length: 317
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>ac016ad1-f840-4a2a-8faf-f79c5c1febfa</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### BatchApplyUpdateAction

Apply the service update.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchApplyUpdateAction
&Version=2015-02-02
&ServiceUpdateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d7abc0a1-82a5-4773-a3d6-ba476612a6aa
content-length: 340
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>CacheClusterIds or ReplicationGroupIds must name at least one resource to apply service update example to.</Message>
  </Error>
  <RequestId>d7abc0a1-82a5-4773-a3d6-ba476612a6aa</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### BatchStopUpdateAction

Stop the service update.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchStopUpdateAction
&Version=2015-02-02
&ServiceUpdateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 53120f2e-a04c-4550-a502-cd72ff2ed84c
content-length: 339
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>CacheClusterIds or ReplicationGroupIds must name at least one resource to stop service update example on.</Message>
  </Error>
  <RequestId>53120f2e-a04c-4550-a502-cd72ff2ed84c</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CompleteMigration

Completes the migration of data.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CompleteMigration
&Version=2015-02-02
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a377e212-c858-4a36-aeec-a7f82fd17364
content-length: 336
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Either ReplicationGroupId or ServerlessCacheName must be provided to name the target of the migration.</Message>
  </Error>
  <RequestId>a377e212-c858-4a36-aeec-a7f82fd17364</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CopyServerlessCacheSnapshot

Creates a copy of an existing serverless cache’s snapshot.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyServerlessCacheSnapshot
&Version=2015-02-02
&SourceServerlessCacheSnapshotName=example
&TargetServerlessCacheSnapshotName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 45bca91a-0262-43b7-bafc-b60542dd1cf0
content-length: 297
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheSnapshotNotFoundFault</Code>
    <Message>Source serverless cache snapshot does not exist.</Message>
  </Error>
  <RequestId>45bca91a-0262-43b7-bafc-b60542dd1cf0</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopySnapshot

Makes a copy of an existing snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopySnapshot
&Version=2015-02-02
&SourceSnapshotName=example
&TargetSnapshotName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b567539e-bc4c-47cd-8b39-50592fdb8681
content-length: 270
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>SnapshotNotFoundFault</Code>
    <Message>Snapshot with name example not found</Message>
  </Error>
  <RequestId>b567539e-bc4c-47cd-8b39-50592fdb8681</RequestId>
</ErrorResponse>
```

`404` `SnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateCacheCluster

Creates a cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheCluster
&Version=2015-02-02
&CacheClusterId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b62c8922-5236-49b8-bffc-adb986b54408
content-length: 300
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter CacheNodeType must be provided and must not be null.</Message>
  </Error>
  <RequestId>b62c8922-5236-49b8-bffc-adb986b54408</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createcachecluster) for a successful call.

### CreateCacheParameterGroup

Creates a new Amazon ElastiCache cache parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheParameterGroup
&Version=2015-02-02
&CacheParameterGroupName=example
&CacheParameterGroupFamily=example
&Description=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 017d6389-1078-4a78-90b8-bfdc26b33555
content-length: 306
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>CacheParameterGroupFamily example is not a valid parameter group family.</Message>
  </Error>
  <RequestId>017d6389-1078-4a78-90b8-bfdc26b33555</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateCacheSecurityGroup

Creates a new cache security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheSecurityGroup
&Version=2015-02-02
&CacheSecurityGroupName=example
&Description=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a0e04ab7-2932-4dc8-b514-6787023b768d
content-length: 317
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>a0e04ab7-2932-4dc8-b514-6787023b768d</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateCacheSubnetGroup

Creates a new cache subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=example
&CacheSubnetGroupDescription=example
&SubnetIds.SubnetIdentifier.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4bc5f354-ad50-4570-9964-bcb825fd8fe5
content-length: 279
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidSubnet</Code>
    <Message>Invalid value example for SubnetIds: not a subnet id.</Message>
  </Error>
  <RequestId>4bc5f354-ad50-4570-9964-bcb825fd8fe5</RequestId>
</ErrorResponse>
```

`400` `InvalidSubnet`. See [the walkthrough](#1-createcachesubnetgroup) for a successful call.

### CreateGlobalReplicationGroup

Global Datastore offers fully managed, fast, reliable and secure cross-region replication.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 127
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupIdSuffix=example
&PrimaryReplicationGroupId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 11ca0c2a-aa23-420f-b1e7-423a0879f6ec
content-length: 289
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ReplicationGroupNotFoundFault</Code>
    <Message>Replication group &apos;example&apos; not found</Message>
  </Error>
  <RequestId>11ca0c2a-aa23-420f-b1e7-423a0879f6ec</RequestId>
</ErrorResponse>
```

`404` `ReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateReplicationGroup

Creates a Valkey or Redis OSS (cluster mode disabled) or a Valkey or Redis OSS (cluster mode enabled) replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateReplicationGroup
&Version=2015-02-02
&ReplicationGroupId=example
&ReplicationGroupDescription=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2084
date: Wed, 16 Dec 2026 09:57:53 GMT

<CreateReplicationGroupResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <CreateReplicationGroupResult>
    <ReplicationGroup xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
      <ReplicationGroupId>example</ReplicationGroupId>
      <Description>example</Description>
      <GlobalReplicationGroupInfo></GlobalReplicationGroupInfo>
      <Status>creating</Status>
      <PendingModifiedValues></PendingModifiedValues>
      <MemberClusters>
        <ClusterId>example-001</ClusterId>
      </MemberClusters>
      <NodeGroups>
        <NodeGroup>
          <NodeGroupId>0001</NodeGroupId>
          <Status>creating</Status>
          <PrimaryEndpoint>
            <Address>127.0.149.253</Address>
            <Port>6379</Port>
          </PrimaryEndpoint>
          <ReaderEndpoint>
… (39 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateServerlessCache

Creates a serverless cache.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateServerlessCache
&Version=2015-02-02
&ServerlessCacheName=example
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9a77e1b7-c98a-4bae-978a-d4d9e91f5482
content-length: 285
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Specified engine does not support serverless cache.</Message>
  </Error>
  <RequestId>9a77e1b7-c98a-4bae-978a-d4d9e91f5482</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateServerlessCacheSnapshot

This API creates a copy of an entire ServerlessCache at a specific moment in time.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateServerlessCacheSnapshot
&Version=2015-02-02
&ServerlessCacheSnapshotName=example
&ServerlessCacheName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 9b0858a8-dee2-47ad-a845-73d5c1ce85a6
content-length: 286
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheNotFoundFault</Code>
    <Message>Serverless cache with name example not found.</Message>
  </Error>
  <RequestId>9b0858a8-dee2-47ad-a845-73d5c1ce85a6</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateSnapshot

Creates a copy of an entire cluster or replication group at a specific moment in time.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSnapshot
&Version=2015-02-02
&SnapshotName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 17f897c2-4158-486b-9e02-b274ae1dc406
content-length: 367
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Either CacheClusterId or ReplicationGroupId must be specified: a snapshot is taken of an existing cluster or replication group.</Message>
  </Error>
  <RequestId>17f897c2-4158-486b-9e02-b274ae1dc406</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### CreateUser

For Valkey engine version 7.2 onwards and Redis OSS 6.0 to 7.1: Creates a user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateUser
&Version=2015-02-02
&UserId=example
&UserName=example
&Engine=example
&AccessString=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b3b43976-fdd6-432f-a6a2-7bebc51d5594
content-length: 301
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Access control options are available for Redis version 6.0 onwards.</Message>
  </Error>
  <RequestId>b3b43976-fdd6-432f-a6a2-7bebc51d5594</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateUserGroup

For Valkey engine version 7.2 onwards and Redis OSS 6.0 to 7.1: Creates a user group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateUserGroup
&Version=2015-02-02
&UserGroupId=example
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 607ea7d2-7e65-426a-9a19-b75ed51532f2
content-length: 301
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Access control options are available for Redis version 6.0 onwards.</Message>
  </Error>
  <RequestId>607ea7d2-7e65-426a-9a19-b75ed51532f2</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DecreaseNodeGroupsInGlobalReplicationGroup

Decreases the number of node groups in a Global datastore

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DecreaseNodeGroupsInGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=example
&NodeGroupCount=1
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0627354e-f4aa-4bdf-b2b3-4abbd17183cf
content-length: 408
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: this emulator applies a Global datastore change at once, and the GlobalReplicationGroup shape has no member to report a pending one.</Message>
  </Error>
  <RequestId>0627354e-f4aa-4bdf-b2b3-4abbd17183cf</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DecreaseReplicaCount

Dynamically decreases the number of replicas in a Valkey or Redis OSS (cluster mode disabled) replication group or the number of replica nodes in one or more node groups (shards) of a Valkey or Redis OSS (cluster mode enabled) replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DecreaseReplicaCount
&Version=2015-02-02
&ReplicationGroupId=example
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e29c9e27-4ccd-4e0c-878c-01b6a9ea8bb0
content-length: 326
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: ApplyImmediately=False is not currently supported.</Message>
  </Error>
  <RequestId>e29c9e27-4ccd-4e0c-878c-01b6a9ea8bb0</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteCacheCluster

Deletes a previously provisioned cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheCluster
&Version=2015-02-02
&CacheClusterId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: f9e8d02d-6073-4bbf-95de-eaf17075381e
content-length: 264
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: example</Message>
  </Error>
  <RequestId>f9e8d02d-6073-4bbf-95de-eaf17075381e</RequestId>
</ErrorResponse>
```

`404` `CacheClusterNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-deletecachecluster) for a successful call.

### DeleteCacheParameterGroup

Deletes the specified cache parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheParameterGroup
&Version=2015-02-02
&CacheParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8bf06da6-20db-4e13-882b-3d08c65954ce
content-length: 277
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheParameterGroupNotFound</Code>
    <Message>CacheParameterGroupnot found: example</Message>
  </Error>
  <RequestId>8bf06da6-20db-4e13-882b-3d08c65954ce</RequestId>
</ErrorResponse>
```

`404` `CacheParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteCacheSecurityGroup

Deletes a cache security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheSecurityGroup
&Version=2015-02-02
&CacheSecurityGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e6eec1c7-6d6e-42f2-93d5-453c59ed261f
content-length: 317
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>e6eec1c7-6d6e-42f2-93d5-453c59ed261f</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteCacheSubnetGroup

Deletes a cache subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e1061ea1-ab9b-40d6-9631-f323fd172e5a
content-length: 284
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheSubnetGroupNotFoundFault</Code>
    <Message>Cache Subnet Group example does not exist.</Message>
  </Error>
  <RequestId>e1061ea1-ab9b-40d6-9631-f323fd172e5a</RequestId>
</ErrorResponse>
```

`400` `CacheSubnetGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-deletecachesubnetgroup) for a successful call.

### DeleteGlobalReplicationGroup

Deleting a Global datastore is a two-step process: First, you must DisassociateGlobalReplicationGroup to remove the secondary clusters in the Global datastore.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=example
&RetainPrimaryReplicationGroup=false
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6228ae93-843c-4a8f-9e65-bb93f7745ac9
content-length: 282
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalReplicationGroupNotFoundFault</Code>
    <Message>Global Replication Group not found</Message>
  </Error>
  <RequestId>6228ae93-843c-4a8f-9e65-bb93f7745ac9</RequestId>
</ErrorResponse>
```

`404` `GlobalReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteReplicationGroup

Deletes an existing replication group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteReplicationGroup
&Version=2015-02-02
&ReplicationGroupId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1eae80fd-8120-4b29-8a0a-61588362c053
content-length: 305
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidReplicationGroupState</Code>
    <Message>Cache cluster example-001 is not in a valid state to be deleted.</Message>
  </Error>
  <RequestId>1eae80fd-8120-4b29-8a0a-61588362c053</RequestId>
</ErrorResponse>
```

`400` `InvalidReplicationGroupState`: the placeholder values failed the operation's input validation.

### DeleteServerlessCache

Deletes a specified existing serverless cache.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteServerlessCache
&Version=2015-02-02
&ServerlessCacheName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6de160ad-59d1-436f-b1bc-e1af1169725d
content-length: 286
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheNotFoundFault</Code>
    <Message>Serverless cache with name example not found.</Message>
  </Error>
  <RequestId>6de160ad-59d1-436f-b1bc-e1af1169725d</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteServerlessCacheSnapshot

Deletes an existing serverless cache snapshot.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteServerlessCacheSnapshot
&Version=2015-02-02
&ServerlessCacheSnapshotName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: fb20215d-7d3e-4568-8f3d-f6743a74a881
content-length: 311
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheSnapshotNotFoundFault</Code>
    <Message>Serverless cache snapshot with specified name does not exists.</Message>
  </Error>
  <RequestId>fb20215d-7d3e-4568-8f3d-f6743a74a881</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSnapshot

Deletes an existing snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSnapshot
&Version=2015-02-02
&SnapshotName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 788f0ca2-6073-4665-a161-a48bda2420ae
content-length: 270
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>SnapshotNotFoundFault</Code>
    <Message>Snapshot with name example not found</Message>
  </Error>
  <RequestId>788f0ca2-6073-4665-a161-a48bda2420ae</RequestId>
</ErrorResponse>
```

`404` `SnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUser

For Valkey engine version 7.2 onwards and Redis OSS 6.0 onwards: Deletes a user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUser
&Version=2015-02-02
&UserId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 83aafe97-0701-44d7-90d8-f0a8bf18f61e
content-length: 248
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>UserNotFound</Code>
    <Message>User example not found.</Message>
  </Error>
  <RequestId>83aafe97-0701-44d7-90d8-f0a8bf18f61e</RequestId>
</ErrorResponse>
```

`404` `UserNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserGroup

For Valkey engine version 7.2 onwards and Redis OSS 6.0 onwards: Deletes a user group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUserGroup
&Version=2015-02-02
&UserGroupId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: cb0ec07f-cc6e-4bc0-b50c-57825edc7e48
content-length: 259
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>UserGroupNotFound</Code>
    <Message>User group example not found.</Message>
  </Error>
  <RequestId>cb0ec07f-cc6e-4bc0-b50c-57825edc7e48</RequestId>
</ErrorResponse>
```

`404` `UserGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeCacheClusters

Returns information about all provisioned clusters if no cluster identifier is specified, or about a specific cache cluster if a cluster identifier is supplied.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheClusters
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1817
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeCacheClustersResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeCacheClustersResult>
    <CacheClusters>
      <CacheCluster xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <CacheClusterId>example-001</CacheClusterId>
        <ClientDownloadLandingPage>https://127.0.0.1:9297/elasticache/home#client-download:</ClientDownloadLandingPage>
        <Engine>redis</Engine>
        <EngineVersion>7.1.0</EngineVersion>
        <CacheClusterStatus>creating</CacheClusterStatus>
        <NumCacheNodes>1</NumCacheNodes>
        <PreferredAvailabilityZone>us-east-1a</PreferredAvailabilityZone>
        <CacheClusterCreateTime>2026-12-16T09:57:53.741647Z</CacheClusterCreateTime>
        <PreferredMaintenanceWindow>sun:23:00-mon:01:30</PreferredMaintenanceWindow>
        <PendingModifiedValues></PendingModifiedValues>
        <CacheSecurityGroups></CacheSecurityGroups>
        <CacheParameterGroup>
          <CacheParameterGroupName>default.redis7</CacheParameterGroupName>
          <ParameterApplyStatus>in-sync</ParameterApplyStatus>
          <CacheNodeIdsToReboot></CacheNodeIdsToReboot>
        </CacheParameterGroup>
… (19 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#3-describecacheclusters) for a successful call.

### DescribeCacheEngineVersions

Returns a list of the available cache engines and their versions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheEngineVersions
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 7575
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeCacheEngineVersionsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeCacheEngineVersionsResult>
    <CacheEngineVersions>
      <CacheEngineVersion xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <Engine>memcached</Engine>
        <EngineVersion>1.4.5</EngineVersion>
        <CacheParameterGroupFamily>memcached1.4</CacheParameterGroupFamily>
        <CacheEngineDescription>memcached</CacheEngineDescription>
        <CacheEngineVersionDescription>memcached version 1.4.5</CacheEngineVersionDescription>
      </CacheEngineVersion>
      <CacheEngineVersion>
        <Engine>memcached</Engine>
        <EngineVersion>1.4.14</EngineVersion>
        <CacheParameterGroupFamily>memcached1.4</CacheParameterGroupFamily>
        <CacheEngineDescription>memcached</CacheEngineDescription>
        <CacheEngineVersionDescription>memcached version 1.4.14</CacheEngineVersionDescription>
      </CacheEngineVersion>
      <CacheEngineVersion>
        <Engine>memcached</Engine>
        <EngineVersion>1.4.24</EngineVersion>
… (150 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCacheParameterGroups

Returns a list of cache parameter group descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheParameterGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 8132
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeCacheParameterGroupsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeCacheParameterGroupsResult>
    <CacheParameterGroups>
      <CacheParameterGroup xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <CacheParameterGroupName>default.memcached1.4</CacheParameterGroupName>
        <CacheParameterGroupFamily>memcached1.4</CacheParameterGroupFamily>
        <Description>Default parameter group for memcached1.4</Description>
        <IsGlobal>false</IsGlobal>
        <ARN>arn:aws:elasticache:us-east-1:000000000000:parametergroup:default.memcached1.4</ARN>
      </CacheParameterGroup>
      <CacheParameterGroup>
        <CacheParameterGroupName>default.memcached1.5</CacheParameterGroupName>
        <CacheParameterGroupFamily>memcached1.5</CacheParameterGroupFamily>
        <Description>Default parameter group for memcached1.5</Description>
        <IsGlobal>false</IsGlobal>
        <ARN>arn:aws:elasticache:us-east-1:000000000000:parametergroup:default.memcached1.5</ARN>
      </CacheParameterGroup>
      <CacheParameterGroup>
        <CacheParameterGroupName>default.memcached1.6</CacheParameterGroupName>
        <CacheParameterGroupFamily>memcached1.6</CacheParameterGroupFamily>
… (136 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCacheParameters

Returns the detailed parameter list for a particular cache parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheParameters
&Version=2015-02-02
&CacheParameterGroupName=example-001
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 5f7e000e-0b11-4871-ad09-8de52f373693
content-length: 281
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheParameterGroupNotFound</Code>
    <Message>CacheParameterGroupnot found: example-001</Message>
  </Error>
  <RequestId>5f7e000e-0b11-4871-ad09-8de52f373693</RequestId>
</ErrorResponse>
```

`404` `CacheParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeCacheSecurityGroups

Returns a list of cache security group descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheSecurityGroups
&Version=2015-02-02
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 96e2e958-6cff-4331-b500-75a07edbfc84
content-length: 317
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>96e2e958-6cff-4331-b500-75a07edbfc84</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeCacheSubnetGroups

Returns a list of cache subnet group descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheSubnetGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 330
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeCacheSubnetGroupsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeCacheSubnetGroupsResult>
    <CacheSubnetGroups></CacheSubnetGroups>
  </DescribeCacheSubnetGroupsResult>
  <ResponseMetadata>
    <RequestId>149205f8-46de-4b76-a4f8-099e9b759d99</RequestId>
  </ResponseMetadata>
</DescribeCacheSubnetGroupsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeEngineDefaultParameters

Returns the default engine and system parameter information for the specified cache engine.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEngineDefaultParameters
&Version=2015-02-02
&CacheParameterGroupFamily=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 75b72c41-06bd-4170-b6c5-f6de70b6da2b
content-length: 310
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>CacheParameterGroupFamily example-001 is not a valid parameter group family.</Message>
  </Error>
  <RequestId>75b72c41-06bd-4170-b6c5-f6de70b6da2b</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeEvents

Returns events related to clusters, cache security groups, and cache parameter groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1282
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeEventsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeEventsResult>
    <Events>
      <Event xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <SourceIdentifier>example</SourceIdentifier>
        <SourceType>replication-group</SourceType>
        <Message>Replication group created</Message>
        <Date>2026-12-16T09:57:53.741647Z</Date>
      </Event>
      <Event>
        <SourceIdentifier>docs-demo</SourceIdentifier>
        <SourceType>cache-subnet-group</SourceType>
        <Message>Cache subnet group deleted</Message>
        <Date>2026-12-16T09:57:53.687357Z</Date>
      </Event>
      <Event>
        <SourceIdentifier>docs-demo-redis</SourceIdentifier>
        <SourceType>cache-cluster</SourceType>
        <Message>Cache cluster deleted</Message>
        <Date>2026-12-16T09:57:50.6018Z</Date>
… (19 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeGlobalReplicationGroups

Returns information about a particular global replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeGlobalReplicationGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 366
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeGlobalReplicationGroupsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeGlobalReplicationGroupsResult>
    <GlobalReplicationGroups></GlobalReplicationGroups>
  </DescribeGlobalReplicationGroupsResult>
  <ResponseMetadata>
    <RequestId>ee1cdfb0-ff91-40ea-bc73-2f306f26b79f</RequestId>
  </ResponseMetadata>
</DescribeGlobalReplicationGroupsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeReplicationGroups

Returns information about a particular replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReplicationGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2135
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeReplicationGroupsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeReplicationGroupsResult>
    <ReplicationGroups>
      <ReplicationGroup xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <ReplicationGroupId>example</ReplicationGroupId>
        <Description>example</Description>
        <GlobalReplicationGroupInfo></GlobalReplicationGroupInfo>
        <Status>creating</Status>
        <PendingModifiedValues></PendingModifiedValues>
        <MemberClusters>
          <ClusterId>example-001</ClusterId>
        </MemberClusters>
        <NodeGroups>
          <NodeGroup>
            <NodeGroupId>0001</NodeGroupId>
            <Status>creating</Status>
            <PrimaryEndpoint>
              <Address>127.0.149.253</Address>
              <Port>6379</Port>
            </PrimaryEndpoint>
… (41 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeReservedCacheNodes

Returns information about reserved cache nodes for this account, or about a specified reserved cache node.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedCacheNodes
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 336
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeReservedCacheNodesResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeReservedCacheNodesResult>
    <ReservedCacheNodes></ReservedCacheNodes>
  </DescribeReservedCacheNodesResult>
  <ResponseMetadata>
    <RequestId>0b273df1-31e3-4426-9513-9de47ce2b87a</RequestId>
  </ResponseMetadata>
</DescribeReservedCacheNodesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeReservedCacheNodesOfferings

Lists available reserved cache node offerings.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedCacheNodesOfferings
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 56263
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeReservedCacheNodesOfferingsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeReservedCacheNodesOfferingsResult>
    <Marker>6d656d6361636865647c63616368652e72352e6c617267657c303039343630383030307c4e6f20557066726f6e74</Marker>
    <ReservedCacheNodesOfferings>
      <ReservedCacheNodesOffering xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <ReservedCacheNodesOfferingId>8728fb22-5596-2ba6-28fa-e97a5e001d35</ReservedCacheNodesOfferingId>
        <CacheNodeType>cache.m3.medium</CacheNodeType>
        <Duration>31536000</Duration>
        <FixedPrice>420.48</FixedPrice>
        <UsagePrice>0</UsagePrice>
        <ProductDescription>memcached</ProductDescription>
        <OfferingType>All Upfront</OfferingType>
        <RecurringCharges>
          <RecurringCharge>
            <RecurringChargeAmount>0</RecurringChargeAmount>
            <RecurringChargeFrequency>Hourly</RecurringChargeFrequency>
          </RecurringCharge>
        </RecurringCharges>
      </ReservedCacheNodesOffering>
      <ReservedCacheNodesOffering>
… (1490 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeServerlessCacheSnapshots

Returns information about serverless cache snapshots.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServerlessCacheSnapshots
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 372
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeServerlessCacheSnapshotsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeServerlessCacheSnapshotsResult>
    <ServerlessCacheSnapshots></ServerlessCacheSnapshots>
  </DescribeServerlessCacheSnapshotsResult>
  <ResponseMetadata>
    <RequestId>676fcb55-c854-41a4-adb0-dd97526eba85</RequestId>
  </ResponseMetadata>
</DescribeServerlessCacheSnapshotsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeServerlessCaches

Returns information about a specific serverless cache.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServerlessCaches
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 324
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeServerlessCachesResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeServerlessCachesResult>
    <ServerlessCaches></ServerlessCaches>
  </DescribeServerlessCachesResult>
  <ResponseMetadata>
    <RequestId>baf30af7-8edc-44b4-8827-8fd9d35b8dde</RequestId>
  </ResponseMetadata>
</DescribeServerlessCachesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeServiceUpdates

Returns details of the service updates

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServiceUpdates
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 7739
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeServiceUpdatesResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeServiceUpdatesResult>
    <ServiceUpdates>
      <ServiceUpdate xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <ServiceUpdateName>elasticache-memcached-security-update-001</ServiceUpdateName>
        <ServiceUpdateReleaseDate>2024-02-13T00:00:00Z</ServiceUpdateReleaseDate>
        <ServiceUpdateEndDate>2024-06-12T00:00:00Z</ServiceUpdateEndDate>
        <ServiceUpdateSeverity>critical</ServiceUpdateSeverity>
        <ServiceUpdateRecommendedApplyByDate>2024-03-14T00:00:00Z</ServiceUpdateRecommendedApplyByDate>
        <ServiceUpdateStatus>expired</ServiceUpdateStatus>
        <ServiceUpdateDescription>Addresses a critical security issue in the cache engine. Applying this update replaces the engine binary the nodes run; it does not change the engine version the cluster is configured with.</ServiceUpdateDescription>
        <ServiceUpdateType>security-update</ServiceUpdateType>
        <Engine>memcached</Engine>
        <EngineVersion>1.6.22</EngineVersion>
        <AutoUpdateAfterRecommendedApplyByDate>true</AutoUpdateAfterRecommendedApplyByDate>
        <EstimatedUpdateTime>15 minutes</EstimatedUpdateTime>
      </ServiceUpdate>
      <ServiceUpdate>
        <ServiceUpdateName>elasticache-memcached-security-update-002</ServiceUpdateName>
        <ServiceUpdateReleaseDate>2025-09-09T00:00:00Z</ServiceUpdateReleaseDate>
… (101 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeSnapshots

Returns information about cluster or replication group snapshots.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSnapshots
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 282
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeSnapshotsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeSnapshotsResult>
    <Snapshots></Snapshots>
  </DescribeSnapshotsResult>
  <ResponseMetadata>
    <RequestId>6fc70cae-9e4e-40bd-bf8e-62918693ed91</RequestId>
  </ResponseMetadata>
</DescribeSnapshotsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeUpdateActions

Returns details of the update actions

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeUpdateActions
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 7107
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeUpdateActionsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeUpdateActionsResult>
    <UpdateActions>
      <UpdateAction xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <CacheClusterId>example-001</CacheClusterId>
        <ServiceUpdateName>elasticache-redis-oss-v6-eol-cache-clusters</ServiceUpdateName>
        <ServiceUpdateReleaseDate>2025-04-15T00:00:00Z</ServiceUpdateReleaseDate>
        <ServiceUpdateSeverity>important</ServiceUpdateSeverity>
        <ServiceUpdateStatus>available</ServiceUpdateStatus>
        <ServiceUpdateRecommendedApplyByDate>2039-01-01T00:00:00Z</ServiceUpdateRecommendedApplyByDate>
        <ServiceUpdateType>engine-major-version-update</ServiceUpdateType>
        <UpdateActionAvailableDate>2026-12-16T09:57:53.741647Z</UpdateActionAvailableDate>
        <UpdateActionStatus>not-applied</UpdateActionStatus>
        <NodesUpdated>0/1</NodesUpdated>
        <UpdateActionStatusModifiedDate>2026-12-16T09:57:53.741647Z</UpdateActionStatusModifiedDate>
        <SlaMet>n/a</SlaMet>
        <EstimatedUpdateTime>15 minutes</EstimatedUpdateTime>
        <Engine>redis</Engine>
      </UpdateAction>
      <UpdateAction>
… (117 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeUserGroups

Returns a list of user groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeUserGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 288
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeUserGroupsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeUserGroupsResult>
    <UserGroups></UserGroups>
  </DescribeUserGroupsResult>
  <ResponseMetadata>
    <RequestId>90f6b0b9-c070-4bd6-8cbb-0da8cd6dd593</RequestId>
  </ResponseMetadata>
</DescribeUserGroupsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeUsers

Returns a list of users.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeUsers
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 676
date: Wed, 16 Dec 2026 09:57:53 GMT

<DescribeUsersResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeUsersResult>
    <Users>
      <member xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <UserId>default</UserId>
        <UserName>default</UserName>
        <Status>active</Status>
        <Engine>redis</Engine>
        <MinimumEngineVersion>6.0</MinimumEngineVersion>
        <AccessString>on ~* &amp;* +@all</AccessString>
        <UserGroupIds></UserGroupIds>
        <Authentication>
          <Type>no-password</Type>
        </Authentication>
        <ARN>arn:aws:elasticache:us-east-1:000000000000:user:default</ARN>
      </member>
    </Users>
  </DescribeUsersResult>
  <ResponseMetadata>
    <RequestId>fd64172f-3ff0-425d-95b6-162c2188ccdd</RequestId>
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisassociateGlobalReplicationGroup

Remove a secondary cluster from the Global datastore using the Global datastore name.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 157
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=docs-demo
&ReplicationGroupId=docs-demo
&ReplicationGroupRegion=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 52b9312d-2ce4-4370-bb30-a581fd252c7e
content-length: 282
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalReplicationGroupNotFoundFault</Code>
    <Message>Global Replication Group not found</Message>
  </Error>
  <RequestId>52b9312d-2ce4-4370-bb30-a581fd252c7e</RequestId>
</ErrorResponse>
```

`404` `GlobalReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ExportServerlessCacheSnapshot

Provides the functionality to export the serverless cache snapshot data to Amazon S3.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExportServerlessCacheSnapshot
&Version=2015-02-02
&ServerlessCacheSnapshotName=docs-demo
&S3BucketName=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a80cda6f-d9ef-417f-849d-035052d159fc
content-length: 311
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheSnapshotNotFoundFault</Code>
    <Message>Serverless cache snapshot with specified name does not exists.</Message>
  </Error>
  <RequestId>a80cda6f-d9ef-417f-849d-035052d159fc</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### FailoverGlobalReplicationGroup

Used to failover the primary region to a secondary region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=FailoverGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=docs-demo
&PrimaryRegion=docs-demo
&PrimaryReplicationGroupId=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a523634c-7b55-4977-98c0-aae52eded544
content-length: 282
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalReplicationGroupNotFoundFault</Code>
    <Message>Global Replication Group not found</Message>
  </Error>
  <RequestId>a523634c-7b55-4977-98c0-aae52eded544</RequestId>
</ErrorResponse>
```

`404` `GlobalReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### IncreaseNodeGroupsInGlobalReplicationGroup

Increase the number of node groups in the Global datastore

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=IncreaseNodeGroupsInGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=docs-demo
&NodeGroupCount=1
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c0002a64-5014-4f90-8893-c659a84b10e3
content-length: 408
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: this emulator applies a Global datastore change at once, and the GlobalReplicationGroup shape has no member to report a pending one.</Message>
  </Error>
  <RequestId>c0002a64-5014-4f90-8893-c659a84b10e3</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### IncreaseReplicaCount

Dynamically increases the number of replicas in a Valkey or Redis OSS (cluster mode disabled) replication group or the number of replica nodes in one or more node groups (shards) of a Valkey or Redis OSS (cluster mode enabled) replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=IncreaseReplicaCount
&Version=2015-02-02
&ReplicationGroupId=docs-demo
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3d734849-49ec-41cc-955b-f242708cc4ff
content-length: 326
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: ApplyImmediately=False is not currently supported.</Message>
  </Error>
  <RequestId>3d734849-49ec-41cc-955b-f242708cc4ff</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ListAllowedNodeTypeModifications

Lists all available node types that you can scale with your cluster's replication group's current node type.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAllowedNodeTypeModifications
&Version=2015-02-02
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f012b6d2-624e-4b8f-87b1-f6920142b100
content-length: 302
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Either CacheClusterId or ReplicationGroupId must be specified.</Message>
  </Error>
  <RequestId>f012b6d2-624e-4b8f-87b1-f6920142b100</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ListTagsForResource

Lists all tags currently on a named resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTagsForResource
&Version=2015-02-02
&ResourceName=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cfad29ab-cf94-4db9-bb76-47e25c34776e
content-length: 267
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidARN</Code>
    <Message>Input ARN string does not have 7 components.</Message>
  </Error>
  <RequestId>cfad29ab-cf94-4db9-bb76-47e25c34776e</RequestId>
</ErrorResponse>
```

`400` `InvalidARN`.

### ModifyCacheCluster

Modifies the settings for a cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCacheCluster
&Version=2015-02-02
&CacheClusterId=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2145fabe-a43c-4166-bf41-8c6038be73d2
content-length: 266
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: docs-demo</Message>
  </Error>
  <RequestId>2145fabe-a43c-4166-bf41-8c6038be73d2</RequestId>
</ErrorResponse>
```

`404` `CacheClusterNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyCacheParameterGroup

Modifies the parameters of a cache parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCacheParameterGroup
&Version=2015-02-02
&CacheParameterGroupName=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7c72fecf-26d9-4786-b1c9-5379cb880cd2
content-length: 249
date: Wed, 16 Dec 2026 09:57:53 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter ParameterNameValues must be provided.</Message>
  </Error>
  <RequestId>7c72fecf-26d9-4786-b1c9-5379cb880cd2</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyCacheSubnetGroup

Modifies an existing cache subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6b66d1cc-1f8d-4828-a44a-712e5f1211e2
content-length: 286
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheSubnetGroupNotFoundFault</Code>
    <Message>Cache Subnet Group docs-demo does not exist.</Message>
  </Error>
  <RequestId>6b66d1cc-1f8d-4828-a44a-712e5f1211e2</RequestId>
</ErrorResponse>
```

`400` `CacheSubnetGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyGlobalReplicationGroup

Modifies the settings for a Global datastore.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=docs-demo
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 53a6777e-1b38-4c51-afa9-59cf5b7183af
content-length: 408
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: this emulator applies a Global datastore change at once, and the GlobalReplicationGroup shape has no member to report a pending one.</Message>
  </Error>
  <RequestId>53a6777e-1b38-4c51-afa9-59cf5b7183af</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyReplicationGroup

Modifies the settings for a replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyReplicationGroup
&Version=2015-02-02
&ReplicationGroupId=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b89ae03d-3497-47d7-a46f-399da33ebb63
content-length: 291
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ReplicationGroupNotFoundFault</Code>
    <Message>Replication group &apos;docs-demo&apos; not found</Message>
  </Error>
  <RequestId>b89ae03d-3497-47d7-a46f-399da33ebb63</RequestId>
</ErrorResponse>
```

`404` `ReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyReplicationGroupShardConfiguration

Modifies a replication group's shards (node groups) by allowing you to add shards, remove shards, or rebalance the keyspaces among existing shards.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyReplicationGroupShardConfiguration
&Version=2015-02-02
&ReplicationGroupId=docs-demo
&NodeGroupCount=1
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8501974d-af50-42c6-82f6-5f645dceb86a
content-length: 366
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: the shard reconfiguration process begins immediately, so the only permitted value is true.</Message>
  </Error>
  <RequestId>8501974d-af50-42c6-82f6-5f645dceb86a</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyServerlessCache

This API modifies the attributes of a serverless cache.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyServerlessCache
&Version=2015-02-02
&ServerlessCacheName=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b62a01cb-35fc-4739-aa0d-5072c13cfcff
content-length: 288
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheNotFoundFault</Code>
    <Message>Serverless cache with name docs-demo not found.</Message>
  </Error>
  <RequestId>b62a01cb-35fc-4739-aa0d-5072c13cfcff</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyUser

Changes user password(s) and/or access string.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyUser
&Version=2015-02-02
&UserId=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7c1fa9e9-603d-40eb-826c-0525793f30bc
content-length: 375
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>No modifications were requested: name AccessString, AppendAccessString, Engine, Passwords, NoPasswordRequired or an AuthenticationMode.</Message>
  </Error>
  <RequestId>7c1fa9e9-603d-40eb-826c-0525793f30bc</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyUserGroup

Changes the list of users that belong to the user group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyUserGroup
&Version=2015-02-02
&UserGroupId=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c3b6706e-3c69-4100-bda7-842c08dffd48
content-length: 307
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Please specify the list of user identifiers to be added or removed.</Message>
  </Error>
  <RequestId>c3b6706e-3c69-4100-bda7-842c08dffd48</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### PrepareMigration

Prepares the serverless cache for data migration by validating the configuration and setting up the migration resources.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PrepareMigration
&Version=2015-02-02
&ServerlessCacheName=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 706b5de9-f434-458a-879a-aae56429f2d8
content-length: 254
date: Wed, 16 Dec 2026 09:57:53 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter CustomerNodeEndpointList must be provided.</Message>
  </Error>
  <RequestId>706b5de9-f434-458a-879a-aae56429f2d8</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### PurchaseReservedCacheNodesOffering

Allows you to purchase a reserved cache node offering.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PurchaseReservedCacheNodesOffering
&Version=2015-02-02
&ReservedCacheNodesOfferingId=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a44aca12-e257-4daa-aacf-28117b991281
content-length: 296
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ReservedCacheNodesOfferingNotFound</Code>
    <Message>ReservedCacheNodesOfferingId docs-demo not found.</Message>
  </Error>
  <RequestId>a44aca12-e257-4daa-aacf-28117b991281</RequestId>
</ErrorResponse>
```

`404` `ReservedCacheNodesOfferingNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RebalanceSlotsInGlobalReplicationGroup

Redistribute slots to ensure uniform distribution across existing shards in the cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebalanceSlotsInGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=docs-demo
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e923386d-b474-4288-a61c-b837dc4ec673
content-length: 408
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: this emulator applies a Global datastore change at once, and the GlobalReplicationGroup shape has no member to report a pending one.</Message>
  </Error>
  <RequestId>e923386d-b474-4288-a61c-b837dc4ec673</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RebootCacheCluster

Reboots some, or all, of the cache nodes within a provisioned cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebootCacheCluster
&Version=2015-02-02
&CacheClusterId=docs-demo
&CacheNodeIdsToReboot.CacheNodeId.1=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: fda063fd-d059-4785-9844-4ce62815f259
content-length: 266
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: docs-demo</Message>
  </Error>
  <RequestId>fda063fd-d059-4785-9844-4ce62815f259</RequestId>
</ErrorResponse>
```

`404` `CacheClusterNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveTagsFromResource

Removes the tags identified by the TagKeys list from the named resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTagsFromResource
&Version=2015-02-02
&ResourceName=docs-demo
&TagKeys.member.1=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c1ef81c5-fc8f-493d-a9b1-15eba3095719
content-length: 267
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidARN</Code>
    <Message>Input ARN string does not have 7 components.</Message>
  </Error>
  <RequestId>c1ef81c5-fc8f-493d-a9b1-15eba3095719</RequestId>
</ErrorResponse>
```

`400` `InvalidARN`.

### ResetCacheParameterGroup

Modifies the parameters of a cache parameter group to the engine or system default value.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetCacheParameterGroup
&Version=2015-02-02
&CacheParameterGroupName=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ccc74295-ee23-4007-ac3c-3c74302c4497
content-length: 335
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>ParameterNameValues must name at least one parameter to reset when ResetAllParameters is false.</Message>
  </Error>
  <RequestId>ccc74295-ee23-4007-ac3c-3c74302c4497</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RevokeCacheSecurityGroupIngress

Revokes ingress from a cache security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeCacheSecurityGroupIngress
&Version=2015-02-02
&CacheSecurityGroupName=docs-demo
&EC2SecurityGroupName=docs-demo
&EC2SecurityGroupOwnerId=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 28a2fdc7-2d3d-4603-b2a5-65959f295174
content-length: 317
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>28a2fdc7-2d3d-4603-b2a5-65959f295174</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### StartMigration

Starts the migration of data.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartMigration
&Version=2015-02-02
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cbd83691-abe6-4452-b8df-edc2afb833e2
content-length: 336
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Either ReplicationGroupId or ServerlessCacheName must be provided to name the target of the migration.</Message>
  </Error>
  <RequestId>cbd83691-abe6-4452-b8df-edc2afb833e2</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### StopMigration

Stops an ongoing data sync between the source and the serverless cache.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopMigration
&Version=2015-02-02
&ServerlessCacheName=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0c871a33-8b59-431f-b9d1-b62b8aefa2ed
content-length: 288
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheNotFoundFault</Code>
    <Message>Serverless cache with name docs-demo not found.</Message>
  </Error>
  <RequestId>0c871a33-8b59-431f-b9d1-b62b8aefa2ed</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TestFailover

Represents the input of a TestFailover operation which tests automatic failover on a specified node group (called shard in the console) in a replication group (called cluster in the console).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TestFailover
&Version=2015-02-02
&ReplicationGroupId=docs-demo
&NodeGroupId=1
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: de4cd442-f135-490a-9962-7ed1055e0362
content-length: 285
date: Wed, 16 Dec 2026 09:57:53 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ReplicationGroupNotFoundFault</Code>
    <Message>Replication group docs-demo does not exist.</Message>
  </Error>
  <RequestId>de4cd442-f135-490a-9962-7ed1055e0362</RequestId>
</ErrorResponse>
```

`404` `ReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TestMigration

Async API to test connection between source and target replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095753Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TestMigration
&Version=2015-02-02
&ReplicationGroupId=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: faf1f93d-cddf-49d1-8e61-1f6ed435b20a
content-length: 254
date: Wed, 16 Dec 2026 09:57:53 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter CustomerNodeEndpointList must be provided.</Message>
  </Error>
  <RequestId>faf1f93d-cddf-49d1-8e61-1f6ed435b20a</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/elasticache/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with a form-encoded body: `Action` names the operation, `Version` the API version, and every input member is a flattened key such as `Tags.member.1.Key`.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon ElastiCache answers in AWS: XML wrapped in `<OperationResponse><OperationResult>`. Errors captured on this page are an XML document rooted at `<ErrorResponse>`.

### Local endpoints

Where AWS returns a regional hostname, the emulator returns a local address: the cache node endpoint (`DescribeCacheClusters` with `ShowCacheNodeInfo`) is `127.0.0.1:<port>`, a port the emulator opened for that resource. Those addresses are local to the emulator; the [Docker setup](README.md#running-the-emulator-in-docker) publishes only port 9297, so from your machine only the API endpoint is reachable.
