# Amazon ElastiCache

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `ElastiCache`
- **sigv4 signing name:** `elasticache`
- **Endpoint prefix:** `elasticache`
- **ARN namespace:** `elasticache`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `elasticache`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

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
X-Amz-Date: 20261231T201428Z
Content-Length: 227
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=docs-demo
&CacheSubnetGroupDescription=docs%20demo
&SubnetIds.SubnetIdentifier.1=subnet-0000002cf1aed32e1
&SubnetIds.SubnetIdentifier.2=subnet-0000002cf1b098ac3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1129
date: Thu, 31 Dec 2026 20:14:28 GMT

<CreateCacheSubnetGroupResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <CreateCacheSubnetGroupResult>
    <CacheSubnetGroup xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
      <CacheSubnetGroupName>docs-demo</CacheSubnetGroupName>
      <CacheSubnetGroupDescription>docs demo</CacheSubnetGroupDescription>
      <VpcId>vpc-0000002cf1a8dcdaf</VpcId>
      <Subnets>
        <Subnet>
          <SubnetIdentifier>subnet-0000002cf1aed32e1</SubnetIdentifier>
          <SubnetAvailabilityZone>
            <Name>us-east-1a</Name>
          </SubnetAvailabilityZone>
          <SupportedNetworkTypes>
            <member>ipv4</member>
          </SupportedNetworkTypes>
        </Subnet>
        <Subnet>
          <SubnetIdentifier>subnet-0000002cf1b098ac3</SubnetIdentifier>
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
    <RequestId>9cdee405-5be9-4b54-96b8-af63aa416689</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 164
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
content-length: 1876
date: Thu, 31 Dec 2026 20:14:28 GMT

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
      <CacheClusterCreateTime>2026-12-31T20:14:28.80244Z</CacheClusterCreateTime>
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
      <SnapshotWindow>05:00-09:00</SnapshotWindow>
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
    <RequestId>eff702e4-0f60-4c95-b474-6a98afc71558</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheClusters
&Version=2015-02-02
&CacheClusterId=docs-demo-redis
&ShowCacheNodeInfo=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1919
date: Thu, 31 Dec 2026 20:14:28 GMT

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
        <CacheClusterCreateTime>2026-12-31T20:14:28.80244Z</CacheClusterCreateTime>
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
        <SnapshotWindow>05:00-09:00</SnapshotWindow>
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
    <RequestId>83468e51-53bf-4468-afc4-9c952270f912</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheClusters
&Version=2015-02-02
&CacheClusterId=nope
```

**Response**

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: cfcd4f18-968c-4801-9c4e-52af9807f580
content-length: 261
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: nope</Message>
  </Error>
  <RequestId>cfcd4f18-968c-4801-9c4e-52af9807f580</RequestId>
</ErrorResponse>
```

### 5. DeleteCacheCluster

Deletion moves the cluster to `deleting`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201431Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheCluster
&Version=2015-02-02
&CacheClusterId=docs-demo-redis
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1973
date: Thu, 31 Dec 2026 20:14:31 GMT

<DeleteCacheClusterResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DeleteCacheClusterResult>
    <CacheCluster xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
      <CacheClusterId>docs-demo-redis</CacheClusterId>
      <ConfigurationEndpoint>
        <Address>127.0.146.125</Address>
        <Port>37501</Port>
      </ConfigurationEndpoint>
      <ClientDownloadLandingPage>https://127.0.0.1:9297/elasticache/home#client-download:</ClientDownloadLandingPage>
      <CacheNodeType>cache.t3.micro</CacheNodeType>
      <Engine>redis</Engine>
      <EngineVersion>7.1.0</EngineVersion>
      <CacheClusterStatus>deleting</CacheClusterStatus>
      <NumCacheNodes>1</NumCacheNodes>
      <PreferredAvailabilityZone>us-east-1a</PreferredAvailabilityZone>
      <CacheClusterCreateTime>2026-12-31T20:14:28.80244Z</CacheClusterCreateTime>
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
      <SnapshotWindow>05:00-09:00</SnapshotWindow>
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
    <RequestId>78e4349c-a472-4269-91a9-de8265663767</RequestId>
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
X-Amz-Date: 20261231T201434Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheClusters
&Version=2015-02-02
&CacheClusterId=docs-demo-redis
```

**Response**

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a378c29f-38ba-4468-b1fc-f10842cf72ec
content-length: 272
date: Thu, 31 Dec 2026 20:14:34 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: docs-demo-redis</Message>
  </Error>
  <RequestId>a378c29f-38ba-4468-b1fc-f10842cf72ec</RequestId>
</ErrorResponse>
```

### 7. DeleteCacheSubnetGroup

Remove the subnet group.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201434Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 279
date: Thu, 31 Dec 2026 20:14:34 GMT

<DeleteCacheSubnetGroupResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DeleteCacheSubnetGroupResult></DeleteCacheSubnetGroupResult>
  <ResponseMetadata>
    <RequestId>ce48f8e8-5f61-4dd5-9a1a-7bfc31fd6e7e</RequestId>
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
X-Amz-Date: 20261231T201434Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTagsToResource
&Version=2015-02-02
&ResourceName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 78480d31-1590-4eaf-8eb0-d4c7c5ed0304
content-length: 234
date: Thu, 31 Dec 2026 20:14:34 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter Tags must be provided.</Message>
  </Error>
  <RequestId>78480d31-1590-4eaf-8eb0-d4c7c5ed0304</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### AuthorizeCacheSecurityGroupIngress

