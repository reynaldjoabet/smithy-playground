# Amazon CloudFront

## Wire protocol

- **Protocol:** `restXml`
- **SDK id:** `CloudFront`
- **sigv4 signing name:** `cloudfront`
- **Endpoint prefix:** `cloudfront`
- **ARN namespace:** `cloudfront`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `cloudfront`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261231T201355Z
Content-Length: 751
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
location: https://127.0.0.1:9297/2020-05-31/distribution/E2M2AQGDEDUBH0
etag: EBCZZ0ITGBX1S1
x-amzn-requestid: a08142aa-45fe-4115-a262-41d8162e8f79
content-length: 3385
date: Thu, 31 Dec 2026 20:13:55 GMT

<Distribution xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>E2M2AQGDEDUBH0</Id>
  <ARN>arn:aws:cloudfront::000000000000:distribution/E2M2AQGDEDUBH0</ARN>
  <Status>InProgress</Status>
  <LastModifiedTime>2026-12-31T20:13:55.152Z</LastModifiedTime>
  <InProgressInvalidationBatches>0</InProgressInvalidationBatches>
  <DomainName>127.0.0.1:41691</DomainName>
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
GET /2020-05-31/distribution/E2M2AQGDEDUBH0 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: EBCZZ0ITGBX1S1
x-amzn-requestid: 1e02dff9-d3e6-4095-b4d1-555ca21512ef
content-length: 3385
date: Thu, 31 Dec 2026 20:13:55 GMT

<Distribution xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>E2M2AQGDEDUBH0</Id>
  <ARN>arn:aws:cloudfront::000000000000:distribution/E2M2AQGDEDUBH0</ARN>
  <Status>InProgress</Status>
  <LastModifiedTime>2026-12-31T20:13:55.152Z</LastModifiedTime>
  <InProgressInvalidationBatches>0</InProgressInvalidationBatches>
  <DomainName>127.0.0.1:41691</DomainName>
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
POST /2020-05-31/distribution/E2M2AQGDEDUBH0/invalidation HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 221
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
location: https://127.0.0.1:9297/2020-05-31/distribution/E2M2AQGDEDUBH0/invalidation/IHCEIU4AP6P9OZBP29JYB9UGLR
x-amzn-requestid: de37e3b9-9cf7-4145-be52-3e67278b06c9
content-length: 361
date: Thu, 31 Dec 2026 20:13:55 GMT

<Invalidation xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>IHCEIU4AP6P9OZBP29JYB9UGLR</Id>
  <Status>InProgress</Status>
  <CreateTime>2026-12-31T20:13:55.202Z</CreateTime>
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
GET /2020-05-31/distribution/E2M2AQGDEDUBH0/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: EBCZZ0ITGBX1S1
x-amzn-requestid: 57d77dcb-7826-4bef-a429-e48d74221b31
content-length: 2884
date: Thu, 31 Dec 2026 20:13:55 GMT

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
PUT /2020-05-31/distribution/E2M2AQGDEDUBH0/config HTTP/1.1
Content-Type: application/xml
If-Match: EBCZZ0ITGBX1S1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 818
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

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
etag: ETH8BXKYJJS232
x-amzn-requestid: 45d86ed9-d0a1-477c-ae2e-a69d52ff0438
content-length: 3386
date: Thu, 31 Dec 2026 20:13:55 GMT

<Distribution xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>E2M2AQGDEDUBH0</Id>
  <ARN>arn:aws:cloudfront::000000000000:distribution/E2M2AQGDEDUBH0</ARN>
  <Status>InProgress</Status>
  <LastModifiedTime>2026-12-31T20:13:55.208Z</LastModifiedTime>
  <InProgressInvalidationBatches>1</InProgressInvalidationBatches>
  <DomainName>127.0.0.1:41691</DomainName>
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
DELETE /2020-05-31/distribution/E2M2AQGDEDUBH0 HTTP/1.1
If-Match: ETH8BXKYJJS232
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
content-type: application/xml
x-amzn-requestid: 74443cec-8413-4fb4-8f99-79c3ede2ea65
date: Thu, 31 Dec 2026 20:13:55 GMT
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 167 operations, 39 accepted the placeholder call, 7 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.1528* answered `501` in 1.0.1285.

### AssociateAlias

The AssociateAlias API operation only supports standard distributions.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
PUT /2020-05-31/distribution/example/associate-alias?Alias=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 38ed3ccc-227e-40be-a113-0341350bded1
content-length: 268
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>TargetDistributionId format is invalid</Message>
  </Error>
  <RequestId>38ed3ccc-227e-40be-a113-0341350bded1</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AssociateDistributionTenantWebACL

Associates the WAF web ACL with a distribution tenant.

```http
PUT /2020-05-31/distribution-tenant/example/associate-web-acl HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 221
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<AssociateDistributionTenantWebACLRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <WebACLArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</WebACLArn>
</AssociateDistributionTenantWebACLRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 3b0c79f9-60fb-47ef-a8cb-fa36db7173cb
content-length: 247
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>3b0c79f9-60fb-47ef-a8cb-fa36db7173cb</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### AssociateDistributionWebACL

Associates the WAF web ACL with a distribution.

```http
PUT /2020-05-31/distribution/example/associate-web-acl HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 209
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<AssociateDistributionWebACLRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <WebACLArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</WebACLArn>
</AssociateDistributionWebACLRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: b01be7d5-99de-4568-92b4-dd52a984da46
content-length: 268
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution does not exist.</Message>
  </Error>
  <RequestId>b01be7d5-99de-4568-92b4-dd52a984da46</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CopyDistribution

Creates a staging distribution using the configuration of the provided primary distribution.

```http
POST /2020-05-31/distribution/example/copy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 149
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CopyDistributionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
</CopyDistributionRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 58aadb1f-8a92-494a-9f68-fd555843a26f
content-length: 269
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>PrimaryDistributionId format is invalid</Message>
  </Error>
  <RequestId>58aadb1f-8a92-494a-9f68-fd555843a26f</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateAnycastIpList

Creates an Anycast static IP list.

```http
POST /2020-05-31/anycast-ip-list HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 153
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateAnycastIpListRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <IpCount>1</IpCount>
</CreateAnycastIpListRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 9e0a030e-443d-4572-b9b9-ac8bd2be2abc
content-length: 342
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter Quantity Invalid quantity provided. The quantity of IPs in an AnycastIpList should be either 3 or 21.</Message>
  </Error>
  <RequestId>9e0a030e-443d-4572-b9b9-ac8bd2be2abc</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateCachePolicy

Creates a cache policy.

```http
POST /2020-05-31/cache-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CachePolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <MinTTL>1</MinTTL>
</CachePolicyConfig>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/cache-policy/51e679bd-7d11-4b7d-ac98-58ff5bc14953
etag: E8NNM8HK4S6JC3
x-amzn-requestid: dc4e9083-d30f-4311-be9c-5c30bea805ff
content-length: 321
date: Thu, 31 Dec 2026 20:13:55 GMT

<CachePolicy xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>51e679bd-7d11-4b7d-ac98-58ff5bc14953</Id>
  <LastModifiedTime>2026-12-31T20:13:55.741Z</LastModifiedTime>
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
X-Amz-Date: 20261231T201355Z
Content-Length: 201
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CloudFrontOriginAccessIdentityConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Comment>example</Comment>
</CloudFrontOriginAccessIdentityConfig>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/origin-access-identity/cloudfront/E7922771LTS6P2
etag: EKPUBBET9FFR42
x-amzn-requestid: 35667339-b9b6-48ca-abfe-aed364a1bda6
content-length: 424
date: Thu, 31 Dec 2026 20:13:55 GMT

<CloudFrontOriginAccessIdentity xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>E7922771LTS6P2</Id>
  <S3CanonicalUserId>4a58b37e011692b8b6ef2010f752770e056a8d9db804e49534f3ec3b24aaacb9610f32913a61fb6e0d4180a4832df254</S3CanonicalUserId>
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
X-Amz-Date: 20261231T201355Z
Content-Length: 319
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
location: https://127.0.0.1:9297/2020-05-31/connection-function/arn:aws:cloudfront::000000000000:connection-function/cf_Lu2ZSL6BLs9ocUdhihigD6j4Ndg
etag: E24MJK2OJS8053
x-amzn-requestid: d0e69b46-a06e-4071-87ec-ba5a2569ba8d
content-length: 581
date: Thu, 31 Dec 2026 20:13:55 GMT

<ConnectionFunctionSummary xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Id>cf_Lu2ZSL6BLs9ocUdhihigD6j4Ndg</Id>
  <ConnectionFunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </ConnectionFunctionConfig>
  <ConnectionFunctionArn>arn:aws:cloudfront::000000000000:connection-function/cf_Lu2ZSL6BLs9ocUdhihigD6j4Ndg</ConnectionFunctionArn>
  <Status>UNPUBLISHED</Status>
  <Stage>DEVELOPMENT</Stage>
  <CreatedTime>2026-12-31T20:13:55.748Z</CreatedTime>
  <LastModifiedTime>2026-12-31T20:13:55.748Z</LastModifiedTime>
</ConnectionFunctionSummary>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateConnectionGroup

Creates a connection group.

```http
POST /2020-05-31/connection-group HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateConnectionGroupRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
</CreateConnectionGroupRequest>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
etag: E5LJMSPHN1S7C2
x-amzn-requestid: aa282cf8-0cc9-4bed-ba99-054e62195b28
content-length: 540
date: Thu, 31 Dec 2026 20:13:55 GMT

