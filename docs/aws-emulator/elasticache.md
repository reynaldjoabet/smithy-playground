# Amazon ElastiCache

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `ElastiCache`
- **sigv4 signing name:** `elasticache`
- **Endpoint prefix:** `elasticache`
- **ARN namespace:** `elasticache`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `elasticache`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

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
X-Amz-Date: 20261203T155703Z
Content-Length: 227
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 03 Dec 2026 15:57:03 GMT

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
    <RequestId>e3b07586-6441-4564-a8f9-898412bfeaaa</RequestId>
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
X-Amz-Date: 20261203T155703Z
Content-Length: 164
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
content-length: 1799
date: Thu, 03 Dec 2026 15:57:03 GMT

<CreateCacheClusterResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <CreateCacheClusterResult>
    <CacheCluster xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
      <CacheClusterId>docs-demo-redis</CacheClusterId>
      <ClientDownloadLandingPage>https://console.aws.amazon.com/elasticache/home#client-download:</ClientDownloadLandingPage>
      <CacheNodeType>cache.t3.micro</CacheNodeType>
      <Engine>redis</Engine>
      <EngineVersion>7.1.0</EngineVersion>
      <CacheClusterStatus>creating</CacheClusterStatus>
      <NumCacheNodes>1</NumCacheNodes>
      <PreferredAvailabilityZone>us-east-1a</PreferredAvailabilityZone>
      <CacheClusterCreateTime>2026-12-03T15:57:03.144867Z</CacheClusterCreateTime>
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
    </CacheCluster>
  </CreateCacheClusterResult>
  <ResponseMetadata>
    <RequestId>870ba8d9-1e0c-4b0d-90d7-c2f7361f66cc</RequestId>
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
X-Amz-Date: 20261203T155703Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheClusters
&Version=2015-02-02
&CacheClusterId=docs-demo-redis
&ShowCacheNodeInfo=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2317
date: Thu, 03 Dec 2026 15:57:06 GMT

<DescribeCacheClustersResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeCacheClustersResult>
    <CacheClusters>
      <CacheCluster xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <CacheClusterId>docs-demo-redis</CacheClusterId>
        <ConfigurationEndpoint>
          <Address>127.0.148.47</Address>
          <Port>37935</Port>
        </ConfigurationEndpoint>
        <ClientDownloadLandingPage>https://console.aws.amazon.com/elasticache/home#client-download:</ClientDownloadLandingPage>
        <CacheNodeType>cache.t3.micro</CacheNodeType>
        <Engine>redis</Engine>
        <EngineVersion>7.1.0</EngineVersion>
        <CacheClusterStatus>available</CacheClusterStatus>
        <NumCacheNodes>1</NumCacheNodes>
        <PreferredAvailabilityZone>us-east-1a</PreferredAvailabilityZone>
        <CacheClusterCreateTime>2026-12-03T15:57:03.144867Z</CacheClusterCreateTime>
        <PreferredMaintenanceWindow>sun:23:00-mon:01:30</PreferredMaintenanceWindow>
        <PendingModifiedValues></PendingModifiedValues>
        <CacheSecurityGroups></CacheSecurityGroups>
        <CacheParameterGroup>
          <CacheParameterGroupName>default.redis7</CacheParameterGroupName>
          <ParameterApplyStatus>in-sync</ParameterApplyStatus>
          <CacheNodeIdsToReboot></CacheNodeIdsToReboot>
        </CacheParameterGroup>
        <CacheSubnetGroupName>docs-demo</CacheSubnetGroupName>
        <CacheNodes>
          <CacheNode>
            <CacheNodeId>0001</CacheNodeId>
            <CacheNodeStatus>available</CacheNodeStatus>
            <CacheNodeCreateTime>2026-12-03T15:57:03.144867Z</CacheNodeCreateTime>
            <Endpoint>
              <Address>127.0.148.47</Address>
              <Port>37935</Port>
            </Endpoint>
            <ParameterGroupStatus>in-sync</ParameterGroupStatus>
            <CustomerAvailabilityZone>us-east-1a</CustomerAvailabilityZone>
          </CacheNode>
        </CacheNodes>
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
      </CacheCluster>
    </CacheClusters>
  </DescribeCacheClustersResult>
  <ResponseMetadata>
    <RequestId>56fef2a2-c204-4263-9ef2-e293baacd1bd</RequestId>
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
X-Amz-Date: 20261203T155706Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheClusters
&Version=2015-02-02
&CacheClusterId=nope
```

**Response**

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4789fc44-8efa-4a69-b2c2-6957b572d7ff
content-length: 261
date: Thu, 03 Dec 2026 15:57:06 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: nope</Message>
  </Error>
  <RequestId>4789fc44-8efa-4a69-b2c2-6957b572d7ff</RequestId>
</ErrorResponse>
```

### 5. DeleteCacheCluster

Deletion moves the cluster to `deleting`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155706Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheCluster
&Version=2015-02-02
&CacheClusterId=docs-demo-redis
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1895
date: Thu, 03 Dec 2026 15:57:06 GMT

<DeleteCacheClusterResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DeleteCacheClusterResult>
    <CacheCluster xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
      <CacheClusterId>docs-demo-redis</CacheClusterId>
      <ConfigurationEndpoint>
        <Address>127.0.148.47</Address>
        <Port>37935</Port>
      </ConfigurationEndpoint>
      <ClientDownloadLandingPage>https://console.aws.amazon.com/elasticache/home#client-download:</ClientDownloadLandingPage>
      <CacheNodeType>cache.t3.micro</CacheNodeType>
      <Engine>redis</Engine>
      <EngineVersion>7.1.0</EngineVersion>
      <CacheClusterStatus>deleting</CacheClusterStatus>
      <NumCacheNodes>1</NumCacheNodes>
      <PreferredAvailabilityZone>us-east-1a</PreferredAvailabilityZone>
      <CacheClusterCreateTime>2026-12-03T15:57:03.144867Z</CacheClusterCreateTime>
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
    </CacheCluster>
  </DeleteCacheClusterResult>
  <ResponseMetadata>
    <RequestId>f6a47727-87ae-4ad1-b992-36c7881cfbfb</RequestId>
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
X-Amz-Date: 20261203T155706Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheClusters
&Version=2015-02-02
&CacheClusterId=docs-demo-redis
```

**Response**

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 813421b4-08b1-4e6e-841a-76c7c461023c
content-length: 272
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: docs-demo-redis</Message>
  </Error>
  <RequestId>813421b4-08b1-4e6e-841a-76c7c461023c</RequestId>
</ErrorResponse>
```

### 7. DeleteCacheSubnetGroup

Remove the subnet group.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 279
date: Thu, 03 Dec 2026 15:57:09 GMT

<DeleteCacheSubnetGroupResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DeleteCacheSubnetGroupResult></DeleteCacheSubnetGroupResult>
  <ResponseMetadata>
    <RequestId>edd868a4-4377-4091-bf0c-d23c418b3826</RequestId>
  </ResponseMetadata>
</DeleteCacheSubnetGroupResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 77 operations, 18 accepted the placeholder call, 1 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.595* answered `501` in 1.0.385 and were captured again on 2026-11-24.

### AddTagsToResource

A tag is a key-value pair where the key and value are case-sensitive.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTagsToResource
&Version=2015-02-02
&ResourceName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0bfcd4e0-6053-4b0a-b73e-20642a528934
content-length: 234
date: Thu, 03 Dec 2026 15:57:09 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter Tags must be provided.</Message>
  </Error>
  <RequestId>0bfcd4e0-6053-4b0a-b73e-20642a528934</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AuthorizeCacheSecurityGroupIngress

Allows network ingress to a cache security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeCacheSecurityGroupIngress
&Version=2015-02-02
&CacheSecurityGroupName=example
&EC2SecurityGroupName=example
&EC2SecurityGroupOwnerId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 57329a77-ccd8-46fb-ac3e-06124d831a44
content-length: 317
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>57329a77-ccd8-46fb-ac3e-06124d831a44</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### BatchApplyUpdateAction

Apply the service update.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchApplyUpdateAction
&Version=2015-02-02
&ServiceUpdateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 35c01112-be2d-4851-8177-8c7b5e453718
content-length: 340
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>CacheClusterIds or ReplicationGroupIds must name at least one resource to apply service update example to.</Message>
  </Error>
  <RequestId>35c01112-be2d-4851-8177-8c7b5e453718</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### BatchStopUpdateAction

Stop the service update.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchStopUpdateAction
&Version=2015-02-02
&ServiceUpdateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 61a40e30-78a4-472b-9a6c-9cb40e8f0af8
content-length: 339
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>CacheClusterIds or ReplicationGroupIds must name at least one resource to stop service update example on.</Message>
  </Error>
  <RequestId>61a40e30-78a4-472b-9a6c-9cb40e8f0af8</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CompleteMigration

Completes the migration of data.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CompleteMigration
&Version=2015-02-02
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8a5700da-84fa-4d46-8f50-5dc3a21340ba
content-length: 336
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Either ReplicationGroupId or ServerlessCacheName must be provided to name the target of the migration.</Message>
  </Error>
  <RequestId>8a5700da-84fa-4d46-8f50-5dc3a21340ba</RequestId>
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
X-Amz-Date: 20261203T155709Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyServerlessCacheSnapshot
&Version=2015-02-02
&SourceServerlessCacheSnapshotName=example
&TargetServerlessCacheSnapshotName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a1c2e660-ce41-47de-a07c-6972109a7288
content-length: 297
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheSnapshotNotFoundFault</Code>
    <Message>Source serverless cache snapshot does not exist.</Message>
  </Error>
  <RequestId>a1c2e660-ce41-47de-a07c-6972109a7288</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopySnapshot

Makes a copy of an existing snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopySnapshot
&Version=2015-02-02
&SourceSnapshotName=example
&TargetSnapshotName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8ffef755-2ddc-483c-985e-7d0a137a5575
content-length: 270
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>SnapshotNotFoundFault</Code>
    <Message>Snapshot with name example not found</Message>
  </Error>
  <RequestId>8ffef755-2ddc-483c-985e-7d0a137a5575</RequestId>
</ErrorResponse>
```

`404` `SnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateCacheCluster

Creates a cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheCluster
&Version=2015-02-02
&CacheClusterId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 54e2b07a-66cf-415c-b94a-f61f9cd94f10
content-length: 300
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter CacheNodeType must be provided and must not be null.</Message>
  </Error>
  <RequestId>54e2b07a-66cf-415c-b94a-f61f9cd94f10</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createcachecluster) for a successful call.

### CreateCacheParameterGroup

Creates a new Amazon ElastiCache cache parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheParameterGroup
&Version=2015-02-02
&CacheParameterGroupName=example
&CacheParameterGroupFamily=example
&Description=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ba9c7efc-f6f7-4b10-897d-466f8a78aaa9
content-length: 306
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>CacheParameterGroupFamily example is not a valid parameter group family.</Message>
  </Error>
  <RequestId>ba9c7efc-f6f7-4b10-897d-466f8a78aaa9</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateCacheSecurityGroup

