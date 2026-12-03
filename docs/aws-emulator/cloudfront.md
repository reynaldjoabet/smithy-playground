# Amazon CloudFront

## Wire protocol

- **Protocol:** `restXml`
- **SDK id:** `CloudFront`
- **sigv4 signing name:** `cloudfront`
- **Endpoint prefix:** `cloudfront`
- **ARN namespace:** `cloudfront`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `cloudfront`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261203T170212Z
Content-Length: 751
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
location: https://127.0.0.1:9297/2020-05-31/distribution/E7IYCGPKTANSF3
etag: E0LC535G268HO1
x-amzn-requestid: 6567b75b-90cf-4ad5-a89c-dac162a1d246
content-length: 3388
date: Thu, 03 Dec 2026 17:02:12 GMT

<Distribution xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>E7IYCGPKTANSF3</Id>
  <ARN>arn:aws:cloudfront::000000000000:distribution/E7IYCGPKTANSF3</ARN>
  <Status>InProgress</Status>
  <LastModifiedTime>2026-12-03T17:02:12.176956Z</LastModifiedTime>
  <InProgressInvalidationBatches>0</InProgressInvalidationBatches>
  <DomainName>127.0.0.1:41639</DomainName>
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
GET /2020-05-31/distribution/E7IYCGPKTANSF3 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: E0LC535G268HO1
x-amzn-requestid: be9157ef-fc94-44d7-8973-8c2c494f06ea
content-length: 3388
date: Thu, 03 Dec 2026 17:02:12 GMT

<Distribution xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>E7IYCGPKTANSF3</Id>
  <ARN>arn:aws:cloudfront::000000000000:distribution/E7IYCGPKTANSF3</ARN>
  <Status>InProgress</Status>
  <LastModifiedTime>2026-12-03T17:02:12.176956Z</LastModifiedTime>
  <InProgressInvalidationBatches>0</InProgressInvalidationBatches>
  <DomainName>127.0.0.1:41639</DomainName>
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
POST /2020-05-31/distribution/E7IYCGPKTANSF3/invalidation HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 221
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
location: https://127.0.0.1:9297/2020-05-31/distribution/E7IYCGPKTANSF3/invalidation/IJZ50Z92T9DP3GZNI4PND7H2SV
x-amzn-requestid: 24f22515-e1b9-420a-8f7d-3bcb4bae2eed
content-length: 364
date: Thu, 03 Dec 2026 17:02:12 GMT

<Invalidation xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>IJZ50Z92T9DP3GZNI4PND7H2SV</Id>
  <Status>InProgress</Status>
  <CreateTime>2026-12-03T17:02:12.188005Z</CreateTime>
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
GET /2020-05-31/distribution/E7IYCGPKTANSF3/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: E0LC535G268HO1
x-amzn-requestid: 13b37b7e-a73f-4f1e-99c0-114370332ae9
content-length: 2884
date: Thu, 03 Dec 2026 17:02:12 GMT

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

The whole config again, with `Enabled` false.

**Request**

```http
PUT /2020-05-31/distribution/E7IYCGPKTANSF3/config HTTP/1.1
Content-Type: application/xml
If-Match: E0LC535G268HO1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 752
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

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
    <CachePolicyId>658327ea-f89d-4fab-a63d-7e88639e58f6</CachePolicyId>
  </DefaultCacheBehavior>
</DistributionConfig>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: EU75EL7EWHHV91
x-amzn-requestid: 96cf4a17-115c-4d45-a047-ee13ea6712a5
content-length: 3389
date: Thu, 03 Dec 2026 17:02:12 GMT

<Distribution xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>E7IYCGPKTANSF3</Id>
  <ARN>arn:aws:cloudfront::000000000000:distribution/E7IYCGPKTANSF3</ARN>
  <Status>InProgress</Status>
  <LastModifiedTime>2026-12-03T17:02:12.195137Z</LastModifiedTime>
  <InProgressInvalidationBatches>1</InProgressInvalidationBatches>
  <DomainName>127.0.0.1:41639</DomainName>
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
DELETE /2020-05-31/distribution/E7IYCGPKTANSF3 HTTP/1.1
If-Match: EU75EL7EWHHV91
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
content-type: application/xml
x-amzn-requestid: 4e1f7a26-b168-46c2-808b-88755d7b6e3a
date: Thu, 03 Dec 2026 17:02:12 GMT
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 167 operations, 41 accepted the placeholder call, 9 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AssociateAlias

The AssociateAlias API operation only supports standard distributions.

```http
PUT /2020-05-31/distribution/example/associate-alias?Alias=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: 5c099909-79f5-4064-a2e1-99440845f138
content-length: 303
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation AssociateAlias is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>5c099909-79f5-4064-a2e1-99440845f138</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### AssociateDistributionTenantWebACL

Associates the WAF web ACL with a distribution tenant.

```http
PUT /2020-05-31/distribution-tenant/example/associate-web-acl HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 221
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<AssociateDistributionTenantWebACLRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <WebACLArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</WebACLArn>
</AssociateDistributionTenantWebACLRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 8fe986c8-7da1-4b2f-b746-50c342aa0ca6
content-length: 247
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>8fe986c8-7da1-4b2f-b746-50c342aa0ca6</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### AssociateDistributionWebACL

Associates the WAF web ACL with a distribution.

```http
PUT /2020-05-31/distribution/example/associate-web-acl HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 209
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<AssociateDistributionWebACLRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <WebACLArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</WebACLArn>
</AssociateDistributionWebACLRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 7f49a882-ece6-453e-b934-39fc9ced930a
content-length: 268
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution does not exist.</Message>
  </Error>
  <RequestId>7f49a882-ece6-453e-b934-39fc9ced930a</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDistribution

Creates a staging distribution using the configuration of the provided primary distribution.

```http
POST /2020-05-31/distribution/example/copy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 149
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CopyDistributionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
</CopyDistributionRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: a3c810c6-991b-4c35-ab38-3787ecc501a4
content-length: 269
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>PrimaryDistributionId format is invalid</Message>
  </Error>
  <RequestId>a3c810c6-991b-4c35-ab38-3787ecc501a4</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateAnycastIpList

Creates an Anycast static IP list.

```http
POST /2020-05-31/anycast-ip-list HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 153
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateAnycastIpListRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <IpCount>1</IpCount>
</CreateAnycastIpListRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 98e5e953-0cb9-45ba-ad25-b59cf9d3e103
content-length: 342
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter Quantity Invalid quantity provided. The quantity of IPs in an AnycastIpList should be either 3 or 21.</Message>
  </Error>
  <RequestId>98e5e953-0cb9-45ba-ad25-b59cf9d3e103</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateCachePolicy

Creates a cache policy.

```http
POST /2020-05-31/cache-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CachePolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <MinTTL>1</MinTTL>
</CachePolicyConfig>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/cache-policy/2c829abe-1f45-42e1-8584-133ac916ab3c
etag: EZGEITDQ1HLFY0
x-amzn-requestid: 514ad23b-cbf9-478d-aa36-f10ce26e5752
content-length: 324
date: Thu, 03 Dec 2026 17:02:12 GMT

<CachePolicy xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>2c829abe-1f45-42e1-8584-133ac916ab3c</Id>
  <LastModifiedTime>2026-12-03T17:02:12.771968Z</LastModifiedTime>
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
X-Amz-Date: 20261203T170212Z
Content-Length: 201
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CloudFrontOriginAccessIdentityConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Comment>example</Comment>
</CloudFrontOriginAccessIdentityConfig>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/origin-access-identity/cloudfront/E2PYSI4346DFP3
etag: ETJHTNQFX999R2
x-amzn-requestid: fc742132-e70b-4cd6-8b60-390dd7691d3b
content-length: 392
date: Thu, 03 Dec 2026 17:02:12 GMT

<CloudFrontOriginAccessIdentity xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>E2PYSI4346DFP3</Id>
  <S3CanonicalUserId>657eecdd3cb13d09c2d326e0055bdef68621a03fe0bbdb7b8e1f7555983aa92f</S3CanonicalUserId>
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
X-Amz-Date: 20261203T170212Z
Content-Length: 319
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
location: https://127.0.0.1:9297/2020-05-31/connection-function/arn:aws:cloudfront::000000000000:connection-function/cf_piEjYXEdWOt3V5HwxZEkeF7UHe0
etag: ECYXU4L5WMROS0
x-amzn-requestid: 4da14a41-9424-4069-96d4-26cf42f2d4cb
content-length: 587
date: Thu, 03 Dec 2026 17:02:12 GMT

<ConnectionFunctionSummary xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Id>cf_piEjYXEdWOt3V5HwxZEkeF7UHe0</Id>
  <ConnectionFunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </ConnectionFunctionConfig>
  <ConnectionFunctionArn>arn:aws:cloudfront::000000000000:connection-function/cf_piEjYXEdWOt3V5HwxZEkeF7UHe0</ConnectionFunctionArn>
  <Status>UNPUBLISHED</Status>
  <Stage>DEVELOPMENT</Stage>
  <CreatedTime>2026-12-03T17:02:12.781894Z</CreatedTime>
  <LastModifiedTime>2026-12-03T17:02:12.781894Z</LastModifiedTime>
</ConnectionFunctionSummary>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateConnectionGroup

Creates a connection group.

```http
POST /2020-05-31/connection-group HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateConnectionGroupRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
</CreateConnectionGroupRequest>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
etag: E6H4JYSSM0V9M3
x-amzn-requestid: 7c46884e-b17d-4727-b745-2996bd2e5b13
content-length: 544
date: Thu, 03 Dec 2026 17:02:12 GMT