<ConnectionGroup xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>cg_XrsGjLUj5j4vmTNKTMDWEOrgLlF</Id>
  <Name>example</Name>
  <Arn>arn:aws:cloudfront::000000000000:connection-group/cg_XrsGjLUj5j4vmTNKTMDWEOrgLlF</Arn>
  <CreatedTime>2026-12-31T20:13:55.751Z</CreatedTime>
  <LastModifiedTime>2026-12-31T20:13:55.751Z</LastModifiedTime>
  <Tags>
    <Items></Items>
  </Tags>
  <Ipv6Enabled>true</Ipv6Enabled>
  <RoutingEndpoint>127.0.0.1:33581</RoutingEndpoint>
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
X-Amz-Date: 20261231T201355Z
Content-Length: 230
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: bf4d8c98-20c0-4ea8-b2da-95f375f1fefa
content-length: 340
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InconsistentQuantities</Code>
    <Message>The specified quantity of StagingDistributionDnsNames (1) does not match the actual quantity supplied (0).</Message>
  </Error>
  <RequestId>bf4d8c98-20c0-4ea8-b2da-95f375f1fefa</RequestId>
</ErrorResponse>
```

`400` `InconsistentQuantities`.

### CreateDistribution

Creates a CloudFront distribution.

```http
POST /2020-05-31/distribution HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 449
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 4f10e44a-47fa-4a6e-ab17-2b1db7fd4176
content-length: 260
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter MinTTL is required.</Message>
  </Error>
  <RequestId>4f10e44a-47fa-4a6e-ab17-2b1db7fd4176</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateDistributionTenant

Creates a distribution tenant.

```http
POST /2020-05-31/distribution-tenant HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 243
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 1450ac2c-f497-4dc6-9c19-a733fed795e2
content-length: 306
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>An argument is invalid: the domain example is a single label, not a domain name</Message>
  </Error>
  <RequestId>1450ac2c-f497-4dc6-9c19-a733fed795e2</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateDistributionWithTags

Create a new distribution with tags.

```http
POST /2020-05-31/distribution?WithTags HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 519
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 2378be99-f849-4051-be12-5dfeae3d0648
content-length: 260
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter MinTTL is required.</Message>
  </Error>
  <RequestId>2378be99-f849-4051-be12-5dfeae3d0648</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateFieldLevelEncryptionConfig

Create a new field-level encryption configuration.

```http
POST /2020-05-31/field-level-encryption HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<FieldLevelEncryptionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
</FieldLevelEncryptionConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 251b52a4-ecf6-4bc1-9b4f-c3f57de491b2
content-length: 405
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>QueryArgProfileEmpty</Code>
    <Message>The query arg profile in field level encryption config cannot be empty when content type profile is empty or when no default profile id is given in any content type profile.</Message>
  </Error>
  <RequestId>251b52a4-ecf6-4bc1-9b4f-c3f57de491b2</RequestId>
</ErrorResponse>
```

`400` `QueryArgProfileEmpty`.

### CreateFieldLevelEncryptionProfile

Create a field-level encryption profile.

```http
POST /2020-05-31/field-level-encryption-profile HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 252
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: cbb6b403-0afe-43c4-8add-7d4f66aa9b90
content-length: 329
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InconsistentQuantities</Code>
    <Message>The specified quantity of EncryptionEntity (1) does not match the actual quantity supplied (0).</Message>
  </Error>
  <RequestId>cbb6b403-0afe-43c4-8add-7d4f66aa9b90</RequestId>
</ErrorResponse>
```

`400` `InconsistentQuantities`.

### CreateFunction

Creates a CloudFront function.

```http
POST /2020-05-31/function HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 259
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
etag: EVHNM1MVPIHNF2
x-amzn-requestid: 455c18b6-453d-4aaf-911a-a88b14e23fe6
content-length: 485
date: Thu, 31 Dec 2026 20:13:55 GMT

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
    <CreatedTime>2026-12-31T20:13:55.772Z</CreatedTime>
    <LastModifiedTime>2026-12-31T20:13:55.772Z</LastModifiedTime>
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
X-Amz-Date: 20261231T201355Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 33f1632b-9209-4bed-af18-656a2a6bc4bb
content-length: 318
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InconsistentQuantities</Code>
    <Message>The specified quantity of Paths (1) does not match the actual quantity supplied (0).</Message>
  </Error>
  <RequestId>33f1632b-9209-4bed-af18-656a2a6bc4bb</RequestId>
</ErrorResponse>
```

