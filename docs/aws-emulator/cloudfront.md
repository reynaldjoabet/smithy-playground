# Amazon CloudFront

## Wire protocol

- **Protocol:** `restXml`
- **SDK id:** `CloudFront`
- **sigv4 signing name:** `cloudfront`
- **Endpoint prefix:** `cloudfront`
- **ARN namespace:** `cloudfront`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `cloudfront`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListDistributions`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:cloudfront" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/2020-05-31/distribution'
```

## End-to-end walkthrough

Create a distribution in front of a load balancer, read it, invalidate a path, disable it (a distribution must be disabled before it is deleted), then delete it. Updates and deletes send the `ETag` of the last read as `If-Match`. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateDistribution

The origin is the load balancer; the cache policy is AWS's managed `CachingOptimized`.

**Request**

```http
POST /2020-05-31/distribution HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 751
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<DistributionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>docs-demo-1</CallerReference>
  <Comment>docs demo</Comment>
  <PriceClass>PriceClass_100</PriceClass>
  <Enabled>true</Enabled>
  <Origins>
    <Quantity>1</Quantity>
    <Items>
      <Origin>
        <Id>app-alb</Id>
        <DomainName>app-alb-123456789.us-east-1.elb.amazonaws.com</DomainName>
        <CustomOriginConfig>
          <HTTPPort>80</HTTPPort>
          <HTTPSPort>443</HTTPSPort>
          <OriginProtocolPolicy>https-only</OriginProtocolPolicy>
        </CustomOriginConfig>
      </Origin>
    </Items>
  </Origins>
  <DefaultCacheBehavior>
    <TargetOriginId>app-alb</TargetOriginId>
    <ViewerProtocolPolicy>redirect-to-https</ViewerProtocolPolicy>
    <CachePolicyId>658327ea-f89d-4fab-a63d-7e88639e58f6</CachePolicyId>
  </DefaultCacheBehavior>
</DistributionConfig>
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/distribution/ECPJE9T04F1WK1
etag: ESDZ5X66LUA5T2
x-amzn-requestid: bee56022-d8c2-412f-b069-dd19c67e9ef7
content-length: 3385
date: Wed, 16 Dec 2026 09:56:39 GMT

<Distribution xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>ECPJE9T04F1WK1</Id>
  <ARN>arn:aws:cloudfront::000000000000:distribution/ECPJE9T04F1WK1</ARN>
  <Status>InProgress</Status>
  <LastModifiedTime>2026-12-16T09:56:39.467Z</LastModifiedTime>
  <InProgressInvalidationBatches>0</InProgressInvalidationBatches>
  <DomainName>127.0.0.1:46837</DomainName>
  <ActiveTrustedSigners>
    <Enabled>false</Enabled>
    <Quantity>0</Quantity>
  </ActiveTrustedSigners>
  <ActiveTrustedKeyGroups>
    <Enabled>false</Enabled>
    <Quantity>0</Quantity>
  </ActiveTrustedKeyGroups>
  <DistributionConfig>
    <CallerReference>docs-demo-1</CallerReference>
    <Aliases>
      <Quantity>0</Quantity>
    </Aliases>
    <DefaultRootObject></DefaultRootObject>
    <Origins>
      <Quantity>1</Quantity>
      <Items>
        <Origin>
          <Id>app-alb</Id>
          <DomainName>app-alb-123456789.us-east-1.elb.amazonaws.com</DomainName>
          <OriginPath></OriginPath>
          <CustomHeaders>
            <Quantity>0</Quantity>
          </CustomHeaders>
          <CustomOriginConfig>
            <HTTPPort>80</HTTPPort>
            <HTTPSPort>443</HTTPSPort>
            <OriginProtocolPolicy>https-only</OriginProtocolPolicy>
            <OriginSslProtocols>
              <Quantity>3</Quantity>
              <Items>
                <SslProtocol>TLSv1</SslProtocol>
                <SslProtocol>TLSv1.1</SslProtocol>
                <SslProtocol>TLSv1.2</SslProtocol>
              </Items>
            </OriginSslProtocols>
            <OriginReadTimeout>30</OriginReadTimeout>
            <OriginKeepaliveTimeout>5</OriginKeepaliveTimeout>
          </CustomOriginConfig>
          <ConnectionAttempts>3</ConnectionAttempts>
          <ConnectionTimeout>10</ConnectionTimeout>
          <OriginShield>
            <Enabled>false</Enabled>
          </OriginShield>
          <OriginAccessControlId></OriginAccessControlId>
        </Origin>
      </Items>
    </Origins>
    <OriginGroups>
      <Quantity>0</Quantity>
    </OriginGroups>
    <DefaultCacheBehavior>
      <TargetOriginId>app-alb</TargetOriginId>
… (71 more lines)
```

### 2. GetDistribution

**Request**

```http
GET /2020-05-31/distribution/ECPJE9T04F1WK1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: ESDZ5X66LUA5T2
x-amzn-requestid: eee73148-4833-4817-a5a1-76ac6cb99288
content-length: 3385
date: Wed, 16 Dec 2026 09:56:39 GMT

<Distribution xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>ECPJE9T04F1WK1</Id>
  <ARN>arn:aws:cloudfront::000000000000:distribution/ECPJE9T04F1WK1</ARN>
  <Status>InProgress</Status>
  <LastModifiedTime>2026-12-16T09:56:39.467Z</LastModifiedTime>
  <InProgressInvalidationBatches>0</InProgressInvalidationBatches>
  <DomainName>127.0.0.1:46837</DomainName>
  <ActiveTrustedSigners>
    <Enabled>false</Enabled>
    <Quantity>0</Quantity>
  </ActiveTrustedSigners>
  <ActiveTrustedKeyGroups>
    <Enabled>false</Enabled>
    <Quantity>0</Quantity>
  </ActiveTrustedKeyGroups>
  <DistributionConfig>
    <CallerReference>docs-demo-1</CallerReference>
    <Aliases>
      <Quantity>0</Quantity>
    </Aliases>
    <DefaultRootObject></DefaultRootObject>
    <Origins>
      <Quantity>1</Quantity>
      <Items>
        <Origin>
          <Id>app-alb</Id>
          <DomainName>app-alb-123456789.us-east-1.elb.amazonaws.com</DomainName>
          <OriginPath></OriginPath>
          <CustomHeaders>
            <Quantity>0</Quantity>
          </CustomHeaders>
          <CustomOriginConfig>
            <HTTPPort>80</HTTPPort>
            <HTTPSPort>443</HTTPSPort>
            <OriginProtocolPolicy>https-only</OriginProtocolPolicy>
            <OriginSslProtocols>
              <Quantity>3</Quantity>
              <Items>
                <SslProtocol>TLSv1</SslProtocol>
                <SslProtocol>TLSv1.1</SslProtocol>
                <SslProtocol>TLSv1.2</SslProtocol>
              </Items>
            </OriginSslProtocols>
            <OriginReadTimeout>30</OriginReadTimeout>
            <OriginKeepaliveTimeout>5</OriginKeepaliveTimeout>
          </CustomOriginConfig>
          <ConnectionAttempts>3</ConnectionAttempts>
          <ConnectionTimeout>10</ConnectionTimeout>
          <OriginShield>
            <Enabled>false</Enabled>
          </OriginShield>
          <OriginAccessControlId></OriginAccessControlId>
        </Origin>
      </Items>
    </Origins>
    <OriginGroups>
      <Quantity>0</Quantity>
    </OriginGroups>
    <DefaultCacheBehavior>
      <TargetOriginId>app-alb</TargetOriginId>
… (71 more lines)
```

### 3. CreateInvalidation

Removes cached copies of the paths before they expire.

**Request**

```http
POST /2020-05-31/distribution/ECPJE9T04F1WK1/invalidation HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 221
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<InvalidationBatch xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Paths>
    <Quantity>1</Quantity>
    <Items>
      <Path>/index.html</Path>
    </Items>
  </Paths>
  <CallerReference>docs-demo-inv-1</CallerReference>
</InvalidationBatch>
```

**Response**

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/distribution/ECPJE9T04F1WK1/invalidation/I6C7UJCZV0A02R3MUBS2BTSG72
x-amzn-requestid: a4ce539e-83a9-45ec-b57b-afd04fb53363
content-length: 361
date: Wed, 16 Dec 2026 09:56:39 GMT

<Invalidation xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>I6C7UJCZV0A02R3MUBS2BTSG72</Id>
  <Status>InProgress</Status>
  <CreateTime>2026-12-16T09:56:39.486Z</CreateTime>
  <InvalidationBatch>
    <Paths>
      <Quantity>1</Quantity>
      <Items>
        <Path>/index.html</Path>
      </Items>
    </Paths>
    <CallerReference>docs-demo-inv-1</CallerReference>
  </InvalidationBatch>
</Invalidation>
```

### 4. GetDistributionConfig

The config to change, with its current `ETag`.

**Request**

```http
GET /2020-05-31/distribution/ECPJE9T04F1WK1/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: ESDZ5X66LUA5T2
x-amzn-requestid: 42f5cffa-b6ba-40dc-9114-305ba67d685a
content-length: 2884
date: Wed, 16 Dec 2026 09:56:39 GMT

<DistributionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>docs-demo-1</CallerReference>
  <Aliases>
    <Quantity>0</Quantity>
  </Aliases>
  <DefaultRootObject></DefaultRootObject>
  <Origins>
    <Quantity>1</Quantity>
    <Items>
      <Origin>
        <Id>app-alb</Id>
        <DomainName>app-alb-123456789.us-east-1.elb.amazonaws.com</DomainName>
        <OriginPath></OriginPath>
        <CustomHeaders>
          <Quantity>0</Quantity>
        </CustomHeaders>
        <CustomOriginConfig>
          <HTTPPort>80</HTTPPort>
          <HTTPSPort>443</HTTPSPort>
          <OriginProtocolPolicy>https-only</OriginProtocolPolicy>
          <OriginSslProtocols>
            <Quantity>3</Quantity>
            <Items>
              <SslProtocol>TLSv1</SslProtocol>
              <SslProtocol>TLSv1.1</SslProtocol>
              <SslProtocol>TLSv1.2</SslProtocol>
            </Items>
          </OriginSslProtocols>
          <OriginReadTimeout>30</OriginReadTimeout>
          <OriginKeepaliveTimeout>5</OriginKeepaliveTimeout>
        </CustomOriginConfig>
        <ConnectionAttempts>3</ConnectionAttempts>
        <ConnectionTimeout>10</ConnectionTimeout>
        <OriginShield>
          <Enabled>false</Enabled>
        </OriginShield>
        <OriginAccessControlId></OriginAccessControlId>
      </Origin>
    </Items>
  </Origins>
  <OriginGroups>
    <Quantity>0</Quantity>
  </OriginGroups>
  <DefaultCacheBehavior>
    <TargetOriginId>app-alb</TargetOriginId>
    <TrustedSigners>
      <Enabled>false</Enabled>
      <Quantity>0</Quantity>
    </TrustedSigners>
    <TrustedKeyGroups>
      <Enabled>false</Enabled>
      <Quantity>0</Quantity>
    </TrustedKeyGroups>
    <ViewerProtocolPolicy>redirect-to-https</ViewerProtocolPolicy>
    <AllowedMethods>
      <Quantity>2</Quantity>
      <Items>
        <Method>HEAD</Method>
        <Method>GET</Method>
      </Items>
… (55 more lines)
```

### 5. UpdateDistribution

The whole config again, with `Enabled` false. An update must also give `SmoothStreaming` and `Compress`, which the create could leave out.

**Request**

```http
PUT /2020-05-31/distribution/ECPJE9T04F1WK1/config HTTP/1.1
Content-Type: application/xml
If-Match: ESDZ5X66LUA5T2
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 818
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<DistributionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>docs-demo-1</CallerReference>
  <Comment>docs demo</Comment>
  <PriceClass>PriceClass_100</PriceClass>
  <Enabled>false</Enabled>
  <Origins>
    <Quantity>1</Quantity>
    <Items>
      <Origin>
        <Id>app-alb</Id>
        <DomainName>app-alb-123456789.us-east-1.elb.amazonaws.com</DomainName>
        <CustomOriginConfig>
          <HTTPPort>80</HTTPPort>
          <HTTPSPort>443</HTTPSPort>
          <OriginProtocolPolicy>https-only</OriginProtocolPolicy>
        </CustomOriginConfig>
      </Origin>
    </Items>
  </Origins>
  <DefaultCacheBehavior>
    <TargetOriginId>app-alb</TargetOriginId>
    <ViewerProtocolPolicy>redirect-to-https</ViewerProtocolPolicy>
    <SmoothStreaming>false</SmoothStreaming>
    <Compress>false</Compress>
    <CachePolicyId>658327ea-f89d-4fab-a63d-7e88639e58f6</CachePolicyId>
  </DefaultCacheBehavior>