<ConnectionGroup xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>cg_Et1hiHuWJYrZgUp6E9lnB1t1rNE</Id>
  <Name>example</Name>
  <Arn>arn:aws:cloudfront::000000000000:connection-group/cg_Et1hiHuWJYrZgUp6E9lnB1t1rNE</Arn>
  <CreatedTime>2026-12-03T17:02:12.78513Z</CreatedTime>
  <LastModifiedTime>2026-12-03T17:02:12.78513Z</LastModifiedTime>
  <Tags>
    <Items></Items>
  </Tags>
  <Ipv6Enabled>true</Ipv6Enabled>
  <RoutingEndpoint>127.0.0.1:34945</RoutingEndpoint>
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
X-Amz-Date: 20261203T170212Z
Content-Length: 230
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: d300c594-aee0-4c0c-af24-93a3ae5a7102
content-length: 340
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InconsistentQuantities</Code>
    <Message>The specified quantity of StagingDistributionDnsNames (1) does not match the actual quantity supplied (0).</Message>
  </Error>
  <RequestId>d300c594-aee0-4c0c-af24-93a3ae5a7102</RequestId>
</ErrorResponse>
```

`400` `InconsistentQuantities`.

### CreateDistribution

Creates a CloudFront distribution.

```http
POST /2020-05-31/distribution HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 449
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/distribution/E4AYVCA75565A1
etag: EL5IEV4XSX49D3
x-amzn-requestid: 93e438d9-d3c6-46a5-bdf7-28e00f6d630d
content-length: 2856
date: Thu, 03 Dec 2026 17:02:12 GMT

<Distribution xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>E4AYVCA75565A1</Id>
  <ARN>arn:aws:cloudfront::000000000000:distribution/E4AYVCA75565A1</ARN>
  <Status>InProgress</Status>
  <LastModifiedTime>2026-12-03T17:02:12.793364Z</LastModifiedTime>
  <InProgressInvalidationBatches>0</InProgressInvalidationBatches>
  <DomainName>127.0.0.1:36783</DomainName>
  <ActiveTrustedSigners>
    <Enabled>false</Enabled>
    <Quantity>0</Quantity>
  </ActiveTrustedSigners>
  <ActiveTrustedKeyGroups>
    <Enabled>false</Enabled>
    <Quantity>0</Quantity>
  </ActiveTrustedKeyGroups>
  <DistributionConfig>
    <CallerReference>example</CallerReference>
    <Aliases>
      <Quantity>0</Quantity>
    </Aliases>
… (95 more lines)
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateDistributionTenant

Creates a distribution tenant.

```http
POST /2020-05-31/distribution-tenant HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 243
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 427daf6b-23bd-4152-9921-592a65ebbc36
content-length: 306
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>An argument is invalid: the domain example is a single label, not a domain name</Message>
  </Error>
  <RequestId>427daf6b-23bd-4152-9921-592a65ebbc36</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateDistributionWithTags

Create a new distribution with tags.

```http
POST /2020-05-31/distribution?WithTags HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 519
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
… (1 more lines)
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/distribution/E4AYVCA75565A1
etag: EL5IEV4XSX49D3
x-amzn-requestid: bf06f387-3930-45c1-a2e9-4847ba7b20c2
content-length: 2856
date: Thu, 03 Dec 2026 17:02:12 GMT

<Distribution xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>E4AYVCA75565A1</Id>
  <ARN>arn:aws:cloudfront::000000000000:distribution/E4AYVCA75565A1</ARN>
  <Status>InProgress</Status>
  <LastModifiedTime>2026-12-03T17:02:12.793364Z</LastModifiedTime>
  <InProgressInvalidationBatches>0</InProgressInvalidationBatches>
  <DomainName>127.0.0.1:36783</DomainName>
  <ActiveTrustedSigners>
    <Enabled>false</Enabled>
    <Quantity>0</Quantity>
  </ActiveTrustedSigners>
  <ActiveTrustedKeyGroups>
    <Enabled>false</Enabled>
    <Quantity>0</Quantity>
  </ActiveTrustedKeyGroups>
  <DistributionConfig>
    <CallerReference>example</CallerReference>
    <Aliases>
      <Quantity>0</Quantity>
    </Aliases>
… (95 more lines)
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateFieldLevelEncryptionConfig

Create a new field-level encryption configuration.

```http
POST /2020-05-31/field-level-encryption HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<FieldLevelEncryptionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
</FieldLevelEncryptionConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 1f14a27c-50d0-4c70-a20d-ac0bf45a8ac0
content-length: 405
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>QueryArgProfileEmpty</Code>
    <Message>The query arg profile in field level encryption config cannot be empty when content type profile is empty or when no default profile id is given in any content type profile.</Message>
  </Error>
  <RequestId>1f14a27c-50d0-4c70-a20d-ac0bf45a8ac0</RequestId>
</ErrorResponse>
```

`400` `QueryArgProfileEmpty`.

### CreateFieldLevelEncryptionProfile

Create a field-level encryption profile.

```http
POST /2020-05-31/field-level-encryption-profile HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 252
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: afa64e27-dc78-4630-b760-dbfcfeefb7bf
content-length: 331
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InconsistentQuantities</Code>
    <Message>The specified quantity of EncryptionEntities (1) does not match the actual quantity supplied (0).</Message>
  </Error>
  <RequestId>afa64e27-dc78-4630-b760-dbfcfeefb7bf</RequestId>
</ErrorResponse>
```

`400` `InconsistentQuantities`.

### CreateFunction

Creates a CloudFront function.

```http
POST /2020-05-31/function HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 259
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
etag: EBGJKSXZRLFO82
x-amzn-requestid: 03e8f630-14db-4ec7-a193-6df284ef0f0d
content-length: 491
date: Thu, 03 Dec 2026 17:02:12 GMT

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
    <CreatedTime>2026-12-03T17:02:12.812399Z</CreatedTime>
    <LastModifiedTime>2026-12-03T17:02:12.812399Z</LastModifiedTime>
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
X-Amz-Date: 20261203T170212Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: d0b38a68-7803-48cc-9fcc-28c22eca4655
content-length: 318
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InconsistentQuantities</Code>
    <Message>The specified quantity of Paths (1) does not match the actual quantity supplied (0).</Message>
  </Error>
  <RequestId>d0b38a68-7803-48cc-9fcc-28c22eca4655</RequestId>
</ErrorResponse>
```