Allows network ingress to a cache security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201434Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AuthorizeCacheSecurityGroupIngress
&Version=2015-02-02
&CacheSecurityGroupName=example
&EC2SecurityGroupName=example
&EC2SecurityGroupOwnerId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9832ee7a-cdf7-41a1-abd0-1a4b203ae0de
content-length: 317
date: Thu, 31 Dec 2026 20:14:34 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>9832ee7a-cdf7-41a1-abd0-1a4b203ae0de</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### BatchApplyUpdateAction

Apply the service update.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201434Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchApplyUpdateAction
&Version=2015-02-02
&ServiceUpdateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d01a5457-dd77-4a8e-809a-ee65c3fdafbb
content-length: 340
date: Thu, 31 Dec 2026 20:14:34 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>CacheClusterIds or ReplicationGroupIds must name at least one resource to apply service update example to.</Message>
  </Error>
  <RequestId>d01a5457-dd77-4a8e-809a-ee65c3fdafbb</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### BatchStopUpdateAction

Stop the service update.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201434Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchStopUpdateAction
&Version=2015-02-02
&ServiceUpdateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ce3b45e6-4504-42fd-81d3-601be80e8001
content-length: 339
date: Thu, 31 Dec 2026 20:14:34 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>CacheClusterIds or ReplicationGroupIds must name at least one resource to stop service update example on.</Message>
  </Error>
  <RequestId>ce3b45e6-4504-42fd-81d3-601be80e8001</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CompleteMigration

Completes the migration of data.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201434Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CompleteMigration
&Version=2015-02-02
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3726f4b1-eb41-4702-944f-ad19c905c26e
content-length: 336
date: Thu, 31 Dec 2026 20:14:34 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Either ReplicationGroupId or ServerlessCacheName must be provided to name the target of the migration.</Message>
  </Error>
  <RequestId>3726f4b1-eb41-4702-944f-ad19c905c26e</RequestId>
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
X-Amz-Date: 20261231T201434Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopyServerlessCacheSnapshot
&Version=2015-02-02
&SourceServerlessCacheSnapshotName=example
&TargetServerlessCacheSnapshotName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 212813d1-40c6-40f5-8937-d064270f3f7c
content-length: 297
date: Thu, 31 Dec 2026 20:14:34 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheSnapshotNotFoundFault</Code>
    <Message>Source serverless cache snapshot does not exist.</Message>
  </Error>
  <RequestId>212813d1-40c6-40f5-8937-d064270f3f7c</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopySnapshot

Makes a copy of an existing snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201434Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CopySnapshot
&Version=2015-02-02
&SourceSnapshotName=example
&TargetSnapshotName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0cc8c418-c530-40d5-820a-1ccdebdade9b
content-length: 270
date: Thu, 31 Dec 2026 20:14:34 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>SnapshotNotFoundFault</Code>
    <Message>Snapshot with name example not found</Message>
  </Error>
  <RequestId>0cc8c418-c530-40d5-820a-1ccdebdade9b</RequestId>
</ErrorResponse>
```

`404` `SnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateCacheCluster

Creates a cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201434Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheCluster
&Version=2015-02-02
&CacheClusterId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 08d53c25-7568-465e-bce3-e8997d8b04c3
content-length: 300
date: Thu, 31 Dec 2026 20:14:34 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter CacheNodeType must be provided and must not be null.</Message>
  </Error>
  <RequestId>08d53c25-7568-465e-bce3-e8997d8b04c3</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createcachecluster) for a successful call.

### CreateCacheParameterGroup

Creates a new Amazon ElastiCache cache parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201434Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheParameterGroup
&Version=2015-02-02
&CacheParameterGroupName=example
&CacheParameterGroupFamily=example
&Description=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5d944781-6c75-4fe0-aa5c-e4044e39b815
content-length: 306
date: Thu, 31 Dec 2026 20:14:34 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>CacheParameterGroupFamily example is not a valid parameter group family.</Message>
  </Error>
  <RequestId>5d944781-6c75-4fe0-aa5c-e4044e39b815</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateCacheSecurityGroup

Creates a new cache security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 101
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheSecurityGroup
&Version=2015-02-02
&CacheSecurityGroupName=example
&Description=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f79dcb52-9247-4ad9-9bb3-7e7d42fc7866
content-length: 317
date: Thu, 31 Dec 2026 20:14:34 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>f79dcb52-9247-4ad9-9bb3-7e7d42fc7866</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateCacheSubnetGroup

Creates a new cache subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=example
&CacheSubnetGroupDescription=example
&SubnetIds.SubnetIdentifier.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b2e306fb-65c7-4b98-8a41-82d1fe2d84d2
content-length: 279
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidSubnet</Code>
    <Message>Invalid value example for SubnetIds: not a subnet id.</Message>
  </Error>
  <RequestId>b2e306fb-65c7-4b98-8a41-82d1fe2d84d2</RequestId>