</DistributionConfig>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: EE0XEHGT9W1LV3
x-amzn-requestid: 4f88cda8-ac39-489d-9a97-66bc30de531d
content-length: 3386
date: Wed, 16 Dec 2026 09:56:39 GMT

<Distribution xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>ECPJE9T04F1WK1</Id>
  <ARN>arn:aws:cloudfront::000000000000:distribution/ECPJE9T04F1WK1</ARN>
  <Status>InProgress</Status>
  <LastModifiedTime>2026-12-16T09:56:39.494Z</LastModifiedTime>
  <InProgressInvalidationBatches>1</InProgressInvalidationBatches>
  <DomainName>127.0.0.1:46837</DomainName>
  <ActiveTrustedSigners>
    <Enabled>false</Enabled>
    <Quantity>0</Quantity>
  </ActiveTrustedSigners>
  <ActiveTrustedKeyGroups>
    <Enabled>false</Enabled>
    <Quantity>0</Quantity>
  </ActiveTrustedKeyGroups>
  <DistributionConfig>
    <CallerReference>docs-demo-1</CallerReference>
    <Aliases>
      <Quantity>0</Quantity>
    </Aliases>
    <DefaultRootObject></DefaultRootObject>
    <Origins>
      <Quantity>1</Quantity>
      <Items>
        <Origin>
          <Id>app-alb</Id>
          <DomainName>app-alb-123456789.us-east-1.elb.amazonaws.com</DomainName>
          <OriginPath></OriginPath>
          <CustomHeaders>
            <Quantity>0</Quantity>
          </CustomHeaders>
          <CustomOriginConfig>
            <HTTPPort>80</HTTPPort>
            <HTTPSPort>443</HTTPSPort>
            <OriginProtocolPolicy>https-only</OriginProtocolPolicy>
            <OriginSslProtocols>
              <Quantity>3</Quantity>
              <Items>
                <SslProtocol>TLSv1</SslProtocol>
                <SslProtocol>TLSv1.1</SslProtocol>
                <SslProtocol>TLSv1.2</SslProtocol>
              </Items>
            </OriginSslProtocols>
            <OriginReadTimeout>30</OriginReadTimeout>
            <OriginKeepaliveTimeout>5</OriginKeepaliveTimeout>
          </CustomOriginConfig>
          <ConnectionAttempts>3</ConnectionAttempts>
          <ConnectionTimeout>10</ConnectionTimeout>
          <OriginShield>
            <Enabled>false</Enabled>
          </OriginShield>
          <OriginAccessControlId></OriginAccessControlId>
        </Origin>
      </Items>
    </Origins>
    <OriginGroups>
      <Quantity>0</Quantity>
    </OriginGroups>
    <DefaultCacheBehavior>
      <TargetOriginId>app-alb</TargetOriginId>
… (71 more lines)
```

### 6. DeleteDistribution

**Request**

```http
DELETE /2020-05-31/distribution/ECPJE9T04F1WK1 HTTP/1.1
If-Match: EE0XEHGT9W1LV3
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
content-type: application/xml
x-amzn-requestid: a652b96b-c575-43a8-b302-22cc82c7162d
date: Wed, 16 Dec 2026 09:56:40 GMT
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 167 operations, 39 accepted the placeholder call, 9 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AssociateAlias

The AssociateAlias API operation only supports standard distributions.

```http
PUT /2020-05-31/distribution/example/associate-alias?Alias=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: d737588a-56c3-4981-a8a4-a3102bdf18ea
content-length: 303
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation AssociateAlias is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>d737588a-56c3-4981-a8a4-a3102bdf18ea</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### AssociateDistributionTenantWebACL

Associates the WAF web ACL with a distribution tenant.

```http
PUT /2020-05-31/distribution-tenant/example/associate-web-acl HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 221
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<AssociateDistributionTenantWebACLRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <WebACLArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</WebACLArn>
</AssociateDistributionTenantWebACLRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: a4140f54-92a0-4bf5-b118-48baca98e510
content-length: 247
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>a4140f54-92a0-4bf5-b118-48baca98e510</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### AssociateDistributionWebACL

Associates the WAF web ACL with a distribution.

```http
PUT /2020-05-31/distribution/example/associate-web-acl HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 209
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<AssociateDistributionWebACLRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <WebACLArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</WebACLArn>
</AssociateDistributionWebACLRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 808b77fa-05b0-4eca-9b31-d1aafd4cb0e8
content-length: 268
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution does not exist.</Message>
  </Error>
  <RequestId>808b77fa-05b0-4eca-9b31-d1aafd4cb0e8</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDistribution

Creates a staging distribution using the configuration of the provided primary distribution.

```http
POST /2020-05-31/distribution/example/copy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 149
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CopyDistributionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
</CopyDistributionRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: eeafabb6-6455-40d6-8a9c-2be867c308c7
content-length: 269
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>PrimaryDistributionId format is invalid</Message>
  </Error>
  <RequestId>eeafabb6-6455-40d6-8a9c-2be867c308c7</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateAnycastIpList

Creates an Anycast static IP list.

```http
POST /2020-05-31/anycast-ip-list HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 153
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateAnycastIpListRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <IpCount>1</IpCount>
</CreateAnycastIpListRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 1c956435-7952-48b4-ad4c-db305fa878d5
content-length: 342
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter Quantity Invalid quantity provided. The quantity of IPs in an AnycastIpList should be either 3 or 21.</Message>
  </Error>
  <RequestId>1c956435-7952-48b4-ad4c-db305fa878d5</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateCachePolicy

Creates a cache policy.

```http
POST /2020-05-31/cache-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CachePolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <MinTTL>1</MinTTL>
</CachePolicyConfig>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/cache-policy/ff757437-4d4a-4406-adc9-4985d830c4fe
etag: E9M1Z7EJ1ME0K1
x-amzn-requestid: 65ac19ea-15be-4c0b-8860-4ff40b170679
content-length: 321
date: Wed, 16 Dec 2026 09:56:40 GMT

<CachePolicy xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>ff757437-4d4a-4406-adc9-4985d830c4fe</Id>
  <LastModifiedTime>2026-12-16T09:56:40.029Z</LastModifiedTime>
  <CachePolicyConfig>
    <Name>example</Name>
    <DefaultTTL>86400</DefaultTTL>
    <MaxTTL>31536000</MaxTTL>
    <MinTTL>1</MinTTL>
  </CachePolicyConfig>
</CachePolicy>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateCloudFrontOriginAccessIdentity

Creates a new origin access identity.

```http
POST /2020-05-31/origin-access-identity/cloudfront HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 201
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CloudFrontOriginAccessIdentityConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Comment>example</Comment>
</CloudFrontOriginAccessIdentityConfig>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/origin-access-identity/cloudfront/E2YC543TLTBMJ3
etag: E93SBTC0KB0MU0
x-amzn-requestid: c7ea8c6f-0372-4ff4-ae20-6df9f50ac8ff
content-length: 392
date: Wed, 16 Dec 2026 09:56:40 GMT

<CloudFrontOriginAccessIdentity xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>E2YC543TLTBMJ3</Id>
  <S3CanonicalUserId>911d41dc2d6d295606b2a3fe6aea51de3ffecd7abe0529cf7dbde2126a7c7b81</S3CanonicalUserId>
  <CloudFrontOriginAccessIdentityConfig>
    <CallerReference>example</CallerReference>
    <Comment>example</Comment>
  </CloudFrontOriginAccessIdentityConfig>
</CloudFrontOriginAccessIdentity>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateConnectionFunction

Creates a connection function.

```http
POST /2020-05-31/connection-function HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 319
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateConnectionFunctionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <ConnectionFunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </ConnectionFunctionConfig>
  <ConnectionFunctionCode>ZXhhbXBsZQ==</ConnectionFunctionCode>
</CreateConnectionFunctionRequest>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/connection-function/arn:aws:cloudfront::000000000000:connection-function/cf_TkJQjbUHMKEB1JfN2e32dXPVaiu
etag: EFPUXK7YCA69M0
x-amzn-requestid: f183a675-32be-4f7b-9968-1841f08c88a0
content-length: 579
date: Wed, 16 Dec 2026 09:56:40 GMT

<ConnectionFunctionSummary xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Id>cf_TkJQjbUHMKEB1JfN2e32dXPVaiu</Id>
  <ConnectionFunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </ConnectionFunctionConfig>
  <ConnectionFunctionArn>arn:aws:cloudfront::000000000000:connection-function/cf_TkJQjbUHMKEB1JfN2e32dXPVaiu</ConnectionFunctionArn>
  <Status>UNPUBLISHED</Status>
  <Stage>DEVELOPMENT</Stage>
  <CreatedTime>2026-12-16T09:56:40.04Z</CreatedTime>
  <LastModifiedTime>2026-12-16T09:56:40.04Z</LastModifiedTime>
</ConnectionFunctionSummary>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateConnectionGroup

Creates a connection group.

```http
POST /2020-05-31/connection-group HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateConnectionGroupRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
</CreateConnectionGroupRequest>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
etag: EIJEHSR3P65YI0
x-amzn-requestid: 61232a9e-fea2-4271-b41c-b62da6671718
content-length: 540
date: Wed, 16 Dec 2026 09:56:40 GMT

<ConnectionGroup xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>cg_PUx03BibdQTeG8ClK38dBn9y4mq</Id>
  <Name>example</Name>
  <Arn>arn:aws:cloudfront::000000000000:connection-group/cg_PUx03BibdQTeG8ClK38dBn9y4mq</Arn>
  <CreatedTime>2026-12-16T09:56:40.042Z</CreatedTime>
  <LastModifiedTime>2026-12-16T09:56:40.042Z</LastModifiedTime>
  <Tags>
    <Items></Items>
  </Tags>
  <Ipv6Enabled>true</Ipv6Enabled>
  <RoutingEndpoint>127.0.0.1:33489</RoutingEndpoint>
  <Status>InProgress</Status>
  <Enabled>true</Enabled>
  <IsDefault>false</IsDefault>
</ConnectionGroup>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateContinuousDeploymentPolicy

Creates a continuous deployment policy that distributes traffic for a custom domain name to two different CloudFront distributions.

```http
POST /2020-05-31/continuous-deployment-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 230
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<ContinuousDeploymentPolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <StagingDistributionDnsNames>
    <Quantity>1</Quantity>
  </StagingDistributionDnsNames>
  <Enabled>false</Enabled>
</ContinuousDeploymentPolicyConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: a535859c-8da1-44bb-8980-d256532d27cd
content-length: 340
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InconsistentQuantities</Code>
    <Message>The specified quantity of StagingDistributionDnsNames (1) does not match the actual quantity supplied (0).</Message>
  </Error>
  <RequestId>a535859c-8da1-44bb-8980-d256532d27cd</RequestId>
</ErrorResponse>
```

`400` `InconsistentQuantities`.

### CreateDistribution

Creates a CloudFront distribution.

```http
POST /2020-05-31/distribution HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 449
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<DistributionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Origins>
    <Quantity>1</Quantity>
    <Items>
      <Origin>
        <Id>example</Id>
        <DomainName>example</DomainName>
      </Origin>
    </Items>
  </Origins>
  <DefaultCacheBehavior>
    <TargetOriginId>example</TargetOriginId>
    <ViewerProtocolPolicy>allow-all</ViewerProtocolPolicy>
  </DefaultCacheBehavior>
  <Comment>example</Comment>
  <Enabled>false</Enabled>
</DistributionConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 4e5f9159-1c9f-4788-bf0d-d38b59a46f7f
content-length: 260
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter MinTTL is required.</Message>
  </Error>
  <RequestId>4e5f9159-1c9f-4788-bf0d-d38b59a46f7f</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateDistributionTenant

Creates a distribution tenant.

```http
POST /2020-05-31/distribution-tenant HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 243
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateDistributionTenantRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <DistributionId>example</DistributionId>
  <Name>example</Name>
  <Domains>
    <member>
      <Domain>example</Domain>
    </member>
  </Domains>
</CreateDistributionTenantRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 8e787659-2656-42e7-bb47-c2912fa77344
content-length: 306
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>An argument is invalid: the domain example is a single label, not a domain name</Message>
  </Error>
  <RequestId>8e787659-2656-42e7-bb47-c2912fa77344</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateDistributionWithTags

Create a new distribution with tags.

```http
POST /2020-05-31/distribution?WithTags HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 519
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<DistributionConfigWithTags xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <DistributionConfig>
    <CallerReference>example</CallerReference>
    <Origins>
      <Quantity>1</Quantity>
      <Items>
        <Origin>
          <Id>example</Id>
          <DomainName>example</DomainName>
        </Origin>
      </Items>
    </Origins>
    <DefaultCacheBehavior>
      <TargetOriginId>example</TargetOriginId>
      <ViewerProtocolPolicy>allow-all</ViewerProtocolPolicy>
    </DefaultCacheBehavior>
    <Comment>example</Comment>
    <Enabled>false</Enabled>
  </DistributionConfig>
  <Tags></Tags>