`400` `InconsistentQuantities`. See [the walkthrough](#3-createinvalidation) for a successful call.

### CreateInvalidationForDistributionTenant

Creates an invalidation for a distribution tenant.

```http
POST /2020-05-31/distribution-tenant/example/invalidation HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 3f5b40e8-80d7-426c-93ea-e1c940353729
content-length: 247
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>3f5b40e8-80d7-426c-93ea-e1c940353729</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateKeyGroup

Creates a key group that you can use with CloudFront signed URLs and signed cookies.

```http
POST /2020-05-31/key-group HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: a81a03ac-3ef4-4910-be01-123eecae299e
content-length: 291
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The specified CloudFront public key does not exist in key group.</Message>
  </Error>
  <RequestId>a81a03ac-3ef4-4910-be01-123eecae299e</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateKeyValueStore

Specifies the key value store resource to add to your account.

```http
POST /2020-05-31/key-value-store HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CreateKeyValueStoreRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
</CreateKeyValueStoreRequest>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
etag: ER63DU45IAN0C0
location: https://127.0.0.1:9297/2020-05-31/key-value-store/arn:aws:cloudfront::000000000000:key-value-store/66b52156-f97a-4b41-86ba-36f2e57aae38
x-amzn-requestid: 335dea80-5537-489b-9767-394c1e26010b
content-length: 357
date: Thu, 31 Dec 2026 20:13:55 GMT

<KeyValueStore xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Id>66b52156-f97a-4b41-86ba-36f2e57aae38</Id>
  <Comment></Comment>
  <ARN>arn:aws:cloudfront::000000000000:key-value-store/66b52156-f97a-4b41-86ba-36f2e57aae38</ARN>
  <Status>PROVISIONING</Status>
  <LastModifiedTime>2026-12-31T20:13:55.784Z</LastModifiedTime>
</KeyValueStore>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateMonitoringSubscription

Enables or disables additional Amazon CloudWatch metrics for the specified CloudFront distribution.

```http
POST /2020-05-31/distributions/example/monitoring-subscription HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<MonitoringSubscription xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/"></MonitoringSubscription>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 4fb4e84e-d94f-43fa-aa48-93001334a4a6
content-length: 262
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>4fb4e84e-d94f-43fa-aa48-93001334a4a6</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateOriginAccessControl

Creates a new origin access control in CloudFront.

```http
POST /2020-05-31/origin-access-control HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 276
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
location: https://127.0.0.1:9297/2020-05-31/origin-access-control/EUK6JVB21ELIT2
etag: E7BFFDJIK69FR3
x-amzn-requestid: 191fcb94-422d-4e82-8ed2-556106af328f
content-length: 342
date: Thu, 31 Dec 2026 20:13:55 GMT

<OriginAccessControl xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>EUK6JVB21ELIT2</Id>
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
X-Amz-Date: 20261231T201355Z
Content-Length: 355
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
location: https://127.0.0.1:9297/2020-05-31/origin-request-policy/79dd9fd0-1fa6-45f3-9392-c16f64afd483
etag: EMB6PPNOLMNM62
x-amzn-requestid: 0c6add46-0395-4e67-9531-0d92d153a8b8
content-length: 504
date: Thu, 31 Dec 2026 20:13:55 GMT

<OriginRequestPolicy xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>79dd9fd0-1fa6-45f3-9392-c16f64afd483</Id>
  <LastModifiedTime>2026-12-31T20:13:55.793Z</LastModifiedTime>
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
X-Amz-Date: 20261231T201355Z
Content-Length: 185
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<PublicKeyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Name>example</Name>
  <EncodedKey>example</EncodedKey>
</PublicKeyConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: fec9f46c-67a9-46fe-a26b-af4f61f8ff25
content-length: 292
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Your request contains empty/invalid/out of limits RSA Encoded Key</Message>
  </Error>
  <RequestId>fec9f46c-67a9-46fe-a26b-af4f61f8ff25</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateRealtimeLogConfig

Creates a real-time log configuration.

```http
POST /2020-05-31/realtime-log-config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 282
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: bae65773-9962-4c2a-b913-387646985de5
content-length: 289
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter EndPoint example is not a supported stream type.</Message>
  </Error>
  <RequestId>bae65773-9962-4c2a-b913-387646985de5</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### CreateResponseHeadersPolicy

Creates a response headers policy.

```http
POST /2020-05-31/response-headers-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<ResponseHeadersPolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
</ResponseHeadersPolicyConfig>
```

```http
HTTP/1.1 201 Created
content-type: application/xml
location: https://127.0.0.1:9297/2020-05-31/response-headers-policy/b1ac6095-e854-45a2-9739-1a1f150e6095
etag: EJVTXTUVXNPNA1
x-amzn-requestid: ac5351d8-2d6c-4cf3-95d7-f2d86a86d02a
content-length: 288
date: Thu, 31 Dec 2026 20:13:55 GMT

<ResponseHeadersPolicy xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>b1ac6095-e854-45a2-9739-1a1f150e6095</Id>
  <LastModifiedTime>2026-12-31T20:13:55.801Z</LastModifiedTime>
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
X-Amz-Date: 20261231T201355Z
Content-Length: 391
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: a90d4af9-0e57-4fcc-8ec6-cb6195838dbf
content-length: 314
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InconsistentQuantities</Code>
    <Message>The value of Quantity and the size of Items don&apos;t match for TrustedSigners.</Message>
  </Error>
  <RequestId>a90d4af9-0e57-4fcc-8ec6-cb6195838dbf</RequestId>
</ErrorResponse>
```

`400` `InconsistentQuantities`.

### CreateStreamingDistributionWithTags

This API is deprecated.

```http
POST /2020-05-31/streaming-distribution?WithTags HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 479
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 6005a2ba-fd0d-4ee1-9b20-2451e6543d31
content-length: 324
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation CreateStreamingDistributionWithTags is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>6005a2ba-fd0d-4ee1-9b20-2451e6543d31</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateTrustStore

Creates a trust store.

```http
POST /2020-05-31/trust-store HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 315
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 31 Dec 2026 20:13:55 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedXML</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;caCertificatesBundleSource.caCertificatesBundleS3Location.region&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ([a-z]+-){2,3}\d+</Message>
  </Error>
  <RequestId>dc7f444d-31e2-4fa8-aa51-d2567ad8a2fb</RequestId>
</ErrorResponse>
```

`400` `MalformedXML`: the placeholder values failed the operation's input validation.

### CreateVpcOrigin

Create an Amazon CloudFront VPC origin.

```http
POST /2020-05-31/vpc-origin HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 344
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 28b83a7c-ab32-4b11-b9eb-19fb54262f6c
content-length: 284
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter VpcOriginEndpointConfig Arn Invalid Format.</Message>
  </Error>
  <RequestId>28b83a7c-ab32-4b11-b9eb-19fb54262f6c</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteAnycastIpList

Deletes an Anycast static IP list.

```http
DELETE /2020-05-31/anycast-ip-list/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: 3dc406b3-1788-4ae1-8b88-7cdbbe187c4f
content-length: 308
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DeleteAnycastIpList is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>3dc406b3-1788-4ae1-8b88-7cdbbe187c4f</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteCachePolicy

Deletes a cache policy.

```http
DELETE /2020-05-31/cache-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: fddbb832-4de0-4040-bb11-b6cb8f5284a8
content-length: 271
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>fddbb832-4de0-4040-bb11-b6cb8f5284a8</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteCloudFrontOriginAccessIdentity

Delete an origin access identity.

```http
DELETE /2020-05-31/origin-access-identity/cloudfront/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 0bb2b75d-c903-417f-a51b-4777408e1bc9
content-length: 311
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCloudFrontOriginAccessIdentity</Code>
    <Message>The specified CloudFront origin access identity does not exist.</Message>
  </Error>
  <RequestId>0bb2b75d-c903-417f-a51b-4777408e1bc9</RequestId>
</ErrorResponse>
```

`404` `NoSuchCloudFrontOriginAccessIdentity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteConnectionFunction

Deletes a connection function.

```http
DELETE /2020-05-31/connection-function/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: f9d648b0-a210-4ade-97bd-ea71576f37a8
content-length: 265
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Invalid parameter received. identifier</Message>
  </Error>
  <RequestId>f9d648b0-a210-4ade-97bd-ea71576f37a8</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteConnectionGroup

Deletes a connection group.

```http
DELETE /2020-05-31/connection-group/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 1234082b-8b7d-440c-b0f0-a521d66e7d8f
content-length: 272
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection group does not exist.</Message>
  </Error>
  <RequestId>1234082b-8b7d-440c-b0f0-a521d66e7d8f</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteContinuousDeploymentPolicy

Deletes a continuous deployment policy.

```http
DELETE /2020-05-31/continuous-deployment-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: b68beebe-945a-4b4b-a904-d6abd27ed5fc
content-length: 295
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>b68beebe-945a-4b4b-a904-d6abd27ed5fc</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteDistribution

Delete a distribution.

```http
DELETE /2020-05-31/distribution/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 7d085d73-8908-40dd-a9d7-0338deacab16
content-length: 250
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>7d085d73-8908-40dd-a9d7-0338deacab16</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#6-deletedistribution) for a successful call.

### DeleteDistributionTenant

Deletes a distribution tenant.

```http
DELETE /2020-05-31/distribution-tenant/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: ba7f9bad-01f6-4b4a-8920-062b310212dc
content-length: 247
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>ba7f9bad-01f6-4b4a-8920-062b310212dc</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteFieldLevelEncryptionConfig

Remove a field-level encryption configuration.

```http
DELETE /2020-05-31/field-level-encryption/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: ee05e243-2b1c-46bd-8a69-bc1358abc544
content-length: 303
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionConfig</Code>
    <Message>The specified field level encryption config does not exist.</Message>
  </Error>
  <RequestId>ee05e243-2b1c-46bd-8a69-bc1358abc544</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFieldLevelEncryptionProfile

Remove a field-level encryption profile.

```http
DELETE /2020-05-31/field-level-encryption-profile/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 95f530cd-f7f8-4427-accc-7db69274e54b
content-length: 305
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionProfile</Code>
    <Message>The specified field level encryption profile does not exist.</Message>
  </Error>
  <RequestId>95f530cd-f7f8-4427-accc-7db69274e54b</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionProfile`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteFunction

Deletes a CloudFront function.

```http
DELETE /2020-05-31/function/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 1b059e8e-9127-498f-b17e-5cdaa943cc05
content-length: 295
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>1b059e8e-9127-498f-b17e-5cdaa943cc05</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteKeyGroup

Deletes a key group.

```http
DELETE /2020-05-31/key-group/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 2c2413a4-acc3-47e3-adb9-2cf3d0cc8e47
content-length: 265
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>The specified key group does not exist.</Message>
  </Error>
  <RequestId>2c2413a4-acc3-47e3-adb9-2cf3d0cc8e47</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteKeyValueStore

Specifies the key value store to delete.

```http
DELETE /2020-05-31/key-value-store/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: f1551089-d698-45b1-b33b-d5f4158e043d
content-length: 295
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>f1551089-d698-45b1-b33b-d5f4158e043d</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteMonitoringSubscription

Disables additional CloudWatch metrics for the specified CloudFront distribution.

```http
DELETE /2020-05-31/distributions/example/monitoring-subscription HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 75e33bda-5534-4d06-ba23-2d333e375f87
content-length: 262
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>75e33bda-5534-4d06-ba23-2d333e375f87</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteOriginAccessControl

Deletes a CloudFront origin access control.

```http
DELETE /2020-05-31/origin-access-control/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 3e646733-5bed-44f7-aae8-ddc976521d6e
content-length: 257
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginAccessControl</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>3e646733-5bed-44f7-aae8-ddc976521d6e</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginAccessControl`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteOriginRequestPolicy

Deletes an origin request policy.

```http
DELETE /2020-05-31/origin-request-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 1302d7ef-8337-4f8c-9d74-50c90db697c7
content-length: 288
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>1302d7ef-8337-4f8c-9d74-50c90db697c7</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeletePublicKey

Remove a public key you previously added to CloudFront.

```http
DELETE /2020-05-31/public-key/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 77aaa736-867d-4d3c-9288-2f961f37fa01
content-length: 295
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>77aaa736-867d-4d3c-9288-2f961f37fa01</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteRealtimeLogConfig

Deletes a real-time log configuration.

```http
POST /2020-05-31/delete-realtime-log-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 5c4b8ff6-d785-43f2-b63d-88f7fff2e7c4
content-length: 267
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter Name/ARN must be provided.</Message>
  </Error>
  <RequestId>5c4b8ff6-d785-43f2-b63d-88f7fff2e7c4</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteResourcePolicy

Deletes the resource policy attached to the CloudFront resource.

```http
POST /2020-05-31/delete-resource-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 199
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<DeleteResourcePolicyRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ResourceArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</ResourceArn>
</DeleteResourcePolicyRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: af8fcf33-3c37-4544-b91a-e6c4d194a787
content-length: 308
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The specified resource type isn&apos;t valid. Specify a VPC origin and try again.</Message>
  </Error>
  <RequestId>af8fcf33-3c37-4544-b91a-e6c4d194a787</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DeleteResponseHeadersPolicy

Deletes a response headers policy.

```http
DELETE /2020-05-31/response-headers-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 65d64b7c-82b8-462b-bf54-61bdc41f8bc3
content-length: 295
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>65d64b7c-82b8-462b-bf54-61bdc41f8bc3</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteStreamingDistribution

Delete a streaming distribution.

```http
DELETE /2020-05-31/streaming-distribution/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: 3cbe964b-6ee6-482e-914d-a281ad148c7a
content-length: 316
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DeleteStreamingDistribution is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>3cbe964b-6ee6-482e-914d-a281ad148c7a</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DeleteTrustStore

Deletes a trust store.

```http
DELETE /2020-05-31/trust-store/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 4af4cef5-7a28-405d-a088-1054c8ebd5e5
content-length: 295
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>4af4cef5-7a28-405d-a088-1054c8ebd5e5</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### DeleteVpcOrigin

Delete an Amazon CloudFront VPC origin.

```http
DELETE /2020-05-31/vpc-origin/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 629ca97b-19d8-4932-8fe1-1384b7b51cc6
content-length: 247
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>629ca97b-19d8-4932-8fe1-1384b7b51cc6</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DescribeConnectionFunction

Describes a connection function.

```http
GET /2020-05-31/connection-function/example/describe HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: E24MJK2OJS8053
x-amzn-requestid: d9ff3fa1-a4a9-412b-b049-75ba7ac7abcc
content-length: 581
date: Thu, 31 Dec 2026 20:13:55 GMT

<ConnectionFunctionSummary xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Id>cf_Lu2ZSL6BLs9ocUdhihigD6j4Ndg</Id>
  <ConnectionFunctionConfig>
    <Comment>example</Comment>
    <Runtime>cloudfront-js-1.0</Runtime>
  </ConnectionFunctionConfig>
  <ConnectionFunctionArn>arn:aws:cloudfront::000000000000:connection-function/cf_Lu2ZSL6BLs9ocUdhihigD6j4Ndg</ConnectionFunctionArn>
  <Status>UNPUBLISHED</Status>
  <Stage>DEVELOPMENT</Stage>
  <CreatedTime>2026-12-31T20:13:55.748Z</CreatedTime>
  <LastModifiedTime>2026-12-31T20:13:55.748Z</LastModifiedTime>
</ConnectionFunctionSummary>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeFunction

Gets configuration information and metadata about a CloudFront function, but not the function's code.

```http
GET /2020-05-31/function/example/describe HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: EVHNM1MVPIHNF2
x-amzn-requestid: 79fefd01-c9ce-4515-9e34-c3b5041efe71
content-length: 485
date: Thu, 31 Dec 2026 20:13:55 GMT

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
    <CreatedTime>2026-12-31T20:13:55.772Z</CreatedTime>
    <LastModifiedTime>2026-12-31T20:13:55.772Z</LastModifiedTime>
  </FunctionMetadata>
</FunctionSummary>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeKeyValueStore

Specifies the key value store and its configuration.

```http
GET /2020-05-31/key-value-store/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: ER63DU45IAN0C0
x-amzn-requestid: 447e84dd-b1fc-4031-83cc-484f2d57a80e
content-length: 357
date: Thu, 31 Dec 2026 20:13:55 GMT

<KeyValueStore xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <Id>66b52156-f97a-4b41-86ba-36f2e57aae38</Id>
  <Comment></Comment>
  <ARN>arn:aws:cloudfront::000000000000:key-value-store/66b52156-f97a-4b41-86ba-36f2e57aae38</ARN>
  <Status>PROVISIONING</Status>
  <LastModifiedTime>2026-12-31T20:13:55.784Z</LastModifiedTime>
</KeyValueStore>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DisassociateDistributionTenantWebACL

Disassociates a distribution tenant from the WAF web ACL.

```http
PUT /2020-05-31/distribution-tenant/example/disassociate-web-acl HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 91116077-07bf-4674-8770-e9a0c2949c68
content-length: 247
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>91116077-07bf-4674-8770-e9a0c2949c68</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### DisassociateDistributionWebACL

Disassociates a distribution from the WAF web ACL.

```http
PUT /2020-05-31/distribution/example/disassociate-web-acl HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: b980d335-099a-4f6c-86c6-89bb99cfbb5b
content-length: 295
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>b980d335-099a-4f6c-86c6-89bb99cfbb5b</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### GetAnycastIpList

Gets an Anycast static IP list.

```http
GET /2020-05-31/anycast-ip-list/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 6c8e0b3d-2990-4bbc-9356-92b1a33365c8
content-length: 247
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>6c8e0b3d-2990-4bbc-9356-92b1a33365c8</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### GetCachePolicy

Gets a cache policy, including the following metadata: The policy's identifier.

```http
GET /2020-05-31/cache-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: c995c845-5a87-47a5-8e92-1317be7f809c
content-length: 271
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>c995c845-5a87-47a5-8e92-1317be7f809c</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCachePolicyConfig

Gets a cache policy configuration.

```http
GET /2020-05-31/cache-policy/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 14bea6fc-9dff-4071-a7b1-cb07305cf9c4
content-length: 271
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>14bea6fc-9dff-4071-a7b1-cb07305cf9c4</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCloudFrontOriginAccessIdentity

Get the information about an origin access identity.

```http
GET /2020-05-31/origin-access-identity/cloudfront/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: d5a7bfa2-9a32-4a68-855c-89764dea1a8e
content-length: 311
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCloudFrontOriginAccessIdentity</Code>
    <Message>The specified CloudFront origin access identity does not exist.</Message>
  </Error>
  <RequestId>d5a7bfa2-9a32-4a68-855c-89764dea1a8e</RequestId>
</ErrorResponse>
```

`404` `NoSuchCloudFrontOriginAccessIdentity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetCloudFrontOriginAccessIdentityConfig

Get the configuration information about an origin access identity.

```http
GET /2020-05-31/origin-access-identity/cloudfront/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: aaa2efc1-97d4-42e2-aaf2-35b69394644d
content-length: 311
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCloudFrontOriginAccessIdentity</Code>
    <Message>The specified CloudFront origin access identity does not exist.</Message>
  </Error>
  <RequestId>aaa2efc1-97d4-42e2-aaf2-35b69394644d</RequestId>
</ErrorResponse>
```

`404` `NoSuchCloudFrontOriginAccessIdentity`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetConnectionFunction

Gets a connection function.

```http
GET /2020-05-31/connection-function/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/octet-stream
etag: E24MJK2OJS8053
x-amzn-requestid: f6185e7a-5fe1-4103-89c3-c755fd3ded37
content-length: 7
date: Thu, 31 Dec 2026 20:13:55 GMT

example
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetConnectionGroup

Gets information about a connection group.

```http
GET /2020-05-31/connection-group/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
etag: E5LJMSPHN1S7C2
x-amzn-requestid: c22a5a1b-360a-41d7-8e0e-ea877da4653b
content-length: 540
date: Thu, 31 Dec 2026 20:13:55 GMT

<ConnectionGroup xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Id>cg_XrsGjLUj5j4vmTNKTMDWEOrgLlF</Id>
  <Name>example</Name>
  <Arn>arn:aws:cloudfront::000000000000:connection-group/cg_XrsGjLUj5j4vmTNKTMDWEOrgLlF</Arn>
  <CreatedTime>2026-12-31T20:13:55.751Z</CreatedTime>
  <LastModifiedTime>2026-12-31T20:13:55.751Z</LastModifiedTime>
  <Tags>
    <Items></Items>
  </Tags>
  <Ipv6Enabled>true</Ipv6Enabled>
  <RoutingEndpoint>127.0.0.1:33581</RoutingEndpoint>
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
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: b9168e59-0b1c-40a0-b8b6-f8f3d2aab35c
content-length: 272
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection group does not exist.</Message>
  </Error>
  <RequestId>b9168e59-0b1c-40a0-b8b6-f8f3d2aab35c</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetContinuousDeploymentPolicy

Gets a continuous deployment policy, including metadata (the policy's identifier and the date and time when the policy was last modified).

```http
GET /2020-05-31/continuous-deployment-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: f63da4c3-a591-40a9-9b93-6867f72803f1
content-length: 302
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchContinuousDeploymentPolicy</Code>
    <Message>The specified continuous deployment policy does not exist.</Message>
  </Error>
  <RequestId>f63da4c3-a591-40a9-9b93-6867f72803f1</RequestId>
</ErrorResponse>
```

`404` `NoSuchContinuousDeploymentPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetContinuousDeploymentPolicyConfig

Gets configuration information about a continuous deployment policy.

```http
GET /2020-05-31/continuous-deployment-policy/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 6e2f4c62-40f6-42b0-875c-3c0ab1f44aec
content-length: 302
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchContinuousDeploymentPolicy</Code>
    <Message>The specified continuous deployment policy does not exist.</Message>
  </Error>
  <RequestId>6e2f4c62-40f6-42b0-875c-3c0ab1f44aec</RequestId>
</ErrorResponse>
```

`404` `NoSuchContinuousDeploymentPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDistribution

Get the information about a distribution.

```http
GET /2020-05-31/distribution/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: b0ffe8b0-2523-48ba-a758-7054689c81a3
content-length: 250
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>b0ffe8b0-2523-48ba-a758-7054689c81a3</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#2-getdistribution) for a successful call.

### GetDistributionConfig

Get the configuration information about a distribution.

```http
GET /2020-05-31/distribution/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 5fbe5700-276c-4d95-bba0-13c68b14ceeb
content-length: 250
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>5fbe5700-276c-4d95-bba0-13c68b14ceeb</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-getdistributionconfig) for a successful call.

### GetDistributionTenant

Gets information about a distribution tenant.

```http
GET /2020-05-31/distribution-tenant/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: b80d0d5c-de45-45fe-88cc-b8d9aa0e1791
content-length: 279
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution tenant doesn&apos;t exist.</Message>
  </Error>
  <RequestId>b80d0d5c-de45-45fe-88cc-b8d9aa0e1791</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetDistributionTenantByDomain

Gets information about a distribution tenant by the associated domain.

```http
GET /2020-05-31/distribution-tenant?domain=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 6fe13bc1-ddec-48b6-baf5-6e3e1e803071
content-length: 279
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution tenant doesn&apos;t exist.</Message>
  </Error>
  <RequestId>6fe13bc1-ddec-48b6-baf5-6e3e1e803071</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFieldLevelEncryption

Get the field-level encryption configuration information.

```http
GET /2020-05-31/field-level-encryption/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 8fafd089-8a95-45b2-975b-b1e0ac8484b5
content-length: 303
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionConfig</Code>
    <Message>The specified field level encryption config does not exist.</Message>
  </Error>
  <RequestId>8fafd089-8a95-45b2-975b-b1e0ac8484b5</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFieldLevelEncryptionConfig

Get the field-level encryption configuration information.

```http
GET /2020-05-31/field-level-encryption/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: b47d688a-c06f-4e7b-a9d5-0a43e745f188
content-length: 303
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionConfig</Code>
    <Message>The specified field level encryption config does not exist.</Message>
  </Error>
  <RequestId>b47d688a-c06f-4e7b-a9d5-0a43e745f188</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFieldLevelEncryptionProfile

Get the field-level encryption profile information.

```http
GET /2020-05-31/field-level-encryption-profile/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 3f5c87d5-e290-4f25-b9d4-78408b3b9ea1
content-length: 305
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionProfile</Code>
    <Message>The specified field level encryption profile does not exist.</Message>
  </Error>
  <RequestId>3f5c87d5-e290-4f25-b9d4-78408b3b9ea1</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionProfile`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFieldLevelEncryptionProfileConfig

Get the field-level encryption profile configuration information.

```http
GET /2020-05-31/field-level-encryption-profile/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 724c6351-939d-416b-9e68-d2b5311db2b2
content-length: 305
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionProfile</Code>
    <Message>The specified field level encryption profile does not exist.</Message>
  </Error>
  <RequestId>724c6351-939d-416b-9e68-d2b5311db2b2</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionProfile`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetFunction

Gets the code of a CloudFront function.

```http
GET /2020-05-31/function/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/octet-stream
etag: EVHNM1MVPIHNF2
x-amzn-requestid: 7fd99dd9-1e02-45af-a112-2e09413c3f84
content-length: 7
date: Thu, 31 Dec 2026 20:13:55 GMT

example
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetInvalidation

Get the information about an invalidation.

```http
GET /2020-05-31/distribution/example/invalidation/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: a26bf4a4-bcde-4cf5-87f0-4bf2242f6974
content-length: 262
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>a26bf4a4-bcde-4cf5-87f0-4bf2242f6974</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetInvalidationForDistributionTenant

Gets information about a specific invalidation for a distribution tenant.

```http
GET /2020-05-31/distribution-tenant/example/invalidation/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: b59ee9b2-aecb-48aa-853d-9c0a155e26ce
content-length: 264
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>DistributionTenantId format is invalid</Message>
  </Error>
  <RequestId>b59ee9b2-aecb-48aa-853d-9c0a155e26ce</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetKeyGroup

Gets a key group, including the date and time when the key group was last modified.

```http
GET /2020-05-31/key-group/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 63d7e78a-7ebf-4348-9bd2-5a871e9079af
content-length: 246
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>63d7e78a-7ebf-4348-9bd2-5a871e9079af</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetKeyGroupConfig

Gets a key group configuration.

```http
GET /2020-05-31/key-group/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: fbf41ae1-3378-470d-aa81-61f19bdb290e
content-length: 265
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>The specified key group does not exist.</Message>
  </Error>
  <RequestId>fbf41ae1-3378-470d-aa81-61f19bdb290e</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetManagedCertificateDetails

Gets details about the CloudFront managed ACM certificate.

```http
GET /2020-05-31/managed-certificate/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: de58166b-1634-4df2-9d96-6e3f8a145966
content-length: 279
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution tenant doesn&apos;t exist.</Message>
  </Error>
  <RequestId>de58166b-1634-4df2-9d96-6e3f8a145966</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetMonitoringSubscription

Gets information about whether additional CloudWatch metrics are enabled for the specified CloudFront distribution.

```http
GET /2020-05-31/distributions/example/monitoring-subscription HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 1862e293-2cc5-4cb2-9d97-11786d0a4bab
content-length: 262
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>1862e293-2cc5-4cb2-9d97-11786d0a4bab</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOriginAccessControl

Gets a CloudFront origin access control, including its unique identifier.

```http
GET /2020-05-31/origin-access-control/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: eac6a184-f50a-4140-8a24-a3b7b9ff6a1c
content-length: 257
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginAccessControl</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>eac6a184-f50a-4140-8a24-a3b7b9ff6a1c</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginAccessControl`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOriginAccessControlConfig

Gets a CloudFront origin access control configuration.

```http
GET /2020-05-31/origin-access-control/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: d9ed07c4-946d-4044-ac54-b543e266a76b
content-length: 288
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginAccessControl</Code>
    <Message>The specified origin access control does not exist.</Message>
  </Error>
  <RequestId>d9ed07c4-946d-4044-ac54-b543e266a76b</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginAccessControl`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOriginRequestPolicy

Gets an origin request policy, including the following metadata: The policy's identifier.

```http
GET /2020-05-31/origin-request-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: bf1b360c-ce37-4ad1-b359-259e95ff0183
content-length: 288
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>bf1b360c-ce37-4ad1-b359-259e95ff0183</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetOriginRequestPolicyConfig

Gets an origin request policy configuration.

```http
GET /2020-05-31/origin-request-policy/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: e63456c6-b83e-42ab-9517-b3c179882412
content-length: 288
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>e63456c6-b83e-42ab-9517-b3c179882412</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetPublicKey

Gets a public key.

```http
GET /2020-05-31/public-key/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: dd4d3343-f4c4-4efa-bc75-a6287b93113a
content-length: 278
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchPublicKey</Code>
    <Message>The specified CloudFront public key does not exist.</Message>
  </Error>
  <RequestId>dd4d3343-f4c4-4efa-bc75-a6287b93113a</RequestId>
</ErrorResponse>
```

`404` `NoSuchPublicKey`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetPublicKeyConfig

Gets a public key configuration.

```http
GET /2020-05-31/public-key/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: ac33eed5-2adc-4c7e-ad5d-b7617f7e4d87
content-length: 278
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchPublicKey</Code>
    <Message>The specified CloudFront public key does not exist.</Message>
  </Error>
  <RequestId>ac33eed5-2adc-4c7e-ad5d-b7617f7e4d87</RequestId>
</ErrorResponse>
```

`404` `NoSuchPublicKey`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetRealtimeLogConfig

Gets a real-time log configuration.

```http
POST /2020-05-31/get-realtime-log-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 212c9170-c72e-4793-b984-1fda7ff3cc2b
content-length: 267
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The parameter Name/ARN must be provided.</Message>
  </Error>
  <RequestId>212c9170-c72e-4793-b984-1fda7ff3cc2b</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### GetResourcePolicy

Retrieves the resource policy for the specified CloudFront resource that you own and have shared.

```http
POST /2020-05-31/get-resource-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Content-Length: 193
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<GetResourcePolicyRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ResourceArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</ResourceArn>
</GetResourcePolicyRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: d3b38ed1-70dc-4b75-9af5-c7f1e7eaff6d
content-length: 300
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The ResourceArn parameter is required. Specify a valid ARN and try again.</Message>
  </Error>
  <RequestId>d3b38ed1-70dc-4b75-9af5-c7f1e7eaff6d</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### GetResponseHeadersPolicy

Gets a response headers policy, including metadata (the policy's identifier and the date and time when the policy was last modified).

```http
GET /2020-05-31/response-headers-policy/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: fd2c935a-0d6b-4d1c-8041-6a94bcf42da5
content-length: 259
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResponseHeadersPolicy</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>fd2c935a-0d6b-4d1c-8041-6a94bcf42da5</RequestId>
</ErrorResponse>
```

`404` `NoSuchResponseHeadersPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetResponseHeadersPolicyConfig

Gets a response headers policy configuration.

```http
GET /2020-05-31/response-headers-policy/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 6a9122bd-0ddb-494b-99a1-708415405a76
content-length: 259
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResponseHeadersPolicy</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>6a9122bd-0ddb-494b-99a1-708415405a76</RequestId>
</ErrorResponse>
```

`404` `NoSuchResponseHeadersPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetStreamingDistribution

Gets information about a specified RTMP distribution, including the distribution configuration.

```http
GET /2020-05-31/streaming-distribution/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 8b3255b1-58df-4d09-aa7c-b0b566ad409b
content-length: 291
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchStreamingDistribution</Code>
    <Message>The specified streaming distribution does not exist.</Message>
  </Error>
  <RequestId>8b3255b1-58df-4d09-aa7c-b0b566ad409b</RequestId>
</ErrorResponse>
```

`404` `NoSuchStreamingDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetStreamingDistributionConfig

Get the configuration information about a streaming distribution.

```http
GET /2020-05-31/streaming-distribution/example/config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: dba77305-7a9b-490f-9c04-781317d460df
content-length: 319
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation GetStreamingDistributionConfig is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>dba77305-7a9b-490f-9c04-781317d460df</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### GetTrustStore

Gets a trust store.

```http
GET /2020-05-31/trust-store/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: a7b9210b-76f7-4464-9a83-c1f92b807831
content-length: 267
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified trust store does not exist.</Message>
  </Error>
  <RequestId>a7b9210b-76f7-4464-9a83-c1f92b807831</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetVpcOrigin

Get the details of an Amazon CloudFront VPC origin.

```http
GET /2020-05-31/vpc-origin/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: bbfdaa73-9f0e-4bc9-942f-aa3dcce7c349
content-length: 247
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>bbfdaa73-9f0e-4bc9-942f-aa3dcce7c349</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListAnycastIpLists

Lists your Anycast static IP lists.

```http
GET /2020-05-31/anycast-ip-list HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: a7e76c49-a27c-48f6-8653-946624322ee2
content-length: 217
date: Thu, 31 Dec 2026 20:13:55 GMT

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
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 10c69f75-848e-469d-aa7d-b372438fcf02
content-length: 15341
date: Thu, 31 Dec 2026 20:13:55 GMT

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
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 3592ee6a-d1df-45d1-b689-fe2ae67f143e
content-length: 502
date: Thu, 31 Dec 2026 20:13:55 GMT

<CloudFrontOriginAccessIdentityList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>200</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>1</Quantity>
  <Items>
    <CloudFrontOriginAccessIdentitySummary>
      <Id>E7922771LTS6P2</Id>
      <S3CanonicalUserId>4a58b37e011692b8b6ef2010f752770e056a8d9db804e49534f3ec3b24aaacb9610f32913a61fb6e0d4180a4832df254</S3CanonicalUserId>
      <Comment>example</Comment>
    </CloudFrontOriginAccessIdentitySummary>
  </Items>
</CloudFrontOriginAccessIdentityList>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListConflictingAliases

The ListConflictingAliases API operation only supports standard distributions.

*Implemented as of emulator 1.0.1528 (captured 2027-01-01).*

```http
GET /2020-05-31/conflicting-alias?DistributionId=example&Alias=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: a487336c-f47d-4f4d-898b-55fd697fd061
content-length: 262
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>a487336c-f47d-4f4d-898b-55fd697fd061</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListConnectionFunctions

Lists connection functions.

```http
POST /2020-05-31/connection-functions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: e30cbe32-c0d9-49a9-87bf-18ed3cb95f23
content-length: 687
date: Thu, 31 Dec 2026 20:13:55 GMT

<ListConnectionFunctionsResult xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ConnectionFunctions>
    <ConnectionFunctionSummary>
      <Name>example</Name>
      <Id>cf_Lu2ZSL6BLs9ocUdhihigD6j4Ndg</Id>
      <ConnectionFunctionConfig>
        <Comment>example</Comment>
        <Runtime>cloudfront-js-1.0</Runtime>
      </ConnectionFunctionConfig>
      <ConnectionFunctionArn>arn:aws:cloudfront::000000000000:connection-function/cf_Lu2ZSL6BLs9ocUdhihigD6j4Ndg</ConnectionFunctionArn>
      <Status>UNPUBLISHED</Status>
      <Stage>DEVELOPMENT</Stage>
      <CreatedTime>2026-12-31T20:13:55.748Z</CreatedTime>
      <LastModifiedTime>2026-12-31T20:13:55.748Z</LastModifiedTime>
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
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 48564c06-2eee-4afa-9845-fc46fa35be2e
content-length: 616
date: Thu, 31 Dec 2026 20:13:55 GMT

<ListConnectionGroupsResult xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ConnectionGroups>
    <ConnectionGroupSummary>
      <Id>cg_XrsGjLUj5j4vmTNKTMDWEOrgLlF</Id>
      <Name>example</Name>
      <Arn>arn:aws:cloudfront::000000000000:connection-group/cg_XrsGjLUj5j4vmTNKTMDWEOrgLlF</Arn>
      <RoutingEndpoint>127.0.0.1:33581</RoutingEndpoint>
      <CreatedTime>2026-12-31T20:13:55.751Z</CreatedTime>
      <LastModifiedTime>2026-12-31T20:13:55.751Z</LastModifiedTime>
      <ETag>E5LJMSPHN1S7C2</ETag>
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
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: de8de58c-9123-48f7-87d5-098d790c13ab
content-length: 167
date: Thu, 31 Dec 2026 20:13:55 GMT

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
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 82b2fc4e-e53d-4a34-87c9-54cda80afbaf
content-length: 168
date: Thu, 31 Dec 2026 20:13:55 GMT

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
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 3cd52b49-2542-4f1f-a67e-cac7bbe57ade
content-length: 272
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Exactly one customization filter must be set.</Message>
  </Error>
  <RequestId>3cd52b49-2542-4f1f-a67e-cac7bbe57ade</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListDistributions

List CloudFront distributions.

```http
GET /2020-05-31/distribution HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: fb3ab0f4-105a-4389-9388-2321083cf6a6
content-length: 188
date: Thu, 31 Dec 2026 20:13:55 GMT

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
X-Amz-Date: 20261231T201355Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: 29c977bd-b287-4cbf-8cdf-003c6aadc211
content-length: 323
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation ListDistributionsByAnycastIpListId is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>29c977bd-b287-4cbf-8cdf-003c6aadc211</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListDistributionsByCachePolicyId

Gets a list of distribution IDs for distributions that have a cache behavior that's associated with the specified cache policy.

```http
GET /2020-05-31/distributionsByCachePolicyId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 0fd82443-739c-477c-891e-31f2db983d62
content-length: 271
date: Thu, 31 Dec 2026 20:13:55 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>0fd82443-739c-477c-891e-31f2db983d62</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByConnectionFunction

Lists distributions by connection function.

```http
GET /2020-05-31/distributionsByConnectionFunction?ConnectionFunctionIdentifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 0b627b04-92e3-403f-aea7-af74fd9cbd3a
content-length: 188
date: Thu, 31 Dec 2026 20:13:55 GMT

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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 7953f6ec-6fcb-4aee-83fd-a7525c3e7d83
content-length: 188
date: Thu, 31 Dec 2026 20:13:56 GMT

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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 7a672d2c-1a2b-428b-bae2-d93fd0682341
content-length: 265
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>The specified key group does not exist.</Message>
  </Error>
  <RequestId>7a672d2c-1a2b-428b-bae2-d93fd0682341</RequestId>
</ErrorResponse>
```

`404` `NoSuchResource`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByOriginRequestPolicyId

Gets a list of distribution IDs for distributions that have a cache behavior that's associated with the specified origin request policy.

```http
GET /2020-05-31/distributionsByOriginRequestPolicyId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: b8af8b4c-53ff-423a-b5b7-8ab397e40d5d
content-length: 288
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>b8af8b4c-53ff-423a-b5b7-8ab397e40d5d</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByOwnedResource

Lists the CloudFront distributions that are associated with the specified resource that you own.

```http
GET /2020-05-31/distributionsByOwnedResource/arn%3Aaws%3Acloudfront%3Aus-east-1%3A000000000000%3Aexample%2Fexample HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 1bb417cc-1c5c-49c6-8020-023c089ec052
content-length: 336
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Resource has invalid syntax: invalid resource type: arn:aws:cloudfront:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>1bb417cc-1c5c-49c6-8020-023c089ec052</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListDistributionsByRealtimeLogConfig

Gets a list of distributions that have a cache behavior that's associated with the specified real-time log configuration.

```http
POST /2020-05-31/distributionsByRealtimeLogConfig HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: f2fc2d38-94b6-4ce4-91f7-bf20503869dc
content-length: 256
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Name or ARN must be provided.</Message>
  </Error>
  <RequestId>f2fc2d38-94b6-4ce4-91f7-bf20503869dc</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListDistributionsByResponseHeadersPolicyId

Gets a list of distribution IDs for distributions that have a cache behavior that's associated with the specified response headers policy.

```http
GET /2020-05-31/distributionsByResponseHeadersPolicyId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 3d77b9c0-589b-4ea2-9eb9-88037025dd42
content-length: 292
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResponseHeadersPolicy</Code>
    <Message>The specified response headers policy does not exist.</Message>
  </Error>
  <RequestId>3d77b9c0-589b-4ea2-9eb9-88037025dd42</RequestId>
</ErrorResponse>
```

`404` `NoSuchResponseHeadersPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByTrustStore

Lists distributions by trust store.

```http
GET /2020-05-31/distributionsByTrustStore?TrustStoreIdentifier=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 08b16f29-2506-4579-b1a5-3527ad23c197
content-length: 267
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified trust store does not exist.</Message>
  </Error>
  <RequestId>08b16f29-2506-4579-b1a5-3527ad23c197</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListDistributionsByVpcOriginId

List CloudFront distributions by their VPC origin ID.

```http
GET /2020-05-31/distributionsByVpcOriginId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: b299f2e1-f5b1-4494-b0d9-6e7739a59ac0
content-length: 256
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>VpcOriginId format is invalid</Message>
  </Error>
  <RequestId>b299f2e1-f5b1-4494-b0d9-6e7739a59ac0</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListDistributionsByWebACLId

List the distributions that are associated with a specified WAF web ACL.

```http
GET /2020-05-31/distributionsByWebACLId/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 7dfaa59d-b07e-43b6-8e29-daa81deeea6c
content-length: 188
date: Thu, 31 Dec 2026 20:13:56 GMT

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
X-Amz-Date: 20261231T201356Z
Content-Length: 204
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<ListDomainConflictsRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Domain>example</Domain>
  <DomainControlValidationResource></DomainControlValidationResource>
</ListDomainConflictsRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: b80030ef-e240-4fc6-9924-c2a50fef4ebd
content-length: 352
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>DomainControlValidationResource must specify either DistributionId or DistributionTenantId, but not both in the same request.</Message>
  </Error>
  <RequestId>b80030ef-e240-4fc6-9924-c2a50fef4ebd</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListFieldLevelEncryptionConfigs

List all field-level encryption configurations that have been created in CloudFront for this account.

```http
GET /2020-05-31/field-level-encryption HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 368e22d9-2a25-44c1-9621-545f869fdddb
content-length: 155
date: Thu, 31 Dec 2026 20:13:56 GMT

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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 87779dbc-3e61-49d0-967c-b2e8d0393bff
content-length: 169
date: Thu, 31 Dec 2026 20:13:56 GMT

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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 3e953acc-bc50-43f8-9076-fbf2cfa7ede5
content-length: 575
date: Thu, 31 Dec 2026 20:13:56 GMT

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
        <CreatedTime>2026-12-31T20:13:55.772Z</CreatedTime>
        <LastModifiedTime>2026-12-31T20:13:55.772Z</LastModifiedTime>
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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 53c182bf-1844-468e-9ba9-e0d7e442040d
content-length: 262
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>DistributionId format is invalid</Message>
  </Error>
  <RequestId>53c182bf-1844-468e-9ba9-e0d7e442040d</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListInvalidationsForDistributionTenant

Lists the invalidations for a distribution tenant.

```http
GET /2020-05-31/distribution-tenant/example/invalidation HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: d0b019af-c6d1-4118-bd4b-6bf4cdd285ab
content-length: 247
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>d0b019af-c6d1-4118-bd4b-6bf4cdd285ab</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### ListKeyGroups

Gets a list of key groups.

```http
GET /2020-05-31/key-group HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: d5090276-5fb5-4a7b-a99e-c7250ba18fe0
content-length: 131
date: Thu, 31 Dec 2026 20:13:56 GMT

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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 64973206-7411-414f-b7a0-62f4a05e80dc
content-length: 457
date: Thu, 31 Dec 2026 20:13:56 GMT

<KeyValueStoreList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <MaxItems>100</MaxItems>
  <Quantity>1</Quantity>
  <Items>
    <KeyValueStore>
      <Name>example</Name>
      <Id>66b52156-f97a-4b41-86ba-36f2e57aae38</Id>
      <Comment></Comment>
      <ARN>arn:aws:cloudfront::000000000000:key-value-store/66b52156-f97a-4b41-86ba-36f2e57aae38</ARN>
      <Status>PROVISIONING</Status>
      <LastModifiedTime>2026-12-31T20:13:55.784Z</LastModifiedTime>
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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 47081280-1602-43b5-bd64-5d25297c0e3c
content-length: 489
date: Thu, 31 Dec 2026 20:13:56 GMT

<OriginAccessControlList xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Marker></Marker>
  <MaxItems>200</MaxItems>
  <IsTruncated>false</IsTruncated>
  <Quantity>1</Quantity>
  <Items>
    <OriginAccessControlSummary>
      <Id>EUK6JVB21ELIT2</Id>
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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 5b3ad6ef-2218-4742-ac09-4d56c9fef0ed
content-length: 6602
date: Thu, 31 Dec 2026 20:13:56 GMT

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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: dd22dc7e-c68e-496e-adce-bbbfe5d32bd3
content-length: 133
date: Thu, 31 Dec 2026 20:13:56 GMT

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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: fadc0a39-71cb-4edf-9f42-3261c568b0e8
content-length: 185
date: Thu, 31 Dec 2026 20:13:56 GMT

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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 44b17f17-74f2-49fd-8d48-ccaa9e500a61
content-length: 7162
date: Thu, 31 Dec 2026 20:13:56 GMT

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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 5ab90b22-c04a-4bd3-8634-23e9c9662323
content-length: 206
date: Thu, 31 Dec 2026 20:13:56 GMT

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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
content-length: 443
date: Thu, 31 Dec 2026 20:13:56 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedXML</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resource&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws(-[a-z]+)*:cloudfront::[0-9]{12}:</Message>
  </Error>
  <RequestId>476a1083-9caf-4c98-9bdd-0034247d44a5</RequestId>
</ErrorResponse>
```

`400` `MalformedXML`: the placeholder values failed the operation's input validation.

### ListTrustStores

Lists trust stores.

```http
POST /2020-05-31/trust-stores HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: 52df9504-a59a-4b5d-8e07-85e931146938
content-length: 136
date: Thu, 31 Dec 2026 20:13:56 GMT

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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: application/xml
x-amzn-requestid: c505d019-9b5d-434f-9d9f-65db540fecda
content-length: 182
date: Thu, 31 Dec 2026 20:13:56 GMT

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
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 799223fe-b2df-4873-9e11-72b25e312363
content-length: 295
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>799223fe-b2df-4873-9e11-72b25e312363</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### PublishFunction

Publishes a CloudFront function by copying the function code from the DEVELOPMENT stage to LIVE.

```http
POST /2020-05-31/function/example/publish HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 5df6b0b6-a4ee-4661-ab92-7eafeddf4b9a
content-length: 295
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>5df6b0b6-a4ee-4661-ab92-7eafeddf4b9a</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### PutResourcePolicy

Creates a resource control policy for a given CloudFront resource.

```http
POST /2020-05-31/put-resource-policy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 233
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<PutResourcePolicyRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ResourceArn>arn:aws:cloudfront:us-east-1:000000000000:example/example</ResourceArn>
  <PolicyDocument>example</PolicyDocument>
</PutResourcePolicyRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: b53a26ba-b06f-4bd4-bd9e-9801fd3b9cf5
content-length: 308
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>The specified resource type isn&apos;t valid. Specify a VPC origin and try again.</Message>
  </Error>
  <RequestId>b53a26ba-b06f-4bd4-bd9e-9801fd3b9cf5</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### TagResource

Add tags to a CloudFront resource.

```http
POST /2020-05-31/tagging?Operation=Tag&Resource=example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<Tags xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/"></Tags>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
content-length: 443
date: Thu, 31 Dec 2026 20:13:56 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedXML</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resource&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws(-[a-z]+)*:cloudfront::[0-9]{12}:</Message>
  </Error>
  <RequestId>d30c316f-d55b-4f61-bac2-fae28323e2a1</RequestId>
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
X-Amz-Date: 20261231T201356Z
Content-Length: 168
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<TestConnectionFunctionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <ConnectionObject>ZXhhbXBsZQ==</ConnectionObject>
</TestConnectionFunctionRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: c51b9c74-0dc0-4ff0-b3de-f5aae7dbe19b
content-length: 265
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Invalid parameter received. identifier</Message>
  </Error>
  <RequestId>c51b9c74-0dc0-4ff0-b3de-f5aae7dbe19b</RequestId>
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
X-Amz-Date: 20261231T201356Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<TestFunctionRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <EventObject>ZXhhbXBsZQ==</EventObject>
</TestFunctionRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: b2dbe63e-65af-470e-8a77-7504e2b224fc
content-length: 295
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>b2dbe63e-65af-470e-8a77-7504e2b224fc</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UntagResource

Remove tags from a CloudFront resource.

```http
POST /2020-05-31/tagging?Operation=Untag&Resource=example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<TagKeys xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/"></TagKeys>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
content-length: 443
date: Thu, 31 Dec 2026 20:13:56 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>MalformedXML</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resource&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ^arn:aws(-[a-z]+)*:cloudfront::[0-9]{12}:</Message>
  </Error>
  <RequestId>9a456816-fcd1-476f-9fe3-0cffb6440eb7</RequestId>
</ErrorResponse>
```

`400` `MalformedXML`: the placeholder values failed the operation's input validation.

### UpdateAnycastIpList

Updates an Anycast static IP list.

```http
PUT /2020-05-31/anycast-ip-list/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: fae7e6ef-35b9-4139-a095-9c6fccd271bc
content-length: 247
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>fae7e6ef-35b9-4139-a095-9c6fccd271bc</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### UpdateCachePolicy

Updates a cache policy configuration.

```http
PUT /2020-05-31/cache-policy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CachePolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
  <MinTTL>1</MinTTL>
</CachePolicyConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: b5cb5746-522e-4b65-b475-ab1d16f2bcc9
content-length: 271
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCachePolicy</Code>
    <Message>The specified cache policy does not exist.</Message>
  </Error>
  <RequestId>b5cb5746-522e-4b65-b475-ab1d16f2bcc9</RequestId>
</ErrorResponse>
```

`404` `NoSuchCachePolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateCloudFrontOriginAccessIdentity

Update an origin access identity.

```http
PUT /2020-05-31/origin-access-identity/cloudfront/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 201
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<CloudFrontOriginAccessIdentityConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Comment>example</Comment>
</CloudFrontOriginAccessIdentityConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 1db15214-fee1-4cf2-bcaa-13c9699621d5
content-length: 311
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchCloudFrontOriginAccessIdentity</Code>
    <Message>The specified CloudFront origin access identity does not exist.</Message>
  </Error>
  <RequestId>1db15214-fee1-4cf2-bcaa-13c9699621d5</RequestId>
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
X-Amz-Date: 20261231T201356Z
Content-Length: 299
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 73d55082-43be-49e2-b5fd-a5bda84d3fdf
content-length: 265
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Invalid parameter received. identifier</Message>
  </Error>
  <RequestId>73d55082-43be-49e2-b5fd-a5bda84d3fdf</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### UpdateConnectionGroup

Updates a connection group.

```http
PUT /2020-05-31/connection-group/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 0cc25a76-73b1-49d5-933c-3e2f1a0a0230
content-length: 272
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified connection group does not exist.</Message>
  </Error>
  <RequestId>0cc25a76-73b1-49d5-933c-3e2f1a0a0230</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateContinuousDeploymentPolicy

Updates a continuous deployment policy.

```http
PUT /2020-05-31/continuous-deployment-policy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 230
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: d7c26baf-7448-41c5-9539-2d67660bcf84
content-length: 302
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchContinuousDeploymentPolicy</Code>
    <Message>The specified continuous deployment policy does not exist.</Message>
  </Error>
  <RequestId>d7c26baf-7448-41c5-9539-2d67660bcf84</RequestId>
</ErrorResponse>
```

`404` `NoSuchContinuousDeploymentPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDistribution

Updates the configuration for a CloudFront distribution.

```http
PUT /2020-05-31/distribution/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 449
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 33c51867-31e3-4b49-a5fd-8bb98ab92ce3
content-length: 250
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>33c51867-31e3-4b49-a5fd-8bb98ab92ce3</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#5-updatedistribution) for a successful call.

### UpdateDistributionTenant

Updates a distribution tenant.

```http
PUT /2020-05-31/distribution-tenant/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: d7ffbd76-f856-4075-a62d-6256236281cf
content-length: 247
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>d7ffbd76-f856-4075-a62d-6256236281cf</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### UpdateDistributionWithStagingConfig

Copies the staging distribution's configuration to its corresponding primary distribution.

```http
PUT /2020-05-31/distribution/example/promote-staging-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 51fb01f3-cfb7-4bdb-9f68-b61db82b8bf3
content-length: 250
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDistribution</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>51fb01f3-cfb7-4bdb-9f68-b61db82b8bf3</RequestId>
</ErrorResponse>
```

`404` `NoSuchDistribution`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateDomainAssociation

We recommend that you use the UpdateDomainAssociation API operation to move a domain association, as it supports both standard distributions and distribution tenants.

```http
POST /2020-05-31/domain-association HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 178
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<UpdateDomainAssociationRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Domain>example</Domain>
  <TargetResource></TargetResource>
</UpdateDomainAssociationRequest>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amzn-requestid: 631b46e7-a537-4cb8-9553-d769f8f115ff
content-length: 312
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation UpdateDomainAssociation is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>631b46e7-a537-4cb8-9553-d769f8f115ff</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateFieldLevelEncryptionConfig

Update a field-level encryption configuration.

```http
PUT /2020-05-31/field-level-encryption/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<FieldLevelEncryptionConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
</FieldLevelEncryptionConfig>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: a9fb8775-a311-4753-8bf7-d2af387a97fa
content-length: 303
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionConfig</Code>
    <Message>The specified field level encryption config does not exist.</Message>
  </Error>
  <RequestId>a9fb8775-a311-4753-8bf7-d2af387a97fa</RequestId>
</ErrorResponse>
```

`404` `NoSuchFieldLevelEncryptionConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateFieldLevelEncryptionProfile

Update a field-level encryption profile.

```http
PUT /2020-05-31/field-level-encryption-profile/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 252
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 2a1cd40a-3aa1-47e1-8d8b-e89d8a0b804d
content-length: 305
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchFieldLevelEncryptionProfile</Code>
    <Message>The specified field level encryption profile does not exist.</Message>
  </Error>
  <RequestId>2a1cd40a-3aa1-47e1-8d8b-e89d8a0b804d</RequestId>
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
X-Amz-Date: 20261231T201356Z
Content-Length: 239
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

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
x-amzn-requestid: ec976fda-b7ba-4370-b0e2-707dde2e20f5
content-length: 295
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>ec976fda-b7ba-4370-b0e2-707dde2e20f5</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UpdateKeyGroup

Updates a key group.

```http
PUT /2020-05-31/key-group/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: d9aaba59-3315-4c52-8261-fc55b537861c
content-length: 265
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchResource</Code>
    <Message>The specified key group does not exist.</Message>
  </Error>
  <RequestId>d9aaba59-3315-4c52-8261-fc55b537861c</RequestId>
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
X-Amz-Date: 20261231T201356Z
Content-Length: 139
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

<UpdateKeyValueStoreRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Comment>example</Comment>
</UpdateKeyValueStoreRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: fd2f3198-c3f1-4139-9066-a4c35c12c0b3
content-length: 295
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>fd2f3198-c3f1-4139-9066-a4c35c12c0b3</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UpdateOriginAccessControl

Updates a CloudFront origin access control.

```http
PUT /2020-05-31/origin-access-control/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 276
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: c36c8aa1-6223-49ba-8f87-0ef8487cfd86
content-length: 257
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginAccessControl</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>c36c8aa1-6223-49ba-8f87-0ef8487cfd86</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginAccessControl`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateOriginRequestPolicy

Updates an origin request policy configuration.

```http
PUT /2020-05-31/origin-request-policy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 355
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 9723a75b-3f36-4084-8c05-a499548e75cb
content-length: 288
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchOriginRequestPolicy</Code>
    <Message>The specified origin request policy does not exist.</Message>
  </Error>
  <RequestId>9723a75b-3f36-4084-8c05-a499548e75cb</RequestId>
</ErrorResponse>
```

`404` `NoSuchOriginRequestPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdatePublicKey

Update public key information.

```http
PUT /2020-05-31/public-key/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 185
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<PublicKeyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <CallerReference>example</CallerReference>
  <Name>example</Name>
  <EncodedKey>example</EncodedKey>
</PublicKeyConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 1d23f284-5e24-42d6-81cc-e720bd58c371
content-length: 295
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>1d23f284-5e24-42d6-81cc-e720bd58c371</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UpdateRealtimeLogConfig

Updates a real-time log configuration.

```http
PUT /2020-05-31/realtime-log-config HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 9d0e1bfc-c5e7-456a-997d-94233380f7b1
content-length: 263
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Invalid parameter received. Name/ARN</Message>
  </Error>
  <RequestId>9d0e1bfc-c5e7-456a-997d-94233380f7b1</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### UpdateResponseHeadersPolicy

Updates a response headers policy.

```http
PUT /2020-05-31/response-headers-policy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<ResponseHeadersPolicyConfig xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Name>example</Name>
</ResponseHeadersPolicyConfig>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 159931cc-3565-4f07-88e0-5ae7e59aff24
content-length: 295
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidIfMatchVersion</Code>
    <Message>The If-Match version is missing or not valid for the resource.</Message>
  </Error>
  <RequestId>159931cc-3565-4f07-88e0-5ae7e59aff24</RequestId>
</ErrorResponse>
```

`400` `InvalidIfMatchVersion`: the placeholder values failed the operation's input validation.

### UpdateStreamingDistribution

Update a streaming distribution.

```http
PUT /2020-05-31/streaming-distribution/example/config HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 391
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 4e9c3154-fd3a-4e0a-b83b-50c15c5905bc
content-length: 316
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation UpdateStreamingDistribution is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>4e9c3154-fd3a-4e0a-b83b-50c15c5905bc</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### UpdateTrustStore

Updates a trust store.

```http
PUT /2020-05-31/trust-store/example HTTP/1.1
If-Match: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=host;if-match;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amzn-requestid: 4ba6c40b-66b1-473a-b204-f179301ceffd
content-length: 314
date: Thu, 31 Dec 2026 20:13:56 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationException</Code>
    <Message>union &apos;CaCertificatesBundleSource&apos; had no member set</Message>
  </Error>
  <RequestId>4ba6c40b-66b1-473a-b204-f179301ceffd</RequestId>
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
X-Amz-Date: 20261231T201356Z
Content-Length: 295
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;if-match;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 856600b7-fcea-43b5-b780-8945f30f0e5d
content-length: 247
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidArgument</Code>
    <Message>Id format is invalid</Message>
  </Error>
  <RequestId>856600b7-fcea-43b5-b780-8945f30f0e5d</RequestId>
</ErrorResponse>
```

`400` `InvalidArgument`: the placeholder values failed the operation's input validation.

### VerifyDnsConfiguration

Verify the DNS configuration for your domain names.

```http
POST /2020-05-31/verify-dns-configuration HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201356Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudfront/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<VerifyDnsConfigurationRequest xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Identifier>example</Identifier>
</VerifyDnsConfigurationRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: application/xml
x-amzn-requestid: 96157a3b-b7ae-4f0f-a8de-a497966e06ee
content-length: 279
date: Thu, 31 Dec 2026 20:13:56 GMT

<ErrorResponse xmlns="http://cloudfront.amazonaws.com/doc/2020-05-31/">
  <Error>
    <Type>Sender</Type>
    <Code>EntityNotFound</Code>
    <Message>The specified distribution tenant doesn&apos;t exist.</Message>
  </Error>
  <RequestId>96157a3b-b7ae-4f0f-a8de-a497966e06ee</RequestId>
</ErrorResponse>
```

`404` `EntityNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.
