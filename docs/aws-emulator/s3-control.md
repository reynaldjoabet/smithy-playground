# Amazon S3 Control

## Wire protocol

- **Protocol:** `restXml`
- **SDK id:** `S3 Control`
- **sigv4 signing name:** `s3`
- **Endpoint prefix:** `s3-control`
- **ARN namespace:** `s3`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `s3`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListAccessPoints`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:s3" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -H 'x-amz-account-id: 000000000000' \
  'https://127.0.0.1:9297/v20180820/accesspoint'
```

## End-to-end walkthrough

Block public access for the whole account, then create a bucket and an access point for it, look the access point up, and delete them. Every call names the account in `x-amz-account-id`. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. PutPublicAccessBlock

Applies to every bucket of the account, whatever the bucket's own settings.

**Request**

```http
PUT /v20180820/configuration/publicAccessBlock HTTP/1.1
Content-Type: application/xml
x-amz-account-id: 000000000000
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 55c695d3f9ad26859fe700c31917a5e82f53494d8734eefe7c91d8bdb66aa9cc
Content-Length: 297
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PublicAccessBlockConfiguration xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <BlockPublicAcls>true</BlockPublicAcls>
  <IgnorePublicAcls>true</IgnorePublicAcls>
  <BlockPublicPolicy>true</BlockPublicPolicy>
  <RestrictPublicBuckets>true</RestrictPublicBuckets>
</PublicAccessBlockConfiguration>
```

**Response**

```http
HTTP/1.1 200 OK
content-length: 0
date: Thu, 31 Dec 2026 20:14:57 GMT
```

### 2. GetPublicAccessBlock

**Request**

```http
GET /v20180820/configuration/publicAccessBlock HTTP/1.1
x-amz-account-id: 000000000000
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
content-length: 297
date: Thu, 31 Dec 2026 20:14:57 GMT

<PublicAccessBlockConfiguration xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <BlockPublicAcls>true</BlockPublicAcls>
  <IgnorePublicAcls>true</IgnorePublicAcls>
  <BlockPublicPolicy>true</BlockPublicPolicy>
  <RestrictPublicBuckets>true</RestrictPublicBuckets>
</PublicAccessBlockConfiguration>
```

### 3. Amazon Simple Storage Service: CreateBucket

**Request**

```http
PUT /docs-demo-ap HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
x-amz-bucket-arn: arn:aws:s3:::docs-demo-ap
location: /docs-demo-ap
x-amz-request-id: 0003CKIVT6AUYMW5
x-amz-id-2: g9NxHeYksHOLBrzVws63C+gRfh+iXhficLJa9mGKttxqZoq8hlbZnzTaOHg1WMRC
server: AmazonS3
content-length: 0
date: Thu, 31 Dec 2026 20:14:57 GMT
```

### 4. CreateAccessPoint

A named entry point to the bucket, with its own policy and network origin.

**Request**

```http
PUT /v20180820/accesspoint/docs-demo-readers HTTP/1.1
Content-Type: application/xml
x-amz-account-id: 000000000000
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 4c7b01fc1c8103731bbbb703b4e9b584f17fb050f442b98b1f7b60c4314b752b
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<CreateAccessPointRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Bucket>docs-demo-ap</Bucket>
</CreateAccessPointRequest>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
content-length: 272
date: Thu, 31 Dec 2026 20:14:57 GMT

<CreateAccessPointResult xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <AccessPointArn>arn:aws:s3:us-east-1:000000000000:accesspoint/docs-demo-readers</AccessPointArn>
  <Alias>docs-demo-readers-77d21bb062da73a999884c9830-s3alias</Alias>
</CreateAccessPointResult>
```

### 5. GetAccessPoint

**Request**

```http
GET /v20180820/accesspoint/docs-demo-readers HTTP/1.1
x-amz-account-id: 000000000000
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
content-length: 1015
date: Thu, 31 Dec 2026 20:14:57 GMT

<GetAccessPointResult xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Name>docs-demo-readers</Name>
  <Bucket>docs-demo-ap</Bucket>
  <NetworkOrigin>Internet</NetworkOrigin>
  <PublicAccessBlockConfiguration>
    <BlockPublicAcls>true</BlockPublicAcls>
    <IgnorePublicAcls>true</IgnorePublicAcls>
    <BlockPublicPolicy>true</BlockPublicPolicy>
    <RestrictPublicBuckets>true</RestrictPublicBuckets>
  </PublicAccessBlockConfiguration>
  <CreationDate>2026-12-31T20:14:57Z</CreationDate>
  <Alias>docs-demo-readers-77d21bb062da73a999884c9830-s3alias</Alias>
  <AccessPointArn>arn:aws:s3:us-east-1:000000000000:accesspoint/docs-demo-readers</AccessPointArn>
  <Endpoints>
    <entry>
      <key>ipv4</key>
      <value>127.0.0.1:9297</value>
    </entry>
    <entry>
      <key>fips</key>
      <value>127.0.0.1:9297</value>
    </entry>
    <entry>
      <key>fips_dualstack</key>
      <value>127.0.0.1:9297</value>
    </entry>
    <entry>
      <key>dualstack</key>
      <value>127.0.0.1:9297</value>
    </entry>
  </Endpoints>
  <BucketAccountId>000000000000</BucketAccountId>
  <AccessPointType>Regular</AccessPointType>
</GetAccessPointResult>
```

### 6. ListAccessPoints

**Request**

```http
GET /v20180820/accesspoint?bucket=docs-demo-ap HTTP/1.1
x-amz-account-id: 000000000000
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
content-length: 519
date: Thu, 31 Dec 2026 20:14:57 GMT

<ListAccessPointsResult xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <AccessPointList>
    <AccessPoint>
      <Name>docs-demo-readers</Name>
      <NetworkOrigin>Internet</NetworkOrigin>
      <Bucket>docs-demo-ap</Bucket>
      <AccessPointArn>arn:aws:s3:us-east-1:000000000000:accesspoint/docs-demo-readers</AccessPointArn>
      <Alias>docs-demo-readers-77d21bb062da73a999884c9830-s3alias</Alias>
      <BucketAccountId>000000000000</BucketAccountId>
      <AccessPointType>Regular</AccessPointType>
    </AccessPoint>
  </AccessPointList>
</ListAccessPointsResult>
```

### 7. DeleteAccessPoint

**Request**

```http
DELETE /v20180820/accesspoint/docs-demo-readers HTTP/1.1
x-amz-account-id: 000000000000
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
date: Thu, 31 Dec 2026 20:14:57 GMT
```

### 8. Amazon Simple Storage Service: DeleteBucket

**Request**

```http
DELETE /docs-demo-ap HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
x-amz-request-id: 0003NJ48IQIE522C
x-amz-id-2: EEx5PWiCcakQRRMgEGyAX5CE6ZKrMfkdYmhY4HxU2jfNp3KujWEpkdjjPYJFpT9E
server: AmazonS3
date: Thu, 31 Dec 2026 20:14:57 GMT
```

### 9. DeletePublicAccessBlock

**Request**

```http
DELETE /v20180820/configuration/publicAccessBlock HTTP/1.1
x-amz-account-id: 000000000000
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
date: Thu, 31 Dec 2026 20:14:57 GMT
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 97 operations, 0 accepted the placeholder call, 1 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AssociateAccessGrantsIdentityCenter

Associate your S3 Access Grants instance with an Amazon Web Services IAM Identity Center instance.

```http
POST /v20180820/accessgrantsinstance/identitycenter HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 30136c56274a107183ee8752b5f9efae9bb06104d63c3b720836d1ed73fd1efc
Content-Length: 235
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<AssociateAccessGrantsIdentityCenterRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <IdentityCenterArn>arn:aws:s3:us-east-1:000000000000:example/example</IdentityCenterArn>
</AssociateAccessGrantsIdentityCenterRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 832C355CDE1ED9B3
x-amz-id-2: 4f10ff6bd412a61e91215d0d87c6a6405620952cc41151e5fa54493663205443
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>832C355CDE1ED9B3</RequestId>
  <HostId>4f10ff6bd412a61e91215d0d87c6a6405620952cc41151e5fa54493663205443</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### CreateAccessGrant