</DistributionConfigWithTags>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: efbcd047-0f57-48c4-9055-7b0781ed82f6
content-length: 260
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter MinTTL is required.</Message>
  </Error>
  <RequestId>efbcd047-0f57-48c4-9055-7b0781ed82f6</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateFieldLevelEncryptionConfig

Create a new field-level encryption configuration.

```http
POST /2020-05-31/field-level-encryption HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<FieldLevelEncryptionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
</FieldLevelEncryptionConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 9caaa9c6-9606-4487-bbd9-5575dba69ae8
content-length: 405
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>QueryArgProfileEmpty</Code>
    <Message>The query arg profile in field level encryption config cannot be empty when content type profile is empty or when no default profile id is given in any content type profile.</Message>
  </Error>
  <RequestId>9caaa9c6-9606-4487-bbd9-5575dba69ae8</RequestId>
</ErrorResponse>
```

`400` `QueryArgProfileEmpty`.

### CreateFieldLevelEncryptionProfile

Create a field-level encryption profile.

```http
POST /2020-05-31/field-level-encryption-profile HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 252
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<FieldLevelEncryptionProfileConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <CallerReference>example</CallerReference>
  <EncryptionEntities>
    <Quantity>1</Quantity>
  </EncryptionEntities>
</FieldLevelEncryptionProfileConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 096c31b9-f632-4d3b-b949-321c37abebc1
content-length: 329
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InconsistentQuantities</Code>
    <Message>The specified quantity of EncryptionEntity (1) does not match the actual quantity supplied (0).</Message>
  </Error>
  <RequestId>096c31b9-f632-4d3b-b949-321c37abebc1</RequestId>
</ErrorResponse>
```

`400` `InconsistentQuantities`.

### CreateFunction

Creates a CloudFront function.

```http
POST /2020-05-31/function HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 259
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateFunctionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <FunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </FunctionConfig>
  <FunctionCode>ZXhhbXBsZQ==</FunctionCode>
</CreateFunctionRequest>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/function/arn:aws:cloudfront::000000000000:function/example
etag: EKZM54ZHR832P2
x-amzn-requestid: 5386241f-ed26-491b-9f9d-5def2ef4f49a
content-length: 483
date: Wed, 16 Dec 2026 09:56:40 GMT

<FunctionSummary xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Status>UNPUBLISHED</Status>
  <FunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </FunctionConfig>
  <FunctionMetadata>
    <FunctionARN>arn:aws:cloudfront::000000000000:function/example</FunctionARN>
    <Stage>DEVELOPMENT</Stage>
    <CreatedTime>2026-12-16T09:56:40.06Z</CreatedTime>
    <LastModifiedTime>2026-12-16T09:56:40.06Z</LastModifiedTime>
  </FunctionMetadata>
</FunctionSummary>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateInvalidation

Create a new invalidation.

```http
POST /2020-05-31/distribution/example/invalidation HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<InvalidationBatch xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Paths>
    <Quantity>1</Quantity>
  </Paths>
  <CallerReference>example</CallerReference>
</InvalidationBatch>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 216ac806-830e-49b2-87ba-6e809a3c0f9d
content-length: 318
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InconsistentQuantities</Code>
    <Message>The specified quantity of Paths (1) does not match the actual quantity supplied (0).</Message>
  </Error>
  <RequestId>216ac806-830e-49b2-87ba-6e809a3c0f9d</RequestId>
</ErrorResponse>
```

`400` `InconsistentQuantities`. See [the walkthrough](#3-createinvalidation) for a successful call.

### CreateInvalidationForDistributionTenant

Creates an invalidation for a distribution tenant.

```http
POST /2020-05-31/distribution-tenant/example/invalidation HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<InvalidationBatch xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Paths>
    <Quantity>1</Quantity>
  </Paths>
  <CallerReference>example</CallerReference>
</InvalidationBatch>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 2cfe65d3-7c9b-4bd7-939e-8f7cc9be9ed4
content-length: 247
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>2cfe65d3-7c9b-4bd7-939e-8f7cc9be9ed4</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateKeyGroup

Creates a key group that you can use with CloudFront signed URLs and signed cookies.

```http
POST /2020-05-31/key-group HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<KeyGroupConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Items>
    <PublicKey>example</PublicKey>
  </Items>
</KeyGroupConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: faf3cfdd-7f8d-4817-8779-7a9a02ea912c
content-length: 291
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The specified CloudFront public key does not exist in key group.</Message>
  </Error>
  <RequestId>faf3cfdd-7f8d-4817-8779-7a9a02ea912c</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateKeyValueStore

Specifies the key value store resource to add to your account.

```http
POST /2020-05-31/key-value-store HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateKeyValueStoreRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
</CreateKeyValueStoreRequest>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
etag: EBOA1I3N31HI61
location: https://127.0.0.1:9297/2020-05-31/key-value-store/arn:aws:cloudfront::000000000000:key-value-store/fa810428-d28d-4334-8bdb-e37a54db9ae8
x-amzn-requestid: e51d608c-92d8-4d27-8298-cf05e662b01c
content-length: 357
date: Wed, 16 Dec 2026 09:56:40 GMT

<KeyValueStore xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Id>fa810428-d28d-4334-8bdb-e37a54db9ae8</Id>
  <Comment></Comment>
  <ARN>arn:aws:cloudfront::000000000000:key-value-store/fa810428-d28d-4334-8bdb-e37a54db9ae8</ARN>
  <Status>PROVISIONING</Status>
  <LastModifiedTime>2026-12-16T09:56:40.067Z</LastModifiedTime>
</KeyValueStore>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateMonitoringSubscription

Enables or disables additional Amazon CloudWatch metrics for the specified CloudFront distribution.

```http
POST /2020-05-31/distributions/example/monitoring-subscription HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<MonitoringSubscription xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/"></MonitoringSubscription>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: c86010e8-54c5-444c-9105-1521c4ead31c
content-length: 262
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>c86010e8-54c5-444c-9105-1521c4ead31c</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateOriginAccessControl

Creates a new origin access control in CloudFront.

```http
POST /2020-05-31/origin-access-control HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 276
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<OriginAccessControlConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <SigningProtocol>sigv4</SigningProtocol>
  <SigningBehavior>never</SigningBehavior>
  <OriginAccessControlOriginType>s3</OriginAccessControlOriginType>
</OriginAccessControlConfig>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/origin-access-control/EGDL3PRUXEB2P2
etag: EZJ62ISU02CDM1
x-amzn-requestid: 695d1abd-8260-4cf1-8b7b-b51e77beaa08
content-length: 342
date: Wed, 16 Dec 2026 09:56:40 GMT

<OriginAccessControl xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>EGDL3PRUXEB2P2</Id>
  <OriginAccessControlConfig>
    <Name>example</Name>
    <SigningProtocol>sigv4</SigningProtocol>
    <SigningBehavior>never</SigningBehavior>
    <OriginAccessControlOriginType>s3</OriginAccessControlOriginType>
  </OriginAccessControlConfig>
</OriginAccessControl>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateOriginRequestPolicy

Creates an origin request policy.

```http
POST /2020-05-31/origin-request-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 355
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<OriginRequestPolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <HeadersConfig>
    <HeaderBehavior>none</HeaderBehavior>
  </HeadersConfig>
  <CookiesConfig>
    <CookieBehavior>none</CookieBehavior>
  </CookiesConfig>
  <QueryStringsConfig>
    <QueryStringBehavior>none</QueryStringBehavior>
  </QueryStringsConfig>
</OriginRequestPolicyConfig>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/origin-request-policy/b6c2d4f2-5925-4b3e-8e74-a7f1b6070e6c
etag: EX0BJF0T8U0CQ0
x-amzn-requestid: b1ba6019-428c-4a0b-aaf5-a919c8a6e787
content-length: 504
date: Wed, 16 Dec 2026 09:56:40 GMT

<OriginRequestPolicy xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>b6c2d4f2-5925-4b3e-8e74-a7f1b6070e6c</Id>
  <LastModifiedTime>2026-12-16T09:56:40.074Z</LastModifiedTime>
  <OriginRequestPolicyConfig>
    <Name>example</Name>
    <HeadersConfig>
      <HeaderBehavior>none</HeaderBehavior>
    </HeadersConfig>
    <CookiesConfig>
      <CookieBehavior>none</CookieBehavior>
    </CookiesConfig>
    <QueryStringsConfig>
      <QueryStringBehavior>none</QueryStringBehavior>
    </QueryStringsConfig>
  </OriginRequestPolicyConfig>
</OriginRequestPolicy>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreatePublicKey

Uploads a public key to CloudFront that you can use with signed URLs and signed cookies, or with field-level encryption.

```http
POST /2020-05-31/public-key HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 185
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<PublicKeyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Name>example</Name>
  <EncodedKey>example</EncodedKey>
</PublicKeyConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 5c8337f1-c03e-48b0-8515-2b4adde5172f
content-length: 292
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Your request contains empty/invalid/out of limits RSA Encoded Key</Message>
  </Error>
  <RequestId>5c8337f1-c03e-48b0-8515-2b4adde5172f</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateRealtimeLogConfig

Creates a real-time log configuration.

```http
POST /2020-05-31/realtime-log-config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 282
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateRealtimeLogConfigRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <EndPoints>
    <member>
      <StreamType>example</StreamType>
    </member>
  </EndPoints>
  <Fields>
    <Field>example</Field>
  </Fields>
  <Name>example</Name>
  <SamplingRate>1</SamplingRate>
</CreateRealtimeLogConfigRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 9ad97977-7c6a-4ae1-9b82-61c26c81ae70
content-length: 328
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>An argument is invalid: the only valid EndPoint StreamType is Kinesis but the request submits example</Message>
  </Error>
  <RequestId>9ad97977-7c6a-4ae1-9b82-61c26c81ae70</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateResponseHeadersPolicy

Creates a response headers policy.

```http
POST /2020-05-31/response-headers-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<ResponseHeadersPolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
</ResponseHeadersPolicyConfig>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/response-headers-policy/a947f2c5-9a23-4990-9fe8-65bf446ea038
etag: EER12WSPN2XC03
x-amzn-requestid: 9cce8446-8adb-40ed-afc0-a26454e932bb
content-length: 288
date: Wed, 16 Dec 2026 09:56:40 GMT

<ResponseHeadersPolicy xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>a947f2c5-9a23-4990-9fe8-65bf446ea038</Id>
  <LastModifiedTime>2026-12-16T09:56:40.079Z</LastModifiedTime>
  <ResponseHeadersPolicyConfig>
    <Name>example</Name>
  </ResponseHeadersPolicyConfig>
</ResponseHeadersPolicy>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateStreamingDistribution

This API is deprecated.

```http
POST /2020-05-31/streaming-distribution HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 391
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<StreamingDistributionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <S3Origin>
    <DomainName>example</DomainName>
    <OriginAccessIdentity>example</OriginAccessIdentity>
  </S3Origin>
  <Comment>example</Comment>
  <TrustedSigners>
    <Enabled>false</Enabled>
    <Quantity>1</Quantity>
  </TrustedSigners>
  <Enabled>false</Enabled>
</StreamingDistributionConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: bd2044ae-9525-4be9-83f7-86e19660335f
content-length: 314
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InconsistentQuantities</Code>
    <Message>The value of Quantity and the size of Items don&apos;t match for TrustedSigners.</Message>
  </Error>
  <RequestId>bd2044ae-9525-4be9-83f7-86e19660335f</RequestId>
</ErrorResponse>
```

`400` `InconsistentQuantities`.

### CreateStreamingDistributionWithTags

This API is deprecated.

```http
POST /2020-05-31/streaming-distribution?WithTags HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 479
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<StreamingDistributionConfigWithTags xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <StreamingDistributionConfig>
    <CallerReference>example</CallerReference>
    <S3Origin>
      <DomainName>example</DomainName>
      <OriginAccessIdentity>example</OriginAccessIdentity>
    </S3Origin>
    <Comment>example</Comment>
    <TrustedSigners>
      <Enabled>false</Enabled>
      <Quantity>1</Quantity>
    </TrustedSigners>
    <Enabled>false</Enabled>
  </StreamingDistributionConfig>
  <Tags></Tags>
</StreamingDistributionConfigWithTags>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: b242118d-aacd-4bc2-90e9-77ff21cee5b6
content-length: 324
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation CreateStreamingDistributionWithTags is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>b242118d-aacd-4bc2-90e9-77ff21cee5b6</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateTrustStore

Creates a trust store.

```http
POST /2020-05-31/trust-store HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 315
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateTrustStoreRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <CaCertificatesBundleSource>
    <CaCertificatesBundleS3Location>
      <Bucket>example</Bucket>
      <Key>example</Key>
      <Region>example</Region>
    </CaCertificatesBundleS3Location>
  </CaCertificatesBundleSource>
</CreateTrustStoreRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
content-length: 475
date: Wed, 16 Dec 2026 09:56:40 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedXML</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;caCertificatesBundleSource.caCertificatesBundleS3Location.region&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z]+-){2,3}\d+</Message>
  </Error>
  <RequestId>e0546c81-fe62-44a1-a19b-292bcf50a141</RequestId>
</ErrorResponse>
```

`400` `MalformedXML`: the placeholder values failed the operation's input validation.

### CreateVpcOrigin

Create an Amazon CloudFront VPC origin.

```http
POST /2020-05-31/vpc-origin HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 344
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateVpcOriginRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <VpcOriginEndpointConfig>
    <Name>example</Name>
    <Arn>arn:aws:cloudfront:us-east-1:000000000000:example/example</Arn>
    <HTTPPort>1</HTTPPort>
    <HTTPSPort>1</HTTPSPort>
    <OriginProtocolPolicy>http-only</OriginProtocolPolicy>
  </VpcOriginEndpointConfig>
</CreateVpcOriginRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 63408bb4-ef95-4c9f-9a8e-408a02c5d4d2
content-length: 284
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter VpcOriginEndpointConfig Arn Invalid Format.</Message>
  </Error>
  <RequestId>63408bb4-ef95-4c9f-9a8e-408a02c5d4d2</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteAnycastIpList

Deletes an Anycast static IP list.

```http
DELETE /2020-05-31/anycast-ip-list/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: a1cdd38e-4640-455c-ab39-9227f94beaa9
content-length: 308
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DeleteAnycastIpList is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>a1cdd38e-4640-455c-ab39-9227f94beaa9</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteCachePolicy

Deletes a cache policy.

```http
DELETE /2020-05-31/cache-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 77d9e5e7-78f6-42cc-bd7d-6a5a1658c542
content-length: 271
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>77d9e5e7-78f6-42cc-bd7d-6a5a1658c542</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteCloudFrontOriginAccessIdentity

Delete an origin access identity.

```http
DELETE /2020-05-31/origin-access-identity/cloudfront/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 9f8965cb-a2a1-4f7a-a7af-692b98cf25b6
content-length: 311
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCloudFrontOriginAccessIdentity</Code>
    <Message>The specified CloudFront origin access identity does not exist.</Message>
  </Error>
  <RequestId>9f8965cb-a2a1-4f7a-a7af-692b98cf25b6</RequestId>
</ErrorResponse>
```

`404` `NoSuchCloudFrontOriginAccessIdentity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteConnectionFunction

Deletes a connection function.

```http
DELETE /2020-05-31/connection-function/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: d54798ed-ceb0-45aa-943b-46761625fc40
content-length: 265
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Invalid parameter received. identifier</Message>
  </Error>
  <RequestId>d54798ed-ceb0-45aa-943b-46761625fc40</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteConnectionGroup

Deletes a connection group.

```http
DELETE /2020-05-31/connection-group/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 63533349-f651-41d5-bb27-d1a9d452d5ec
content-length: 272
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection group does not exist.</Message>
  </Error>
  <RequestId>63533349-f651-41d5-bb27-d1a9d452d5ec</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteContinuousDeploymentPolicy

Deletes a continuous deployment policy.

```http
DELETE /2020-05-31/continuous-deployment-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 3fab8de6-92db-4881-ba26-d11c3fc6a56f
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>3fab8de6-92db-4881-ba26-d11c3fc6a56f</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteDistribution

Delete a distribution.

```http
DELETE /2020-05-31/distribution/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 0fd6326b-c810-4886-829a-fd66cd0dead7
content-length: 250
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>0fd6326b-c810-4886-829a-fd66cd0dead7</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-deletedistribution) for a successful call.

### DeleteDistributionTenant

Deletes a distribution tenant.

```http
DELETE /2020-05-31/distribution-tenant/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 0ed49337-1589-4ee2-9ebd-2efc6660f05c
content-length: 247
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>0ed49337-1589-4ee2-9ebd-2efc6660f05c</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteFieldLevelEncryptionConfig

Remove a field-level encryption configuration.

```http
DELETE /2020-05-31/field-level-encryption/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: ae10c530-b820-413b-9539-57bc07ad5c0c
content-length: 303
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionConfig</Code>
    <Message>The specified field level encryption config does not exist.</Message>
  </Error>
  <RequestId>ae10c530-b820-413b-9539-57bc07ad5c0c</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFieldLevelEncryptionProfile

Remove a field-level encryption profile.

```http
DELETE /2020-05-31/field-level-encryption-profile/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: b5acad71-19ab-488a-8bb4-2f3348c514e4
content-length: 305
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionProfile</Code>
    <Message>The specified field level encryption profile does not exist.</Message>
  </Error>
  <RequestId>b5acad71-19ab-488a-8bb4-2f3348c514e4</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionProfile`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFunction

Deletes a CloudFront function.

```http
DELETE /2020-05-31/function/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: f2b67ab8-beda-4d11-b09c-54587ad52c54
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>f2b67ab8-beda-4d11-b09c-54587ad52c54</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteKeyGroup

Deletes a key group.

```http
DELETE /2020-05-31/key-group/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 3f722102-29a1-4ff4-bed8-e3c23cc08ac6
content-length: 265
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>The specified key group does not exist.</Message>
  </Error>
  <RequestId>3f722102-29a1-4ff4-bed8-e3c23cc08ac6</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteKeyValueStore

Specifies the key value store to delete.

```http
DELETE /2020-05-31/key-value-store/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 8deb72f5-cddb-4179-b639-b4bb5202daf1
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>8deb72f5-cddb-4179-b639-b4bb5202daf1</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteMonitoringSubscription

Disables additional CloudWatch metrics for the specified CloudFront distribution.

```http
DELETE /2020-05-31/distributions/example/monitoring-subscription HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 4924bd3a-a7e6-4ab7-93a6-f3d438865ae1
content-length: 262
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>4924bd3a-a7e6-4ab7-93a6-f3d438865ae1</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteOriginAccessControl

Deletes a CloudFront origin access control.

```http
DELETE /2020-05-31/origin-access-control/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: fbe3d6ab-eb71-43f5-b700-0ad4aa7e44b5
content-length: 257
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginAccessControl</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>fbe3d6ab-eb71-43f5-b700-0ad4aa7e44b5</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginAccessControl`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteOriginRequestPolicy

Deletes an origin request policy.

```http
DELETE /2020-05-31/origin-request-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: ad117a06-37e1-4b7c-9351-daf6490137fe
content-length: 288
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>ad117a06-37e1-4b7c-9351-daf6490137fe</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeletePublicKey

Remove a public key you previously added to CloudFront.

```http
DELETE /2020-05-31/public-key/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: ef951f8c-cc41-454c-b35e-3e968a733628
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>ef951f8c-cc41-454c-b35e-3e968a733628</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteRealtimeLogConfig

Deletes a real-time log configuration.

```http
POST /2020-05-31/delete-realtime-log-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 8c7449e4-75f7-4a0e-a16d-5001fd318cd7
content-length: 267
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter Name/ARN must be provided.</Message>
  </Error>
  <RequestId>8c7449e4-75f7-4a0e-a16d-5001fd318cd7</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteResourcePolicy

Deletes the resource policy attached to the CloudFront resource.

```http
POST /2020-05-31/delete-resource-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 199
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<DeleteResourcePolicyRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ResourceArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</ResourceArn>
</DeleteResourcePolicyRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 72dbd583-08a9-4233-a68c-d630eea849c5
content-length: 308
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The specified resource type isn&apos;t valid. Specify a VPC origin and try again.</Message>
  </Error>
  <RequestId>72dbd583-08a9-4233-a68c-d630eea849c5</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteResponseHeadersPolicy

Deletes a response headers policy.

```http
DELETE /2020-05-31/response-headers-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 8f9856ee-14e8-4b3f-9cb3-d4f5f6049615
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>8f9856ee-14e8-4b3f-9cb3-d4f5f6049615</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteStreamingDistribution

Delete a streaming distribution.

```http
DELETE /2020-05-31/streaming-distribution/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: e70c9906-68dc-4d86-a13a-bda5bdb4901c
content-length: 316
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DeleteStreamingDistribution is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>e70c9906-68dc-4d86-a13a-bda5bdb4901c</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteTrustStore

Deletes a trust store.

```http
DELETE /2020-05-31/trust-store/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 03c36297-d3c4-4c91-adb4-b407de90f05f
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>03c36297-d3c4-4c91-adb4-b407de90f05f</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteVpcOrigin

Delete an Amazon CloudFront VPC origin.

```http
DELETE /2020-05-31/vpc-origin/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 161c48d1-2cab-4d4c-98da-13f7203fa6dd
content-length: 247
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>161c48d1-2cab-4d4c-98da-13f7203fa6dd</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DescribeConnectionFunction

Describes a connection function.

```http
GET /2020-05-31/connection-function/example/describe HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: EFPUXK7YCA69M0
x-amzn-requestid: 8e806e99-4a5c-496d-af10-b57151a1c7fb
content-length: 579
date: Wed, 16 Dec 2026 09:56:40 GMT

<ConnectionFunctionSummary xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Id>cf_TkJQjbUHMKEB1JfN2e32dXPVaiu</Id>
  <ConnectionFunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </ConnectionFunctionConfig>
  <ConnectionFunctionArn>arn:aws:cloudfront::000000000000:connection-function/cf_TkJQjbUHMKEB1JfN2e32dXPVaiu</ConnectionFunctionArn>
  <Status>UNPUBLISHED</Status>
  <Stage>DEVELOPMENT</Stage>
  <CreatedTime>2026-12-16T09:56:40.04Z</CreatedTime>
  <LastModifiedTime>2026-12-16T09:56:40.04Z</LastModifiedTime>
</ConnectionFunctionSummary>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeFunction

Gets configuration information and metadata about a CloudFront function, but not the function's code.

```http
GET /2020-05-31/function/example/describe HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: EKZM54ZHR832P2
x-amzn-requestid: 4f7dee84-40c3-401a-82c7-da469f61cd7f
content-length: 483
date: Wed, 16 Dec 2026 09:56:40 GMT

<FunctionSummary xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Status>UNPUBLISHED</Status>
  <FunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </FunctionConfig>
  <FunctionMetadata>
    <FunctionARN>arn:aws:cloudfront::000000000000:function/example</FunctionARN>
    <Stage>DEVELOPMENT</Stage>
    <CreatedTime>2026-12-16T09:56:40.06Z</CreatedTime>
    <LastModifiedTime>2026-12-16T09:56:40.06Z</LastModifiedTime>
  </FunctionMetadata>
</FunctionSummary>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeKeyValueStore

Specifies the key value store and its configuration.

```http
GET /2020-05-31/key-value-store/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: EBOA1I3N31HI61
x-amzn-requestid: a71652ab-bb9a-46a9-9f09-b369c8c3e5fb
content-length: 357
date: Wed, 16 Dec 2026 09:56:40 GMT

<KeyValueStore xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Id>fa810428-d28d-4334-8bdb-e37a54db9ae8</Id>
  <Comment></Comment>
  <ARN>arn:aws:cloudfront::000000000000:key-value-store/fa810428-d28d-4334-8bdb-e37a54db9ae8</ARN>
  <Status>PROVISIONING</Status>
  <LastModifiedTime>2026-12-16T09:56:40.067Z</LastModifiedTime>
</KeyValueStore>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisassociateDistributionTenantWebACL

Disassociates a distribution tenant from the WAF web ACL.

```http
PUT /2020-05-31/distribution-tenant/example/disassociate-web-acl HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: d797f136-c009-4854-a2da-0ad4373629e4
content-length: 247
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>d797f136-c009-4854-a2da-0ad4373629e4</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DisassociateDistributionWebACL

Disassociates a distribution from the WAF web ACL.

```http
PUT /2020-05-31/distribution/example/disassociate-web-acl HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: f0f870b8-7749-4b5c-a78c-3ee79826a90a
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>f0f870b8-7749-4b5c-a78c-3ee79826a90a</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### GetAnycastIpList

Gets an Anycast static IP list.

```http
GET /2020-05-31/anycast-ip-list/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: d35363ae-9cb8-488c-86bb-648bdf0995dd
content-length: 247
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>d35363ae-9cb8-488c-86bb-648bdf0995dd</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### GetCachePolicy

Gets a cache policy, including the following metadata: The policy's identifier.

```http
GET /2020-05-31/cache-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 5273e6b9-2143-47cf-a7e5-f225a2abc8bd
content-length: 271
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>5273e6b9-2143-47cf-a7e5-f225a2abc8bd</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCachePolicyConfig

Gets a cache policy configuration.