</ErrorResponse>
```

`400` `InvalidSubnet`. See [the walkthrough](#1-createcachesubnetgroup) for a successful call.

### CreateGlobalReplicationGroup

Global Datastore offers fully managed, fast, reliable and secure cross-region replication.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 127
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupIdSuffix=example
&PrimaryReplicationGroupId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: fb9cc79d-b387-480f-8ca3-be151c20ba49
content-length: 289
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ReplicationGroupNotFoundFault</Code>
    <Message>Replication group &apos;example&apos; not found</Message>
  </Error>
  <RequestId>fb9cc79d-b387-480f-8ca3-be151c20ba49</RequestId>
</ErrorResponse>
```

`404` `ReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateReplicationGroup

Creates a Valkey or Redis OSS (cluster mode disabled) or a Valkey or Redis OSS (cluster mode enabled) replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateReplicationGroup
&Version=2015-02-02
&ReplicationGroupId=example
&ReplicationGroupDescription=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2042
date: Thu, 31 Dec 2026 20:14:35 GMT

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
            <Port>46155</Port>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateServerlessCache
&Version=2015-02-02
&ServerlessCacheName=example
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f19eaa10-9414-4b3c-9ce2-f4497fc81b19
content-length: 285
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Specified engine does not support serverless cache.</Message>
  </Error>
  <RequestId>f19eaa10-9414-4b3c-9ce2-f4497fc81b19</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateServerlessCacheSnapshot

This API creates a copy of an entire ServerlessCache at a specific moment in time.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateServerlessCacheSnapshot
&Version=2015-02-02
&ServerlessCacheSnapshotName=example
&ServerlessCacheName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: de417848-a266-45d9-8ef5-c8f62a05b7dd
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheNotFoundFault</Code>
    <Message>Serverless cache with name example not found.</Message>
  </Error>
  <RequestId>de417848-a266-45d9-8ef5-c8f62a05b7dd</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateSnapshot

Creates a copy of an entire cluster or replication group at a specific moment in time.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateSnapshot
&Version=2015-02-02
&SnapshotName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 70f76558-130d-481b-babc-2f0522dae41b
content-length: 367
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Either CacheClusterId or ReplicationGroupId must be specified: a snapshot is taken of an existing cluster or replication group.</Message>
  </Error>
  <RequestId>70f76558-130d-481b-babc-2f0522dae41b</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### CreateUser

For Valkey engine version 7.2 onwards and Redis OSS 6.0 to 7.1: Creates a user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: a3132a64-8cef-4341-a711-a3c2c4d23fb8
content-length: 301
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Access control options are available for Redis version 6.0 onwards.</Message>
  </Error>
  <RequestId>a3132a64-8cef-4341-a711-a3c2c4d23fb8</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CreateUserGroup

For Valkey engine version 7.2 onwards and Redis OSS 6.0 to 7.1: Creates a user group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateUserGroup
&Version=2015-02-02
&UserGroupId=example
&Engine=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 202f17bf-98a9-4cc6-bc00-17d0ce577917
content-length: 301
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Access control options are available for Redis version 6.0 onwards.</Message>
  </Error>
  <RequestId>202f17bf-98a9-4cc6-bc00-17d0ce577917</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DecreaseNodeGroupsInGlobalReplicationGroup

Decreases the number of node groups in a Global datastore

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DecreaseNodeGroupsInGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=example
&NodeGroupCount=1
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6f379dbd-4f94-4e94-9eed-7c451584fe6c
content-length: 408
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: this emulator applies a Global datastore change at once, and the GlobalReplicationGroup shape has no member to report a pending one.</Message>
  </Error>
  <RequestId>6f379dbd-4f94-4e94-9eed-7c451584fe6c</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DecreaseReplicaCount

Dynamically decreases the number of replicas in a Valkey or Redis OSS (cluster mode disabled) replication group or the number of replica nodes in one or more node groups (shards) of a Valkey or Redis OSS (cluster mode enabled) replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DecreaseReplicaCount
&Version=2015-02-02
&ReplicationGroupId=example
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 75d5db8a-2f82-48e2-a376-d3256fa89118
content-length: 326
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: ApplyImmediately=False is not currently supported.</Message>
  </Error>
  <RequestId>75d5db8a-2f82-48e2-a376-d3256fa89118</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteCacheCluster

Deletes a previously provisioned cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheCluster
&Version=2015-02-02
&CacheClusterId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 7a5744af-de1d-4e3d-8853-125959a4dffa
content-length: 264
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: example</Message>
  </Error>
  <RequestId>7a5744af-de1d-4e3d-8853-125959a4dffa</RequestId>
</ErrorResponse>
```

`404` `CacheClusterNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-deletecachecluster) for a successful call.

### DeleteCacheParameterGroup

Deletes the specified cache parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheParameterGroup
&Version=2015-02-02
&CacheParameterGroupName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a78f103f-142c-4fe3-8fcc-d3db8fd80d39
content-length: 277
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheParameterGroupNotFound</Code>
    <Message>CacheParameterGroupnot found: example</Message>
  </Error>
  <RequestId>a78f103f-142c-4fe3-8fcc-d3db8fd80d39</RequestId>
</ErrorResponse>
```

`404` `CacheParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteCacheSecurityGroup

Deletes a cache security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheSecurityGroup
&Version=2015-02-02
&CacheSecurityGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: dcde9bef-fe6d-447f-86d5-40029915ff96
content-length: 317
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>dcde9bef-fe6d-447f-86d5-40029915ff96</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeleteCacheSubnetGroup

Deletes a cache subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 172b34f6-6e0d-4a50-88c1-b2d7f7bc371a
content-length: 284
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheSubnetGroupNotFoundFault</Code>
    <Message>Cache Subnet Group example does not exist.</Message>
  </Error>
  <RequestId>172b34f6-6e0d-4a50-88c1-b2d7f7bc371a</RequestId>
</ErrorResponse>
```