`400` `InconsistentQuantities`. See [the walkthrough](#3-createinvalidation) for a successful call.

### CreateInvalidationForDistributionTenant

Creates an invalidation for a distribution tenant.

```http
POST /2020-05-31/distribution-tenant/example/invalidation HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: ca403143-1210-4168-bada-420d25cfa294
content-length: 247
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>ca403143-1210-4168-bada-420d25cfa294</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateKeyGroup

Creates a key group that you can use with CloudFront signed URLs and signed cookies.

```http
POST /2020-05-31/key-group HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: b894f4e9-07e5-4644-b644-6c9751291800
content-length: 291
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The specified CloudFront public key does not exist in key group.</Message>
  </Error>
  <RequestId>b894f4e9-07e5-4644-b644-6c9751291800</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateKeyValueStore

Specifies the key value store resource to add to your account.

```http
POST /2020-05-31/key-value-store HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateKeyValueStoreRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
</CreateKeyValueStoreRequest>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
etag: EYLSXCQ2K5B7H2
location: https://127.0.0.1:9297/2020-05-31/key-value-store/arn:aws:cloudfront::000000000000:key-value-store/69b82ebc-9223-4300-80d2-9eb57de1d510
x-amzn-requestid: 8db6cc01-7e38-4d34-b017-5ae121df00bb
content-length: 359
date: Thu, 03 Dec 2026 17:02:12 GMT

<KeyValueStore xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Id>69b82ebc-9223-4300-80d2-9eb57de1d510</Id>
  <Comment></Comment>
  <ARN>arn:aws:cloudfront::000000000000:key-value-store/69b82ebc-9223-4300-80d2-9eb57de1d510</ARN>
  <Status>PROVISIONING</Status>
  <LastModifiedTime>2026-12-03T17:02:12.83039Z</LastModifiedTime>
</KeyValueStore>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateMonitoringSubscription

Enables or disables additional Amazon CloudWatch metrics for the specified CloudFront distribution.

```http
POST /2020-05-31/distributions/example/monitoring-subscription HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<MonitoringSubscription xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/"></MonitoringSubscription>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 1d379a78-6858-4a75-a66a-03efdd25b256
content-length: 262
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>1d379a78-6858-4a75-a66a-03efdd25b256</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateOriginAccessControl

Creates a new origin access control in CloudFront.

```http
POST /2020-05-31/origin-access-control HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 276
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
location: https://127.0.0.1:9297/2020-05-31/origin-access-control/EYC2UPI9WGYGM3
etag: EVG7IFWEEBV5O3
x-amzn-requestid: 4dfd7605-667e-42ca-adc4-3585b1b9f3a9
content-length: 342
date: Thu, 03 Dec 2026 17:02:12 GMT

<OriginAccessControl xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>EYC2UPI9WGYGM3</Id>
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
X-Amz-Date: 20261203T170212Z
Content-Length: 355
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
location: https://127.0.0.1:9297/2020-05-31/origin-request-policy/377d35de-a8e4-4225-8c7d-e8064963bab0
etag: EXY8BR6J7XBX20
x-amzn-requestid: ee533642-a822-4225-a538-26825c75d98b
content-length: 507
date: Thu, 03 Dec 2026 17:02:12 GMT

<OriginRequestPolicy xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>377d35de-a8e4-4225-8c7d-e8064963bab0</Id>
  <LastModifiedTime>2026-12-03T17:02:12.840642Z</LastModifiedTime>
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
X-Amz-Date: 20261203T170212Z
Content-Length: 185
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<PublicKeyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Name>example</Name>
  <EncodedKey>example</EncodedKey>
</PublicKeyConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 5fff0f23-7225-4fb0-a3cd-010b74b81ab5
content-length: 292
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Your request contains empty/invalid/out of limits RSA Encoded Key</Message>
  </Error>
  <RequestId>5fff0f23-7225-4fb0-a3cd-010b74b81ab5</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateRealtimeLogConfig

Creates a real-time log configuration.

```http
POST /2020-05-31/realtime-log-config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 282
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 4f3b05cb-b265-40ca-a6c0-7ca9d4af0228
content-length: 328
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>An argument is invalid: the only valid EndPoint StreamType is Kinesis but the request submits example</Message>
  </Error>
  <RequestId>4f3b05cb-b265-40ca-a6c0-7ca9d4af0228</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateResponseHeadersPolicy

Creates a response headers policy.

```http
POST /2020-05-31/response-headers-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<ResponseHeadersPolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
</ResponseHeadersPolicyConfig>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/response-headers-policy/d254741f-599d-46f7-a963-0f7593d108c3
etag: ENBQ14XWBXTUZ0
x-amzn-requestid: 231d749d-e549-40bb-bdff-01ffab6f92f7
content-length: 291
date: Thu, 03 Dec 2026 17:02:12 GMT

<ResponseHeadersPolicy xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>d254741f-599d-46f7-a963-0f7593d108c3</Id>
  <LastModifiedTime>2026-12-03T17:02:12.847852Z</LastModifiedTime>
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
X-Amz-Date: 20261203T170212Z
Content-Length: 391
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 8a4cfa9d-3f72-47d8-b4e3-1f3bb3e14e50
content-length: 314
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InconsistentQuantities</Code>
    <Message>The value of Quantity and the size of Items don&apos;t match for TrustedSigners.</Message>
  </Error>
  <RequestId>8a4cfa9d-3f72-47d8-b4e3-1f3bb3e14e50</RequestId>
</ErrorResponse>
```

`400` `InconsistentQuantities`.

### CreateStreamingDistributionWithTags

This API is deprecated.

```http
POST /2020-05-31/streaming-distribution?WithTags HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 479
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: d8eba778-bcc5-4125-8488-f9acd49e4783
content-length: 324
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation CreateStreamingDistributionWithTags is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>d8eba778-bcc5-4125-8488-f9acd49e4783</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateTrustStore

Creates a trust store.

```http
POST /2020-05-31/trust-store HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 315
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 03 Dec 2026 17:02:12 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedXML</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;caCertificatesBundleSource.caCertificatesBundleS3Location.region&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z]+-){2,3}\d+</Message>
  </Error>
  <RequestId>94ae26f9-6ede-4124-8e08-0be8683105f4</RequestId>
</ErrorResponse>
```

`400` `MalformedXML`: the placeholder values failed the operation's input validation.

### CreateVpcOrigin

Create an Amazon CloudFront VPC origin.

```http
POST /2020-05-31/vpc-origin HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 344
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 6024f9d3-2199-4f82-abcf-9398cc359e88
content-length: 284
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter VpcOriginEndpointConfig Arn Invalid Format.</Message>
  </Error>
  <RequestId>6024f9d3-2199-4f82-abcf-9398cc359e88</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteAnycastIpList

Deletes an Anycast static IP list.

```http
DELETE /2020-05-31/anycast-ip-list/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: 89715499-785c-40ee-94c4-27dec145e076
content-length: 308
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DeleteAnycastIpList is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>89715499-785c-40ee-94c4-27dec145e076</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteCachePolicy

Deletes a cache policy.

```http
DELETE /2020-05-31/cache-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 95cc5870-df54-496a-bca0-9a5f70aa2d62
content-length: 271
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>95cc5870-df54-496a-bca0-9a5f70aa2d62</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteCloudFrontOriginAccessIdentity

Delete an origin access identity.

```http
DELETE /2020-05-31/origin-access-identity/cloudfront/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: fc07af70-05fe-48ed-ae3a-d99c1da53895
content-length: 311
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCloudFrontOriginAccessIdentity</Code>
    <Message>The specified CloudFront origin access identity does not exist.</Message>
  </Error>
  <RequestId>fc07af70-05fe-48ed-ae3a-d99c1da53895</RequestId>
</ErrorResponse>
```

`404` `NoSuchCloudFrontOriginAccessIdentity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteConnectionFunction

Deletes a connection function.

```http
DELETE /2020-05-31/connection-function/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: da241b74-acb4-458b-ae65-eaccf9e7c2ce
content-length: 275
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection function does not exist.</Message>
  </Error>
  <RequestId>da241b74-acb4-458b-ae65-eaccf9e7c2ce</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteConnectionGroup

Deletes a connection group.

```http
DELETE /2020-05-31/connection-group/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 32d13489-d881-4c4b-adcd-02ab3f07f116
content-length: 272
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection group does not exist.</Message>
  </Error>
  <RequestId>32d13489-d881-4c4b-adcd-02ab3f07f116</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteContinuousDeploymentPolicy

Deletes a continuous deployment policy.

```http
DELETE /2020-05-31/continuous-deployment-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 12c58359-ed69-4483-bb3a-b87561ecb66a
content-length: 295
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>12c58359-ed69-4483-bb3a-b87561ecb66a</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteDistribution

Delete a distribution.

```http
DELETE /2020-05-31/distribution/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 24b3d615-c065-408c-994f-0f549d814edc
content-length: 250
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>24b3d615-c065-408c-994f-0f549d814edc</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-deletedistribution) for a successful call.

### DeleteDistributionTenant

Deletes a distribution tenant.

```http
DELETE /2020-05-31/distribution-tenant/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: a36d3e10-e381-4dd3-a85a-75d6553ece6a
content-length: 247
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>a36d3e10-e381-4dd3-a85a-75d6553ece6a</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteFieldLevelEncryptionConfig

Remove a field-level encryption configuration.

```http
DELETE /2020-05-31/field-level-encryption/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: a5b8e1ac-8a8c-4dd7-aae2-7600ad3a25e0
content-length: 264
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionConfig</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>a5b8e1ac-8a8c-4dd7-aae2-7600ad3a25e0</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFieldLevelEncryptionProfile

Remove a field-level encryption profile.

```http
DELETE /2020-05-31/field-level-encryption-profile/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 400a0744-cb46-48e4-a643-8c8d35c833eb
content-length: 265
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionProfile</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>400a0744-cb46-48e4-a643-8c8d35c833eb</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionProfile`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFunction

Deletes a CloudFront function.

```http
DELETE /2020-05-31/function/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 795ab8eb-57a2-4531-8fa9-61703f52dc99
content-length: 295
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>795ab8eb-57a2-4531-8fa9-61703f52dc99</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteKeyGroup

Deletes a key group.

```http
DELETE /2020-05-31/key-group/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 2758e708-7827-4800-add8-4a9910a3e3b4
content-length: 265
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>The specified key group does not exist.</Message>
  </Error>
  <RequestId>2758e708-7827-4800-add8-4a9910a3e3b4</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteKeyValueStore

Specifies the key value store to delete.

```http
DELETE /2020-05-31/key-value-store/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 45c54ad0-d962-4a48-9262-7f09e86c10de
content-length: 295
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>45c54ad0-d962-4a48-9262-7f09e86c10de</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteMonitoringSubscription

Disables additional CloudWatch metrics for the specified CloudFront distribution.

```http
DELETE /2020-05-31/distributions/example/monitoring-subscription HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 572bed61-4530-4c6f-982d-168698e4f7e4
content-length: 262
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>572bed61-4530-4c6f-982d-168698e4f7e4</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteOriginAccessControl

Deletes a CloudFront origin access control.

```http
DELETE /2020-05-31/origin-access-control/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 7936268d-e857-418c-bbc7-25181a9dd407
content-length: 288
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginAccessControl</Code>
    <Message>The specified origin access control does not exist.</Message>
  </Error>
  <RequestId>7936268d-e857-418c-bbc7-25181a9dd407</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginAccessControl`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteOriginRequestPolicy

Deletes an origin request policy.

```http
DELETE /2020-05-31/origin-request-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: dcbf3eb2-a7de-46d8-8d74-9e8eaf6edba1
content-length: 288
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>dcbf3eb2-a7de-46d8-8d74-9e8eaf6edba1</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeletePublicKey

Remove a public key you previously added to CloudFront.