```http
GET /2020-05-31/cache-policy/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 583cebdb-e2c7-4165-b43f-f70190b780e6
content-length: 271
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>583cebdb-e2c7-4165-b43f-f70190b780e6</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCloudFrontOriginAccessIdentity

Get the information about an origin access identity.

```http
GET /2020-05-31/origin-access-identity/cloudfront/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 25c8a9b1-0e9b-4036-bd3b-bcd94ea9886a
content-length: 311
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCloudFrontOriginAccessIdentity</Code>
    <Message>The specified CloudFront origin access identity does not exist.</Message>
  </Error>
  <RequestId>25c8a9b1-0e9b-4036-bd3b-bcd94ea9886a</RequestId>
</ErrorResponse>
```

`404` `NoSuchCloudFrontOriginAccessIdentity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCloudFrontOriginAccessIdentityConfig

Get the configuration information about an origin access identity.

```http
GET /2020-05-31/origin-access-identity/cloudfront/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: ed926ef4-1307-4f77-8b44-eba121401a39
content-length: 311
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCloudFrontOriginAccessIdentity</Code>
    <Message>The specified CloudFront origin access identity does not exist.</Message>
  </Error>
  <RequestId>ed926ef4-1307-4f77-8b44-eba121401a39</RequestId>
</ErrorResponse>
```

`404` `NoSuchCloudFrontOriginAccessIdentity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetConnectionFunction

Gets a connection function.

```http
GET /2020-05-31/connection-function/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/octet-stream
etag: EFPUXK7YCA69M0
x-amzn-requestid: 16449c99-beed-474a-a966-0b2045bdf4f8
content-length: 7
date: Wed, 16 Dec 2026 09:56:40 GMT

example
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetConnectionGroup

Gets information about a connection group.

```http
GET /2020-05-31/connection-group/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: EIJEHSR3P65YI0
x-amzn-requestid: f1c360cf-a206-440b-97d4-4af65fbb30e3
content-length: 540
date: Wed, 16 Dec 2026 09:56:40 GMT

<ConnectionGroup xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>cg_PUx03BibdQTeG8ClK38dBn9y4mq</Id>
  <Name>example</Name>
  <Arn>arn:aws:cloudfront::000000000000:connection-group/cg_PUx03BibdQTeG8ClK38dBn9y4mq</Arn>
  <CreatedTime>2026-12-16T09:56:40.042Z</CreatedTime>
  <LastModifiedTime>2026-12-16T09:56:40.042Z</LastModifiedTime>
  <Tags>
    <Items></Items>
  </Tags>
  <Ipv6Enabled>true</Ipv6Enabled>
  <RoutingEndpoint>127.0.0.1:33489</RoutingEndpoint>
  <Status>InProgress</Status>
  <Enabled>true</Enabled>
  <IsDefault>false</IsDefault>
</ConnectionGroup>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetConnectionGroupByRoutingEndpoint

Gets information about a connection group by using the endpoint that you specify.

```http
GET /2020-05-31/connection-group?RoutingEndpoint=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: f86686c5-a17a-4216-9e22-f93c7d4b0eb3
content-length: 272
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection group does not exist.</Message>
  </Error>
  <RequestId>f86686c5-a17a-4216-9e22-f93c7d4b0eb3</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetContinuousDeploymentPolicy

Gets a continuous deployment policy, including metadata (the policy's identifier and the date and time when the policy was last modified).

```http
GET /2020-05-31/continuous-deployment-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: cfd10a38-10f8-4fe4-8cf8-b5ee05762b06
content-length: 302
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchContinuousDeploymentPolicy</Code>
    <Message>The specified continuous deployment policy does not exist.</Message>
  </Error>
  <RequestId>cfd10a38-10f8-4fe4-8cf8-b5ee05762b06</RequestId>
</ErrorResponse>
```

`404` `NoSuchContinuousDeploymentPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetContinuousDeploymentPolicyConfig

Gets configuration information about a continuous deployment policy.

```http
GET /2020-05-31/continuous-deployment-policy/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 3a8d4daa-fa6e-417a-a123-2f7e03f90450
content-length: 302
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchContinuousDeploymentPolicy</Code>
    <Message>The specified continuous deployment policy does not exist.</Message>
  </Error>
  <RequestId>3a8d4daa-fa6e-417a-a123-2f7e03f90450</RequestId>
</ErrorResponse>
```

`404` `NoSuchContinuousDeploymentPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDistribution

Get the information about a distribution.

```http
GET /2020-05-31/distribution/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: f1af2794-8191-45fb-b457-877613599d5c
content-length: 250
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>f1af2794-8191-45fb-b457-877613599d5c</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#2-getdistribution) for a successful call.

### GetDistributionConfig

Get the configuration information about a distribution.

```http
GET /2020-05-31/distribution/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: fb87633c-3ed5-4a51-a268-ff345966819e
content-length: 250
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>fb87633c-3ed5-4a51-a268-ff345966819e</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-getdistributionconfig) for a successful call.

### GetDistributionTenant

Gets information about a distribution tenant.

```http
GET /2020-05-31/distribution-tenant/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 8b7702fa-d134-4996-a560-d759d290cdd7
content-length: 279
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution tenant doesn&apos;t exist.</Message>
  </Error>
  <RequestId>8b7702fa-d134-4996-a560-d759d290cdd7</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDistributionTenantByDomain

Gets information about a distribution tenant by the associated domain.

```http
GET /2020-05-31/distribution-tenant?domain=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: bbdb6bde-6037-475b-ae85-9efee2e488d4
content-length: 279
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution tenant doesn&apos;t exist.</Message>
  </Error>
  <RequestId>bbdb6bde-6037-475b-ae85-9efee2e488d4</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFieldLevelEncryption

Get the field-level encryption configuration information.

```http
GET /2020-05-31/field-level-encryption/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 8901ea53-4c76-48c6-af91-a1d43e701aee
content-length: 303
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionConfig</Code>
    <Message>The specified field level encryption config does not exist.</Message>
  </Error>
  <RequestId>8901ea53-4c76-48c6-af91-a1d43e701aee</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFieldLevelEncryptionConfig

Get the field-level encryption configuration information.

```http
GET /2020-05-31/field-level-encryption/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: eaa7c0c6-0fff-499f-9eab-3f760c908e65
content-length: 303
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionConfig</Code>
    <Message>The specified field level encryption config does not exist.</Message>
  </Error>
  <RequestId>eaa7c0c6-0fff-499f-9eab-3f760c908e65</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFieldLevelEncryptionProfile

Get the field-level encryption profile information.

```http
GET /2020-05-31/field-level-encryption-profile/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: f0a89027-5765-47c2-81dc-8e88bbe6457d
content-length: 305
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionProfile</Code>
    <Message>The specified field level encryption profile does not exist.</Message>
  </Error>
  <RequestId>f0a89027-5765-47c2-81dc-8e88bbe6457d</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionProfile`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFieldLevelEncryptionProfileConfig

Get the field-level encryption profile configuration information.

```http
GET /2020-05-31/field-level-encryption-profile/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: f4f484e3-59e9-466d-a204-6f723789c210
content-length: 305
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionProfile</Code>
    <Message>The specified field level encryption profile does not exist.</Message>
  </Error>
  <RequestId>f4f484e3-59e9-466d-a204-6f723789c210</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionProfile`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFunction

Gets the code of a CloudFront function.

```http
GET /2020-05-31/function/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/octet-stream
etag: EKZM54ZHR832P2
x-amzn-requestid: 4e907665-2753-48dd-9356-862a3fc77087
content-length: 7
date: Wed, 16 Dec 2026 09:56:40 GMT

example
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetInvalidation

Get the information about an invalidation.

```http
GET /2020-05-31/distribution/example/invalidation/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 3e72aeb5-0d44-49d8-b896-0badc8079734
content-length: 262
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>3e72aeb5-0d44-49d8-b896-0badc8079734</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetInvalidationForDistributionTenant

Gets information about a specific invalidation for a distribution tenant.

```http
GET /2020-05-31/distribution-tenant/example/invalidation/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 6754d813-b245-4984-ba58-63ad9708e05b
content-length: 264
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>DistributionTenantId format is invalid</Message>
  </Error>
  <RequestId>6754d813-b245-4984-ba58-63ad9708e05b</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetKeyGroup

Gets a key group, including the date and time when the key group was last modified.

```http
GET /2020-05-31/key-group/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: a03a47c5-493f-440e-9a4d-cdac708d8b92
content-length: 246
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>a03a47c5-493f-440e-9a4d-cdac708d8b92</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetKeyGroupConfig

Gets a key group configuration.

```http
GET /2020-05-31/key-group/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: f27c865c-3e59-457d-8eea-052fe0e92e20
content-length: 265
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>The specified key group does not exist.</Message>
  </Error>
  <RequestId>f27c865c-3e59-457d-8eea-052fe0e92e20</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetManagedCertificateDetails

Gets details about the CloudFront managed ACM certificate.

```http
GET /2020-05-31/managed-certificate/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: e6392c84-9337-4074-b64d-b9026df6ea30
content-length: 279
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution tenant doesn&apos;t exist.</Message>
  </Error>
  <RequestId>e6392c84-9337-4074-b64d-b9026df6ea30</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetMonitoringSubscription

Gets information about whether additional CloudWatch metrics are enabled for the specified CloudFront distribution.

```http
GET /2020-05-31/distributions/example/monitoring-subscription HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 7ce3c32e-493c-482d-91de-e4cbaa4a842a
content-length: 262
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>7ce3c32e-493c-482d-91de-e4cbaa4a842a</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOriginAccessControl

Gets a CloudFront origin access control, including its unique identifier.

```http
GET /2020-05-31/origin-access-control/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: f96facd6-acda-4af3-b603-5afd0d3ae615
content-length: 257
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginAccessControl</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>f96facd6-acda-4af3-b603-5afd0d3ae615</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginAccessControl`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOriginAccessControlConfig

Gets a CloudFront origin access control configuration.

```http
GET /2020-05-31/origin-access-control/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: a38aaaf4-d904-4016-81d2-ad3ba292c3d0
content-length: 288
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginAccessControl</Code>
    <Message>The specified origin access control does not exist.</Message>
  </Error>
  <RequestId>a38aaaf4-d904-4016-81d2-ad3ba292c3d0</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginAccessControl`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOriginRequestPolicy

Gets an origin request policy, including the following metadata: The policy's identifier.

```http
GET /2020-05-31/origin-request-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 5824de86-5e35-4be9-9227-cdd23592322b
content-length: 288
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>5824de86-5e35-4be9-9227-cdd23592322b</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOriginRequestPolicyConfig

Gets an origin request policy configuration.

```http
GET /2020-05-31/origin-request-policy/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 6de9c0e0-a7c2-4966-8656-d4b5a6a0c313
content-length: 288
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>6de9c0e0-a7c2-4966-8656-d4b5a6a0c313</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetPublicKey

Gets a public key.

```http
GET /2020-05-31/public-key/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: d8699d00-a59d-40f8-b4ce-05e8d7ba47df
content-length: 278
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchPublicKey</Code>
    <Message>The specified CloudFront public key does not exist.</Message>
  </Error>
  <RequestId>d8699d00-a59d-40f8-b4ce-05e8d7ba47df</RequestId>
</ErrorResponse>
```

`404` `NoSuchPublicKey`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetPublicKeyConfig

Gets a public key configuration.

```http
GET /2020-05-31/public-key/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 899ba84f-6bc5-4052-8cf4-f99eb411a02c
content-length: 278
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchPublicKey</Code>
    <Message>The specified CloudFront public key does not exist.</Message>
  </Error>
  <RequestId>899ba84f-6bc5-4052-8cf4-f99eb411a02c</RequestId>
</ErrorResponse>
```

`404` `NoSuchPublicKey`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRealtimeLogConfig

Gets a real-time log configuration.

```http
POST /2020-05-31/get-realtime-log-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 500dc2fc-359e-4d35-a3b1-ac9d3df713c3
content-length: 267
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter Name/ARN must be provided.</Message>
  </Error>
  <RequestId>500dc2fc-359e-4d35-a3b1-ac9d3df713c3</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### GetResourcePolicy

Retrieves the resource policy for the specified CloudFront resource that you own and have shared.

```http
POST /2020-05-31/get-resource-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<GetResourcePolicyRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ResourceArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</ResourceArn>
</GetResourcePolicyRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 87de121d-99a8-4b45-b8d3-2d30b7bc00ea
content-length: 300
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The ResourceArn parameter is required. Specify a valid ARN and try again.</Message>
  </Error>
  <RequestId>87de121d-99a8-4b45-b8d3-2d30b7bc00ea</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### GetResponseHeadersPolicy

Gets a response headers policy, including metadata (the policy's identifier and the date and time when the policy was last modified).

```http
GET /2020-05-31/response-headers-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 943f10e9-785d-4f97-bed3-18596317a31c
content-length: 259
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResponseHeadersPolicy</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>943f10e9-785d-4f97-bed3-18596317a31c</RequestId>
</ErrorResponse>
```

`404` `NoSuchResponseHeadersPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResponseHeadersPolicyConfig

Gets a response headers policy configuration.

```http
GET /2020-05-31/response-headers-policy/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: ac902bec-e2cf-4348-b26e-3bebc666a3a2
content-length: 259
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResponseHeadersPolicy</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>ac902bec-e2cf-4348-b26e-3bebc666a3a2</RequestId>
</ErrorResponse>
```

`404` `NoSuchResponseHeadersPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetStreamingDistribution

Gets information about a specified RTMP distribution, including the distribution configuration.

```http
GET /2020-05-31/streaming-distribution/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 37f72170-a2ea-48a3-bf55-85d6d2c7b11a
content-length: 291
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchStreamingDistribution</Code>
    <Message>The specified streaming distribution does not exist.</Message>
  </Error>
  <RequestId>37f72170-a2ea-48a3-bf55-85d6d2c7b11a</RequestId>
</ErrorResponse>
```

`404` `NoSuchStreamingDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetStreamingDistributionConfig

Get the configuration information about a streaming distribution.

```http
GET /2020-05-31/streaming-distribution/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: 89cec0fa-9933-4e1d-96ea-6945f39e0779
content-length: 319
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation GetStreamingDistributionConfig is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>89cec0fa-9933-4e1d-96ea-6945f39e0779</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetTrustStore

Gets a trust store.

```http
GET /2020-05-31/trust-store/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 93c4b607-9b17-4b43-b6a1-e85f8c40271a
content-length: 267
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified trust store does not exist.</Message>
  </Error>
  <RequestId>93c4b607-9b17-4b43-b6a1-e85f8c40271a</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetVpcOrigin

Get the details of an Amazon CloudFront VPC origin.

```http
GET /2020-05-31/vpc-origin/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: a7d7854b-6a89-4d76-9a17-a92c2e3d3777
content-length: 247
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>a7d7854b-6a89-4d76-9a17-a92c2e3d3777</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListAnycastIpLists

Lists your Anycast static IP lists.

```http
GET /2020-05-31/anycast-ip-list HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 66bd07cf-cd40-443a-82a8-1542a73fb6ef
content-length: 217
date: Wed, 16 Dec 2026 09:56:40 GMT

<AnycastIpListCollection xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Items></Items>
  <Marker></Marker>
  <MaxItems>100</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>0</Quantity>
</AnycastIpListCollection>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListCachePolicies

Gets a list of cache policies.

```http
GET /2020-05-31/cache-policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 49d4c3b0-55f6-4dc1-ac9e-b06784eb1686
content-length: 15677
date: Wed, 16 Dec 2026 09:56:40 GMT

<CachePolicyList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>100</MaxItems>
  <Quantity>16</Quantity>
  <Items>
    <CachePolicySummary>
      <Type>managed</Type>
      <CachePolicy>
        <Id>658327ea-f89d-4fab-a63d-7e88639e58f6</Id>
        <LastModifiedTime>1970-01-01T00:00:00Z</LastModifiedTime>
        <CachePolicyConfig>
          <Comment>Policy with caching enabled. Supports Gzip and Brotli compression.</Comment>
          <Name>Managed-CachingOptimized</Name>
          <DefaultTTL>86400</DefaultTTL>
          <MaxTTL>31536000</MaxTTL>
          <MinTTL>1</MinTTL>
          <ParametersInCacheKeyAndForwardedToOrigin>
            <EnableAcceptEncodingGzip>true</EnableAcceptEncodingGzip>
            <EnableAcceptEncodingBrotli>true</EnableAcceptEncodingBrotli>
            <HeadersConfig>
              <HeaderBehavior>none</HeaderBehavior>
… (543 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListCloudFrontOriginAccessIdentities

Lists origin access identities.

```http
GET /2020-05-31/origin-access-identity/cloudfront HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 9172495a-ccd5-4bf9-a3cd-21cc266672ac
content-length: 470
date: Wed, 16 Dec 2026 09:56:40 GMT

<CloudFrontOriginAccessIdentityList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>200</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>1</Quantity>
  <Items>
    <CloudFrontOriginAccessIdentitySummary>
      <Id>E2YC543TLTBMJ3</Id>
      <S3CanonicalUserId>911d41dc2d6d295606b2a3fe6aea51de3ffecd7abe0529cf7dbde2126a7c7b81</S3CanonicalUserId>
      <Comment>example</Comment>
    </CloudFrontOriginAccessIdentitySummary>
  </Items>
</CloudFrontOriginAccessIdentityList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListConflictingAliases

The ListConflictingAliases API operation only supports standard distributions.

```http
GET /2020-05-31/conflicting-alias?DistributionId=example&Alias=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: 47af500b-71b9-4119-8c41-85f1caf97ee5
content-length: 311
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation ListConflictingAliases is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>47af500b-71b9-4119-8c41-85f1caf97ee5</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListConnectionFunctions

Lists connection functions.

```http
POST /2020-05-31/connection-functions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 9e8a5e0c-feaa-416c-8e22-a5bae03f00e9
content-length: 685
date: Wed, 16 Dec 2026 09:56:40 GMT

<ListConnectionFunctionsResult xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ConnectionFunctions>
    <ConnectionFunctionSummary>
      <Name>example</Name>
      <Id>cf_TkJQjbUHMKEB1JfN2e32dXPVaiu</Id>
      <ConnectionFunctionConfig>
        <Comment>example</Comment>
        <Runtime>cloudfront-js-1.0</Runtime>
      </ConnectionFunctionConfig>
      <ConnectionFunctionArn>arn:aws:cloudfront::000000000000:connection-function/cf_TkJQjbUHMKEB1JfN2e32dXPVaiu</ConnectionFunctionArn>
      <Status>UNPUBLISHED</Status>
      <Stage>DEVELOPMENT</Stage>
      <CreatedTime>2026-12-16T09:56:40.04Z</CreatedTime>
      <LastModifiedTime>2026-12-16T09:56:40.04Z</LastModifiedTime>
    </ConnectionFunctionSummary>
  </ConnectionFunctions>
</ListConnectionFunctionsResult>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListConnectionGroups

Lists the connection groups in your Amazon Web Services account.

```http
POST /2020-05-31/connection-groups HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 66379196-9ba4-4b74-a2b1-96751def0608
content-length: 616
date: Wed, 16 Dec 2026 09:56:40 GMT

<ListConnectionGroupsResult xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ConnectionGroups>
    <ConnectionGroupSummary>
      <Id>cg_PUx03BibdQTeG8ClK38dBn9y4mq</Id>
      <Name>example</Name>
      <Arn>arn:aws:cloudfront::000000000000:connection-group/cg_PUx03BibdQTeG8ClK38dBn9y4mq</Arn>
      <RoutingEndpoint>127.0.0.1:33489</RoutingEndpoint>
      <CreatedTime>2026-12-16T09:56:40.042Z</CreatedTime>
      <LastModifiedTime>2026-12-16T09:56:40.042Z</LastModifiedTime>
      <ETag>EIJEHSR3P65YI0</ETag>
      <Enabled>true</Enabled>
      <Status>InProgress</Status>
      <IsDefault>false</IsDefault>
    </ConnectionGroupSummary>
  </ConnectionGroups>
</ListConnectionGroupsResult>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListContinuousDeploymentPolicies

Gets a list of the continuous deployment policies in your Amazon Web Services account.

```http
GET /2020-05-31/continuous-deployment-policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 5ba70a39-3c0a-45ba-8d46-9d83982198cf
content-length: 167
date: Wed, 16 Dec 2026 09:56:40 GMT

<ContinuousDeploymentPolicyList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>100</MaxItems>
  <Quantity>0</Quantity>
</ContinuousDeploymentPolicyList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListDistributionTenants

Lists the distribution tenants in your Amazon Web Services account.

```http
POST /2020-05-31/distribution-tenants HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: f93dd9fb-8197-4905-8bd8-3ac5c0324795
content-length: 168
date: Wed, 16 Dec 2026 09:56:40 GMT

<ListDistributionTenantsResult xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <DistributionTenantList></DistributionTenantList>
</ListDistributionTenantsResult>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListDistributionTenantsByCustomization

Lists distribution tenants by the customization that you specify.

```http
POST /2020-05-31/distribution-tenants-by-customization HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 64164831-2880-43db-9852-28b08371aa4d
content-length: 272
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Exactly one customization filter must be set.</Message>
  </Error>
  <RequestId>64164831-2880-43db-9852-28b08371aa4d</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListDistributions

List CloudFront distributions.

```http
GET /2020-05-31/distribution HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 7ad17fc3-fa2f-4935-905d-71f56c498794
content-length: 188
date: Wed, 16 Dec 2026 09:56:40 GMT

<DistributionList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>100</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>0</Quantity>
</DistributionList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListDistributionsByAnycastIpListId

Lists the distributions in your account that are associated with the specified AnycastIpListId.

```http
GET /2020-05-31/distributionsByAnycastIpListId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: 95155cfa-0649-4caf-a071-452cddb31787
content-length: 323
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation ListDistributionsByAnycastIpListId is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>95155cfa-0649-4caf-a071-452cddb31787</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListDistributionsByCachePolicyId

Gets a list of distribution IDs for distributions that have a cache behavior that's associated with the specified cache policy.

```http
GET /2020-05-31/distributionsByCachePolicyId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 78c944fd-00e8-4a46-8f4e-c5ed60569262
content-length: 271
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>78c944fd-00e8-4a46-8f4e-c5ed60569262</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByConnectionFunction

Lists distributions by connection function.

```http
GET /2020-05-31/distributionsByConnectionFunction?ConnectionFunctionIdentifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: cb76b56c-6b10-488e-a89e-7dcffbee749d
content-length: 188
date: Wed, 16 Dec 2026 09:56:40 GMT

<DistributionList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>100</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>0</Quantity>
</DistributionList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListDistributionsByConnectionMode

Lists the distributions by the connection mode that you specify.

```http
GET /2020-05-31/distributionsByConnectionMode/direct HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 2405ad46-c14e-4f25-a616-16702a4be629
content-length: 188
date: Wed, 16 Dec 2026 09:56:40 GMT

<DistributionList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>100</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>0</Quantity>
</DistributionList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListDistributionsByKeyGroup

Gets a list of distribution IDs for distributions that have a cache behavior that references the specified key group.

```http
GET /2020-05-31/distributionsByKeyGroupId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 4d781fc2-9292-4743-931f-58c0a12b2d3a
content-length: 265
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>The specified key group does not exist.</Message>
  </Error>
  <RequestId>4d781fc2-9292-4743-931f-58c0a12b2d3a</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByOriginRequestPolicyId

Gets a list of distribution IDs for distributions that have a cache behavior that's associated with the specified origin request policy.

```http
GET /2020-05-31/distributionsByOriginRequestPolicyId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 6fc10701-7831-43c4-b36c-ee2af797092f
content-length: 288
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>6fc10701-7831-43c4-b36c-ee2af797092f</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByOwnedResource

Lists the CloudFront distributions that are associated with the specified resource that you own.

```http
GET /2020-05-31/distributionsByOwnedResource/arn%3Aaws%3Acloudfront%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 2cbf6b23-2f2e-43b8-806b-2ddb52ca7d01
content-length: 336
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Resource has invalid syntax: invalid resource type: arn:aws:cloudfront:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>2cbf6b23-2f2e-43b8-806b-2ddb52ca7d01</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListDistributionsByRealtimeLogConfig

Gets a list of distributions that have a cache behavior that's associated with the specified real-time log configuration.

```http
POST /2020-05-31/distributionsByRealtimeLogConfig HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 860fad93-ca94-4655-ae48-e415da696801
content-length: 256
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Name or ARN must be provided.</Message>
  </Error>
  <RequestId>860fad93-ca94-4655-ae48-e415da696801</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListDistributionsByResponseHeadersPolicyId

Gets a list of distribution IDs for distributions that have a cache behavior that's associated with the specified response headers policy.

```http
GET /2020-05-31/distributionsByResponseHeadersPolicyId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 42ed7757-c631-4037-a754-96559f7ab085
content-length: 292
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResponseHeadersPolicy</Code>
    <Message>The specified response headers policy does not exist.</Message>
  </Error>
  <RequestId>42ed7757-c631-4037-a754-96559f7ab085</RequestId>
</ErrorResponse>
```

`404` `NoSuchResponseHeadersPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByTrustStore

Lists distributions by trust store.

```http
GET /2020-05-31/distributionsByTrustStore?TrustStoreIdentifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: d367a37a-b8cb-49ab-8001-cfc66c5e2f27
content-length: 267
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified trust store does not exist.</Message>
  </Error>
  <RequestId>d367a37a-b8cb-49ab-8001-cfc66c5e2f27</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByVpcOriginId

List CloudFront distributions by their VPC origin ID.

```http
GET /2020-05-31/distributionsByVpcOriginId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 5cd38f5c-f2e7-4af1-adb1-ca94d5570043
content-length: 256
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>VpcOriginId format is invalid</Message>
  </Error>
  <RequestId>5cd38f5c-f2e7-4af1-adb1-ca94d5570043</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListDistributionsByWebACLId

List the distributions that are associated with a specified WAF web ACL.

```http
GET /2020-05-31/distributionsByWebACLId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: f4bf40e1-3390-4076-bf71-3acc990598b0
content-length: 188
date: Wed, 16 Dec 2026 09:56:40 GMT

<DistributionList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>100</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>0</Quantity>
</DistributionList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListDomainConflicts

We recommend that you use the ListDomainConflicts API operation to check for domain conflicts, as it supports both standard distributions and distribution tenants.

```http
POST /2020-05-31/domain-conflicts HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 204
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<ListDomainConflictsRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Domain>example</Domain>
  <DomainControlValidationResource></DomainControlValidationResource>
</ListDomainConflictsRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: b874e119-877b-4355-a07d-56dcf83cbeac
content-length: 352
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>DomainControlValidationResource must specify either DistributionId or DistributionTenantId, but not both in the same request.</Message>
  </Error>
  <RequestId>b874e119-877b-4355-a07d-56dcf83cbeac</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListFieldLevelEncryptionConfigs

List all field-level encryption configurations that have been created in CloudFront for this account.

```http
GET /2020-05-31/field-level-encryption HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 8c8874af-6006-47f3-b1d7-db56a5c187a3
content-length: 155
date: Wed, 16 Dec 2026 09:56:40 GMT

<FieldLevelEncryptionList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>100</MaxItems>
  <Quantity>0</Quantity>
</FieldLevelEncryptionList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListFieldLevelEncryptionProfiles

Request a list of field-level encryption profiles that have been created in CloudFront for this account.

```http
GET /2020-05-31/field-level-encryption-profile HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: ddf5ee17-9c8e-4105-9575-5ebcf023b93e
content-length: 169
date: Wed, 16 Dec 2026 09:56:40 GMT

<FieldLevelEncryptionProfileList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>100</MaxItems>
  <Quantity>0</Quantity>
</FieldLevelEncryptionProfileList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListFunctions

Gets a list of all CloudFront functions in your Amazon Web Services account.

```http
GET /2020-05-31/function HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: e90aa31f-1c74-46ae-a914-651c1ae7423b
content-length: 573
date: Wed, 16 Dec 2026 09:56:40 GMT

<FunctionList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>100</MaxItems>
  <Quantity>1</Quantity>
  <Items>
    <FunctionSummary>
      <Name>example</Name>
      <Status>UNPUBLISHED</Status>
      <FunctionConfig>
        <Comment>example</Comment>
        <Runtime>cloudfront-js-1.0</Runtime>
      </FunctionConfig>
      <FunctionMetadata>
        <FunctionARN>arn:aws:cloudfront::000000000000:function/example</FunctionARN>
        <Stage>DEVELOPMENT</Stage>
        <CreatedTime>2026-12-16T09:56:40.06Z</CreatedTime>
        <LastModifiedTime>2026-12-16T09:56:40.06Z</LastModifiedTime>
      </FunctionMetadata>
    </FunctionSummary>
  </Items>
</FunctionList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListInvalidations

Lists invalidation batches.

```http
GET /2020-05-31/distribution/example/invalidation HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 31ac7867-f1cb-470a-94c0-fe06046a5272
content-length: 262
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>31ac7867-f1cb-470a-94c0-fe06046a5272</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListInvalidationsForDistributionTenant

Lists the invalidations for a distribution tenant.

```http
GET /2020-05-31/distribution-tenant/example/invalidation HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 3a0630a5-aa1e-4574-9963-2c2c5a4f1978
content-length: 247
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>3a0630a5-aa1e-4574-9963-2c2c5a4f1978</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListKeyGroups

Gets a list of key groups.

```http
GET /2020-05-31/key-group HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 5b7f09a5-2cf5-4824-bcff-47d8652ce4a2
content-length: 131
date: Wed, 16 Dec 2026 09:56:40 GMT

<KeyGroupList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>100</MaxItems>
  <Quantity>0</Quantity>
</KeyGroupList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListKeyValueStores

Specifies the key value stores to list.

```http
GET /2020-05-31/key-value-store HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: b12b07b6-572e-4217-a8b0-0d062f796c58
content-length: 457
date: Wed, 16 Dec 2026 09:56:40 GMT

<KeyValueStoreList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>100</MaxItems>
  <Quantity>1</Quantity>
  <Items>
    <KeyValueStore>
      <Name>example</Name>
      <Id>fa810428-d28d-4334-8bdb-e37a54db9ae8</Id>
      <Comment></Comment>
      <ARN>arn:aws:cloudfront::000000000000:key-value-store/fa810428-d28d-4334-8bdb-e37a54db9ae8</ARN>
      <Status>PROVISIONING</Status>
      <LastModifiedTime>2026-12-16T09:56:40.067Z</LastModifiedTime>
    </KeyValueStore>
  </Items>
</KeyValueStoreList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListOriginAccessControls

Gets the list of CloudFront origin access controls (OACs) in this Amazon Web Services account.

```http
GET /2020-05-31/origin-access-control HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: d7cddc48-6a4e-4656-8515-4d19cae1285f
content-length: 489
date: Wed, 16 Dec 2026 09:56:40 GMT

<OriginAccessControlList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>200</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>1</Quantity>
  <Items>
    <OriginAccessControlSummary>
      <Id>EGDL3PRUXEB2P2</Id>
      <Description></Description>
      <Name>example</Name>
      <SigningProtocol>sigv4</SigningProtocol>
      <SigningBehavior>never</SigningBehavior>
      <OriginAccessControlOriginType>s3</OriginAccessControlOriginType>
    </OriginAccessControlSummary>
  </Items>
</OriginAccessControlList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListOriginRequestPolicies

Gets a list of origin request policies.

```http
GET /2020-05-31/origin-request-policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 6540e1b3-9453-4163-961e-8dd58085996b
content-length: 6733
date: Wed, 16 Dec 2026 09:56:40 GMT

<OriginRequestPolicyList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>100</MaxItems>
  <Quantity>8</Quantity>
  <Items>
    <OriginRequestPolicySummary>
      <Type>managed</Type>
      <OriginRequestPolicy>
        <Id>acba4595-bd28-49b8-b9fe-13317c0390fa</Id>
        <LastModifiedTime>1970-01-01T00:00:00Z</LastModifiedTime>
        <OriginRequestPolicyConfig>
          <Comment>Policy to forward user-agent and referer headers to origin</Comment>
          <Name>Managed-UserAgentRefererHeaders</Name>
          <HeadersConfig>
            <HeaderBehavior>whitelist</HeaderBehavior>
            <Headers>
              <Quantity>2</Quantity>
              <Items>
                <Name>referer</Name>
                <Name>user-agent</Name>
              </Items>
… (208 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListPublicKeys

List all public keys that have been added to CloudFront for this account.

```http
GET /2020-05-31/public-key HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: d24c9426-f6b9-497e-97ae-18c89f67163c
content-length: 133
date: Wed, 16 Dec 2026 09:56:40 GMT

<PublicKeyList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>100</MaxItems>
  <Quantity>0</Quantity>
</PublicKeyList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListRealtimeLogConfigs

Gets a list of real-time log configurations.

```http
GET /2020-05-31/realtime-log-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: a0e94b9b-c3e9-4f2f-9140-f0e5eca772d7
content-length: 185
date: Wed, 16 Dec 2026 09:56:40 GMT

<RealtimeLogConfigs xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>150</MaxItems>
  <Items></Items>
  <IsTruncated>false</IsTruncated>
  <Marker></Marker>
</RealtimeLogConfigs>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResponseHeadersPolicies

Gets a list of response headers policies.

```http
GET /2020-05-31/response-headers-policy HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 8eaf490a-9a90-43c4-8530-e12fc829cd63
content-length: 7159
date: Wed, 16 Dec 2026 09:56:40 GMT

<ResponseHeadersPolicyList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>100</MaxItems>
  <Quantity>6</Quantity>
  <Items>
    <ResponseHeadersPolicySummary>
      <Type>managed</Type>
      <ResponseHeadersPolicy>
        <Id>60669652-455b-4ae9-85a4-c4c02393f86c</Id>
        <LastModifiedTime>1970-01-01T00:00:00Z</LastModifiedTime>
        <ResponseHeadersPolicyConfig>
          <Comment>Allows all origins for simple CORS requests</Comment>
          <Name>Managed-SimpleCORS</Name>
          <CorsConfig>
            <AccessControlAllowOrigins>
              <Quantity>1</Quantity>
              <Items>
                <Origin>*</Origin>
              </Items>
            </AccessControlAllowOrigins>
            <AccessControlAllowHeaders>