Creates an access grant that gives a grantee access to your S3 data.

```http
POST /v20180820/accessgrantsinstance/grant HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 6053121255c1c8b5d7122a4bb6074e85b3b0725988722e7e44a96bb64edb5538
Content-Length: 215
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<CreateAccessGrantRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <AccessGrantsLocationId>example</AccessGrantsLocationId>
  <Grantee></Grantee>
  <Permission>READ</Permission>
</CreateAccessGrantRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: F6BE970B9B3CD553
x-amz-id-2: 7c5de061b30cd876d821e09892f0a192f886085c39d4bc17e82bbd4231e2c04b
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>F6BE970B9B3CD553</RequestId>
  <HostId>7c5de061b30cd876d821e09892f0a192f886085c39d4bc17e82bbd4231e2c04b</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### CreateAccessGrantsInstance

Creates an S3 Access Grants instance, which serves as a logical grouping for access grants.

```http
POST /v20180820/accessgrantsinstance HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 5AC1ECC5C67A749D
x-amz-id-2: 8bf7a7f67dc58772dedd3864deb2e8986e50161be6318ffa66d49562b5b86e08
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>5AC1ECC5C67A749D</RequestId>
  <HostId>8bf7a7f67dc58772dedd3864deb2e8986e50161be6318ffa66d49562b5b86e08</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### CreateAccessGrantsLocation

The S3 data location that you would like to register in your S3 Access Grants instance.