```http
DELETE /2020-05-31/public-key/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 1c43b80a-a789-4c72-8ee0-25f3d4db2d86
content-length: 295
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>1c43b80a-a789-4c72-8ee0-25f3d4db2d86</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteRealtimeLogConfig

Deletes a real-time log configuration.

```http
POST /2020-05-31/delete-realtime-log-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 170d38a4-f567-4a35-8f35-8aa69f4d29f6
content-length: 267
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter Name/ARN must be provided.</Message>
  </Error>
  <RequestId>170d38a4-f567-4a35-8f35-8aa69f4d29f6</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteResourcePolicy

Deletes the resource policy attached to the CloudFront resource.

```http
POST /2020-05-31/delete-resource-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 199
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<DeleteResourcePolicyRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ResourceArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</ResourceArn>
</DeleteResourcePolicyRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 8aa58424-511f-4807-9f87-3b42fcd4ab34
content-length: 308
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The specified resource type isn&apos;t valid. Specify a VPC origin and try again.</Message>
  </Error>
  <RequestId>8aa58424-511f-4807-9f87-3b42fcd4ab34</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteResponseHeadersPolicy

Deletes a response headers policy.

```http
DELETE /2020-05-31/response-headers-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: f83faad3-4d06-42b3-9338-23840d7ea4a7
content-length: 295
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>f83faad3-4d06-42b3-9338-23840d7ea4a7</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteStreamingDistribution

Delete a streaming distribution.

```http
DELETE /2020-05-31/streaming-distribution/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: 2569bb1a-711d-4215-8f9d-e195563b6fb5
content-length: 316
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DeleteStreamingDistribution is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>2569bb1a-711d-4215-8f9d-e195563b6fb5</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteTrustStore

Deletes a trust store.

```http
DELETE /2020-05-31/trust-store/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 0b536953-ab38-4d3f-b53f-ed87eff5562b
content-length: 295
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>0b536953-ab38-4d3f-b53f-ed87eff5562b</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteVpcOrigin

Delete an Amazon CloudFront VPC origin.

```http
DELETE /2020-05-31/vpc-origin/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 6eb4025d-fa32-4ce5-a1f5-178ea812892f
content-length: 247
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>6eb4025d-fa32-4ce5-a1f5-178ea812892f</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DescribeConnectionFunction

Describes a connection function.

```http
GET /2020-05-31/connection-function/example/describe HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: ECYXU4L5WMROS0
x-amzn-requestid: 3b48e9ad-e7e9-4733-afa5-a1157bca59d8
content-length: 587
date: Thu, 03 Dec 2026 17:02:12 GMT

<ConnectionFunctionSummary xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Id>cf_piEjYXEdWOt3V5HwxZEkeF7UHe0</Id>
  <ConnectionFunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </ConnectionFunctionConfig>
  <ConnectionFunctionArn>arn:aws:cloudfront::000000000000:connection-function/cf_piEjYXEdWOt3V5HwxZEkeF7UHe0</ConnectionFunctionArn>
  <Status>UNPUBLISHED</Status>
  <Stage>DEVELOPMENT</Stage>
  <CreatedTime>2026-12-03T17:02:12.781894Z</CreatedTime>
  <LastModifiedTime>2026-12-03T17:02:12.781894Z</LastModifiedTime>
</ConnectionFunctionSummary>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeFunction

Gets configuration information and metadata about a CloudFront function, but not the function's code.

```http
GET /2020-05-31/function/example/describe HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: EBGJKSXZRLFO82
x-amzn-requestid: 0dfd9d0d-c4e0-453b-b9a7-88852c53d6ed
content-length: 491
date: Thu, 03 Dec 2026 17:02:12 GMT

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
    <CreatedTime>2026-12-03T17:02:12.812399Z</CreatedTime>
    <LastModifiedTime>2026-12-03T17:02:12.812399Z</LastModifiedTime>
  </FunctionMetadata>
</FunctionSummary>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeKeyValueStore

Specifies the key value store and its configuration.

```http
GET /2020-05-31/key-value-store/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: EYLSXCQ2K5B7H2
x-amzn-requestid: 01e6f992-b03d-4f5f-ba93-1c0e2566190b
content-length: 359
date: Thu, 03 Dec 2026 17:02:12 GMT

<KeyValueStore xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Id>69b82ebc-9223-4300-80d2-9eb57de1d510</Id>
  <Comment></Comment>
  <ARN>arn:aws:cloudfront::000000000000:key-value-store/69b82ebc-9223-4300-80d2-9eb57de1d510</ARN>
  <Status>PROVISIONING</Status>
  <LastModifiedTime>2026-12-03T17:02:12.83039Z</LastModifiedTime>
</KeyValueStore>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisassociateDistributionTenantWebACL

Disassociates a distribution tenant from the WAF web ACL.

```http
PUT /2020-05-31/distribution-tenant/example/disassociate-web-acl HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: b3987ebc-d2e0-4e87-8e87-bc517d0c561f
content-length: 247
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>b3987ebc-d2e0-4e87-8e87-bc517d0c561f</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DisassociateDistributionWebACL

Disassociates a distribution from the WAF web ACL.

```http
PUT /2020-05-31/distribution/example/disassociate-web-acl HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 7063d363-8b33-4e05-a400-ef33ced23eff
content-length: 295
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>7063d363-8b33-4e05-a400-ef33ced23eff</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### GetAnycastIpList

Gets an Anycast static IP list.

```http
GET /2020-05-31/anycast-ip-list/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: c0b414d1-1bb4-4e0e-b376-de6c520a5bcf
content-length: 247
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>c0b414d1-1bb4-4e0e-b376-de6c520a5bcf</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### GetCachePolicy

Gets a cache policy, including the following metadata: The policy's identifier.

```http
GET /2020-05-31/cache-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 4b77e93e-e420-4e8c-b1a3-3f2a740d175d
content-length: 271
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>4b77e93e-e420-4e8c-b1a3-3f2a740d175d</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCachePolicyConfig

Gets a cache policy configuration.

```http
GET /2020-05-31/cache-policy/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 24744e16-1fdc-450d-89d8-fd2e5cd6eef0
content-length: 271
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>24744e16-1fdc-450d-89d8-fd2e5cd6eef0</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCloudFrontOriginAccessIdentity

Get the information about an origin access identity.

```http
GET /2020-05-31/origin-access-identity/cloudfront/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 196e8d9a-377c-4f75-8f7d-1c958f9af18f
content-length: 311
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCloudFrontOriginAccessIdentity</Code>
    <Message>The specified CloudFront origin access identity does not exist.</Message>
  </Error>
  <RequestId>196e8d9a-377c-4f75-8f7d-1c958f9af18f</RequestId>
</ErrorResponse>
```

`404` `NoSuchCloudFrontOriginAccessIdentity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCloudFrontOriginAccessIdentityConfig

Get the configuration information about an origin access identity.

```http
GET /2020-05-31/origin-access-identity/cloudfront/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 3d1020bb-e511-43fe-a378-6a3e593e64c5
content-length: 311
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCloudFrontOriginAccessIdentity</Code>
    <Message>The specified CloudFront origin access identity does not exist.</Message>
  </Error>
  <RequestId>3d1020bb-e511-43fe-a378-6a3e593e64c5</RequestId>
</ErrorResponse>
```

`404` `NoSuchCloudFrontOriginAccessIdentity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetConnectionFunction

Gets a connection function.

```http
GET /2020-05-31/connection-function/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/octet-stream
etag: ECYXU4L5WMROS0
x-amzn-requestid: 08ecb2ef-7cbc-47e3-92f6-053c873ad4f8
content-length: 7
date: Thu, 03 Dec 2026 17:02:12 GMT

example
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetConnectionGroup

Gets information about a connection group.

```http
GET /2020-05-31/connection-group/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: E6H4JYSSM0V9M3
x-amzn-requestid: bd5c8504-2173-47ed-b431-15e3c4ec4fc1
content-length: 544
date: Thu, 03 Dec 2026 17:02:12 GMT

<ConnectionGroup xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>cg_Et1hiHuWJYrZgUp6E9lnB1t1rNE</Id>
  <Name>example</Name>
  <Arn>arn:aws:cloudfront::000000000000:connection-group/cg_Et1hiHuWJYrZgUp6E9lnB1t1rNE</Arn>
  <CreatedTime>2026-12-03T17:02:12.78513Z</CreatedTime>
  <LastModifiedTime>2026-12-03T17:02:12.78513Z</LastModifiedTime>
  <Tags>
    <Items></Items>
  </Tags>
  <Ipv6Enabled>true</Ipv6Enabled>
  <RoutingEndpoint>127.0.0.1:34945</RoutingEndpoint>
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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: fc374b5c-9c2c-4c7f-ba16-7c8c964b3bfd
content-length: 272
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection group does not exist.</Message>
  </Error>
  <RequestId>fc374b5c-9c2c-4c7f-ba16-7c8c964b3bfd</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetContinuousDeploymentPolicy

Gets a continuous deployment policy, including metadata (the policy's identifier and the date and time when the policy was last modified).

```http
GET /2020-05-31/continuous-deployment-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: c939005b-adcd-4652-9e92-5b4fef6a3fe3
content-length: 302
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchContinuousDeploymentPolicy</Code>
    <Message>The specified continuous deployment policy does not exist.</Message>
  </Error>
  <RequestId>c939005b-adcd-4652-9e92-5b4fef6a3fe3</RequestId>