`400` `CacheSubnetGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-deletecachesubnetgroup) for a successful call.

### DeleteGlobalReplicationGroup

Deleting a Global datastore is a two-step process: First, you must DisassociateGlobalReplicationGroup to remove the secondary clusters in the Global datastore.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=example
&RetainPrimaryReplicationGroup=false
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 65604cd4-5946-4560-b38a-ac24b1ca1d04
content-length: 282
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalReplicationGroupNotFoundFault</Code>
    <Message>Global Replication Group not found</Message>
  </Error>
  <RequestId>65604cd4-5946-4560-b38a-ac24b1ca1d04</RequestId>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteReplicationGroup
&Version=2015-02-02
&ReplicationGroupId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1a1e6799-b27f-4b89-911e-46dc4711cb26
content-length: 305
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidReplicationGroupState</Code>
    <Message>Cache cluster example-001 is not in a valid state to be deleted.</Message>
  </Error>
  <RequestId>1a1e6799-b27f-4b89-911e-46dc4711cb26</RequestId>
</ErrorResponse>
```

`400` `InvalidReplicationGroupState`: the placeholder values failed the operation's input validation.

### DeleteServerlessCache

Deletes a specified existing serverless cache.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteServerlessCache
&Version=2015-02-02
&ServerlessCacheName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d13e615a-ea90-45e9-b7df-5b606622fd89
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheNotFoundFault</Code>
    <Message>Serverless cache with name example not found.</Message>
  </Error>
  <RequestId>d13e615a-ea90-45e9-b7df-5b606622fd89</RequestId>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteServerlessCacheSnapshot
&Version=2015-02-02
&ServerlessCacheSnapshotName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 88d8b435-fb2f-4104-8225-90f2c87b7b41
content-length: 311
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheSnapshotNotFoundFault</Code>
    <Message>Serverless cache snapshot with specified name does not exists.</Message>
  </Error>
  <RequestId>88d8b435-fb2f-4104-8225-90f2c87b7b41</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSnapshot

Deletes an existing snapshot.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSnapshot
&Version=2015-02-02
&SnapshotName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6c80493e-67f3-4e71-8942-b5d54757cc27
content-length: 270
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>SnapshotNotFoundFault</Code>
    <Message>Snapshot with name example not found</Message>
  </Error>
  <RequestId>6c80493e-67f3-4e71-8942-b5d54757cc27</RequestId>
</ErrorResponse>
```

`404` `SnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUser

For Valkey engine version 7.2 onwards and Redis OSS 6.0 onwards: Deletes a user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUser
&Version=2015-02-02
&UserId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a829562f-1955-4016-b81c-6b217752aa70
content-length: 248
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>UserNotFound</Code>
    <Message>User example not found.</Message>
  </Error>
  <RequestId>a829562f-1955-4016-b81c-6b217752aa70</RequestId>
</ErrorResponse>
```

`404` `UserNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteUserGroup

For Valkey engine version 7.2 onwards and Redis OSS 6.0 onwards: Deletes a user group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteUserGroup
&Version=2015-02-02
&UserGroupId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8f44066d-483d-471a-9ddd-cc82713c2ade
content-length: 259
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>UserGroupNotFound</Code>
    <Message>User group example not found.</Message>
  </Error>
  <RequestId>8f44066d-483d-471a-9ddd-cc82713c2ade</RequestId>
</ErrorResponse>
```

`404` `UserGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeCacheClusters

Returns information about all provisioned clusters if no cluster identifier is specified, or about a specific cache cluster if a cluster identifier is supplied.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheClusters
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1861
date: Thu, 31 Dec 2026 20:14:35 GMT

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
        <CacheClusterCreateTime>2026-12-31T20:14:35.007121Z</CacheClusterCreateTime>
        <PreferredMaintenanceWindow>sun:23:00-mon:01:30</PreferredMaintenanceWindow>
        <PendingModifiedValues></PendingModifiedValues>
        <CacheSecurityGroups></CacheSecurityGroups>
        <CacheParameterGroup>
          <CacheParameterGroupName>default.redis7</CacheParameterGroupName>
          <ParameterApplyStatus>in-sync</ParameterApplyStatus>
          <CacheNodeIdsToReboot></CacheNodeIdsToReboot>
        </CacheParameterGroup>