Creates a new cache security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheSecurityGroup
&Version=2015-02-02
&CacheSecurityGroupName=example
&Description=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8f7b81ef-7234-4482-9ce5-1c7e902af97b
content-length: 317
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>8f7b81ef-7234-4482-9ce5-1c7e902af97b</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateCacheSubnetGroup

Creates a new cache subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=example
&CacheSubnetGroupDescription=example
&SubnetIds.SubnetIdentifier.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 62d1ec1b-07eb-427f-918d-dd90993c3677
content-length: 279
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidSubnet</Code>
    <Message>Invalid value example for SubnetIds: not a subnet id.</Message>
  </Error>
  <RequestId>62d1ec1b-07eb-427f-918d-dd90993c3677</RequestId>
</ErrorResponse>
```

`400` `InvalidSubnet`. See [the walkthrough](#1-createcachesubnetgroup) for a successful call.

### CreateGlobalReplicationGroup

Global Datastore offers fully managed, fast, reliable and secure cross-region replication.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 127
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupIdSuffix=example
&PrimaryReplicationGroupId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6fb22d1c-1139-45ff-810d-54ebf468baed
content-length: 289
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ReplicationGroupNotFoundFault</Code>
    <Message>Replication group &apos;example&apos; not found</Message>
  </Error>
  <RequestId>6fb22d1c-1139-45ff-810d-54ebf468baed</RequestId>
</ErrorResponse>
```

`404` `ReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateReplicationGroup

Creates a Valkey or Redis OSS (cluster mode disabled) or a Valkey or Redis OSS (cluster mode enabled) replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateReplicationGroup
&Version=2015-02-02
&ReplicationGroupId=example
&ReplicationGroupDescription=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2036
date: Thu, 03 Dec 2026 15:57:09 GMT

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
            <Address>127.0.0.1</Address>
            <Port>45747</Port>
          </PrimaryEndpoint>
          <ReaderEndpoint>
… (38 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateServerlessCache

Creates a serverless cache.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateServerlessCache
&Version=2015-02-02
&ServerlessCacheName=example
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d230fbae-c47b-4c1a-92f8-c529f974a9db
content-length: 285
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Specified engine does not support serverless cache.</Message>
  </Error>
  <RequestId>d230fbae-c47b-4c1a-92f8-c529f974a9db</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateServerlessCacheSnapshot

This API creates a copy of an entire ServerlessCache at a specific moment in time.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateServerlessCacheSnapshot
&Version=2015-02-02
&ServerlessCacheSnapshotName=example
&ServerlessCacheName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b641991c-7c7e-4a39-a4b9-d0434c8d6a23
content-length: 286
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheNotFoundFault</Code>
    <Message>Serverless cache with name example not found.</Message>
  </Error>
  <RequestId>b641991c-7c7e-4a39-a4b9-d0434c8d6a23</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateSnapshot

Creates a copy of an entire cluster or replication group at a specific moment in time.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSnapshot
&Version=2015-02-02
&SnapshotName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c8b36e2f-4836-4ea8-88eb-a6e01ac754e0
content-length: 367
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Either CacheClusterId or ReplicationGroupId must be specified: a snapshot is taken of an existing cluster or replication group.</Message>
  </Error>
  <RequestId>c8b36e2f-4836-4ea8-88eb-a6e01ac754e0</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### CreateUser

For Valkey engine version 7.2 onwards and Redis OSS 6.0 to 7.1: Creates a user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: f68b6def-e3b8-4810-a30f-e03094cad808
content-length: 301
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Access control options are available for Redis version 6.0 onwards.</Message>
  </Error>
  <RequestId>f68b6def-e3b8-4810-a30f-e03094cad808</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateUserGroup

For Valkey engine version 7.2 onwards and Redis OSS 6.0 to 7.1: Creates a user group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateUserGroup
&Version=2015-02-02
&UserGroupId=example
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 559732e9-70ce-4a6e-8163-77e297d72eec
content-length: 301
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Access control options are available for Redis version 6.0 onwards.</Message>
  </Error>
  <RequestId>559732e9-70ce-4a6e-8163-77e297d72eec</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DecreaseNodeGroupsInGlobalReplicationGroup

Decreases the number of node groups in a Global datastore

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DecreaseNodeGroupsInGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=example
&NodeGroupCount=1
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d9aff5cf-8922-4e6d-8ba5-115dc94f785c
content-length: 408
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: this emulator applies a Global datastore change at once, and the GlobalReplicationGroup shape has no member to report a pending one.</Message>
  </Error>
  <RequestId>d9aff5cf-8922-4e6d-8ba5-115dc94f785c</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DecreaseReplicaCount

Dynamically decreases the number of replicas in a Valkey or Redis OSS (cluster mode disabled) replication group or the number of replica nodes in one or more node groups (shards) of a Valkey or Redis OSS (cluster mode enabled) replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DecreaseReplicaCount
&Version=2015-02-02
&ReplicationGroupId=example
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e1bbfd0b-a6ad-4ccb-918b-9d1236b37645
content-length: 326
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: ApplyImmediately=False is not currently supported.</Message>
  </Error>
  <RequestId>e1bbfd0b-a6ad-4ccb-918b-9d1236b37645</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteCacheCluster

Deletes a previously provisioned cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheCluster
&Version=2015-02-02
&CacheClusterId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d5c04b4a-2d37-46c0-8203-ff6f58db7f9b
content-length: 264
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: example</Message>
  </Error>
  <RequestId>d5c04b4a-2d37-46c0-8203-ff6f58db7f9b</RequestId>
</ErrorResponse>
```