</ErrorResponse>
```

`404` `NoSuchContinuousDeploymentPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetContinuousDeploymentPolicyConfig

Gets configuration information about a continuous deployment policy.

```http
GET /2020-05-31/continuous-deployment-policy/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: f7a17b87-be8d-4975-aa3a-f348a163c01e
content-length: 302
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchContinuousDeploymentPolicy</Code>
    <Message>The specified continuous deployment policy does not exist.</Message>
  </Error>
  <RequestId>f7a17b87-be8d-4975-aa3a-f348a163c01e</RequestId>
</ErrorResponse>
```

`404` `NoSuchContinuousDeploymentPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDistribution

Get the information about a distribution.

```http
GET /2020-05-31/distribution/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 3f42aa3a-0a8d-491a-bace-ca4208e81ad5
content-length: 250
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>3f42aa3a-0a8d-491a-bace-ca4208e81ad5</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#2-getdistribution) for a successful call.

### GetDistributionConfig

Get the configuration information about a distribution.

```http
GET /2020-05-31/distribution/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 932c605a-6a76-4a11-bf3a-844bbe5051c0
content-length: 250
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>932c605a-6a76-4a11-bf3a-844bbe5051c0</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-getdistributionconfig) for a successful call.

### GetDistributionTenant

Gets information about a distribution tenant.

```http
GET /2020-05-31/distribution-tenant/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: fb1ad423-4922-4267-8d94-ad029906a4e0
content-length: 279
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution tenant doesn&apos;t exist.</Message>
  </Error>
  <RequestId>fb1ad423-4922-4267-8d94-ad029906a4e0</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDistributionTenantByDomain

Gets information about a distribution tenant by the associated domain.

```http
GET /2020-05-31/distribution-tenant?domain=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: bcb22e8c-a298-480e-a5b5-707613faa247
content-length: 279
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution tenant doesn&apos;t exist.</Message>
  </Error>
  <RequestId>bcb22e8c-a298-480e-a5b5-707613faa247</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFieldLevelEncryption

Get the field-level encryption configuration information.

```http
GET /2020-05-31/field-level-encryption/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: c05468f3-8d2b-4619-8178-e63b8ef2877a
content-length: 303
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionConfig</Code>
    <Message>The specified field level encryption config does not exist.</Message>
  </Error>
  <RequestId>c05468f3-8d2b-4619-8178-e63b8ef2877a</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFieldLevelEncryptionConfig

Get the field-level encryption configuration information.

```http
GET /2020-05-31/field-level-encryption/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 0a841bab-531d-4a3a-b50d-401a8cae6076
content-length: 264
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionConfig</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>0a841bab-531d-4a3a-b50d-401a8cae6076</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFieldLevelEncryptionProfile

Get the field-level encryption profile information.

```http
GET /2020-05-31/field-level-encryption-profile/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: a49cb0cf-7411-4c07-a436-13b14b33505c
content-length: 265
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionProfile</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>a49cb0cf-7411-4c07-a436-13b14b33505c</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionProfile`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFieldLevelEncryptionProfileConfig

Get the field-level encryption profile configuration information.

```http
GET /2020-05-31/field-level-encryption-profile/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 318e92d3-c47b-46cf-bebf-2e2436c2b75f
content-length: 265
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionProfile</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>318e92d3-c47b-46cf-bebf-2e2436c2b75f</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionProfile`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFunction

Gets the code of a CloudFront function.

```http
GET /2020-05-31/function/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/octet-stream
etag: EBGJKSXZRLFO82
x-amzn-requestid: ebbff6bc-1f4e-49f8-ad84-4692d8353a7c
content-length: 7
date: Thu, 03 Dec 2026 17:02:12 GMT

example
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetInvalidation

Get the information about an invalidation.

```http
GET /2020-05-31/distribution/example/invalidation/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 2a5ecc48-85e9-4e08-b883-6d947cfd4812
content-length: 262
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>2a5ecc48-85e9-4e08-b883-6d947cfd4812</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetInvalidationForDistributionTenant

Gets information about a specific invalidation for a distribution tenant.

```http
GET /2020-05-31/distribution-tenant/example/invalidation/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: f1f36813-2d52-4779-8105-7881fb585a27
content-length: 264
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>DistributionTenantId format is invalid</Message>
  </Error>
  <RequestId>f1f36813-2d52-4779-8105-7881fb585a27</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetKeyGroup

Gets a key group, including the date and time when the key group was last modified.

```http
GET /2020-05-31/key-group/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: f50ebdf0-6182-4c3b-9e8d-7f70577824fe
content-length: 246
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>f50ebdf0-6182-4c3b-9e8d-7f70577824fe</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetKeyGroupConfig

Gets a key group configuration.

```http
GET /2020-05-31/key-group/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 16d31839-db81-497a-8b6f-89d2e3e80b51
content-length: 265
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>The specified key group does not exist.</Message>
  </Error>
  <RequestId>16d31839-db81-497a-8b6f-89d2e3e80b51</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetManagedCertificateDetails

Gets details about the CloudFront managed ACM certificate.

```http
GET /2020-05-31/managed-certificate/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: d385c4d8-3de7-4be5-836d-5ecb9126b7ee
content-length: 279
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution tenant doesn&apos;t exist.</Message>
  </Error>
  <RequestId>d385c4d8-3de7-4be5-836d-5ecb9126b7ee</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetMonitoringSubscription

Gets information about whether additional CloudWatch metrics are enabled for the specified CloudFront distribution.

```http
GET /2020-05-31/distributions/example/monitoring-subscription HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 78ae9343-2b1c-4727-9993-84f7e66833dc
content-length: 262
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>78ae9343-2b1c-4727-9993-84f7e66833dc</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOriginAccessControl

Gets a CloudFront origin access control, including its unique identifier.

```http
GET /2020-05-31/origin-access-control/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: bc5cbc69-c09f-47d6-9295-b3091a6a812b
content-length: 288
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginAccessControl</Code>
    <Message>The specified origin access control does not exist.</Message>
  </Error>
  <RequestId>bc5cbc69-c09f-47d6-9295-b3091a6a812b</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginAccessControl`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOriginAccessControlConfig

Gets a CloudFront origin access control configuration.

```http
GET /2020-05-31/origin-access-control/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: bd0525e8-cf39-4d2f-9895-ff0817423254
content-length: 288
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginAccessControl</Code>
    <Message>The specified origin access control does not exist.</Message>
  </Error>
  <RequestId>bd0525e8-cf39-4d2f-9895-ff0817423254</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginAccessControl`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOriginRequestPolicy

Gets an origin request policy, including the following metadata: The policy's identifier.

```http
GET /2020-05-31/origin-request-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 03d8bbd8-e4c7-46f0-a4c4-295d8bcd20e0
content-length: 288
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>03d8bbd8-e4c7-46f0-a4c4-295d8bcd20e0</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOriginRequestPolicyConfig

Gets an origin request policy configuration.

```http
GET /2020-05-31/origin-request-policy/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: bdaf045c-8db8-47b9-88a8-330dd826872e
content-length: 288
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>bdaf045c-8db8-47b9-88a8-330dd826872e</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetPublicKey

Gets a public key.

```http
GET /2020-05-31/public-key/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: ebffae65-5306-49ea-a0ce-27e449b100af
content-length: 278
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchPublicKey</Code>
    <Message>The specified CloudFront public key does not exist.</Message>
  </Error>
  <RequestId>ebffae65-5306-49ea-a0ce-27e449b100af</RequestId>
</ErrorResponse>
```

`404` `NoSuchPublicKey`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetPublicKeyConfig

Gets a public key configuration.

```http
GET /2020-05-31/public-key/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: cd943deb-255a-4a07-84cb-75fe5b239414
content-length: 278
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchPublicKey</Code>
    <Message>The specified CloudFront public key does not exist.</Message>
  </Error>
  <RequestId>cd943deb-255a-4a07-84cb-75fe5b239414</RequestId>
</ErrorResponse>
```

`404` `NoSuchPublicKey`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRealtimeLogConfig

Gets a real-time log configuration.

```http
POST /2020-05-31/get-realtime-log-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 452f59e5-0694-4bfb-9d01-dfdd4eb890c0
content-length: 267
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter Name/ARN must be provided.</Message>
  </Error>
  <RequestId>452f59e5-0694-4bfb-9d01-dfdd4eb890c0</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### GetResourcePolicy

Retrieves the resource policy for the specified CloudFront resource that you own and have shared.

```http
POST /2020-05-31/get-resource-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<GetResourcePolicyRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ResourceArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</ResourceArn>
</GetResourcePolicyRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 25415bc1-e9c1-4387-9e86-160790de1267
content-length: 300
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The ResourceArn parameter is required. Specify a valid ARN and try again.</Message>
  </Error>
  <RequestId>25415bc1-e9c1-4387-9e86-160790de1267</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### GetResponseHeadersPolicy