… (236 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListStreamingDistributions

List streaming distributions.

```http
GET /2020-05-31/streaming-distribution HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 14f2a4c1-767c-4b52-940e-53de1ed0ac9e
content-length: 206
date: Wed, 16 Dec 2026 09:56:40 GMT

<StreamingDistributionList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>100</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>0</Quantity>
</StreamingDistributionList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

List tags for a CloudFront resource.

```http
GET /2020-05-31/tagging?Resource=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
content-length: 443
date: Wed, 16 Dec 2026 09:56:40 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedXML</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resource&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws(-[a-z]+)*:cloudfront::[0-9]{12}:</Message>
  </Error>
  <RequestId>0e26112a-695e-431d-8d16-9420943632c1</RequestId>
</ErrorResponse>
```

`400` `MalformedXML`: the placeholder values failed the operation's input validation.

### ListTrustStores

Lists trust stores.

```http
POST /2020-05-31/trust-stores HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 0edcfc95-a95a-42a5-8d2d-f515336f48ef
content-length: 136
date: Wed, 16 Dec 2026 09:56:40 GMT

<ListTrustStoresResult xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <TrustStoreList></TrustStoreList>
</ListTrustStoresResult>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListVpcOrigins

List the CloudFront VPC origins in your account.

```http
GET /2020-05-31/vpc-origin HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 9eacc41b-c7e7-43b3-8b00-3ef652b1d8ba
content-length: 182
date: Wed, 16 Dec 2026 09:56:40 GMT

<VpcOriginList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>100</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>0</Quantity>
</VpcOriginList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PublishConnectionFunction

Publishes a connection function.

```http
POST /2020-05-31/connection-function/example/publish HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: f60cfd29-169d-4693-9f5f-485902b55f75
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>f60cfd29-169d-4693-9f5f-485902b55f75</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### PublishFunction

Publishes a CloudFront function by copying the function code from the DEVELOPMENT stage to LIVE.

```http
POST /2020-05-31/function/example/publish HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 272df040-071e-4371-b14c-8653179f42da
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>272df040-071e-4371-b14c-8653179f42da</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### PutResourcePolicy

Creates a resource control policy for a given CloudFront resource.

```http
POST /2020-05-31/put-resource-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 233
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<PutResourcePolicyRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ResourceArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</ResourceArn>
  <PolicyDocument>example</PolicyDocument>
</PutResourcePolicyRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 15302a5e-82cc-49c7-9831-af9da5bad166
content-length: 308
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The specified resource type isn&apos;t valid. Specify a VPC origin and try again.</Message>
  </Error>
  <RequestId>15302a5e-82cc-49c7-9831-af9da5bad166</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### TagResource

Add tags to a CloudFront resource.

```http
POST /2020-05-31/tagging?Operation=Tag&Resource=example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<Tags xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/"></Tags>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
content-length: 443
date: Wed, 16 Dec 2026 09:56:40 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedXML</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resource&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws(-[a-z]+)*:cloudfront::[0-9]{12}:</Message>
  </Error>
  <RequestId>334fc90b-d245-49ef-b644-a1866b0e4b3e</RequestId>
</ErrorResponse>
```

`400` `MalformedXML`: the placeholder values failed the operation's input validation.

### TestConnectionFunction

Tests a connection function.

```http
POST /2020-05-31/connection-function/example/test HTTP/1.1
Content-Type: application/xml
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 168
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<TestConnectionFunctionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ConnectionObject>ZXhhbXBsZQ==</ConnectionObject>
</TestConnectionFunctionRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 367b0512-bcbb-4677-8e5d-f762893d2b6c
content-length: 265
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Invalid parameter received. identifier</Message>
  </Error>
  <RequestId>367b0512-bcbb-4677-8e5d-f762893d2b6c</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### TestFunction

Tests a CloudFront function.

```http
POST /2020-05-31/function/example/test HTTP/1.1
Content-Type: application/xml
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<TestFunctionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <EventObject>ZXhhbXBsZQ==</EventObject>
</TestFunctionRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 9796719b-8296-403d-8108-8920110292d8
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>9796719b-8296-403d-8108-8920110292d8</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UntagResource

Remove tags from a CloudFront resource.

```http
POST /2020-05-31/tagging?Operation=Untag&Resource=example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<TagKeys xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/"></TagKeys>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
content-length: 443
date: Wed, 16 Dec 2026 09:56:40 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedXML</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resource&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws(-[a-z]+)*:cloudfront::[0-9]{12}:</Message>
  </Error>
  <RequestId>d39a8a02-3964-4ab2-bb02-16fcd1ac91de</RequestId>
</ErrorResponse>
```

`400` `MalformedXML`: the placeholder values failed the operation's input validation.

### UpdateAnycastIpList

Updates an Anycast static IP list.

```http
PUT /2020-05-31/anycast-ip-list/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 41cafb91-0bf2-468b-b482-5c54863711b9
content-length: 247
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>41cafb91-0bf2-468b-b482-5c54863711b9</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### UpdateCachePolicy

Updates a cache policy configuration.

```http
PUT /2020-05-31/cache-policy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CachePolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <MinTTL>1</MinTTL>
</CachePolicyConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 79638757-e17b-4d8c-bb51-3056aea5249f
content-length: 271
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>79638757-e17b-4d8c-bb51-3056aea5249f</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateCloudFrontOriginAccessIdentity

Update an origin access identity.

```http
PUT /2020-05-31/origin-access-identity/cloudfront/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 201
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CloudFrontOriginAccessIdentityConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Comment>example</Comment>
</CloudFrontOriginAccessIdentityConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 2a2ee9dc-78cc-4fe8-9dfd-cbb23203c6c7
content-length: 311
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCloudFrontOriginAccessIdentity</Code>
    <Message>The specified CloudFront origin access identity does not exist.</Message>
  </Error>
  <RequestId>2a2ee9dc-78cc-4fe8-9dfd-cbb23203c6c7</RequestId>
</ErrorResponse>
```

`404` `NoSuchCloudFrontOriginAccessIdentity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateConnectionFunction

Updates a connection function.

```http
PUT /2020-05-31/connection-function/example HTTP/1.1
Content-Type: application/xml
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 299
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<UpdateConnectionFunctionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ConnectionFunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </ConnectionFunctionConfig>
  <ConnectionFunctionCode>ZXhhbXBsZQ==</ConnectionFunctionCode>
</UpdateConnectionFunctionRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 11cf49f2-799b-4e0f-89ad-637a1dcdc632
content-length: 265
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Invalid parameter received. identifier</Message>
  </Error>
  <RequestId>11cf49f2-799b-4e0f-89ad-637a1dcdc632</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### UpdateConnectionGroup

Updates a connection group.

```http
PUT /2020-05-31/connection-group/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 6c2aa606-df74-4542-a40a-9521c07e4096
content-length: 272
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection group does not exist.</Message>
  </Error>
  <RequestId>6c2aa606-df74-4542-a40a-9521c07e4096</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateContinuousDeploymentPolicy

Updates a continuous deployment policy.

```http
PUT /2020-05-31/continuous-deployment-policy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 230
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<ContinuousDeploymentPolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <StagingDistributionDnsNames>
    <Quantity>1</Quantity>
  </StagingDistributionDnsNames>
  <Enabled>false</Enabled>
</ContinuousDeploymentPolicyConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 4835df42-432e-421d-80a9-5abf9bae4462
content-length: 302
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchContinuousDeploymentPolicy</Code>
    <Message>The specified continuous deployment policy does not exist.</Message>
  </Error>
  <RequestId>4835df42-432e-421d-80a9-5abf9bae4462</RequestId>
</ErrorResponse>
```

`404` `NoSuchContinuousDeploymentPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDistribution

Updates the configuration for a CloudFront distribution.

```http
PUT /2020-05-31/distribution/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 449
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<DistributionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Origins>
    <Quantity>1</Quantity>
    <Items>
      <Origin>
        <Id>example</Id>
        <DomainName>example</DomainName>
      </Origin>
    </Items>
  </Origins>
  <DefaultCacheBehavior>
    <TargetOriginId>example</TargetOriginId>
    <ViewerProtocolPolicy>allow-all</ViewerProtocolPolicy>
  </DefaultCacheBehavior>
  <Comment>example</Comment>
  <Enabled>false</Enabled>
</DistributionConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 0b470e5a-c80e-485a-b44e-00fd98202372
content-length: 250
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>0b470e5a-c80e-485a-b44e-00fd98202372</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-updatedistribution) for a successful call.

### UpdateDistributionTenant

Updates a distribution tenant.

```http
PUT /2020-05-31/distribution-tenant/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 1f05f057-34ed-4ab0-856d-5cdb30835cd0
content-length: 247
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>1f05f057-34ed-4ab0-856d-5cdb30835cd0</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### UpdateDistributionWithStagingConfig

Copies the staging distribution's configuration to its corresponding primary distribution.

```http
PUT /2020-05-31/distribution/example/promote-staging-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 4c2f4cd9-84a6-47db-888c-19802c808150
content-length: 250
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>4c2f4cd9-84a6-47db-888c-19802c808150</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDomainAssociation

We recommend that you use the UpdateDomainAssociation API operation to move a domain association, as it supports both standard distributions and distribution tenants.

```http
POST /2020-05-31/domain-association HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 178
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<UpdateDomainAssociationRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Domain>example</Domain>
  <TargetResource></TargetResource>
</UpdateDomainAssociationRequest>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: f7023045-e6cb-42a1-a2cf-f102a58e6f9e
content-length: 312
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation UpdateDomainAssociation is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>f7023045-e6cb-42a1-a2cf-f102a58e6f9e</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateFieldLevelEncryptionConfig

Update a field-level encryption configuration.

```http
PUT /2020-05-31/field-level-encryption/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<FieldLevelEncryptionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
</FieldLevelEncryptionConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: b28f3f77-8407-4b83-aff8-1440f6526f13
content-length: 303
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionConfig</Code>
    <Message>The specified field level encryption config does not exist.</Message>
  </Error>
  <RequestId>b28f3f77-8407-4b83-aff8-1440f6526f13</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateFieldLevelEncryptionProfile

Update a field-level encryption profile.

```http
PUT /2020-05-31/field-level-encryption-profile/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 252
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<FieldLevelEncryptionProfileConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <CallerReference>example</CallerReference>
  <EncryptionEntities>
    <Quantity>1</Quantity>
  </EncryptionEntities>
</FieldLevelEncryptionProfileConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 3aff2ce3-27b6-4f03-93f6-1415f93e6e73
content-length: 305
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionProfile</Code>
    <Message>The specified field level encryption profile does not exist.</Message>
  </Error>
  <RequestId>3aff2ce3-27b6-4f03-93f6-1415f93e6e73</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionProfile`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateFunction

Updates a CloudFront function.

```http
PUT /2020-05-31/function/example HTTP/1.1
Content-Type: application/xml
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 239
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<UpdateFunctionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <FunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </FunctionConfig>
  <FunctionCode>ZXhhbXBsZQ==</FunctionCode>
</UpdateFunctionRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: bf51d29d-63b2-4022-b894-0e8e78657f3e
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>bf51d29d-63b2-4022-b894-0e8e78657f3e</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UpdateKeyGroup

Updates a key group.

```http
PUT /2020-05-31/key-group/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<KeyGroupConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Items>
    <PublicKey>example</PublicKey>
  </Items>
</KeyGroupConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 107849c8-5047-48e9-8c79-d3a0f7af7cfb
content-length: 265
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>The specified key group does not exist.</Message>
  </Error>
  <RequestId>107849c8-5047-48e9-8c79-d3a0f7af7cfb</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateKeyValueStore

Specifies the key value store to update.

```http
PUT /2020-05-31/key-value-store/example HTTP/1.1
Content-Type: application/xml
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<UpdateKeyValueStoreRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Comment>example</Comment>
</UpdateKeyValueStoreRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: e3f7c679-0060-45f8-a848-bad4df151468
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>e3f7c679-0060-45f8-a848-bad4df151468</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UpdateOriginAccessControl

Updates a CloudFront origin access control.

```http
PUT /2020-05-31/origin-access-control/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 276
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<OriginAccessControlConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <SigningProtocol>sigv4</SigningProtocol>
  <SigningBehavior>never</SigningBehavior>
  <OriginAccessControlOriginType>s3</OriginAccessControlOriginType>
</OriginAccessControlConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: bef1f925-4145-4b6e-87f4-4c2a828c7bcb
content-length: 257
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginAccessControl</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>bef1f925-4145-4b6e-87f4-4c2a828c7bcb</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginAccessControl`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateOriginRequestPolicy

Updates an origin request policy configuration.

```http
PUT /2020-05-31/origin-request-policy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 355
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<OriginRequestPolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <HeadersConfig>
    <HeaderBehavior>none</HeaderBehavior>
  </HeadersConfig>
  <CookiesConfig>
    <CookieBehavior>none</CookieBehavior>
  </CookiesConfig>
  <QueryStringsConfig>
    <QueryStringBehavior>none</QueryStringBehavior>
  </QueryStringsConfig>
</OriginRequestPolicyConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: c270d1f7-8711-4bc8-9977-c0ab21012ca6
content-length: 288
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>c270d1f7-8711-4bc8-9977-c0ab21012ca6</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdatePublicKey

Update public key information.

```http
PUT /2020-05-31/public-key/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 185
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<PublicKeyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Name>example</Name>
  <EncodedKey>example</EncodedKey>
</PublicKeyConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 2a6214ac-7d09-4bf2-ac0b-20e32ff3b77a
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>2a6214ac-7d09-4bf2-ac0b-20e32ff3b77a</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UpdateRealtimeLogConfig

Updates a real-time log configuration.

```http
PUT /2020-05-31/realtime-log-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: fcbf57ca-ff50-4c4e-94b7-2a416a33aa67
content-length: 263
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Invalid parameter received. Name/ARN</Message>
  </Error>
  <RequestId>fcbf57ca-ff50-4c4e-94b7-2a416a33aa67</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### UpdateResponseHeadersPolicy

Updates a response headers policy.

```http
PUT /2020-05-31/response-headers-policy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<ResponseHeadersPolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
</ResponseHeadersPolicyConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 0a08ef1f-e41a-4075-a3e6-d71ae1f85ce8
content-length: 295
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>0a08ef1f-e41a-4075-a3e6-d71ae1f85ce8</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UpdateStreamingDistribution

Update a streaming distribution.

```http
PUT /2020-05-31/streaming-distribution/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 391
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<StreamingDistributionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <S3Origin>
    <DomainName>example</DomainName>
    <OriginAccessIdentity>example</OriginAccessIdentity>
  </S3Origin>
  <Comment>example</Comment>
  <TrustedSigners>
    <Enabled>false</Enabled>
    <Quantity>1</Quantity>
  </TrustedSigners>
  <Enabled>false</Enabled>
</StreamingDistributionConfig>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: b5aefbfc-0675-4e15-a802-d71080ceb85f
content-length: 316
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation UpdateStreamingDistribution is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>b5aefbfc-0675-4e15-a802-d71080ceb85f</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateTrustStore

Updates a trust store.

```http
PUT /2020-05-31/trust-store/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 7edabca3-8a87-422e-847f-d22ad9f64610
content-length: 314
date: Wed, 16 Dec 2026 09:56:40 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationException</Code>
    <Message>union &apos;CaCertificatesBundleSource&apos; had no member set</Message>
  </Error>
  <RequestId>7edabca3-8a87-422e-847f-d22ad9f64610</RequestId>
</ErrorResponse>
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateVpcOrigin

Update an Amazon CloudFront VPC origin in your account.

```http
PUT /2020-05-31/vpc-origin/example HTTP/1.1
Content-Type: application/xml
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 295
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<VpcOriginEndpointConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Arn>arn:aws:cloudfront:us-east-1:000000000000:example/example</Arn>
  <HTTPPort>1</HTTPPort>
  <HTTPSPort>1</HTTPSPort>
  <OriginProtocolPolicy>http-only</OriginProtocolPolicy>
</VpcOriginEndpointConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 7a3adb4f-e714-41cc-b13e-662fb55c8874
content-length: 247
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>7a3adb4f-e714-41cc-b13e-662fb55c8874</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### VerifyDnsConfiguration

Verify the DNS configuration for your domain names.

```http
POST /2020-05-31/verify-dns-configuration HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095640Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<VerifyDnsConfigurationRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Identifier>example</Identifier>
</VerifyDnsConfigurationRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: b6072e69-0843-4a9e-8c78-d2c3bfa36bdd
content-length: 279
date: Wed, 16 Dec 2026 09:56:40 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution tenant doesn&apos;t exist.</Message>
  </Error>
  <RequestId>b6072e69-0843-4a9e-8c78-d2c3bfa36bdd</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