```http
POST /v20180820/accessgrantsinstance/location HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: fedf43e93b84618a6a501008bcb15c6dded7b33b9c02b15776108fafadbd210b
Content-Length: 241
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<CreateAccessGrantsLocationRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <LocationScope>example</LocationScope>
  <IAMRoleArn>arn:aws:s3:us-east-1:000000000000:example/example</IAMRoleArn>
</CreateAccessGrantsLocationRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: CB2DC3EAE67A9321
x-amz-id-2: 829466db59fa9494473b96509d88b742649b35b1877ee605b0eb4b80c91d29e9
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>CB2DC3EAE67A9321</RequestId>
  <HostId>829466db59fa9494473b96509d88b742649b35b1877ee605b0eb4b80c91d29e9</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### CreateAccessPoint

Creates an access point and associates it to a specified bucket.

```http
PUT /v20180820/accesspoint/example HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: bd1cf4e3ecf6dde8ce9ba4cfafd15c0f284755469a6063d7ad1b7588f2eb7ed0
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<CreateAccessPointRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Bucket>example</Bucket>
</CreateAccessPointRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 7DAFDDC2BBD66ACD
x-amz-id-2: 50744b41ef13081770c403c4cf240450dad32287496533b9379563a28221018d
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>7DAFDDC2BBD66ACD</RequestId>
  <HostId>50744b41ef13081770c403c4cf240450dad32287496533b9379563a28221018d</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization. See [the walkthrough](#4-createaccesspoint) for a successful call.

### CreateAccessPointForObjectLambda

This operation is not supported by directory buckets.

```http
PUT /v20180820/accesspointforobjectlambda/example HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: b1edb5b1cb90d5dd79f7a07eea623d74475a9391d17f9fff732c29b949b96b4e
Content-Length: 537
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<CreateAccessPointForObjectLambdaRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Configuration>
    <SupportingAccessPoint>example</SupportingAccessPoint>
    <TransformationConfigurations>
      <TransformationConfiguration>
        <Actions>
          <Action>GetObject</Action>
        </Actions>
        <ContentTransformation>
          <AwsLambda>
            <FunctionArn>arn:aws:s3:us-east-1:000000000000:example/example</FunctionArn>
          </AwsLambda>
        </ContentTransformation>
      </TransformationConfiguration>
    </TransformationConfigurations>
  </Configuration>
</CreateAccessPointForObjectLambdaRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 7D0F923FAD83C81C
x-amz-id-2: c84f98bb3289272859f01b86396a293940386393334a931c03cb8b0e78c761c1
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>7D0F923FAD83C81C</RequestId>
  <HostId>c84f98bb3289272859f01b86396a293940386393334a931c03cb8b0e78c761c1</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### CreateBucket

This action creates an Amazon S3 on Outposts bucket.

```http
PUT /v20180820/bucket/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amz-request-id: EB8F1AAE418FA968
x-amz-id-2: 2ece897272e23997e8c19ded26ce4a9e591741403e5ffd2cbec1e1e3739ccfad
content-length: 364
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation CreateBucket is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>EB8F1AAE418FA968</RequestId>
  <HostId>2ece897272e23997e8c19ded26ce4a9e591741403e5ffd2cbec1e1e3739ccfad</HostId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### CreateJob

This operation creates an S3 Batch Operations job.

```http
POST /v20180820/jobs HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: b15ccf52fbf524f2f9e612dfc5077083dae17157d8de471a151c1176e172e2e8
Content-Length: 297
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<CreateJobRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Operation></Operation>
  <Report>
    <Enabled>false</Enabled>
  </Report>
  <ClientRequestToken>example</ClientRequestToken>
  <Priority>1</Priority>
  <RoleArn>arn:aws:s3:us-east-1:000000000000:example/example</RoleArn>
</CreateJobRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: E0F14777784B83F1
x-amz-id-2: 6ba273a01bce4fb29353eee2b55babd072a8f317e72786b3b2414f07f7a851db
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>E0F14777784B83F1</RequestId>
  <HostId>6ba273a01bce4fb29353eee2b55babd072a8f317e72786b3b2414f07f7a851db</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### CreateMultiRegionAccessPoint

This operation is not supported by directory buckets.

```http
POST /v20180820/async-requests/mrap/create HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 03d1c41384417343a15d96b7ab134564b8ef5f195210de61672b2f25e800efff
Content-Length: 266
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<CreateMultiRegionAccessPointRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <ClientToken>example</ClientToken>
  <Details>
    <Name>example</Name>
    <Regions>
      <Region>
        <Bucket>example</Bucket>
      </Region>
    </Regions>
  </Details>
</CreateMultiRegionAccessPointRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 0A2F5774D104264A
x-amz-id-2: 4c682104cc69fc85ffb0c20edcb47c74c35a06505c7401c2047fdbcaa0ae8877
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>0A2F5774D104264A</RequestId>
  <HostId>4c682104cc69fc85ffb0c20edcb47c74c35a06505c7401c2047fdbcaa0ae8877</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### CreateStorageLensGroup

Creates a new S3 Storage Lens group and associates it with the specified Amazon Web Services account ID.

```http
POST /v20180820/storagelensgroup HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 5bf4d254e56a8b429a37069957918b3c8b64f66e6d3422f7b2d79a92bc6102ac
Content-Length: 195
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<CreateStorageLensGroupRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <StorageLensGroup>
    <Name>example</Name>
    <Filter></Filter>
  </StorageLensGroup>
</CreateStorageLensGroupRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 84D8D9B43CA75A1E
x-amz-id-2: 0c06e96fcfd5e6d96402bb5b90a9855cb59fe7e7fa68335554d86a599538d3a6
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>84D8D9B43CA75A1E</RequestId>
  <HostId>0c06e96fcfd5e6d96402bb5b90a9855cb59fe7e7fa68335554d86a599538d3a6</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessGrant

Deletes the access grant from the S3 Access Grants instance.

```http
DELETE /v20180820/accessgrantsinstance/grant/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 71C87F106BE12926
x-amz-id-2: f34925d089a5688707e6a5fe16104caabae6c050578734b27380eefa97a524e4
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>71C87F106BE12926</RequestId>
  <HostId>f34925d089a5688707e6a5fe16104caabae6c050578734b27380eefa97a524e4</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessGrantsInstance

Deletes your S3 Access Grants instance.

```http
DELETE /v20180820/accessgrantsinstance HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 56D4D43B1723168F
x-amz-id-2: 73ee4a1b7bee8a7fd45cb1c0b8615855aecf44b7d5199a249b1f08445955aded
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>56D4D43B1723168F</RequestId>
  <HostId>73ee4a1b7bee8a7fd45cb1c0b8615855aecf44b7d5199a249b1f08445955aded</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessGrantsInstanceResourcePolicy

Deletes the resource policy of the S3 Access Grants instance.

```http
DELETE /v20180820/accessgrantsinstance/resourcepolicy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 2154481EF6005F70
x-amz-id-2: 3b1ea399fa104c2fd834a1d5d2cfeecdf935e8a4a1deda710882ab3b5e9dd132
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>2154481EF6005F70</RequestId>
  <HostId>3b1ea399fa104c2fd834a1d5d2cfeecdf935e8a4a1deda710882ab3b5e9dd132</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessGrantsLocation

Deregisters a location from your S3 Access Grants instance.

```http
DELETE /v20180820/accessgrantsinstance/location/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 840B8281CACBB53F
x-amz-id-2: 8df41761f69614b70294e24f3efca23bd245d70d98370d40c26fba5f49f7c554
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>840B8281CACBB53F</RequestId>
  <HostId>8df41761f69614b70294e24f3efca23bd245d70d98370d40c26fba5f49f7c554</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessPoint

Deletes the specified access point.

```http
DELETE /v20180820/accesspoint/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: D7390164842C4E90
x-amz-id-2: fe6a072e4164c32620e1053b894687c2bf9f6b2db4f3d0c7c1d4aa1b77f8e1b6
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>D7390164842C4E90</RequestId>
  <HostId>fe6a072e4164c32620e1053b894687c2bf9f6b2db4f3d0c7c1d4aa1b77f8e1b6</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization. See [the walkthrough](#7-deleteaccesspoint) for a successful call.

### DeleteAccessPointForObjectLambda

This operation is not supported by directory buckets.

```http
DELETE /v20180820/accesspointforobjectlambda/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: A2C335B064F88C7D
x-amz-id-2: ab5aee922a27ebc0f36209e5e591ff958a408647e459c4d73ed1753f55cf67b9
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>A2C335B064F88C7D</RequestId>
  <HostId>ab5aee922a27ebc0f36209e5e591ff958a408647e459c4d73ed1753f55cf67b9</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessPointPolicy

Deletes the access point policy for the specified access point.

```http
DELETE /v20180820/accesspoint/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 688E8E21862BB58C
x-amz-id-2: 0e85614216d33f6c95617ce11f635554db3137917a27218c6f2b2d049a23d780
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>688E8E21862BB58C</RequestId>
  <HostId>0e85614216d33f6c95617ce11f635554db3137917a27218c6f2b2d049a23d780</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessPointPolicyForObjectLambda

This operation is not supported by directory buckets.

```http
DELETE /v20180820/accesspointforobjectlambda/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: C4FA43071A832F1D
x-amz-id-2: 722f8ea4fee67992fe84d55019f3e3d361ddb1f47a1cedcdd0ceb36239a11c4f
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>C4FA43071A832F1D</RequestId>
  <HostId>722f8ea4fee67992fe84d55019f3e3d361ddb1f47a1cedcdd0ceb36239a11c4f</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessPointScope

Deletes an existing access point scope for a directory bucket.

```http
DELETE /v20180820/accesspoint/example/scope HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amz-request-id: F9455DD7CC04C2C2
x-amz-id-2: a9f4857db71673a78b720f6eb91ddde3e32dbea8f92770f8adbc81736fe885f9
content-length: 339
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidRequest</Code>
    <Message>Request invalid</Message>
    <AccountId>000000000000</AccountId>
  </Error>
  <RequestId>F9455DD7CC04C2C2</RequestId>
  <HostId>a9f4857db71673a78b720f6eb91ddde3e32dbea8f92770f8adbc81736fe885f9</HostId>
</ErrorResponse>
```

`400` `InvalidRequest`: the placeholder values failed the operation's input validation.

### DeleteBucket

This action deletes an Amazon S3 on Outposts bucket.

```http
DELETE /v20180820/bucket/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 3298F1240D2483E1
x-amz-id-2: 08c78c00714109b4d2a1f005d467f4921dda12f43f705e6fb06bf7cad4b34d90
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>3298F1240D2483E1</RequestId>
  <HostId>08c78c00714109b4d2a1f005d467f4921dda12f43f705e6fb06bf7cad4b34d90</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteBucketLifecycleConfiguration

This action deletes an Amazon S3 on Outposts bucket's lifecycle configuration.

```http
DELETE /v20180820/bucket/example/lifecycleconfiguration HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 2AB167AD6D8096BF
x-amz-id-2: d1c098a96f725aeab8c8997111fb6d8762aa7f8cbd08b2322c2dd89480e0e5f7
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>2AB167AD6D8096BF</RequestId>
  <HostId>d1c098a96f725aeab8c8997111fb6d8762aa7f8cbd08b2322c2dd89480e0e5f7</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteBucketPolicy

This action deletes an Amazon S3 on Outposts bucket policy.

```http
DELETE /v20180820/bucket/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 7931C33C1225ED91
x-amz-id-2: 7e9d204be546b2ab8867454355ffa2c0b3ca1e3f70f08530368159b801ed617e
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>7931C33C1225ED91</RequestId>
  <HostId>7e9d204be546b2ab8867454355ffa2c0b3ca1e3f70f08530368159b801ed617e</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteBucketReplication

This operation deletes an Amazon S3 on Outposts bucket's replication configuration.

```http
DELETE /v20180820/bucket/example/replication HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: D49679F4E4C2B6A9
x-amz-id-2: 379be1e9d38b0e0898beb4e00da42624bfc8424142f815e9684d3cba2f7c99a4
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>D49679F4E4C2B6A9</RequestId>
  <HostId>379be1e9d38b0e0898beb4e00da42624bfc8424142f815e9684d3cba2f7c99a4</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteBucketTagging

This action deletes an Amazon S3 on Outposts bucket's tags.

```http
DELETE /v20180820/bucket/example/tagging HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: ED64D46974E80F3F
x-amz-id-2: 38b8d04ddba4a9a62fa5c763fdd090b070809f7731c88027755d0e1eb9af85bc
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>ED64D46974E80F3F</RequestId>
  <HostId>38b8d04ddba4a9a62fa5c763fdd090b070809f7731c88027755d0e1eb9af85bc</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteJobTagging

Removes the entire tag set from the specified S3 Batch Operations job.

```http
DELETE /v20180820/jobs/example/tagging HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: D5189FB65E4A9024
x-amz-id-2: 318f7f5192b2a79e1605d4220d9bf2f92dca458ef5ca2cbd702b8ffff8eee3fa
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>D5189FB65E4A9024</RequestId>
  <HostId>318f7f5192b2a79e1605d4220d9bf2f92dca458ef5ca2cbd702b8ffff8eee3fa</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteMultiRegionAccessPoint

This operation is not supported by directory buckets.

```http
POST /v20180820/async-requests/mrap/delete HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 7aaf875126d1b73047f70a057a74d9434bcdfabe6e26d3b00ff31931f945822b
Content-Length: 206
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<DeleteMultiRegionAccessPointRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <ClientToken>example</ClientToken>
  <Details>
    <Name>example</Name>
  </Details>
</DeleteMultiRegionAccessPointRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 5EECA0CCE09E39F0
x-amz-id-2: 18b4d0e8e17d29e0fe14a2b886482a59718eb94fd1eecc7504f288f730c8f596
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>5EECA0CCE09E39F0</RequestId>
  <HostId>18b4d0e8e17d29e0fe14a2b886482a59718eb94fd1eecc7504f288f730c8f596</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeletePublicAccessBlock

This operation is not supported by directory buckets.

```http
DELETE /v20180820/configuration/publicAccessBlock HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: DBF10A14C7442BA6
x-amz-id-2: d9802d08cab5aa1fb7dd6220fd3c26a79c292597cdab9467bc2488fc4ae06de8
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>DBF10A14C7442BA6</RequestId>
  <HostId>d9802d08cab5aa1fb7dd6220fd3c26a79c292597cdab9467bc2488fc4ae06de8</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization. See [the walkthrough](#9-deletepublicaccessblock) for a successful call.

### DeleteStorageLensConfiguration

This operation is not supported by directory buckets.

```http
DELETE /v20180820/storagelens/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 9CEFB9AF06303516
x-amz-id-2: 6c195b11f8bafa0056b49e58b51da45d2f95fcaeb109c53cafb5b1215473d693
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>9CEFB9AF06303516</RequestId>
  <HostId>6c195b11f8bafa0056b49e58b51da45d2f95fcaeb109c53cafb5b1215473d693</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteStorageLensConfigurationTagging

This operation is not supported by directory buckets.

```http
DELETE /v20180820/storagelens/example/tagging HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: B3142C3A0EF41163
x-amz-id-2: 7387baaa40cdd5f40a12565a7c612dd4ad96925031b8200208bb6a5f1c4497e2
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>B3142C3A0EF41163</RequestId>
  <HostId>7387baaa40cdd5f40a12565a7c612dd4ad96925031b8200208bb6a5f1c4497e2</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteStorageLensGroup

Deletes an existing S3 Storage Lens group.

```http
DELETE /v20180820/storagelensgroup/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: A391B20614BEC5E2
x-amz-id-2: 0b4f76230b118a39e81820ef5bd6ced77a21a8420b0dd9d3b7c0649f8b18ead3
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>A391B20614BEC5E2</RequestId>
  <HostId>0b4f76230b118a39e81820ef5bd6ced77a21a8420b0dd9d3b7c0649f8b18ead3</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DescribeJob

Retrieves the configuration parameters and status for a Batch Operations job.

```http
GET /v20180820/jobs/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 8A01D963441698BE
x-amz-id-2: dbbb58d0ffe64bb851a48dcfac2b19e8ca687f498684a0181e41d8849a6554f6
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>8A01D963441698BE</RequestId>
  <HostId>dbbb58d0ffe64bb851a48dcfac2b19e8ca687f498684a0181e41d8849a6554f6</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DescribeMultiRegionAccessPointOperation

This operation is not supported by directory buckets.

```http
GET /v20180820/async-requests/mrap/arn%3Aaws%3As3%3Aus-east-1%3A000000000000%3Aexample/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: A94326401507FE0E
x-amz-id-2: 11ce252ccdb552c5d42bd334cad222698fc5d0add4af9fbf4d0448a4ea2124d2
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>A94326401507FE0E</RequestId>
  <HostId>11ce252ccdb552c5d42bd334cad222698fc5d0add4af9fbf4d0448a4ea2124d2</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DissociateAccessGrantsIdentityCenter

Dissociates the Amazon Web Services IAM Identity Center instance from the S3 Access Grants instance.

```http
DELETE /v20180820/accessgrantsinstance/identitycenter HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: FAF550B8704CE606
x-amz-id-2: b15d19ea542fb0494a1cb917365b0acc654cae2d8bdb8a29638c0eb229ea819e
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>FAF550B8704CE606</RequestId>
  <HostId>b15d19ea542fb0494a1cb917365b0acc654cae2d8bdb8a29638c0eb229ea819e</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessGrant

Get the details of an access grant from your S3 Access Grants instance.

```http
GET /v20180820/accessgrantsinstance/grant/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: ECA9FD83789708E4
x-amz-id-2: 7fdbbef04d19480c7cc27fb2a3402691ca52fd90bab150e9973adeb8cd859b67
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>ECA9FD83789708E4</RequestId>
  <HostId>7fdbbef04d19480c7cc27fb2a3402691ca52fd90bab150e9973adeb8cd859b67</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessGrantsInstance

Retrieves the S3 Access Grants instance for a Region in your account.

```http
GET /v20180820/accessgrantsinstance HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 6C995510E2CF8C1C
x-amz-id-2: 2d73edab8f8dc34cc6b39855ec93e84480a97bba99173fb49f33f01b3fe13b84
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>6C995510E2CF8C1C</RequestId>
  <HostId>2d73edab8f8dc34cc6b39855ec93e84480a97bba99173fb49f33f01b3fe13b84</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessGrantsInstanceForPrefix

Retrieve the S3 Access Grants instance that contains a particular prefix.

```http
GET /v20180820/accessgrantsinstance/prefix?s3prefix=example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: E2FA28B2F030DD8D
x-amz-id-2: 57379f48362614cbef0d4bf70ece23a4bb097b91ad010ec67a5c553a615d067f
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>E2FA28B2F030DD8D</RequestId>
  <HostId>57379f48362614cbef0d4bf70ece23a4bb097b91ad010ec67a5c553a615d067f</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessGrantsInstanceResourcePolicy

Returns the resource policy of the S3 Access Grants instance.

```http
GET /v20180820/accessgrantsinstance/resourcepolicy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: CABF544712C04F3D
x-amz-id-2: 03b112473d27114f2036b6ccd66ef9e0f95096202ee0f14c58114a163d60aa48
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>CABF544712C04F3D</RequestId>
  <HostId>03b112473d27114f2036b6ccd66ef9e0f95096202ee0f14c58114a163d60aa48</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessGrantsLocation

Retrieves the details of a particular location registered in your S3 Access Grants instance.

```http
GET /v20180820/accessgrantsinstance/location/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 7D2AA83E61A9902F
x-amz-id-2: 92a14ec63a8f4c8d9dfaf24cc3da88dbb0fbccd7fd0aab9a223eef8783bffc69
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>7D2AA83E61A9902F</RequestId>
  <HostId>92a14ec63a8f4c8d9dfaf24cc3da88dbb0fbccd7fd0aab9a223eef8783bffc69</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPoint

Returns configuration information about the specified access point.

```http
GET /v20180820/accesspoint/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: FB564524E4E14CFE
x-amz-id-2: a40c630886e819b09429996c445b4a6148d8c058e7c64da0419d138641b3f213
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>FB564524E4E14CFE</RequestId>
  <HostId>a40c630886e819b09429996c445b4a6148d8c058e7c64da0419d138641b3f213</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization. See [the walkthrough](#5-getaccesspoint) for a successful call.

### GetAccessPointConfigurationForObjectLambda

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspointforobjectlambda/example/configuration HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 473781C26BD18946
x-amz-id-2: b0010e5f18dd8d0b5bce9a5ceac43ab31cc18f66218edb9461214fb0a4b26b07
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>473781C26BD18946</RequestId>
  <HostId>b0010e5f18dd8d0b5bce9a5ceac43ab31cc18f66218edb9461214fb0a4b26b07</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPointForObjectLambda

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspointforobjectlambda/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: BE833A23E649B226
x-amz-id-2: c997bdfecf25217c656204b62f47a1c052eae8f470b177fbb00c06ae08fa0824
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>BE833A23E649B226</RequestId>
  <HostId>c997bdfecf25217c656204b62f47a1c052eae8f470b177fbb00c06ae08fa0824</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPointPolicy

Returns the access point policy associated with the specified access point.

```http
GET /v20180820/accesspoint/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: CF65338AD602F963
x-amz-id-2: dfa22e5a5dc362121ef38fef97045568a7eac282f8ecb2bbc242a40ee9a26536
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>CF65338AD602F963</RequestId>
  <HostId>dfa22e5a5dc362121ef38fef97045568a7eac282f8ecb2bbc242a40ee9a26536</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPointPolicyForObjectLambda

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspointforobjectlambda/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 25552DD447D00171
x-amz-id-2: 6dd7b73f81f55ea99a904d45ea4fccb151d9466db649566c5ad64534e8cbda41
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>25552DD447D00171</RequestId>
  <HostId>6dd7b73f81f55ea99a904d45ea4fccb151d9466db649566c5ad64534e8cbda41</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPointPolicyStatus

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspoint/example/policyStatus HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 51281E8CBF112A52
x-amz-id-2: 57acc440b0f3c5129be9101e5f149d83800f1426c7f934fb69baeefa815ebea8
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>51281E8CBF112A52</RequestId>
  <HostId>57acc440b0f3c5129be9101e5f149d83800f1426c7f934fb69baeefa815ebea8</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPointPolicyStatusForObjectLambda

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspointforobjectlambda/example/policyStatus HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 5942C523F254A3D9
x-amz-id-2: 31fc480a5c97eaef1b73e04854450066c65136e41e88dd9b9f5da923a28185ac
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>5942C523F254A3D9</RequestId>
  <HostId>31fc480a5c97eaef1b73e04854450066c65136e41e88dd9b9f5da923a28185ac</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPointScope

Returns the access point scope for a directory bucket.

```http
GET /v20180820/accesspoint/example/scope HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amz-request-id: 699692D78EC6AA01
x-amz-id-2: 529cd61fb1c2bffa42243585c5c33886a89f7759610a10b0867fe17732ea51ce
content-length: 339
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidRequest</Code>
    <Message>Request invalid</Message>
    <AccountId>000000000000</AccountId>
  </Error>
  <RequestId>699692D78EC6AA01</RequestId>
  <HostId>529cd61fb1c2bffa42243585c5c33886a89f7759610a10b0867fe17732ea51ce</HostId>
</ErrorResponse>
```

`400` `InvalidRequest`: the placeholder values failed the operation's input validation.

### GetBucket

Gets an Amazon S3 on Outposts bucket.

```http
GET /v20180820/bucket/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 1D4AC18A6D54B62B
x-amz-id-2: 9e589a69ee20b0138ac1b47cffa3e63162ecf05021b0905e1e8f64cf9f3c9d16
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>1D4AC18A6D54B62B</RequestId>
  <HostId>9e589a69ee20b0138ac1b47cffa3e63162ecf05021b0905e1e8f64cf9f3c9d16</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetBucketLifecycleConfiguration

This action gets an Amazon S3 on Outposts bucket's lifecycle configuration.

```http
GET /v20180820/bucket/example/lifecycleconfiguration HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: CE6C7C2BD2854ECF
x-amz-id-2: 5a416572760f53d3b15368c91df7edaed66b9fa547f11667100ba3429165bf01
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>CE6C7C2BD2854ECF</RequestId>
  <HostId>5a416572760f53d3b15368c91df7edaed66b9fa547f11667100ba3429165bf01</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetBucketPolicy

This action gets a bucket policy for an Amazon S3 on Outposts bucket.

```http
GET /v20180820/bucket/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 1720DAD497B5FF9E
x-amz-id-2: 624b8eb42c220e8e9c75ea6a061604a7d1a9fba5aa571b88784f262849228448
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>1720DAD497B5FF9E</RequestId>
  <HostId>624b8eb42c220e8e9c75ea6a061604a7d1a9fba5aa571b88784f262849228448</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetBucketReplication

This operation gets an Amazon S3 on Outposts bucket's replication configuration.

```http
GET /v20180820/bucket/example/replication HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 3CFEF2C7852B6F1F
x-amz-id-2: b2d06e8296a4aefc9a847637964a292563900d5d51e93d3ec326cf58fc0f6f3b
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>3CFEF2C7852B6F1F</RequestId>
  <HostId>b2d06e8296a4aefc9a847637964a292563900d5d51e93d3ec326cf58fc0f6f3b</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetBucketTagging

This action gets an Amazon S3 on Outposts bucket's tags.

```http
GET /v20180820/bucket/example/tagging HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 52930854388CD994
x-amz-id-2: 0f6f7a93440bfcfc968b9163d110f5e7c5eeefbe64aa97eb0fb4b7db13ad37c7
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>52930854388CD994</RequestId>
  <HostId>0f6f7a93440bfcfc968b9163d110f5e7c5eeefbe64aa97eb0fb4b7db13ad37c7</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetBucketVersioning

This operation returns the versioning state for S3 on Outposts buckets only.

```http
GET /v20180820/bucket/example/versioning HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 845632AF0825FEFB
x-amz-id-2: c4c0169fadaeacc6f2234dcb43e1a4c7d69c71dccb4101d44cba66b78a58237e
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>845632AF0825FEFB</RequestId>
  <HostId>c4c0169fadaeacc6f2234dcb43e1a4c7d69c71dccb4101d44cba66b78a58237e</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetDataAccess

Returns a temporary access credential from S3 Access Grants to the grantee or client application.

```http
GET /v20180820/accessgrantsinstance/dataaccess?target=example&permission=READ HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 502C172E95E158AF
x-amz-id-2: 9d0fc425b33201911a0fa899f69cc1a71e53695c3bf1b5fdb431ab336fbab875
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>502C172E95E158AF</RequestId>
  <HostId>9d0fc425b33201911a0fa899f69cc1a71e53695c3bf1b5fdb431ab336fbab875</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetJobTagging

Returns the tags on an S3 Batch Operations job.

```http
GET /v20180820/jobs/example/tagging HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 958AEB8209553AC0
x-amz-id-2: e95cda91d21ce816d5409d266b688864b9bd12853a8ef12a7d86da19803d6291
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>958AEB8209553AC0</RequestId>
  <HostId>e95cda91d21ce816d5409d266b688864b9bd12853a8ef12a7d86da19803d6291</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetMultiRegionAccessPoint

This operation is not supported by directory buckets.

```http
GET /v20180820/mrap/instances/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 576FBB41AD07854D
x-amz-id-2: 5ba096831a1d5287febd85853e77db0d55c4bf6d35d65973b077392bfac03a22
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>576FBB41AD07854D</RequestId>
  <HostId>5ba096831a1d5287febd85853e77db0d55c4bf6d35d65973b077392bfac03a22</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetMultiRegionAccessPointPolicy

This operation is not supported by directory buckets.

```http
GET /v20180820/mrap/instances/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 8A5E760BF2DBCEF0
x-amz-id-2: 27f4b47933d300d05aca0dd73fcfe261df485ff9f5f31e15f82110bcdbc7d498
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>8A5E760BF2DBCEF0</RequestId>
  <HostId>27f4b47933d300d05aca0dd73fcfe261df485ff9f5f31e15f82110bcdbc7d498</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetMultiRegionAccessPointPolicyStatus

This operation is not supported by directory buckets.

```http
GET /v20180820/mrap/instances/example/policystatus HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 4A974342DDD6AB28
x-amz-id-2: 825fad7ddc53fcdb57da9c93cdbb07e0bbe164f7bd6ea3d80897b01b3eed5e96
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>4A974342DDD6AB28</RequestId>
  <HostId>825fad7ddc53fcdb57da9c93cdbb07e0bbe164f7bd6ea3d80897b01b3eed5e96</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetMultiRegionAccessPointRoutes

This operation is not supported by directory buckets.

```http
GET /v20180820/mrap/instances/example/routes HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: AA394FA0F67D1AF2
x-amz-id-2: 3db4129be8252fdfa2c5b190c47a29e8bc857104264826ca39ec627196ba4f2b
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>AA394FA0F67D1AF2</RequestId>
  <HostId>3db4129be8252fdfa2c5b190c47a29e8bc857104264826ca39ec627196ba4f2b</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetPublicAccessBlock

This operation is not supported by directory buckets.

```http
GET /v20180820/configuration/publicAccessBlock HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 68A3AC2AE6751F95
x-amz-id-2: 1d8cac214bf80c2d5971ecb168ad494cad37b4a1a1a9acfad9d85b0e8f70649f
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>68A3AC2AE6751F95</RequestId>
  <HostId>1d8cac214bf80c2d5971ecb168ad494cad37b4a1a1a9acfad9d85b0e8f70649f</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization. See [the walkthrough](#2-getpublicaccessblock) for a successful call.

### GetStorageLensConfiguration

This operation is not supported by directory buckets.

```http
GET /v20180820/storagelens/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: DAEF4B5CBFC9F62C
x-amz-id-2: 04c49cdd358fb27bfa434392425ff55388e9fb08932cb7c1dbc0ed1116595e89
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>DAEF4B5CBFC9F62C</RequestId>
  <HostId>04c49cdd358fb27bfa434392425ff55388e9fb08932cb7c1dbc0ed1116595e89</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetStorageLensConfigurationTagging

This operation is not supported by directory buckets.

```http
GET /v20180820/storagelens/example/tagging HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 07B8ED313663B24D
x-amz-id-2: d0db1fe5bd493cbe5534fc943eaefad26af238827a5ad834b02969358b8417b0
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>07B8ED313663B24D</RequestId>
  <HostId>d0db1fe5bd493cbe5534fc943eaefad26af238827a5ad834b02969358b8417b0</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetStorageLensGroup

Retrieves the Storage Lens group configuration details.

```http
GET /v20180820/storagelensgroup/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: C320C5DB91027C47
x-amz-id-2: b41a974e688cfa7f5df8fa0fd3fcb0c1cc2aa280c74b40c0e294eed5feccf839
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>C320C5DB91027C47</RequestId>
  <HostId>b41a974e688cfa7f5df8fa0fd3fcb0c1cc2aa280c74b40c0e294eed5feccf839</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListAccessGrants

Returns the list of access grants in your S3 Access Grants instance.

```http
GET /v20180820/accessgrantsinstance/grants HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: AA7B714A66863B3F
x-amz-id-2: 7805dc9ea41d5369df24acd6ed9a3bdd4a078aa4fb6d9dfc04ac19e3c9109bbd
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>AA7B714A66863B3F</RequestId>
  <HostId>7805dc9ea41d5369df24acd6ed9a3bdd4a078aa4fb6d9dfc04ac19e3c9109bbd</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListAccessGrantsInstances

Returns a list of S3 Access Grants instances.

```http
GET /v20180820/accessgrantsinstances HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 36396ED6A9F9E809
x-amz-id-2: 8403f9e90edc9d1bb13078a3fdb286db0f23a1eb8a327852c1f40ec9baa046cc
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>36396ED6A9F9E809</RequestId>
  <HostId>8403f9e90edc9d1bb13078a3fdb286db0f23a1eb8a327852c1f40ec9baa046cc</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListAccessGrantsLocations

Returns a list of the locations registered in your S3 Access Grants instance.

```http
GET /v20180820/accessgrantsinstance/locations HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 3CBD5A29535C11F4
x-amz-id-2: d0ac3f8866382e74cdc96c0e04857e22560c57b0e7dcc3948c591ebfd5aa8d43
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>3CBD5A29535C11F4</RequestId>
  <HostId>d0ac3f8866382e74cdc96c0e04857e22560c57b0e7dcc3948c591ebfd5aa8d43</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListAccessPoints

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspoint HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 7865F80571E1D1A3
x-amz-id-2: 8eff0df69bd9796678b5d26943c3dfb23be11c40deea74262db713cdb63e87ab
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>7865F80571E1D1A3</RequestId>
  <HostId>8eff0df69bd9796678b5d26943c3dfb23be11c40deea74262db713cdb63e87ab</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization. See [the walkthrough](#6-listaccesspoints) for a successful call.

### ListAccessPointsForDirectoryBuckets

Returns a list of the access points that are owned by the Amazon Web Services account and that are associated with the specified directory bucket.

```http
GET /v20180820/accesspointfordirectory HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 86CFC2668DD47CF2
x-amz-id-2: 1c52ef3ddccf9e89e10b3fe9f2a24ed65a613bff412dee55f2608cc5103f90d2
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>86CFC2668DD47CF2</RequestId>
  <HostId>1c52ef3ddccf9e89e10b3fe9f2a24ed65a613bff412dee55f2608cc5103f90d2</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListAccessPointsForObjectLambda

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspointforobjectlambda HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: AD77AE93AEDD2E6D
x-amz-id-2: 3e5fad38e2a451139a896148f457e54679251cb44f4f2acae69cf5e3b35712b8
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>AD77AE93AEDD2E6D</RequestId>
  <HostId>3e5fad38e2a451139a896148f457e54679251cb44f4f2acae69cf5e3b35712b8</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListCallerAccessGrants

Use this API to list the access grants that grant the caller access to Amazon S3 data through S3 Access Grants.

```http
GET /v20180820/accessgrantsinstance/caller/grants HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 0BF8FBA66A66B235
x-amz-id-2: 313d6b8536c5be5dc7370859909b8d0128e698d089b4856202011c7ac2866984
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>0BF8FBA66A66B235</RequestId>
  <HostId>313d6b8536c5be5dc7370859909b8d0128e698d089b4856202011c7ac2866984</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListJobs

Lists current S3 Batch Operations jobs as well as the jobs that have ended within the last 90 days for the Amazon Web Services account making the request.

```http
GET /v20180820/jobs HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 70FCA751EC904654
x-amz-id-2: d1e60029e2ad259632f55e307d09053b6b863a257b507728f4c21eb9177a3c44
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>70FCA751EC904654</RequestId>
  <HostId>d1e60029e2ad259632f55e307d09053b6b863a257b507728f4c21eb9177a3c44</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListMultiRegionAccessPoints

This operation is not supported by directory buckets.

```http
GET /v20180820/mrap/instances HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 40457674A416D400
x-amz-id-2: 017fe0515e2b5ffecd7ec63f8d19199faf78c4dd86a4f1ce82ce966354af26a2
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>40457674A416D400</RequestId>
  <HostId>017fe0515e2b5ffecd7ec63f8d19199faf78c4dd86a4f1ce82ce966354af26a2</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListRegionalBuckets

This operation is not supported by directory buckets.

```http
GET /v20180820/bucket HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 6D44BB84D7A30E59
x-amz-id-2: 1e4fe77fdf4a6d214b66e0ccce1972b4cca18e33b96da3cc7ea428ac4d7d7143
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>6D44BB84D7A30E59</RequestId>
  <HostId>1e4fe77fdf4a6d214b66e0ccce1972b4cca18e33b96da3cc7ea428ac4d7d7143</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListStorageLensConfigurations

This operation is not supported by directory buckets.

```http
GET /v20180820/storagelens HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: A4DAD16F5931D869
x-amz-id-2: e6ac3322b92a14a4bc34dc7d3f1e4e90a87df7504559c580474e967965f4e277
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>A4DAD16F5931D869</RequestId>
  <HostId>e6ac3322b92a14a4bc34dc7d3f1e4e90a87df7504559c580474e967965f4e277</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListStorageLensGroups

Lists all the Storage Lens groups in the specified home Region.

```http
GET /v20180820/storagelensgroup HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: C57DE5652DCA73A7
x-amz-id-2: 65c8a1c2188473a12dff7379df7f81d87dd9aa28c69a7c61f81a9382ac5e1e02
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>C57DE5652DCA73A7</RequestId>
  <HostId>65c8a1c2188473a12dff7379df7f81d87dd9aa28c69a7c61f81a9382ac5e1e02</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListTagsForResource

This operation allows you to list all of the tags for a specified resource.

```http
GET /v20180820/tags/arn%3Aaws%3As3%3Aus-east-1%3A000000000000%3Aexample/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: F2718657E33C0B99
x-amz-id-2: 36c778f6b29d59cc1e0732f87f98453debc50ecf2be321f75b8588e7b8f04ffb
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>F2718657E33C0B99</RequestId>
  <HostId>36c778f6b29d59cc1e0732f87f98453debc50ecf2be321f75b8588e7b8f04ffb</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutAccessGrantsInstanceResourcePolicy

Updates the resource policy of the S3 Access Grants instance.

```http
PUT /v20180820/accessgrantsinstance/resourcepolicy HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 1d9cfb44a751f0b6b972a9307eae43d602bee767dcc79b81db7cb18ee6b9e2c8
Content-Length: 175
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutAccessGrantsInstanceResourcePolicyRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Policy>example</Policy>
</PutAccessGrantsInstanceResourcePolicyRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 5C757AC1B1C9B487
x-amz-id-2: 2717cd7779fd6ea5e363061e419ddc972090f831e6a34aca4a5998dea20b5ae9
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>5C757AC1B1C9B487</RequestId>
  <HostId>2717cd7779fd6ea5e363061e419ddc972090f831e6a34aca4a5998dea20b5ae9</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutAccessPointConfigurationForObjectLambda

This operation is not supported by directory buckets.

```http
PUT /v20180820/accesspointforobjectlambda/example/configuration HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 99f76a6bd9ff6f3b6f457a771f061f6d365e28f93e70f2263fa4828e3b5b532c
Content-Length: 557
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutAccessPointConfigurationForObjectLambdaRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Configuration>
    <SupportingAccessPoint>example</SupportingAccessPoint>
    <TransformationConfigurations>
      <TransformationConfiguration>
        <Actions>
          <Action>GetObject</Action>
        </Actions>
        <ContentTransformation>
          <AwsLambda>
            <FunctionArn>arn:aws:s3:us-east-1:000000000000:example/example</FunctionArn>
          </AwsLambda>
        </ContentTransformation>
      </TransformationConfiguration>
    </TransformationConfigurations>
  </Configuration>
</PutAccessPointConfigurationForObjectLambdaRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: A00CF4D23B520640
x-amz-id-2: 428e2ff99ca972ee4237f1b18e90ec9a664fb7841f66b827fed35d5a8e287b40
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>A00CF4D23B520640</RequestId>
  <HostId>428e2ff99ca972ee4237f1b18e90ec9a664fb7841f66b827fed35d5a8e287b40</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutAccessPointPolicy

Associates an access policy with the specified access point.

```http
PUT /v20180820/accesspoint/example/policy HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 14c3017a772ff602647e9212cfcb75a475a72bcdfcd7feeb4d9e824b4c9bd7d7
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutAccessPointPolicyRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Policy>example</Policy>
</PutAccessPointPolicyRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: F100492F70B87E68
x-amz-id-2: c917bc21404d525d1f74e56a03a2b339470dab0bbf165b88bfce6434fae09daa
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>F100492F70B87E68</RequestId>
  <HostId>c917bc21404d525d1f74e56a03a2b339470dab0bbf165b88bfce6434fae09daa</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutAccessPointPolicyForObjectLambda

This operation is not supported by directory buckets.

```http
PUT /v20180820/accesspointforobjectlambda/example/policy HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 3e24f0451a43b97ecc5c427aec848e26057125c4567d5be161da31fad1400c5c
Content-Length: 171
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutAccessPointPolicyForObjectLambdaRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Policy>example</Policy>
</PutAccessPointPolicyForObjectLambdaRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 15E53339462A148B
x-amz-id-2: 64b7ac730087780c1c6ccfb0bc020eaf4b78e74f80431088a7b022d52fdf7b28
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>15E53339462A148B</RequestId>
  <HostId>64b7ac730087780c1c6ccfb0bc020eaf4b78e74f80431088a7b022d52fdf7b28</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutAccessPointScope

Creates or replaces the access point scope for a directory bucket.

```http
PUT /v20180820/accesspoint/example/scope HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 37d75b4e6af0960d97f94f0114f1f0b054ddce471df188a62031f644e9603f3e
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutAccessPointScopeRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Scope></Scope>
</PutAccessPointScopeRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: application/xml
x-amz-request-id: 53456A7320BF9733
x-amz-id-2: 974134fe8802cea92e5c917af69a9df95fd52344a041b1858ff8606b2ea6e408
content-length: 339
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidRequest</Code>
    <Message>Request invalid</Message>
    <AccountId>000000000000</AccountId>
  </Error>
  <RequestId>53456A7320BF9733</RequestId>
  <HostId>974134fe8802cea92e5c917af69a9df95fd52344a041b1858ff8606b2ea6e408</HostId>
</ErrorResponse>
```

`400` `InvalidRequest`: the placeholder values failed the operation's input validation.

### PutBucketLifecycleConfiguration

This action puts a lifecycle configuration to an Amazon S3 on Outposts bucket.

```http
PUT /v20180820/bucket/example/lifecycleconfiguration HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: D3F4BB00FF6CA5F6
x-amz-id-2: 873975b2813d6141057989a5320516a23ad8a9e35c623f94bfa82390b2d0a6ce
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>D3F4BB00FF6CA5F6</RequestId>
  <HostId>873975b2813d6141057989a5320516a23ad8a9e35c623f94bfa82390b2d0a6ce</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutBucketPolicy

This action puts a bucket policy to an Amazon S3 on Outposts bucket.

```http
PUT /v20180820/bucket/example/policy HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 079b458de654494c5549d7afc917b54ffc9d778405c739d2704aeca46ad95154
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutBucketPolicyRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Policy>example</Policy>
</PutBucketPolicyRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: CC0ADF790FF1D675
x-amz-id-2: 9c61d4b0b8711ad914340153ee21616b9077f531ec70ece929ea010b1847d930
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>CC0ADF790FF1D675</RequestId>
  <HostId>9c61d4b0b8711ad914340153ee21616b9077f531ec70ece929ea010b1847d930</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutBucketReplication

This action creates an Amazon S3 on Outposts bucket's replication configuration.

```http
PUT /v20180820/bucket/example/replication HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 094de3f57251d6273c70639c6c27f603d1212e2643c73159a3a834ee98160650
Content-Length: 258
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<ReplicationConfiguration xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Role>example</Role>
  <Rules>
    <Rule>
      <Status>Enabled</Status>
      <Destination>
        <Bucket>example</Bucket>
      </Destination>
      <Bucket>example</Bucket>
    </Rule>
  </Rules>
</ReplicationConfiguration>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: BC709F3223C8AB0E
x-amz-id-2: 9f5e573b10c99516ab268f58fe12c0ddf8fbbf793f7629a0485d1a7f7167873a
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>BC709F3223C8AB0E</RequestId>
  <HostId>9f5e573b10c99516ab268f58fe12c0ddf8fbbf793f7629a0485d1a7f7167873a</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutBucketTagging

This action puts tags on an Amazon S3 on Outposts bucket.

```http
PUT /v20180820/bucket/example/tagging HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 999787729ef0066735a2e53ba0471e9533a4217f68ea2f12f818011a9eb28df3
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<Tagging xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <TagSet>
    <member>
      <Key>example</Key>
      <Value>example</Value>
    </member>
  </TagSet>
</Tagging>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 27E5B388CD2DF7E3
x-amz-id-2: 4385dcff19a4672312add4cda4172904ca6831dd82f3f8ec91585ece5c777747
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>27E5B388CD2DF7E3</RequestId>
  <HostId>4385dcff19a4672312add4cda4172904ca6831dd82f3f8ec91585ece5c777747</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutBucketVersioning

This operation sets the versioning state for S3 on Outposts buckets only.

```http
PUT /v20180820/bucket/example/versioning HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: cef539f1061ca0f3dfd6571e9664d74ee4dd7b2a37c0e68a49f790d87488526d
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<VersioningConfiguration xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/"></VersioningConfiguration>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 0043EB4CED7EF16E
x-amz-id-2: b5479b62fa3bf86c2b1ddf1bbb11dde8ea72f63284e102d724e331405e50fc62
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>0043EB4CED7EF16E</RequestId>
  <HostId>b5479b62fa3bf86c2b1ddf1bbb11dde8ea72f63284e102d724e331405e50fc62</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutJobTagging

Sets the supplied tag-set on an S3 Batch Operations job.

```http
PUT /v20180820/jobs/example/tagging HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 68954567a5b7343e3a394f0ef5140e416cd4cb71b3f6bee03d1d1354f9a763ad
Content-Length: 173
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutJobTaggingRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Tags>
    <member>
      <Key>example</Key>
      <Value>example</Value>
    </member>
  </Tags>
</PutJobTaggingRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 338B88541DAEEFF5
x-amz-id-2: 14971e24a7ccde81310a27b322dbd2701471d1bd80e687a2afa8d666f38cba0d
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>338B88541DAEEFF5</RequestId>
  <HostId>14971e24a7ccde81310a27b322dbd2701471d1bd80e687a2afa8d666f38cba0d</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutMultiRegionAccessPointPolicy

This operation is not supported by directory buckets.

```http
POST /v20180820/async-requests/mrap/put-policy HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: a04ccfee27959c11bfcaf38e2c1db1868e07d4b19f10b5d8960e3ea167a748e3
Content-Length: 236
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutMultiRegionAccessPointPolicyRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <ClientToken>example</ClientToken>
  <Details>
    <Name>example</Name>
    <Policy>example</Policy>
  </Details>
</PutMultiRegionAccessPointPolicyRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 228B23544C25B396
x-amz-id-2: bc50bb04a44577c0a41613b82b99b29d024dd7e71d4dbc255336f23e08b6aa3c
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>228B23544C25B396</RequestId>
  <HostId>bc50bb04a44577c0a41613b82b99b29d024dd7e71d4dbc255336f23e08b6aa3c</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutPublicAccessBlock

This operation is not supported by directory buckets.

```http
PUT /v20180820/configuration/publicAccessBlock HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 4b46fd2ff882032e233ea39366ce6bc48e2417cf0ccc3575a1477282e4290bda
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PublicAccessBlockConfiguration xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/"></PublicAccessBlockConfiguration>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 89B38DD4C4C61499
x-amz-id-2: 6b004bd294fac0db574ee908aca7f993e5c56260c1b192aed8e7f425e1412e40
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>89B38DD4C4C61499</RequestId>
  <HostId>6b004bd294fac0db574ee908aca7f993e5c56260c1b192aed8e7f425e1412e40</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization. See [the walkthrough](#1-putpublicaccessblock) for a successful call.

### PutStorageLensConfiguration

This operation is not supported by directory buckets.

```http
PUT /v20180820/storagelens/example HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: d39a58987b851298b91abdfb2c085654b682e585a16724637fff12b397b3107c
Content-Length: 284
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutStorageLensConfigurationRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <StorageLensConfiguration>
    <Id>example</Id>
    <AccountLevel>
      <BucketLevel></BucketLevel>
    </AccountLevel>
    <IsEnabled>false</IsEnabled>
  </StorageLensConfiguration>
</PutStorageLensConfigurationRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: DF9D947D2F3C4EE3
x-amz-id-2: 70a5870d0ea1699c99df80ea3df19a2a7629f2755dfd1e865dadfab695c1da56
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>DF9D947D2F3C4EE3</RequestId>
  <HostId>70a5870d0ea1699c99df80ea3df19a2a7629f2755dfd1e865dadfab695c1da56</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutStorageLensConfigurationTagging

This operation is not supported by directory buckets.

```http
PUT /v20180820/storagelens/example/tagging HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 889eab9fa17ee705acf85232aa60fb7ec4e8c458d8a184b2972d24c88c101778
Content-Length: 209
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutStorageLensConfigurationTaggingRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Tags>
    <Tag>
      <Key>example</Key>
      <Value>example</Value>
    </Tag>
  </Tags>
</PutStorageLensConfigurationTaggingRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: E9773760343AC4AD
x-amz-id-2: 4675605f2813876cdac584cffbc1a88912cbbb31fe8349997fbcd0371a1f30bb
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>E9773760343AC4AD</RequestId>
  <HostId>4675605f2813876cdac584cffbc1a88912cbbb31fe8349997fbcd0371a1f30bb</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### SubmitMultiRegionAccessPointRoutes

This operation is not supported by directory buckets.

```http
PATCH /v20180820/mrap/instances/example/routes HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 73c6d9f9e26de9659b99edd33138a58e6eb0ba014874575dc83286005f7dd619
Content-Length: 237
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<SubmitMultiRegionAccessPointRoutesRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <RouteUpdates>
    <Route>
      <TrafficDialPercentage>1</TrafficDialPercentage>
    </Route>
  </RouteUpdates>
</SubmitMultiRegionAccessPointRoutesRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 0B64E7376D464CA7
x-amz-id-2: 71ac280cb509d90094bb4ca362c80b74749ded0caa6d49fa24a0d1016e71ae95
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>0B64E7376D464CA7</RequestId>
  <HostId>71ac280cb509d90094bb4ca362c80b74749ded0caa6d49fa24a0d1016e71ae95</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### TagResource

Creates a new user-defined tag or updates an existing tag.

```http
POST /v20180820/tags/arn%3Aaws%3As3%3Aus-east-1%3A000000000000%3Aexample/example HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 91903b549671f99632fb2e3acdac5c1e6a0b3b1cbde33b6ada2be29519fa6f19
Content-Length: 163
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<TagResourceRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Tags>
    <Tag>
      <Key>example</Key>
      <Value>example</Value>
    </Tag>
  </Tags>
</TagResourceRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: CEF599C1AECCE2EE
x-amz-id-2: 01130035f2d4be7f82c1a1fd28869ec2158b3bdb707643f9e57eb2f284fa79a1
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>CEF599C1AECCE2EE</RequestId>
  <HostId>01130035f2d4be7f82c1a1fd28869ec2158b3bdb707643f9e57eb2f284fa79a1</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### UntagResource

This operation removes the specified user-defined tags from an S3 resource.

```http
DELETE /v20180820/tags/arn%3Aaws%3As3%3Aus-east-1%3A000000000000%3Aexample/example?tagKeys=example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 6E4EBB8CF309227A
x-amz-id-2: 1ea8e77fe179a808f3db669d27c37b6bab29d1de17f2b49f7a1ca01cc247b8bc
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>6E4EBB8CF309227A</RequestId>
  <HostId>1ea8e77fe179a808f3db669d27c37b6bab29d1de17f2b49f7a1ca01cc247b8bc</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### UpdateAccessGrantsLocation

Updates the IAM role of a registered location in your S3 Access Grants instance.

```http
PUT /v20180820/accessgrantsinstance/location/example HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: a7bc06dd1319ca1d3c086011888e9a6c3227b72232fa7e8452337123ecd46847
Content-Length: 203
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<UpdateAccessGrantsLocationRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <IAMRoleArn>arn:aws:s3:us-east-1:000000000000:example/example</IAMRoleArn>
</UpdateAccessGrantsLocationRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: E1B51FD3319723F9
x-amz-id-2: d098eb491a016f7d4e39cd9e8f684b35b0fd96010d92a322647bc0a808c6d777
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>E1B51FD3319723F9</RequestId>
  <HostId>d098eb491a016f7d4e39cd9e8f684b35b0fd96010d92a322647bc0a808c6d777</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### UpdateJobPriority

Updates an existing S3 Batch Operations job's priority.

```http
POST /v20180820/jobs/example/priority?priority=1 HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: B5587F0D04025E70
x-amz-id-2: 10ca62a3fe9d7c90e1ccbe0fb8d25db5920d311d1e8e8d076210470314b540c3
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>B5587F0D04025E70</RequestId>
  <HostId>10ca62a3fe9d7c90e1ccbe0fb8d25db5920d311d1e8e8d076210470314b540c3</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### UpdateJobStatus

Updates the status for the specified job.

```http
POST /v20180820/jobs/example/status?requestedJobStatus=Cancelled HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 2F37EE5C1DC4F3C7
x-amz-id-2: f299964a4ca89b02e21d2f2bc7dc7a2236f4c9b7f3fdf4a60c2116a296e64279
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>2F37EE5C1DC4F3C7</RequestId>
  <HostId>f299964a4ca89b02e21d2f2bc7dc7a2236f4c9b7f3fdf4a60c2116a296e64279</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### UpdateStorageLensGroup

Updates the existing Storage Lens group.

```http
PUT /v20180820/storagelensgroup/example HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201457Z
x-amz-content-sha256: 75f251554501885ce63b5e6c635a06756d3384dfe7076df6616bf1fdae7de109
Content-Length: 195
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<UpdateStorageLensGroupRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <StorageLensGroup>
    <Name>example</Name>
    <Filter></Filter>
  </StorageLensGroup>
</UpdateStorageLensGroupRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: AB918AD1919D6FE8
x-amz-id-2: 2de8f22bb47889f61e405804ba17f916663bf29e2bde291c8f301ec641a70be0
content-length: 330
date: Thu, 31 Dec 2026 20:14:57 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>AB918AD1919D6FE8</RequestId>
  <HostId>2de8f22bb47889f61e405804ba17f916663bf29e2bde291c8f301ec641a70be0</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.