Gets a response headers policy, including metadata (the policy's identifier and the date and time when the policy was last modified).

```http
GET /2020-05-31/response-headers-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: ce0e732a-5dfa-49c9-80e4-2c8a2b90959e
content-length: 259
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResponseHeadersPolicy</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>ce0e732a-5dfa-49c9-80e4-2c8a2b90959e</RequestId>
</ErrorResponse>
```

`404` `NoSuchResponseHeadersPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResponseHeadersPolicyConfig

Gets a response headers policy configuration.

```http
GET /2020-05-31/response-headers-policy/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 421155b1-5c3b-4149-ae0f-ba6e84cfedb3
content-length: 259
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResponseHeadersPolicy</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>421155b1-5c3b-4149-ae0f-ba6e84cfedb3</RequestId>
</ErrorResponse>
```

`404` `NoSuchResponseHeadersPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetStreamingDistribution

Gets information about a specified RTMP distribution, including the distribution configuration.

```http
GET /2020-05-31/streaming-distribution/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 64e27161-bf0d-4f59-9e03-95c4c296dc39
content-length: 291
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchStreamingDistribution</Code>
    <Message>The specified streaming distribution does not exist.</Message>
  </Error>
  <RequestId>64e27161-bf0d-4f59-9e03-95c4c296dc39</RequestId>
</ErrorResponse>
```

`404` `NoSuchStreamingDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetStreamingDistributionConfig

Get the configuration information about a streaming distribution.

```http
GET /2020-05-31/streaming-distribution/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: 4cad7f41-0650-43d9-b994-f8181f3ce7b7
content-length: 319
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation GetStreamingDistributionConfig is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>4cad7f41-0650-43d9-b994-f8181f3ce7b7</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetTrustStore

Gets a trust store.

```http
GET /2020-05-31/trust-store/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 5576a5a7-0de0-4899-b626-8ee909bd307b
content-length: 267
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified trust store does not exist.</Message>
  </Error>
  <RequestId>5576a5a7-0de0-4899-b626-8ee909bd307b</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetVpcOrigin

Get the details of an Amazon CloudFront VPC origin.

```http
GET /2020-05-31/vpc-origin/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 63ac1b38-9969-46a4-bb7b-4b1a68de5065
content-length: 247
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>63ac1b38-9969-46a4-bb7b-4b1a68de5065</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListAnycastIpLists

Lists your Anycast static IP lists.

```http
GET /2020-05-31/anycast-ip-list HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 8725617f-5426-40c5-80ca-9f53de0ace61
content-length: 217
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 1d69d6d0-5fdb-4fe1-883b-c1fca47cf8ba
content-length: 15680
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 04f89b20-9f62-406b-a7a7-c2922c3deb95
content-length: 470
date: Thu, 03 Dec 2026 17:02:12 GMT

<CloudFrontOriginAccessIdentityList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>200</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>1</Quantity>
  <Items>
    <CloudFrontOriginAccessIdentitySummary>
      <Id>E2PYSI4346DFP3</Id>
      <S3CanonicalUserId>657eecdd3cb13d09c2d326e0055bdef68621a03fe0bbdb7b8e1f7555983aa92f</S3CanonicalUserId>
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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: 7a4a32a3-c87a-4821-922c-91afe9192da5
content-length: 311
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation ListConflictingAliases is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>7a4a32a3-c87a-4821-922c-91afe9192da5</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListConnectionFunctions

Lists connection functions.

```http
POST /2020-05-31/connection-functions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: d41ba792-ad29-42f3-ad04-8738860c8bd0
content-length: 693
date: Thu, 03 Dec 2026 17:02:12 GMT

<ListConnectionFunctionsResult xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ConnectionFunctions>
    <ConnectionFunctionSummary>
      <Name>example</Name>
      <Id>cf_piEjYXEdWOt3V5HwxZEkeF7UHe0</Id>
      <ConnectionFunctionConfig>
        <Comment>example</Comment>
        <Runtime>cloudfront-js-1.0</Runtime>
      </ConnectionFunctionConfig>
      <ConnectionFunctionArn>arn:aws:cloudfront::000000000000:connection-function/cf_piEjYXEdWOt3V5HwxZEkeF7UHe0</ConnectionFunctionArn>
      <Status>UNPUBLISHED</Status>
      <Stage>DEVELOPMENT</Stage>
      <CreatedTime>2026-12-03T17:02:12.781894Z</CreatedTime>
      <LastModifiedTime>2026-12-03T17:02:12.781894Z</LastModifiedTime>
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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 047c88aa-8fe0-4c42-97c6-c837519f7507
content-length: 620
date: Thu, 03 Dec 2026 17:02:12 GMT

<ListConnectionGroupsResult xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ConnectionGroups>
    <ConnectionGroupSummary>
      <Id>cg_Et1hiHuWJYrZgUp6E9lnB1t1rNE</Id>
      <Name>example</Name>
      <Arn>arn:aws:cloudfront::000000000000:connection-group/cg_Et1hiHuWJYrZgUp6E9lnB1t1rNE</Arn>
      <RoutingEndpoint>127.0.0.1:34945</RoutingEndpoint>
      <CreatedTime>2026-12-03T17:02:12.78513Z</CreatedTime>
      <LastModifiedTime>2026-12-03T17:02:12.78513Z</LastModifiedTime>
      <ETag>E6H4JYSSM0V9M3</ETag>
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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: e700b997-45f4-478d-8532-3f5d6d6362b1
content-length: 167
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 48338044-c72c-4680-bcee-9ab35af82418
content-length: 168
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 63774026-22aa-4253-9b19-3d51e39dc1d6
content-length: 272
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Exactly one customization filter must be set.</Message>
  </Error>
  <RequestId>63774026-22aa-4253-9b19-3d51e39dc1d6</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListDistributions

List CloudFront distributions.

```http
GET /2020-05-31/distribution HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: b754ebcf-65f1-4c87-bd96-42f3e7b49ef7
content-length: 2496
date: Thu, 03 Dec 2026 17:02:12 GMT

<DistributionList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>100</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>1</Quantity>
  <Items>
    <DistributionSummary>
      <Id>E4AYVCA75565A1</Id>
      <ARN>arn:aws:cloudfront::000000000000:distribution/E4AYVCA75565A1</ARN>
      <ETag>EL5IEV4XSX49D3</ETag>
      <Status>InProgress</Status>
      <LastModifiedTime>2026-12-03T17:02:12.793364Z</LastModifiedTime>
      <DomainName>127.0.0.1:36783</DomainName>
      <Aliases>
        <Quantity>0</Quantity>
      </Aliases>
      <Origins>
        <Quantity>1</Quantity>
        <Items>
          <Origin>
… (84 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListDistributionsByAnycastIpListId

Lists the distributions in your account that are associated with the specified AnycastIpListId.

```http
GET /2020-05-31/distributionsByAnycastIpListId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: c7c20b3f-18af-4c67-b0af-f7c865296ff8
content-length: 323
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation ListDistributionsByAnycastIpListId is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>c7c20b3f-18af-4c67-b0af-f7c865296ff8</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListDistributionsByCachePolicyId

Gets a list of distribution IDs for distributions that have a cache behavior that's associated with the specified cache policy.

```http
GET /2020-05-31/distributionsByCachePolicyId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: f40107b0-ab9c-4bf5-b4bd-7612868add00
content-length: 271
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>f40107b0-ab9c-4bf5-b4bd-7612868add00</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByConnectionFunction

Lists distributions by connection function.

```http
GET /2020-05-31/distributionsByConnectionFunction?ConnectionFunctionIdentifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: b018bada-ed7f-421a-997f-0d96439f17a8
content-length: 188
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: e2e8047b-bedb-4f0b-8f19-6b2c7e85d887
content-length: 2496
date: Thu, 03 Dec 2026 17:02:12 GMT

<DistributionList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>100</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>1</Quantity>
  <Items>
    <DistributionSummary>
      <Id>E4AYVCA75565A1</Id>
      <ARN>arn:aws:cloudfront::000000000000:distribution/E4AYVCA75565A1</ARN>
      <ETag>EL5IEV4XSX49D3</ETag>
      <Status>InProgress</Status>
      <LastModifiedTime>2026-12-03T17:02:12.793364Z</LastModifiedTime>
      <DomainName>127.0.0.1:36783</DomainName>
      <Aliases>
        <Quantity>0</Quantity>
      </Aliases>
      <Origins>
        <Quantity>1</Quantity>
        <Items>
          <Origin>
… (84 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListDistributionsByKeyGroup

Gets a list of distribution IDs for distributions that have a cache behavior that references the specified key group.

```http
GET /2020-05-31/distributionsByKeyGroupId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 0a23eea0-3b8b-48c7-842d-b13d87ba1b9a
content-length: 265
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>The specified key group does not exist.</Message>
  </Error>
  <RequestId>0a23eea0-3b8b-48c7-842d-b13d87ba1b9a</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByOriginRequestPolicyId

Gets a list of distribution IDs for distributions that have a cache behavior that's associated with the specified origin request policy.

```http
GET /2020-05-31/distributionsByOriginRequestPolicyId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 9e3b5c49-851f-4384-a4bc-ef4d10af4fc0
content-length: 288
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>9e3b5c49-851f-4384-a4bc-ef4d10af4fc0</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByOwnedResource

Lists the CloudFront distributions that are associated with the specified resource that you own.

```http
GET /2020-05-31/distributionsByOwnedResource/arn%3Aaws%3Acloudfront%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 24738f37-e6d3-4145-a7da-f3d6466833c2
content-length: 336
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Resource has invalid syntax: invalid resource type: arn:aws:cloudfront:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>24738f37-e6d3-4145-a7da-f3d6466833c2</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListDistributionsByRealtimeLogConfig

Gets a list of distributions that have a cache behavior that's associated with the specified real-time log configuration.

```http
POST /2020-05-31/distributionsByRealtimeLogConfig HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 6fd42ab6-76b7-472b-a92a-96420cebe60b
content-length: 256
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Name or ARN must be provided.</Message>
  </Error>
  <RequestId>6fd42ab6-76b7-472b-a92a-96420cebe60b</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListDistributionsByResponseHeadersPolicyId

Gets a list of distribution IDs for distributions that have a cache behavior that's associated with the specified response headers policy.

```http
GET /2020-05-31/distributionsByResponseHeadersPolicyId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 9a7daac9-0367-466e-8ad7-4cc88efb96a9
content-length: 292
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResponseHeadersPolicy</Code>
    <Message>The specified response headers policy does not exist.</Message>
  </Error>
  <RequestId>9a7daac9-0367-466e-8ad7-4cc88efb96a9</RequestId>
</ErrorResponse>
```

`404` `NoSuchResponseHeadersPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByTrustStore

Lists distributions by trust store.

```http
GET /2020-05-31/distributionsByTrustStore?TrustStoreIdentifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 168f5ce7-402e-43e3-965e-84055af2162b
content-length: 267
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified trust store does not exist.</Message>
  </Error>
  <RequestId>168f5ce7-402e-43e3-965e-84055af2162b</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByVpcOriginId

List CloudFront distributions by their VPC origin ID.

```http
GET /2020-05-31/distributionsByVpcOriginId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 5ff50daa-c022-423d-87e3-7b12c6769a52
content-length: 256
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>VpcOriginId format is invalid</Message>
  </Error>
  <RequestId>5ff50daa-c022-423d-87e3-7b12c6769a52</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListDistributionsByWebACLId

List the distributions that are associated with a specified WAF web ACL.

```http
GET /2020-05-31/distributionsByWebACLId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 9fc00a6f-500d-4fb7-87f7-47865c575af9
content-length: 188
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Content-Length: 204
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<ListDomainConflictsRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Domain>example</Domain>
  <DomainControlValidationResource></DomainControlValidationResource>
</ListDomainConflictsRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 3b6f8a75-cecf-4559-b2b8-632a852aa2db
content-length: 352
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>DomainControlValidationResource must specify either DistributionId or DistributionTenantId, but not both in the same request.</Message>
  </Error>
  <RequestId>3b6f8a75-cecf-4559-b2b8-632a852aa2db</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListFieldLevelEncryptionConfigs

List all field-level encryption configurations that have been created in CloudFront for this account.

```http
GET /2020-05-31/field-level-encryption HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: e2cc4dfe-320b-4c54-9ca6-13f54772d5ca
content-length: 155
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: d7e048f8-f6e0-4603-bb21-c297f31bac0a
content-length: 169
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 117c9614-b793-405f-ab2d-1a5e846a485f
content-length: 581
date: Thu, 03 Dec 2026 17:02:12 GMT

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
        <CreatedTime>2026-12-03T17:02:12.812399Z</CreatedTime>
        <LastModifiedTime>2026-12-03T17:02:12.812399Z</LastModifiedTime>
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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: b88e380d-138e-47c0-abff-86b71510e614
content-length: 262
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>b88e380d-138e-47c0-abff-86b71510e614</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListInvalidationsForDistributionTenant

Lists the invalidations for a distribution tenant.

```http
GET /2020-05-31/distribution-tenant/example/invalidation HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 3711a91d-a36c-4290-8955-48c39b873ca2
content-length: 247
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>3711a91d-a36c-4290-8955-48c39b873ca2</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListKeyGroups

Gets a list of key groups.

```http
GET /2020-05-31/key-group HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 774dbe48-4f69-4350-8dbd-c58704625a3c
content-length: 131
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 7e80c5e1-7fa2-409b-aaa6-8b9f1254206f
content-length: 459
date: Thu, 03 Dec 2026 17:02:12 GMT

<KeyValueStoreList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>100</MaxItems>
  <Quantity>1</Quantity>
  <Items>
    <KeyValueStore>
      <Name>example</Name>
      <Id>69b82ebc-9223-4300-80d2-9eb57de1d510</Id>
      <Comment></Comment>
      <ARN>arn:aws:cloudfront::000000000000:key-value-store/69b82ebc-9223-4300-80d2-9eb57de1d510</ARN>
      <Status>PROVISIONING</Status>
      <LastModifiedTime>2026-12-03T17:02:12.83039Z</LastModifiedTime>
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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 1a546600-6b54-45b5-9216-9b7e32670b3c
content-length: 489
date: Thu, 03 Dec 2026 17:02:12 GMT

<OriginAccessControlList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>200</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>1</Quantity>
  <Items>
    <OriginAccessControlSummary>
      <Id>EYC2UPI9WGYGM3</Id>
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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: efffdea0-664f-4ecb-8a8d-8e897ebb51f2
content-length: 6736
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 909bd829-124e-4076-ab24-591ed02ff5d8
content-length: 133
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 0d9bb19c-e30a-43cb-9061-0194920d78fe
content-length: 185
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: a182a578-7a84-4a9b-b418-a765f480d1a1
content-length: 7162
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: d1c97345-4864-40bd-bb48-a1d528ab7b8c
content-length: 206
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: c52ab2f1-e3dc-4c32-acf6-ef30c475df19
content-length: 450
date: Thu, 03 Dec 2026 17:02:12 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationException</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resource&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws(-[a-z]+)*:cloudfront::[0-9]{12}:</Message>
  </Error>
  <RequestId>c52ab2f1-e3dc-4c32-acf6-ef30c475df19</RequestId>
</ErrorResponse>
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### ListTrustStores

Lists trust stores.

```http
POST /2020-05-31/trust-stores HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 87644aed-90cb-4da4-96ce-7f84beec7dd7
content-length: 136
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 737729dc-19d7-41fa-ab02-6e5fee7ff9d1
content-length: 182
date: Thu, 03 Dec 2026 17:02:12 GMT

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
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: c57d9ce3-2f72-4e87-b4af-6004cbe4704c
content-length: 275
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection function does not exist.</Message>
  </Error>
  <RequestId>c57d9ce3-2f72-4e87-b4af-6004cbe4704c</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### PublishFunction

Publishes a CloudFront function by copying the function code from the DEVELOPMENT stage to LIVE.

```http
POST /2020-05-31/function/example/publish HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 1f6aefcc-603f-42a9-a7cf-567d93ad51cf
content-length: 295
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>1f6aefcc-603f-42a9-a7cf-567d93ad51cf</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### PutResourcePolicy

Creates a resource control policy for a given CloudFront resource.

```http
POST /2020-05-31/put-resource-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 233
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<PutResourcePolicyRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ResourceArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</ResourceArn>
  <PolicyDocument>example</PolicyDocument>
</PutResourcePolicyRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: a2349556-5d28-4e87-98a4-03b380ca45db
content-length: 308
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The specified resource type isn&apos;t valid. Specify a VPC origin and try again.</Message>
  </Error>
  <RequestId>a2349556-5d28-4e87-98a4-03b380ca45db</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### TagResource

Add tags to a CloudFront resource.

```http
POST /2020-05-31/tagging?Operation=Tag&Resource=example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<Tags xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/"></Tags>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 21e39001-a872-42b7-b19b-98c2d056be61
content-length: 450
date: Thu, 03 Dec 2026 17:02:12 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationException</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resource&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws(-[a-z]+)*:cloudfront::[0-9]{12}:</Message>
  </Error>
  <RequestId>21e39001-a872-42b7-b19b-98c2d056be61</RequestId>
</ErrorResponse>
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### TestConnectionFunction

Tests a connection function.

```http
POST /2020-05-31/connection-function/example/test HTTP/1.1
Content-Type: application/xml
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 168
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<TestConnectionFunctionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ConnectionObject>ZXhhbXBsZQ==</ConnectionObject>
</TestConnectionFunctionRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: ac4100ee-3720-483e-9b71-ff56509c6b4d
content-length: 275
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection function does not exist.</Message>
  </Error>
  <RequestId>ac4100ee-3720-483e-9b71-ff56509c6b4d</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TestFunction

Tests a CloudFront function.

```http
POST /2020-05-31/function/example/test HTTP/1.1
Content-Type: application/xml
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<TestFunctionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <EventObject>ZXhhbXBsZQ==</EventObject>
</TestFunctionRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: b3f4a8d6-9d45-4970-bdfa-6819adab39b5
content-length: 295
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>b3f4a8d6-9d45-4970-bdfa-6819adab39b5</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UntagResource

Remove tags from a CloudFront resource.

```http
POST /2020-05-31/tagging?Operation=Untag&Resource=example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<TagKeys xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/"></TagKeys>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: cbefedbd-f3ab-4d65-a876-56246df1c93f
content-length: 450
date: Thu, 03 Dec 2026 17:02:12 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationException</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resource&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws(-[a-z]+)*:cloudfront::[0-9]{12}:</Message>
  </Error>
  <RequestId>cbefedbd-f3ab-4d65-a876-56246df1c93f</RequestId>
</ErrorResponse>
```

`400` `ValidationException`: the placeholder values failed the operation's input validation.

### UpdateAnycastIpList

Updates an Anycast static IP list.

```http
PUT /2020-05-31/anycast-ip-list/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170212Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: d0de350e-68f5-4eeb-9184-bd7e7719a535
content-length: 247
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>d0de350e-68f5-4eeb-9184-bd7e7719a535</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### UpdateCachePolicy

Updates a cache policy configuration.

```http
PUT /2020-05-31/cache-policy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CachePolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <MinTTL>1</MinTTL>
</CachePolicyConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: a30c4620-b70e-4037-a771-891a2c519049
content-length: 271
date: Thu, 03 Dec 2026 17:02:12 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>a30c4620-b70e-4037-a771-891a2c519049</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateCloudFrontOriginAccessIdentity

Update an origin access identity.

```http
PUT /2020-05-31/origin-access-identity/cloudfront/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 201
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CloudFrontOriginAccessIdentityConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Comment>example</Comment>
</CloudFrontOriginAccessIdentityConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: c6c41e02-247e-4bb6-8469-c1607ec4d070
content-length: 311
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCloudFrontOriginAccessIdentity</Code>
    <Message>The specified CloudFront origin access identity does not exist.</Message>
  </Error>
  <RequestId>c6c41e02-247e-4bb6-8469-c1607ec4d070</RequestId>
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
X-Amz-Date: 20261203T170213Z
Content-Length: 299
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<UpdateConnectionFunctionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ConnectionFunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </ConnectionFunctionConfig>
  <ConnectionFunctionCode>ZXhhbXBsZQ==</ConnectionFunctionCode>
</UpdateConnectionFunctionRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 22cffc99-7ae4-4da4-bcdd-b137544f45f3
content-length: 275
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection function does not exist.</Message>
  </Error>
  <RequestId>22cffc99-7ae4-4da4-bcdd-b137544f45f3</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateConnectionGroup

Updates a connection group.

```http
PUT /2020-05-31/connection-group/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: a262adcc-ddf4-4247-a2c1-7c0553c1232f
content-length: 272
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection group does not exist.</Message>
  </Error>
  <RequestId>a262adcc-ddf4-4247-a2c1-7c0553c1232f</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateContinuousDeploymentPolicy

Updates a continuous deployment policy.

```http
PUT /2020-05-31/continuous-deployment-policy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 230
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: e4296c12-356b-4a48-b730-74bb09ee6a49
content-length: 302
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchContinuousDeploymentPolicy</Code>
    <Message>The specified continuous deployment policy does not exist.</Message>
  </Error>
  <RequestId>e4296c12-356b-4a48-b730-74bb09ee6a49</RequestId>
</ErrorResponse>
```

`404` `NoSuchContinuousDeploymentPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDistribution

Updates the configuration for a CloudFront distribution.

```http
PUT /2020-05-31/distribution/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 449
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 7ffc8f00-6f82-41fa-9233-e712cba2951e
content-length: 250
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>7ffc8f00-6f82-41fa-9233-e712cba2951e</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-updatedistribution) for a successful call.

### UpdateDistributionTenant

Updates a distribution tenant.

```http
PUT /2020-05-31/distribution-tenant/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: cf13d5e9-a68a-4c55-ad5d-d9139f4ce0ab
content-length: 247
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>cf13d5e9-a68a-4c55-ad5d-d9139f4ce0ab</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### UpdateDistributionWithStagingConfig

Copies the staging distribution's configuration to its corresponding primary distribution.

```http
PUT /2020-05-31/distribution/example/promote-staging-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: bf59b3d5-4c32-4ccf-8785-c0a075710e77
content-length: 250
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>bf59b3d5-4c32-4ccf-8785-c0a075710e77</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDomainAssociation

We recommend that you use the UpdateDomainAssociation API operation to move a domain association, as it supports both standard distributions and distribution tenants.

```http
POST /2020-05-31/domain-association HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 178
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<UpdateDomainAssociationRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Domain>example</Domain>
  <TargetResource></TargetResource>
</UpdateDomainAssociationRequest>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: a92766e2-5f44-404f-85d9-1a3fc8a1b930
content-length: 312
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation UpdateDomainAssociation is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>a92766e2-5f44-404f-85d9-1a3fc8a1b930</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateFieldLevelEncryptionConfig

Update a field-level encryption configuration.

```http
PUT /2020-05-31/field-level-encryption/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<FieldLevelEncryptionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
</FieldLevelEncryptionConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: fb183f71-e135-46b4-a97f-582c4ba4fc99
content-length: 264
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionConfig</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>fb183f71-e135-46b4-a97f-582c4ba4fc99</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateFieldLevelEncryptionProfile

Update a field-level encryption profile.

```http
PUT /2020-05-31/field-level-encryption-profile/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 252
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: bb93630b-500d-4fa3-aed3-9540b8022c9b
content-length: 265
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionProfile</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>bb93630b-500d-4fa3-aed3-9540b8022c9b</RequestId>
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
X-Amz-Date: 20261203T170213Z
Content-Length: 239
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 88ac4d7f-ef71-47c4-a745-a902cb0225ef
content-length: 295
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>88ac4d7f-ef71-47c4-a745-a902cb0225ef</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UpdateKeyGroup

Updates a key group.

```http
PUT /2020-05-31/key-group/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: ad6a8757-0939-487e-82c3-c0156130d8a8
content-length: 265
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>The specified key group does not exist.</Message>
  </Error>
  <RequestId>ad6a8757-0939-487e-82c3-c0156130d8a8</RequestId>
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
X-Amz-Date: 20261203T170213Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<UpdateKeyValueStoreRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Comment>example</Comment>
</UpdateKeyValueStoreRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 0d35178b-3b22-420e-966d-a025047f66c1
content-length: 295
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>0d35178b-3b22-420e-966d-a025047f66c1</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UpdateOriginAccessControl

Updates a CloudFront origin access control.

```http
PUT /2020-05-31/origin-access-control/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 276
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: a04606e8-d993-44e2-abb7-d7a5aa0c7a22
content-length: 288
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginAccessControl</Code>
    <Message>The specified origin access control does not exist.</Message>
  </Error>
  <RequestId>a04606e8-d993-44e2-abb7-d7a5aa0c7a22</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginAccessControl`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateOriginRequestPolicy

Updates an origin request policy configuration.

```http
PUT /2020-05-31/origin-request-policy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 355
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: b89cbc5c-1d8c-48f2-a9f7-e749010b7e8c
content-length: 288
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>b89cbc5c-1d8c-48f2-a9f7-e749010b7e8c</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdatePublicKey

Update public key information.

```http
PUT /2020-05-31/public-key/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 185
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<PublicKeyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Name>example</Name>
  <EncodedKey>example</EncodedKey>
</PublicKeyConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 4bea4e40-501d-4ff3-8d30-d2b978ef73b0
content-length: 295
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>4bea4e40-501d-4ff3-8d30-d2b978ef73b0</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UpdateRealtimeLogConfig

Updates a real-time log configuration.

```http
PUT /2020-05-31/realtime-log-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 47126260-951b-4188-8bcf-cfb1213fed6a
content-length: 263
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Invalid parameter received. Name/ARN</Message>
  </Error>
  <RequestId>47126260-951b-4188-8bcf-cfb1213fed6a</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### UpdateResponseHeadersPolicy

Updates a response headers policy.

```http
PUT /2020-05-31/response-headers-policy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<ResponseHeadersPolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
</ResponseHeadersPolicyConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: f46e3c03-5351-4e4e-b1ed-9ea038b2fd0c
content-length: 295
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>f46e3c03-5351-4e4e-b1ed-9ea038b2fd0c</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UpdateStreamingDistribution

Update a streaming distribution.

```http
PUT /2020-05-31/streaming-distribution/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 391
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: f734dc4b-e820-48b3-b5ec-7d43241f1e64
content-length: 316
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation UpdateStreamingDistribution is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>f734dc4b-e820-48b3-b5ec-7d43241f1e64</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateTrustStore

Updates a trust store.

```http
PUT /2020-05-31/trust-store/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: bb8491f5-ebe9-45e4-9076-a4ff2031524d
content-length: 314
date: Thu, 03 Dec 2026 17:02:13 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationException</Code>
    <Message>union &apos;CaCertificatesBundleSource&apos; had no member set</Message>
  </Error>
  <RequestId>bb8491f5-ebe9-45e4-9076-a4ff2031524d</RequestId>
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
X-Amz-Date: 20261203T170213Z
Content-Length: 295
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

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
x-amzn-requestid: df546667-3403-465e-8a25-d4549c808fb9
content-length: 247
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>df546667-3403-465e-8a25-d4549c808fb9</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### VerifyDnsConfiguration

Verify the DNS configuration for your domain names.

```http
POST /2020-05-31/verify-dns-configuration HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170213Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<VerifyDnsConfigurationRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Identifier>example</Identifier>
</VerifyDnsConfigurationRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 174e1ce6-0d9c-4fb3-ade6-8304d4b61ef6
content-length: 279
date: Thu, 03 Dec 2026 17:02:13 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution tenant doesn&apos;t exist.</Message>
  </Error>
  <RequestId>174e1ce6-0d9c-4fb3-ade6-8304d4b61ef6</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