… (20 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#3-describecacheclusters) for a successful call.

### DescribeCacheEngineVersions

Returns a list of the available cache engines and their versions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheEngineVersions
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 7575
date: Thu, 31 Dec 2026 20:14:35 GMT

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
X-Amz-Date: 20261231T201435Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheParameterGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 8132
date: Thu, 31 Dec 2026 20:14:35 GMT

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
X-Amz-Date: 20261231T201435Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheParameters
&Version=2015-02-02
&CacheParameterGroupName=example-001
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 7727d596-79ff-4359-96d5-fa64c4c9d05c
content-length: 281
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheParameterGroupNotFound</Code>
    <Message>CacheParameterGroupnot found: example-001</Message>
  </Error>
  <RequestId>7727d596-79ff-4359-96d5-fa64c4c9d05c</RequestId>
</ErrorResponse>
```

`404` `CacheParameterGroupNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeCacheSecurityGroups

Returns a list of cache security group descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheSecurityGroups
&Version=2015-02-02
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: be10efff-dde3-41f2-90c0-ee02424fcfbd
content-length: 317
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>be10efff-dde3-41f2-90c0-ee02424fcfbd</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeCacheSubnetGroups

Returns a list of cache subnet group descriptions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCacheSubnetGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 330
date: Thu, 31 Dec 2026 20:14:35 GMT

<DescribeCacheSubnetGroupsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeCacheSubnetGroupsResult>
    <CacheSubnetGroups></CacheSubnetGroups>
  </DescribeCacheSubnetGroupsResult>
  <ResponseMetadata>
    <RequestId>5e606176-af17-459b-9d62-57e15168f72e</RequestId>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEngineDefaultParameters
&Version=2015-02-02
&CacheParameterGroupFamily=example-001
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ea245252-a6f6-4f0b-8a4b-cb3b28f8aac6
content-length: 310
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>CacheParameterGroupFamily example-001 is not a valid parameter group family.</Message>
  </Error>
  <RequestId>ea245252-a6f6-4f0b-8a4b-cb3b28f8aac6</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DescribeEvents

Returns events related to clusters, cache security groups, and cache parameter groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1282
date: Thu, 31 Dec 2026 20:14:35 GMT

<DescribeEventsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeEventsResult>
    <Events>
      <Event xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <SourceIdentifier>example</SourceIdentifier>
        <SourceType>replication-group</SourceType>
        <Message>Replication group created</Message>
        <Date>2026-12-31T20:14:35.007121Z</Date>
      </Event>
      <Event>
        <SourceIdentifier>docs-demo</SourceIdentifier>
        <SourceType>cache-subnet-group</SourceType>
        <Message>Cache subnet group deleted</Message>
        <Date>2026-12-31T20:14:34.969574Z</Date>
      </Event>
      <Event>
        <SourceIdentifier>docs-demo-redis</SourceIdentifier>
        <SourceType>cache-cluster</SourceType>
        <Message>Cache cluster deleted</Message>
        <Date>2026-12-31T20:14:31.883593Z</Date>
… (19 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeGlobalReplicationGroups

Returns information about a particular global replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeGlobalReplicationGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 366
date: Thu, 31 Dec 2026 20:14:35 GMT

<DescribeGlobalReplicationGroupsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeGlobalReplicationGroupsResult>
    <GlobalReplicationGroups></GlobalReplicationGroups>
  </DescribeGlobalReplicationGroupsResult>
  <ResponseMetadata>
    <RequestId>5f6437d8-61e4-49cf-b214-cda72dcd2454</RequestId>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReplicationGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2093
date: Thu, 31 Dec 2026 20:14:35 GMT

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
              <Address>127.0.0.1</Address>
              <Port>46155</Port>
            </PrimaryEndpoint>
… (40 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeReservedCacheNodes

Returns information about reserved cache nodes for this account, or about a specified reserved cache node.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedCacheNodes
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 336
date: Thu, 31 Dec 2026 20:14:35 GMT

<DescribeReservedCacheNodesResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeReservedCacheNodesResult>
    <ReservedCacheNodes></ReservedCacheNodes>
  </DescribeReservedCacheNodesResult>
  <ResponseMetadata>
    <RequestId>a3ab3169-1ed8-425e-b153-a52cda3c81aa</RequestId>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeReservedCacheNodesOfferings
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 56605
date: Thu, 31 Dec 2026 20:14:35 GMT

<DescribeReservedCacheNodesOfferingsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeReservedCacheNodesOfferingsResult>
    <Marker>6d656d6361636865647c63616368652e72352e6c617267657c303039343630383030307c4e6f20557066726f6e74e54f7422</Marker>
    <ReservedCacheNodesOfferings>
      <ReservedCacheNodesOffering xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
        <ReservedCacheNodesOfferingId>8728fb22-5596-2ba6-28fa-e97a5e001d35</ReservedCacheNodesOfferingId>
        <CacheNodeType>cache.m3.medium</CacheNodeType>
        <Duration>31536000</Duration>
        <FixedPrice>420.48</FixedPrice>
        <UsagePrice>0.0</UsagePrice>
        <ProductDescription>memcached</ProductDescription>
        <OfferingType>All Upfront</OfferingType>
        <RecurringCharges>
          <RecurringCharge>
            <RecurringChargeAmount>0.0</RecurringChargeAmount>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServerlessCacheSnapshots
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 372
date: Thu, 31 Dec 2026 20:14:35 GMT

<DescribeServerlessCacheSnapshotsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeServerlessCacheSnapshotsResult>
    <ServerlessCacheSnapshots></ServerlessCacheSnapshots>
  </DescribeServerlessCacheSnapshotsResult>
  <ResponseMetadata>
    <RequestId>68818db0-4ddf-46c9-8fcc-b8634901d002</RequestId>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServerlessCaches
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 324
date: Thu, 31 Dec 2026 20:14:35 GMT

<DescribeServerlessCachesResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeServerlessCachesResult>
    <ServerlessCaches></ServerlessCaches>
  </DescribeServerlessCachesResult>
  <ResponseMetadata>
    <RequestId>a6421c12-b182-4346-b7f3-847f833a8eea</RequestId>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeServiceUpdates
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 7947
date: Thu, 31 Dec 2026 20:14:35 GMT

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
        <EstimatedUpdateTime>15 minutes per node</EstimatedUpdateTime>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSnapshots
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 282
date: Thu, 31 Dec 2026 20:14:35 GMT

<DescribeSnapshotsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeSnapshotsResult>
    <Snapshots></Snapshots>
  </DescribeSnapshotsResult>
  <ResponseMetadata>
    <RequestId>dfb45fa9-45c5-44c5-ae05-3cedc95c97be</RequestId>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeUpdateActions
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 7179
date: Thu, 31 Dec 2026 20:14:35 GMT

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
        <UpdateActionAvailableDate>2026-12-31T20:14:35.007121Z</UpdateActionAvailableDate>
        <UpdateActionStatus>not-applied</UpdateActionStatus>
        <NodesUpdated>0/1</NodesUpdated>
        <UpdateActionStatusModifiedDate>2026-12-31T20:14:35.007121Z</UpdateActionStatusModifiedDate>
        <SlaMet>n/a</SlaMet>
        <EstimatedUpdateTime>30 minutes per node</EstimatedUpdateTime>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeUserGroups
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 288
date: Thu, 31 Dec 2026 20:14:35 GMT

<DescribeUserGroupsResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <DescribeUserGroupsResult>
    <UserGroups></UserGroups>
  </DescribeUserGroupsResult>
  <ResponseMetadata>
    <RequestId>69085d8b-64bf-4aaf-84f5-2c2a0b4933de</RequestId>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeUsers
&Version=2015-02-02
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 676
date: Thu, 31 Dec 2026 20:14:35 GMT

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
    <RequestId>4041967b-a0fd-4c8a-9ca1-9c8e652c7e55</RequestId>
… (2 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisassociateGlobalReplicationGroup

Remove a secondary cluster from the Global datastore using the Global datastore name.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 157
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=docs-demo
&ReplicationGroupId=docs-demo
&ReplicationGroupRegion=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2c250a1a-2f36-4342-b396-fa305eeec11e
content-length: 282
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalReplicationGroupNotFoundFault</Code>
    <Message>Global Replication Group not found</Message>
  </Error>
  <RequestId>2c250a1a-2f36-4342-b396-fa305eeec11e</RequestId>
</ErrorResponse>
```

`404` `GlobalReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ExportServerlessCacheSnapshot

Provides the functionality to export the serverless cache snapshot data to Amazon S3.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExportServerlessCacheSnapshot
&Version=2015-02-02
&ServerlessCacheSnapshotName=docs-demo
&S3BucketName=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6115c659-557c-4405-9ff5-f2d5a74949fd
content-length: 311
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheSnapshotNotFoundFault</Code>
    <Message>Serverless cache snapshot with specified name does not exists.</Message>
  </Error>
  <RequestId>6115c659-557c-4405-9ff5-f2d5a74949fd</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheSnapshotNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### FailoverGlobalReplicationGroup

Used to failover the primary region to a secondary region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=FailoverGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=docs-demo
&PrimaryRegion=docs-demo
&PrimaryReplicationGroupId=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 3a4109c6-cb47-4033-bec0-973639139d04
content-length: 282
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>GlobalReplicationGroupNotFoundFault</Code>
    <Message>Global Replication Group not found</Message>
  </Error>
  <RequestId>3a4109c6-cb47-4033-bec0-973639139d04</RequestId>
</ErrorResponse>
```

`404` `GlobalReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### IncreaseNodeGroupsInGlobalReplicationGroup

Increase the number of node groups in the Global datastore

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=IncreaseNodeGroupsInGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=docs-demo
&NodeGroupCount=1
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 65472b5b-7aae-45cf-95cb-e0470f41865f
content-length: 408
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: this emulator applies a Global datastore change at once, and the GlobalReplicationGroup shape has no member to report a pending one.</Message>
  </Error>
  <RequestId>65472b5b-7aae-45cf-95cb-e0470f41865f</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### IncreaseReplicaCount

Dynamically increases the number of replicas in a Valkey or Redis OSS (cluster mode disabled) replication group or the number of replica nodes in one or more node groups (shards) of a Valkey or Redis OSS (cluster mode enabled) replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=IncreaseReplicaCount
&Version=2015-02-02
&ReplicationGroupId=docs-demo
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e1631f13-8ef0-4b0c-93ed-96c9b23e715a
content-length: 326
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: ApplyImmediately=False is not currently supported.</Message>
  </Error>
  <RequestId>e1631f13-8ef0-4b0c-93ed-96c9b23e715a</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ListAllowedNodeTypeModifications

Lists all available node types that you can scale with your cluster's replication group's current node type.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAllowedNodeTypeModifications
&Version=2015-02-02
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9c68c510-9de4-4981-a797-788bb8f033c0
content-length: 302
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Either CacheClusterId or ReplicationGroupId must be specified.</Message>
  </Error>
  <RequestId>9c68c510-9de4-4981-a797-788bb8f033c0</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ListTagsForResource

Lists all tags currently on a named resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTagsForResource
&Version=2015-02-02
&ResourceName=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 82cd94b1-2c4b-49a4-a191-0adb81d9357a
content-length: 267
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidARN</Code>
    <Message>Input ARN string does not have 7 components.</Message>
  </Error>
  <RequestId>82cd94b1-2c4b-49a4-a191-0adb81d9357a</RequestId>
</ErrorResponse>
```

`400` `InvalidARN`.

### ModifyCacheCluster

Modifies the settings for a cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCacheCluster
&Version=2015-02-02
&CacheClusterId=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 7417c8b7-dd62-433c-b65b-c56581e7260a
content-length: 266
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: docs-demo</Message>
  </Error>
  <RequestId>7417c8b7-dd62-433c-b65b-c56581e7260a</RequestId>
</ErrorResponse>
```

`404` `CacheClusterNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyCacheParameterGroup

Modifies the parameters of a cache parameter group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 85
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCacheParameterGroup
&Version=2015-02-02
&CacheParameterGroupName=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ce32d467-8418-4d91-b6f5-b51cdc4cff11
content-length: 249
date: Thu, 31 Dec 2026 20:14:35 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter ParameterNameValues must be provided.</Message>
  </Error>
  <RequestId>ce32d467-8418-4d91-b6f5-b51cdc4cff11</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyCacheSubnetGroup

Modifies an existing cache subnet group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCacheSubnetGroup
&Version=2015-02-02
&CacheSubnetGroupName=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 16ccda55-b21a-4934-baa0-47387830223a
content-length: 286
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheSubnetGroupNotFoundFault</Code>
    <Message>Cache Subnet Group docs-demo does not exist.</Message>
  </Error>
  <RequestId>16ccda55-b21a-4934-baa0-47387830223a</RequestId>
</ErrorResponse>
```

`400` `CacheSubnetGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyGlobalReplicationGroup

Modifies the settings for a Global datastore.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=docs-demo
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7dde3fb8-edd9-4d37-bc14-ac1b323c440b
content-length: 408
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: this emulator applies a Global datastore change at once, and the GlobalReplicationGroup shape has no member to report a pending one.</Message>
  </Error>
  <RequestId>7dde3fb8-edd9-4d37-bc14-ac1b323c440b</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyReplicationGroup

Modifies the settings for a replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyReplicationGroup
&Version=2015-02-02
&ReplicationGroupId=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: da2affc0-0f2b-43e1-9253-4cd779348e76
content-length: 291
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ReplicationGroupNotFoundFault</Code>
    <Message>Replication group &apos;docs-demo&apos; not found</Message>
  </Error>
  <RequestId>da2affc0-0f2b-43e1-9253-4cd779348e76</RequestId>
</ErrorResponse>
```

`404` `ReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyReplicationGroupShardConfiguration

Modifies a replication group's shards (node groups) by allowing you to add shards, remove shards, or rebalance the keyspaces among existing shards.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyReplicationGroupShardConfiguration
&Version=2015-02-02
&ReplicationGroupId=docs-demo
&NodeGroupCount=1
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f3bfb136-67d3-446b-b409-ea4210413063
content-length: 366
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: the shard reconfiguration process begins immediately, so the only permitted value is true.</Message>
  </Error>
  <RequestId>f3bfb136-67d3-446b-b409-ea4210413063</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ModifyServerlessCache

This API modifies the attributes of a serverless cache.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyServerlessCache
&Version=2015-02-02
&ServerlessCacheName=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 78239335-85aa-478b-b563-2daaa60292b9
content-length: 288
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheNotFoundFault</Code>
    <Message>Serverless cache with name docs-demo not found.</Message>
  </Error>
  <RequestId>78239335-85aa-478b-b563-2daaa60292b9</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyUser

Changes user password(s) and/or access string.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyUser
&Version=2015-02-02
&UserId=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d2d38484-f46c-40ff-83dd-275821f25001
content-length: 375
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>No modifications were requested: name AccessString, AppendAccessString, Engine, Passwords, NoPasswordRequired or an AuthenticationMode.</Message>
  </Error>
  <RequestId>d2d38484-f46c-40ff-83dd-275821f25001</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### ModifyUserGroup

Changes the list of users that belong to the user group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyUserGroup
&Version=2015-02-02
&UserGroupId=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d214cd12-8851-475b-9c96-bbcce298e86e
content-length: 307
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>Please specify the list of user identifiers to be added or removed.</Message>
  </Error>
  <RequestId>d214cd12-8851-475b-9c96-bbcce298e86e</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### PrepareMigration

Prepares the serverless cache for data migration by validating the configuration and setting up the migration resources.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PrepareMigration
&Version=2015-02-02
&ServerlessCacheName=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4cb85d56-475b-4b99-9e7c-124fb4d85f35
content-length: 254
date: Thu, 31 Dec 2026 20:14:35 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter CustomerNodeEndpointList must be provided.</Message>
  </Error>
  <RequestId>4cb85d56-475b-4b99-9e7c-124fb4d85f35</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### PurchaseReservedCacheNodesOffering

Allows you to purchase a reserved cache node offering.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 99
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PurchaseReservedCacheNodesOffering
&Version=2015-02-02
&ReservedCacheNodesOfferingId=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 92d7f847-2ffc-40a0-89ea-3395b7690288
content-length: 296
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ReservedCacheNodesOfferingNotFound</Code>
    <Message>ReservedCacheNodesOfferingId docs-demo not found.</Message>
  </Error>
  <RequestId>92d7f847-2ffc-40a0-89ea-3395b7690288</RequestId>
</ErrorResponse>
```

`404` `ReservedCacheNodesOfferingNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RebalanceSlotsInGlobalReplicationGroup

Redistribute slots to ensure uniform distribution across existing shards in the cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 122
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebalanceSlotsInGlobalReplicationGroup
&Version=2015-02-02
&GlobalReplicationGroupId=docs-demo
&ApplyImmediately=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f45920aa-4c5e-4d56-8887-23ea858ce1d4
content-length: 408
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Invalid value false for ApplyImmediately: this emulator applies a Global datastore change at once, and the GlobalReplicationGroup shape has no member to report a pending one.</Message>
  </Error>
  <RequestId>f45920aa-4c5e-4d56-8887-23ea858ce1d4</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### RebootCacheCluster

Reboots some, or all, of the cache nodes within a provisioned cluster.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 114
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebootCacheCluster
&Version=2015-02-02
&CacheClusterId=docs-demo
&CacheNodeIdsToReboot.CacheNodeId.1=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 3fb4bd7c-3c7f-444b-9853-ad0cb3017947
content-length: 266
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>CacheClusterNotFound</Code>
    <Message>CacheCluster not found: docs-demo</Message>
  </Error>
  <RequestId>3fb4bd7c-3c7f-444b-9853-ad0cb3017947</RequestId>
</ErrorResponse>
```

`404` `CacheClusterNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RemoveTagsFromResource

Removes the tags identified by the TagKeys list from the named resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTagsFromResource
&Version=2015-02-02
&ResourceName=docs-demo
&TagKeys.member.1=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8dfc6078-fad7-4020-9fa4-62238b7cf594
content-length: 267
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidARN</Code>
    <Message>Input ARN string does not have 7 components.</Message>
  </Error>
  <RequestId>8dfc6078-fad7-4020-9fa4-62238b7cf594</RequestId>
</ErrorResponse>
```

`400` `InvalidARN`.

### ResetCacheParameterGroup

Modifies the parameters of a cache parameter group to the engine or system default value.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResetCacheParameterGroup
&Version=2015-02-02
&CacheParameterGroupName=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e00007b2-1fe9-4b0c-88bd-1b9df8bcdac3
content-length: 335
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterCombination</Code>
    <Message>ParameterNameValues must name at least one parameter to reset when ResetAllParameters is false.</Message>
  </Error>
  <RequestId>e00007b2-1fe9-4b0c-88bd-1b9df8bcdac3</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterCombination`: the placeholder values failed the operation's input validation.

### RevokeCacheSecurityGroupIngress

Revokes ingress from a cache security group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RevokeCacheSecurityGroupIngress
&Version=2015-02-02
&CacheSecurityGroupName=docs-demo
&EC2SecurityGroupName=docs-demo
&EC2SecurityGroupOwnerId=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1fc9af83-c26b-4d5e-971a-4165c2fa68bb
content-length: 317
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Use of cache security groups is not permitted in this API version for your account.</Message>
  </Error>
  <RequestId>1fc9af83-c26b-4d5e-971a-4165c2fa68bb</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### StartMigration

Starts the migration of data.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartMigration
&Version=2015-02-02
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a085b700-92d0-4a5e-8526-7058c340e3eb
content-length: 336
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Either ReplicationGroupId or ServerlessCacheName must be provided to name the target of the migration.</Message>
  </Error>
  <RequestId>a085b700-92d0-4a5e-8526-7058c340e3eb</RequestId>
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
X-Amz-Date: 20261231T201435Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopMigration
&Version=2015-02-02
&ServerlessCacheName=docs-demo
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 33d9e00f-92da-4441-83f7-b15d187d1d8e
content-length: 288
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ServerlessCacheNotFoundFault</Code>
    <Message>Serverless cache with name docs-demo not found.</Message>
  </Error>
  <RequestId>33d9e00f-92da-4441-83f7-b15d187d1d8e</RequestId>
</ErrorResponse>
```

`404` `ServerlessCacheNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TestFailover

Represents the input of a TestFailover operation which tests automatic failover on a specified node group (called shard in the console) in a replication group (called cluster in the console).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TestFailover
&Version=2015-02-02
&ReplicationGroupId=docs-demo
&NodeGroupId=1
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 33855722-ecc2-4812-8b4f-b66e7653e525
content-length: 285
date: Thu, 31 Dec 2026 20:14:35 GMT

<ErrorResponse xmlns="http://elasticache.amazonaws.com/doc/2015-02-02/">
  <Error>
    <Type>Sender</Type>
    <Code>ReplicationGroupNotFoundFault</Code>
    <Message>Replication group docs-demo does not exist.</Message>
  </Error>
  <RequestId>33855722-ecc2-4812-8b4f-b66e7653e525</RequestId>
</ErrorResponse>
```

`404` `ReplicationGroupNotFoundFault`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TestMigration

Async API to test connection between source and target replication group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201435Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticache/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TestMigration
&Version=2015-02-02
&ReplicationGroupId=docs-demo
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2807e2f7-f953-4d93-845a-6cba50951caf
content-length: 254
date: Thu, 31 Dec 2026 20:14:35 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>The parameter CustomerNodeEndpointList must be provided.</Message>
  </Error>
  <RequestId>2807e2f7-f953-4d93-845a-6cba50951caf</RequestId>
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