`404` `CacheClusterNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-deletecachecluster) for a successful call.

### DeleteCacheParameterGroup

Deletes the specified cache parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheParameterGroup
&Version=2015-02-02
&CacheParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ce6c9ae8-c848-4549-8f75-a04d1010e6a9
content-length: 277
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheParameterGroupNotFound</Code>
    <Message>CacheParameterGroupnot found: example</Message>
  </Error>
  <RequestId>ce6c9ae8-c848-4549-8f75-a04d1010e6a9</RequestId>
</ErrorResponse>
```

`404` `CacheParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteCacheSecurityGroup

Deletes a cache security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheSecurityGroup
&Version=2015-02-02
&CacheSecurityGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7ea714e3-723c-47c4-99c6-471b23c1e259
content-length: 317
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>7ea714e3-723c-47c4-99c6-471b23c1e259</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteCacheSubnetGroup

Deletes a cache subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 653a784d-dada-4fd6-b236-36f8ddd5974d
content-length: 284
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheSubnetGroupNotFoundFault</Code>
    <Message>Cache Subnet Group example does not exist.</Message>
  </Error>
  <RequestId>653a784d-dada-4fd6-b236-36f8ddd5974d</RequestId>
</ErrorResponse>
```

`400` `CacheSubnetGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-deletecachesubnetgroup) for a successful call.

### DeleteGlobalReplicationGroup

Deleting a Global datastore is a two-step process: First, you must DisassociateGlobalReplicationGroup to remove the secondary clusters in the Global datastore.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=example
&RetainPrimaryReplicationGroup=false
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 531739f9-dfec-4f33-b466-976a28c3d051
content-length: 282
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalReplicationGroupNotFoundFault</Code>
    <Message>Global Replication Group not found</Message>
  </Error>
  <RequestId>531739f9-dfec-4f33-b466-976a28c3d051</RequestId>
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
X-Amz-Date: 20261203T155709Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteReplicationGroup
&Version=2015-02-02
&ReplicationGroupId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8d5e71f8-c2a4-462c-970e-f340a8dffbc4
content-length: 305
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidReplicationGroupState</Code>
    <Message>Cache cluster example-001 is not in a valid state to be deleted.</Message>
  </Error>
  <RequestId>8d5e71f8-c2a4-462c-970e-f340a8dffbc4</RequestId>
</ErrorResponse>
```

`400` `InvalidReplicationGroupState`: the placeholder values failed the operation's input validation.

### DeleteServerlessCache

Deletes a specified existing serverless cache.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteServerlessCache
&Version=2015-02-02
&ServerlessCacheName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a8d7aea2-4c39-47a4-ad39-cf0c8adeff21
content-length: 286
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheNotFoundFault</Code>
    <Message>Serverless cache with name example not found.</Message>
  </Error>
  <RequestId>a8d7aea2-4c39-47a4-ad39-cf0c8adeff21</RequestId>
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
X-Amz-Date: 20261203T155709Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteServerlessCacheSnapshot
&Version=2015-02-02
&ServerlessCacheSnapshotName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6c2b511f-8a89-49ec-8044-96f32b81c972
content-length: 311
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheSnapshotNotFoundFault</Code>
    <Message>Serverless cache snapshot with specified name does not exists.</Message>
  </Error>
  <RequestId>6c2b511f-8a89-49ec-8044-96f32b81c972</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSnapshot

Deletes an existing snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSnapshot
&Version=2015-02-02
&SnapshotName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0d6cd9cb-419d-48cd-b235-b4c50aeb28ac
content-length: 270
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>SnapshotNotFoundFault</Code>
    <Message>Snapshot with name example not found</Message>
  </Error>
  <RequestId>0d6cd9cb-419d-48cd-b235-b4c50aeb28ac</RequestId>
</ErrorResponse>
```

`404` `SnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUser

For Valkey engine version 7.2 onwards and Redis OSS 6.0 onwards: Deletes a user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUser
&Version=2015-02-02
&UserId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ec0c2bb3-748e-4dae-8d18-b2a4ed7fab21
content-length: 248
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>UserNotFound</Code>
    <Message>User example not found.</Message>
  </Error>
  <RequestId>ec0c2bb3-748e-4dae-8d18-b2a4ed7fab21</RequestId>
</ErrorResponse>
```

`404` `UserNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserGroup

For Valkey engine version 7.2 onwards and Redis OSS 6.0 onwards: Deletes a user group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUserGroup
&Version=2015-02-02
&UserGroupId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6b7cb806-0915-44ff-8a7f-8c9ff02b5409
content-length: 259
date: Thu, 03 Dec 2026 15:57:09 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>UserGroupNotFound</Code>
    <Message>User group example not found.</Message>
  </Error>
  <RequestId>6b7cb806-0915-44ff-8a7f-8c9ff02b5409</RequestId>
</ErrorResponse>
```

`404` `UserGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeCacheClusters

Returns information about all provisioned clusters if no cluster identifier is specified, or about a specific cache cluster if a cluster identifier is supplied.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155709Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheClusters
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1877
date: Thu, 03 Dec 2026 15:57:12 GMT

<DescribeCacheClustersResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeCacheClustersResult>
    <CacheClusters>
      <CacheCluster xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <CacheClusterId>example-001</CacheClusterId>
        <ConfigurationEndpoint>
          <Address>127.0.0.1</Address>
          <Port>45747</Port>
        </ConfigurationEndpoint>
        <ClientDownloadLandingPage>https://console.aws.amazon.com/elasticache/home#client-download:</ClientDownloadLandingPage>
        <Engine>redis</Engine>
        <EngineVersion>7.1.0</EngineVersion>
        <CacheClusterStatus>available</CacheClusterStatus>
        <NumCacheNodes>1</NumCacheNodes>
        <PreferredAvailabilityZone>us-east-1a</PreferredAvailabilityZone>
        <CacheClusterCreateTime>2026-12-03T15:57:09.218153Z</CacheClusterCreateTime>
        <PreferredMaintenanceWindow>sun:23:00-mon:01:30</PreferredMaintenanceWindow>
        <PendingModifiedValues></PendingModifiedValues>
        <CacheSecurityGroups></CacheSecurityGroups>
        <CacheParameterGroup>
… (22 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#3-describecacheclusters) for a successful call.

### DescribeCacheEngineVersions

Returns a list of the available cache engines and their versions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheEngineVersions
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 7575
date: Thu, 03 Dec 2026 15:57:12 GMT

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
X-Amz-Date: 20261203T155712Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheParameterGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 8132
date: Thu, 03 Dec 2026 15:57:12 GMT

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
X-Amz-Date: 20261203T155712Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheParameters
&Version=2015-02-02
&CacheParameterGroupName=example-001
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 7f4af787-5064-424b-9bee-3f2918e02fed
content-length: 281
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheParameterGroupNotFound</Code>
    <Message>CacheParameterGroupnot found: example-001</Message>
  </Error>
  <RequestId>7f4af787-5064-424b-9bee-3f2918e02fed</RequestId>
</ErrorResponse>
```

`404` `CacheParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeCacheSecurityGroups

Returns a list of cache security group descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheSecurityGroups
&Version=2015-02-02
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8bf9dc97-2c76-4c58-9528-e1c2d7ee004f
content-length: 317
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>8bf9dc97-2c76-4c58-9528-e1c2d7ee004f</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeCacheSubnetGroups

Returns a list of cache subnet group descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheSubnetGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 330
date: Thu, 03 Dec 2026 15:57:12 GMT

<DescribeCacheSubnetGroupsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeCacheSubnetGroupsResult>
    <CacheSubnetGroups></CacheSubnetGroups>
  </DescribeCacheSubnetGroupsResult>
  <ResponseMetadata>
    <RequestId>e03e47bd-1197-4d0a-806b-63a5b4dcd48d</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEngineDefaultParameters
&Version=2015-02-02
&CacheParameterGroupFamily=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 62f4e932-e870-44d1-ac68-a12fad948cd4
content-length: 310
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>CacheParameterGroupFamily example-001 is not a valid parameter group family.</Message>
  </Error>
  <RequestId>62f4e932-e870-44d1-ac68-a12fad948cd4</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeEvents

Returns events related to clusters, cache security groups, and cache parameter groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1718
date: Thu, 03 Dec 2026 15:57:12 GMT

<DescribeEventsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeEventsResult>
    <Events>
      <Event xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <SourceIdentifier>example</SourceIdentifier>
        <SourceType>replication-group</SourceType>
        <Message>Replication group status changed from creating to available</Message>
        <Date>2026-12-03T15:57:12.218153Z</Date>
      </Event>
      <Event>
        <SourceIdentifier>example-001</SourceIdentifier>
        <SourceType>cache-cluster</SourceType>
        <Message>Cache cluster status changed from creating to available</Message>
        <Date>2026-12-03T15:57:12.218153Z</Date>
      </Event>
      <Event>
        <SourceIdentifier>example</SourceIdentifier>
        <SourceType>replication-group</SourceType>
        <Message>Replication group created</Message>
        <Date>2026-12-03T15:57:09.218153Z</Date>
… (31 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeGlobalReplicationGroups

Returns information about a particular global replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeGlobalReplicationGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 366
date: Thu, 03 Dec 2026 15:57:12 GMT

<DescribeGlobalReplicationGroupsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeGlobalReplicationGroupsResult>
    <GlobalReplicationGroups></GlobalReplicationGroups>
  </DescribeGlobalReplicationGroupsResult>
  <ResponseMetadata>
    <RequestId>31f4b396-36c5-4c97-946a-a50507a2186b</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReplicationGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2164
date: Thu, 03 Dec 2026 15:57:12 GMT

<DescribeReplicationGroupsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeReplicationGroupsResult>
    <ReplicationGroups>
      <ReplicationGroup xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <ReplicationGroupId>example</ReplicationGroupId>
        <Description>example</Description>
        <GlobalReplicationGroupInfo></GlobalReplicationGroupInfo>
        <Status>available</Status>
        <PendingModifiedValues></PendingModifiedValues>
        <MemberClusters>
          <ClusterId>example-001</ClusterId>
        </MemberClusters>
        <NodeGroups>
          <NodeGroup>
            <NodeGroupId>0001</NodeGroupId>
            <Status>available</Status>
            <PrimaryEndpoint>
              <Address>127.0.0.1</Address>
              <Port>45747</Port>
            </PrimaryEndpoint>
… (44 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeReservedCacheNodes

Returns information about reserved cache nodes for this account, or about a specified reserved cache node.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedCacheNodes
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 336
date: Thu, 03 Dec 2026 15:57:12 GMT

<DescribeReservedCacheNodesResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeReservedCacheNodesResult>
    <ReservedCacheNodes></ReservedCacheNodes>
  </DescribeReservedCacheNodesResult>
  <ResponseMetadata>
    <RequestId>5676e1bc-88aa-40ae-8744-225eb5fc29c7</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedCacheNodesOfferings
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 56263
date: Thu, 03 Dec 2026 15:57:12 GMT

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
X-Amz-Date: 20261203T155712Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServerlessCacheSnapshots
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 372
date: Thu, 03 Dec 2026 15:57:12 GMT

<DescribeServerlessCacheSnapshotsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeServerlessCacheSnapshotsResult>
    <ServerlessCacheSnapshots></ServerlessCacheSnapshots>
  </DescribeServerlessCacheSnapshotsResult>
  <ResponseMetadata>
    <RequestId>588eb732-e7ae-4e74-bb93-8ee58bf9521e</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServerlessCaches
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 324
date: Thu, 03 Dec 2026 15:57:12 GMT

<DescribeServerlessCachesResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeServerlessCachesResult>
    <ServerlessCaches></ServerlessCaches>
  </DescribeServerlessCachesResult>
  <ResponseMetadata>
    <RequestId>2817c84e-815e-43ff-a127-5031dafbc26e</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServiceUpdates
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 7739
date: Thu, 03 Dec 2026 15:57:12 GMT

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
X-Amz-Date: 20261203T155712Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSnapshots
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 282
date: Thu, 03 Dec 2026 15:57:12 GMT

<DescribeSnapshotsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeSnapshotsResult>
    <Snapshots></Snapshots>
  </DescribeSnapshotsResult>
  <ResponseMetadata>
    <RequestId>fff87ddd-0703-4cf2-beab-a1f4ccb4c1d5</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeUpdateActions
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 7107
date: Thu, 03 Dec 2026 15:57:12 GMT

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
        <UpdateActionAvailableDate>2026-12-03T15:57:09.218153Z</UpdateActionAvailableDate>
        <UpdateActionStatus>not-applied</UpdateActionStatus>
        <NodesUpdated>0/1</NodesUpdated>
        <UpdateActionStatusModifiedDate>2026-12-03T15:57:09.218153Z</UpdateActionStatusModifiedDate>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeUserGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 288
date: Thu, 03 Dec 2026 15:57:12 GMT

<DescribeUserGroupsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeUserGroupsResult>
    <UserGroups></UserGroups>
  </DescribeUserGroupsResult>
  <ResponseMetadata>
    <RequestId>8d68896c-f69a-4c97-8756-be6aac369bea</RequestId>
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
X-Amz-Date: 20261203T155712Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeUsers
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 676
date: Thu, 03 Dec 2026 15:57:12 GMT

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
    <RequestId>bdfbf25a-83a4-421e-b534-3097f5855e50</RequestId>
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisassociateGlobalReplicationGroup

Remove a secondary cluster from the Global datastore using the Global datastore name.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 163
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=example-001
&ReplicationGroupId=example-001
&ReplicationGroupRegion=example-001
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 96395b2b-c1bf-4425-ad40-85d885830304
content-length: 282
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalReplicationGroupNotFoundFault</Code>
    <Message>Global Replication Group not found</Message>
  </Error>
  <RequestId>96395b2b-c1bf-4425-ad40-85d885830304</RequestId>
</ErrorResponse>
```

`404` `GlobalReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ExportServerlessCacheSnapshot

Provides the functionality to export the serverless cache snapshot data to Amazon S3.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExportServerlessCacheSnapshot
&Version=2015-02-02
&ServerlessCacheSnapshotName=example-001
&S3BucketName=example-001
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: bbb39909-d35d-4f02-a1c6-a04699a9c00e
content-length: 311
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheSnapshotNotFoundFault</Code>
    <Message>Serverless cache snapshot with specified name does not exists.</Message>
  </Error>
  <RequestId>bbb39909-d35d-4f02-a1c6-a04699a9c00e</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### FailoverGlobalReplicationGroup

Used to failover the primary region to a secondary region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 157
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=FailoverGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=example-001
&PrimaryRegion=example-001
&PrimaryReplicationGroupId=example-001
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 143b18de-f6e8-40ef-b95f-5eb1e929aaee
content-length: 282
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalReplicationGroupNotFoundFault</Code>
    <Message>Global Replication Group not found</Message>
  </Error>
  <RequestId>143b18de-f6e8-40ef-b95f-5eb1e929aaee</RequestId>
</ErrorResponse>
```

`404` `GlobalReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### IncreaseNodeGroupsInGlobalReplicationGroup

Increase the number of node groups in the Global datastore

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 145
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=IncreaseNodeGroupsInGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=example-001
&NodeGroupCount=1
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bf31b026-1950-4aae-be19-899424818fb1
content-length: 408
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: this emulator applies a Global datastore change at once, and the GlobalReplicationGroup shape has no member to report a pending one.</Message>
  </Error>
  <RequestId>bf31b026-1950-4aae-be19-899424818fb1</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### IncreaseReplicaCount

Dynamically increases the number of replicas in a Valkey or Redis OSS (cluster mode disabled) replication group or the number of replica nodes in one or more node groups (shards) of a Valkey or Redis OSS (cluster mode enabled) replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=IncreaseReplicaCount
&Version=2015-02-02
&ReplicationGroupId=example-001
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 040e2a1d-8e8a-439e-a03e-a2558c929bf4
content-length: 326
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: ApplyImmediately=False is not currently supported.</Message>
  </Error>
  <RequestId>040e2a1d-8e8a-439e-a03e-a2558c929bf4</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ListAllowedNodeTypeModifications

Lists all available node types that you can scale with your cluster's replication group's current node type.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAllowedNodeTypeModifications
&Version=2015-02-02
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f1aa2bb6-5f55-4507-b793-b3996b8a311a
content-length: 302
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Either CacheClusterId or ReplicationGroupId must be specified.</Message>
  </Error>
  <RequestId>f1aa2bb6-5f55-4507-b793-b3996b8a311a</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ListTagsForResource

Lists all tags currently on a named resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTagsForResource
&Version=2015-02-02
&ResourceName=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5bcfb742-43ff-4aa2-84ae-f469e8df184d
content-length: 267
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidARN</Code>
    <Message>Input ARN string does not have 7 components.</Message>
  </Error>
  <RequestId>5bcfb742-43ff-4aa2-84ae-f469e8df184d</RequestId>
</ErrorResponse>
```

`400` `InvalidARN`.

### ModifyCacheCluster

Modifies the settings for a cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCacheCluster
&Version=2015-02-02
&CacheClusterId=example-001
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2209
date: Thu, 03 Dec 2026 15:57:12 GMT

<ModifyCacheClusterResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <ModifyCacheClusterResult>
    <CacheCluster xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
      <CacheClusterId>example-001</CacheClusterId>
      <ConfigurationEndpoint>
        <Address>127.0.0.1</Address>
        <Port>45747</Port>
      </ConfigurationEndpoint>
      <ClientDownloadLandingPage>https://console.aws.amazon.com/elasticache/home#client-download:</ClientDownloadLandingPage>
      <Engine>redis</Engine>
      <EngineVersion>7.1.0</EngineVersion>
      <CacheClusterStatus>available</CacheClusterStatus>
      <NumCacheNodes>1</NumCacheNodes>
      <PreferredAvailabilityZone>us-east-1a</PreferredAvailabilityZone>
      <CacheClusterCreateTime>2026-12-03T15:57:09.218153Z</CacheClusterCreateTime>
      <PreferredMaintenanceWindow>sun:23:00-mon:01:30</PreferredMaintenanceWindow>
      <PendingModifiedValues></PendingModifiedValues>
      <CacheSecurityGroups></CacheSecurityGroups>
      <CacheParameterGroup>
        <CacheParameterGroupName>default.redis7</CacheParameterGroupName>
… (33 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ModifyCacheParameterGroup

Modifies the parameters of a cache parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCacheParameterGroup
&Version=2015-02-02
&CacheParameterGroupName=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9b3f0529-96ef-485a-a6c2-937bf30437ef
content-length: 249
date: Thu, 03 Dec 2026 15:57:12 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter ParameterNameValues must be provided.</Message>
  </Error>
  <RequestId>9b3f0529-96ef-485a-a6c2-937bf30437ef</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyCacheSubnetGroup

Modifies an existing cache subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0cb6a8ca-65ff-4d89-aa94-28a8f119bf38
content-length: 288
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheSubnetGroupNotFoundFault</Code>
    <Message>Cache Subnet Group example-001 does not exist.</Message>
  </Error>
  <RequestId>0cb6a8ca-65ff-4d89-aa94-28a8f119bf38</RequestId>
</ErrorResponse>
```

`400` `CacheSubnetGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyGlobalReplicationGroup

Modifies the settings for a Global datastore.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=example-001
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b737b410-8f8c-4c85-a74b-92806b2ad6a9
content-length: 408
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: this emulator applies a Global datastore change at once, and the GlobalReplicationGroup shape has no member to report a pending one.</Message>
  </Error>
  <RequestId>b737b410-8f8c-4c85-a74b-92806b2ad6a9</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyReplicationGroup

Modifies the settings for a replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyReplicationGroup
&Version=2015-02-02
&ReplicationGroupId=example-001
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8bc6dc1d-f72f-4611-9d6d-2b3cee62332f
content-length: 293
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ReplicationGroupNotFoundFault</Code>
    <Message>Replication group &apos;example-001&apos; not found</Message>
  </Error>
  <RequestId>8bc6dc1d-f72f-4611-9d6d-2b3cee62332f</RequestId>
</ErrorResponse>
```

`404` `ReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyReplicationGroupShardConfiguration

Modifies a replication group's shards (node groups) by allowing you to add shards, remove shards, or rebalance the keyspaces among existing shards.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyReplicationGroupShardConfiguration
&Version=2015-02-02
&ReplicationGroupId=example-001
&NodeGroupCount=1
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 94294aaa-c01d-42ed-a6f5-fab1bcdf127f
content-length: 366
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: the shard reconfiguration process begins immediately, so the only permitted value is true.</Message>
  </Error>
  <RequestId>94294aaa-c01d-42ed-a6f5-fab1bcdf127f</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyServerlessCache

This API modifies the attributes of a serverless cache.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyServerlessCache
&Version=2015-02-02
&ServerlessCacheName=example-001
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a6c8779b-fc2c-4876-a2fb-bffa93b05740
content-length: 290
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheNotFoundFault</Code>
    <Message>Serverless cache with name example-001 not found.</Message>
  </Error>
  <RequestId>a6c8779b-fc2c-4876-a2fb-bffa93b05740</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyUser

Changes user password(s) and/or access string.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyUser
&Version=2015-02-02
&UserId=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4c301f9e-a8b8-412c-82b0-cb67bb007dd3
content-length: 375
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>No modifications were requested: name AccessString, AppendAccessString, Engine, Passwords, NoPasswordRequired or an AuthenticationMode.</Message>
  </Error>
  <RequestId>4c301f9e-a8b8-412c-82b0-cb67bb007dd3</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyUserGroup

Changes the list of users that belong to the user group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyUserGroup
&Version=2015-02-02
&UserGroupId=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6e5ef852-55ca-42f9-a4a9-987a5e70345a
content-length: 318
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>No modifications were requested: name Engine, UserIdsToAdd or UserIdsToRemove.</Message>
  </Error>
  <RequestId>6e5ef852-55ca-42f9-a4a9-987a5e70345a</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### PrepareMigration

Prepares the serverless cache for data migration by validating the configuration and setting up the migration resources.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PrepareMigration
&Version=2015-02-02
&ServerlessCacheName=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2a028ee4-d4fb-4ca0-a617-9a0fc8f0eaf6
content-length: 254
date: Thu, 03 Dec 2026 15:57:12 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter CustomerNodeEndpointList must be provided.</Message>
  </Error>
  <RequestId>2a028ee4-d4fb-4ca0-a617-9a0fc8f0eaf6</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### PurchaseReservedCacheNodesOffering

Allows you to purchase a reserved cache node offering.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PurchaseReservedCacheNodesOffering
&Version=2015-02-02
&ReservedCacheNodesOfferingId=example-001
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c879188f-6fb0-4f14-b936-3d1931af698a
content-length: 298
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ReservedCacheNodesOfferingNotFound</Code>
    <Message>ReservedCacheNodesOfferingId example-001 not found.</Message>
  </Error>
  <RequestId>c879188f-6fb0-4f14-b936-3d1931af698a</RequestId>
</ErrorResponse>
```

`404` `ReservedCacheNodesOfferingNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RebalanceSlotsInGlobalReplicationGroup

Redistribute slots to ensure uniform distribution across existing shards in the cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebalanceSlotsInGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=example-001
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c4d98487-e1e6-4f18-978f-28f4777f661e
content-length: 408
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: this emulator applies a Global datastore change at once, and the GlobalReplicationGroup shape has no member to report a pending one.</Message>
  </Error>
  <RequestId>c4d98487-e1e6-4f18-978f-28f4777f661e</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RebootCacheCluster

Reboots some, or all, of the cache nodes within a provisioned cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebootCacheCluster
&Version=2015-02-02
&CacheClusterId=example-001
&CacheNodeIdsToReboot.CacheNodeId.1=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 356050ef-5ff0-49f5-a51d-5a14303e4ae6
content-length: 333
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationException</Code>
    <Message>Invalid value example-001 for CacheNodeIdsToReboot: cache cluster example-001 has no such cache node.</Message>
  </Error>
  <RequestId>356050ef-5ff0-49f5-a51d-5a14303e4ae6</RequestId>
</ErrorResponse>
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### RemoveTagsFromResource

Removes the tags identified by the TagKeys list from the named resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 102
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTagsFromResource
&Version=2015-02-02
&ResourceName=example-001
&TagKeys.member.1=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3caacd75-48be-416c-a84b-52adc779248b
content-length: 267
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidARN</Code>
    <Message>Input ARN string does not have 7 components.</Message>
  </Error>
  <RequestId>3caacd75-48be-416c-a84b-52adc779248b</RequestId>
</ErrorResponse>
```

`400` `InvalidARN`.

### ResetCacheParameterGroup

Modifies the parameters of a cache parameter group to the engine or system default value.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetCacheParameterGroup
&Version=2015-02-02
&CacheParameterGroupName=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3d47ec77-746f-4ebc-bca1-103cd9a5e90e
content-length: 335
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>ParameterNameValues must name at least one parameter to reset when ResetAllParameters is false.</Message>
  </Error>
  <RequestId>3d47ec77-746f-4ebc-bca1-103cd9a5e90e</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RevokeCacheSecurityGroupIngress

Revokes ingress from a cache security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 161
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeCacheSecurityGroupIngress
&Version=2015-02-02
&CacheSecurityGroupName=example-001
&EC2SecurityGroupName=example-001
&EC2SecurityGroupOwnerId=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5e998328-f8d2-4120-932d-e990b8005173
content-length: 317
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>5e998328-f8d2-4120-932d-e990b8005173</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### StartMigration

Starts the migration of data.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartMigration
&Version=2015-02-02
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c5e6bdf8-9bd2-4b9a-8209-c8e846b5e458
content-length: 336
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Either ReplicationGroupId or ServerlessCacheName must be provided to name the target of the migration.</Message>
  </Error>
  <RequestId>c5e6bdf8-9bd2-4b9a-8209-c8e846b5e458</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### StopMigration

Stops an ongoing data sync between the source and the serverless cache.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopMigration
&Version=2015-02-02
&ServerlessCacheName=example-001
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 986be0df-a6dc-4f36-8efc-d4238b7891cf
content-length: 303
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation StopMigration is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>986be0df-a6dc-4f36-8efc-d4238b7891cf</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### TestFailover

Represents the input of a TestFailover operation which tests automatic failover on a specified node group (called shard in the console) in a replication group (called cluster in the console).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TestFailover
&Version=2015-02-02
&ReplicationGroupId=example-001
&NodeGroupId=1
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: bc54b31b-e616-466b-8f0e-85e5f0c4bedb
content-length: 287
date: Thu, 03 Dec 2026 15:57:12 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ReplicationGroupNotFoundFault</Code>
    <Message>Replication group example-001 does not exist.</Message>
  </Error>
  <RequestId>bc54b31b-e616-466b-8f0e-85e5f0c4bedb</RequestId>
</ErrorResponse>
```

`404` `ReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TestMigration

Async API to test connection between source and target replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155712Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TestMigration
&Version=2015-02-02
&ReplicationGroupId=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6bda7fdc-221c-4c2c-8721-3d85298827c8
content-length: 254
date: Thu, 03 Dec 2026 15:57:12 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter CustomerNodeEndpointList must be provided.</Message>
  </Error>
  <RequestId>6bda7fdc-221c-4c2c-8721-3d85298827c8</RequestId>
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
