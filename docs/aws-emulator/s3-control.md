# Amazon S3 Control

## Wire protocol

- **Protocol:** `restXml`
- **SDK id:** `S3 Control`
- **sigv4 signing name:** `s3`
- **Endpoint prefix:** `s3-control`
- **ARN namespace:** `s3`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `s3`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 55c695d3f9ad26859fe700c31917a5e82f53494d8734eefe7c91d8bdb66aa9cc
Content-Length: 297
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
date: Wed, 16 Dec 2026 09:58:28 GMT
```

### 2. GetPublicAccessBlock

**Request**

```http
GET /v20180820/configuration/publicAccessBlock HTTP/1.1
x-amz-account-id: 000000000000
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
content-length: 297
date: Wed, 16 Dec 2026 09:58:28 GMT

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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
x-amz-bucket-arn: arn:aws:s3:::docs-demo-ap
location: /docs-demo-ap
x-amz-request-id: 0002QNC6E1VSLSJR
x-amz-id-2: WHnahGkVkwLH6TqaHkAjth3mu+F9VyKqC37mmsaA3my3SLlm+UBKgBsOTP1rnrbb
content-length: 0
date: Wed, 16 Dec 2026 09:58:28 GMT
```

### 4. CreateAccessPoint

A named entry point to the bucket, with its own policy and network origin.

**Request**

```http
PUT /v20180820/accesspoint/docs-demo-readers HTTP/1.1
Content-Type: application/xml
x-amz-account-id: 000000000000
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 4c7b01fc1c8103731bbbb703b4e9b584f17fb050f442b98b1f7b60c4314b752b
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<CreateAccessPointRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Bucket>docs-demo-ap</Bucket>
</CreateAccessPointRequest>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
content-length: 272
date: Wed, 16 Dec 2026 09:58:28 GMT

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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
content-length: 1015
date: Wed, 16 Dec 2026 09:58:28 GMT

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
  <CreationDate>2026-12-16T09:58:28Z</CreationDate>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: application/xml
content-length: 519
date: Wed, 16 Dec 2026 09:58:28 GMT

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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
date: Wed, 16 Dec 2026 09:58:28 GMT
```

### 8. Amazon Simple Storage Service: DeleteBucket

**Request**

```http
DELETE /docs-demo-ap HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
x-amz-request-id: 00031LXJ3M3BS7PY
x-amz-id-2: N8V81o8pp+3mCLIlxcrq+Mn1g4rh7iZhQ1uDnJCgArcEsTnhRZr+tRK7Nd0PMBG3
date: Wed, 16 Dec 2026 09:58:28 GMT
```

### 9. DeletePublicAccessBlock

**Request**

```http
DELETE /v20180820/configuration/publicAccessBlock HTTP/1.1
x-amz-account-id: 000000000000
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 204 No Content
date: Wed, 16 Dec 2026 09:58:28 GMT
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 30136c56274a107183ee8752b5f9efae9bb06104d63c3b720836d1ed73fd1efc
Content-Length: 235
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<AssociateAccessGrantsIdentityCenterRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <IdentityCenterArn>arn:aws:s3:us-east-1:000000000000:example/example</IdentityCenterArn>
</AssociateAccessGrantsIdentityCenterRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: C92CB87CC370421E
x-amz-id-2: 39a404a0db9a3f973270350daca6887d40dc0a9be6178421e1c631028122f02d
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>C92CB87CC370421E</RequestId>
  <HostId>39a404a0db9a3f973270350daca6887d40dc0a9be6178421e1c631028122f02d</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 6053121255c1c8b5d7122a4bb6074e85b3b0725988722e7e44a96bb64edb5538
Content-Length: 215
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<CreateAccessGrantRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <AccessGrantsLocationId>example</AccessGrantsLocationId>
  <Grantee></Grantee>
  <Permission>READ</Permission>
</CreateAccessGrantRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: EB3694334881DBBB
x-amz-id-2: b2c180bc87bc572123471462b750096f320f92e599683cc499357fc1fa4cf082
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>EB3694334881DBBB</RequestId>
  <HostId>b2c180bc87bc572123471462b750096f320f92e599683cc499357fc1fa4cf082</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### CreateAccessGrantsInstance

Creates an S3 Access Grants instance, which serves as a logical grouping for access grants.

```http
POST /v20180820/accessgrantsinstance HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 125643096F5CEB87
x-amz-id-2: 6e54e3021eccd6455fb603b23375539ba7cd88299d4e3c1bf12829f2f104ea7d
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>125643096F5CEB87</RequestId>
  <HostId>6e54e3021eccd6455fb603b23375539ba7cd88299d4e3c1bf12829f2f104ea7d</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: fedf43e93b84618a6a501008bcb15c6dded7b33b9c02b15776108fafadbd210b
Content-Length: 241
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<CreateAccessGrantsLocationRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <LocationScope>example</LocationScope>
  <IAMRoleArn>arn:aws:s3:us-east-1:000000000000:example/example</IAMRoleArn>
</CreateAccessGrantsLocationRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: E3329D7C784A5B28
x-amz-id-2: 9e05180187a5e35c5f5f802f6db3050c1023aeb0a124b03156c699ee572fa47a
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>E3329D7C784A5B28</RequestId>
  <HostId>9e05180187a5e35c5f5f802f6db3050c1023aeb0a124b03156c699ee572fa47a</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: bd1cf4e3ecf6dde8ce9ba4cfafd15c0f284755469a6063d7ad1b7588f2eb7ed0
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<CreateAccessPointRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Bucket>example</Bucket>
</CreateAccessPointRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 9AAEF90397346CE2
x-amz-id-2: e371215c1db9561883108c7a350c3c918f6b8efc5ff6fa933989faff7a77bb0c
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>9AAEF90397346CE2</RequestId>
  <HostId>e371215c1db9561883108c7a350c3c918f6b8efc5ff6fa933989faff7a77bb0c</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: b1edb5b1cb90d5dd79f7a07eea623d74475a9391d17f9fff732c29b949b96b4e
Content-Length: 537
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: 0A341EA9B986E360
x-amz-id-2: e09de01d3d77d071cceb5f42be3e9d7fe35cb68ffd8dbb9d678a368268191830
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>0A341EA9B986E360</RequestId>
  <HostId>e09de01d3d77d071cceb5f42be3e9d7fe35cb68ffd8dbb9d678a368268191830</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### CreateBucket

This action creates an Amazon S3 on Outposts bucket.

```http
PUT /v20180820/bucket/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 501 Not Implemented
content-type: application/xml
x-amz-request-id: 0894C122EA7E2EE0
x-amz-id-2: 2687e2d13ad4dc5ff7101d763219396c34dbfd8ce017bd29dc21f24d37bd6c11
content-length: 364
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation CreateBucket is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>0894C122EA7E2EE0</RequestId>
  <HostId>2687e2d13ad4dc5ff7101d763219396c34dbfd8ce017bd29dc21f24d37bd6c11</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: b15ccf52fbf524f2f9e612dfc5077083dae17157d8de471a151c1176e172e2e8
Content-Length: 297
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: AB9C433C604CE099
x-amz-id-2: 3aa1c57c1cf0d1cb66615e0999440bc94a3642d5374f41751e3e6adc10605ea4
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>AB9C433C604CE099</RequestId>
  <HostId>3aa1c57c1cf0d1cb66615e0999440bc94a3642d5374f41751e3e6adc10605ea4</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 03d1c41384417343a15d96b7ab134564b8ef5f195210de61672b2f25e800efff
Content-Length: 266
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: 0722C0D2DFF09E60
x-amz-id-2: 8c79928faa138d511332d838240723bcb409f9281de2fc900dfaf8eaee77b529
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>0722C0D2DFF09E60</RequestId>
  <HostId>8c79928faa138d511332d838240723bcb409f9281de2fc900dfaf8eaee77b529</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 5bf4d254e56a8b429a37069957918b3c8b64f66e6d3422f7b2d79a92bc6102ac
Content-Length: 195
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: 1858CC704258ABC6
x-amz-id-2: cd58872ea6ad46e0af84a1c3fdc403541789fece52b8c12b88c7bf138441f584
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>1858CC704258ABC6</RequestId>
  <HostId>cd58872ea6ad46e0af84a1c3fdc403541789fece52b8c12b88c7bf138441f584</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessGrant

Deletes the access grant from the S3 Access Grants instance.

```http
DELETE /v20180820/accessgrantsinstance/grant/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: C22D74EE039C7C75
x-amz-id-2: 94ae3f4a5c5070dcb3d644a36b2ccb1041c4fd0f1e233ce41771ef5c48055a58
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>C22D74EE039C7C75</RequestId>
  <HostId>94ae3f4a5c5070dcb3d644a36b2ccb1041c4fd0f1e233ce41771ef5c48055a58</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessGrantsInstance

Deletes your S3 Access Grants instance.

```http
DELETE /v20180820/accessgrantsinstance HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 3E470805E1862A98
x-amz-id-2: 39210e5f6aadcd35281988c03aa765404064daa4dac337bcf7405cb66046b92f
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>3E470805E1862A98</RequestId>
  <HostId>39210e5f6aadcd35281988c03aa765404064daa4dac337bcf7405cb66046b92f</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessGrantsInstanceResourcePolicy

Deletes the resource policy of the S3 Access Grants instance.

```http
DELETE /v20180820/accessgrantsinstance/resourcepolicy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 2B2FD5026D1B0635
x-amz-id-2: 44fe0595716e6d6eccc635bed0a5b1a0dc32fac861621f34e7a08b1888ef0c58
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>2B2FD5026D1B0635</RequestId>
  <HostId>44fe0595716e6d6eccc635bed0a5b1a0dc32fac861621f34e7a08b1888ef0c58</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessGrantsLocation

Deregisters a location from your S3 Access Grants instance.

```http
DELETE /v20180820/accessgrantsinstance/location/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 4089127083733146
x-amz-id-2: 01b8ff75f58432a19fb9653eafe93d465c503bca0151ede57828244d67e2f48e
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>4089127083733146</RequestId>
  <HostId>01b8ff75f58432a19fb9653eafe93d465c503bca0151ede57828244d67e2f48e</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessPoint

Deletes the specified access point.

```http
DELETE /v20180820/accesspoint/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: D12A0DF9A956E7F7
x-amz-id-2: 2c5061b1ef054e71ef67a5de4eaa6ed91df973284dadafed1e84588e764a99a3
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>D12A0DF9A956E7F7</RequestId>
  <HostId>2c5061b1ef054e71ef67a5de4eaa6ed91df973284dadafed1e84588e764a99a3</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization. See [the walkthrough](#7-deleteaccesspoint) for a successful call.

### DeleteAccessPointForObjectLambda

This operation is not supported by directory buckets.

```http
DELETE /v20180820/accesspointforobjectlambda/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: AFE7BF9085D2A8F9
x-amz-id-2: e919a336a8ce21bbb717e5a3a96ee3170fc446b60584fa5e103f2ce53ba7ac9f
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>AFE7BF9085D2A8F9</RequestId>
  <HostId>e919a336a8ce21bbb717e5a3a96ee3170fc446b60584fa5e103f2ce53ba7ac9f</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessPointPolicy

Deletes the access point policy for the specified access point.

```http
DELETE /v20180820/accesspoint/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 5477EDBD36C46A08
x-amz-id-2: e09d675afce24c991904475bcf8ada9cc8dbc87a29b2e1a201084d55ddd7fff9
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>5477EDBD36C46A08</RequestId>
  <HostId>e09d675afce24c991904475bcf8ada9cc8dbc87a29b2e1a201084d55ddd7fff9</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessPointPolicyForObjectLambda

This operation is not supported by directory buckets.

```http
DELETE /v20180820/accesspointforobjectlambda/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: B9F2D1BC4D50FBBA
x-amz-id-2: 91d92e8ddc95a25f61c6527d796444dc95693e78b4eb8832db2c1fb4342173a3
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>B9F2D1BC4D50FBBA</RequestId>
  <HostId>91d92e8ddc95a25f61c6527d796444dc95693e78b4eb8832db2c1fb4342173a3</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteAccessPointScope

Deletes an existing access point scope for a directory bucket.

```http
DELETE /v20180820/accesspoint/example/scope HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: C16E60ABE7D223F0
x-amz-id-2: 73aef832aefea00e8ff8e8609db9754c8c5ad158dda2355ef35fca6c95a7b1a6
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>C16E60ABE7D223F0</RequestId>
  <HostId>73aef832aefea00e8ff8e8609db9754c8c5ad158dda2355ef35fca6c95a7b1a6</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteBucket

This action deletes an Amazon S3 on Outposts bucket.

```http
DELETE /v20180820/bucket/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: B4C41F87CB6923EF
x-amz-id-2: 7d1237293d24b29649e0911eead65ace6c9056dec8b94cf25ba5e11e4d2e5dbc
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>B4C41F87CB6923EF</RequestId>
  <HostId>7d1237293d24b29649e0911eead65ace6c9056dec8b94cf25ba5e11e4d2e5dbc</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteBucketLifecycleConfiguration

This action deletes an Amazon S3 on Outposts bucket's lifecycle configuration.

```http
DELETE /v20180820/bucket/example/lifecycleconfiguration HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: BD0C6C2673649A2B
x-amz-id-2: fcefc21aa123109539ab6f06d5ff6ac57e339de9d8e59cc56c6a8973f3355885
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>BD0C6C2673649A2B</RequestId>
  <HostId>fcefc21aa123109539ab6f06d5ff6ac57e339de9d8e59cc56c6a8973f3355885</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteBucketPolicy

This action deletes an Amazon S3 on Outposts bucket policy.

```http
DELETE /v20180820/bucket/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 11A941FEA3F1DB23
x-amz-id-2: b862502cd53df1f3e1c12ea7c28978fbe7e8f5b4fce4a84379b2c462cf27bf2f
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>11A941FEA3F1DB23</RequestId>
  <HostId>b862502cd53df1f3e1c12ea7c28978fbe7e8f5b4fce4a84379b2c462cf27bf2f</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteBucketReplication

This operation deletes an Amazon S3 on Outposts bucket's replication configuration.

```http
DELETE /v20180820/bucket/example/replication HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 8249AD335D815AF2
x-amz-id-2: b76a375521877585151cdd422e1726af9cf786d619143b07ef2b0930c44bcb61
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>8249AD335D815AF2</RequestId>
  <HostId>b76a375521877585151cdd422e1726af9cf786d619143b07ef2b0930c44bcb61</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteBucketTagging

This action deletes an Amazon S3 on Outposts bucket's tags.

```http
DELETE /v20180820/bucket/example/tagging HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: EE85FE448D4DE17C
x-amz-id-2: 4b3bab614be038df3eb807ac64c1f2e477e9dd45d3ca58a5453a71962088253b
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>EE85FE448D4DE17C</RequestId>
  <HostId>4b3bab614be038df3eb807ac64c1f2e477e9dd45d3ca58a5453a71962088253b</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteJobTagging

Removes the entire tag set from the specified S3 Batch Operations job.

```http
DELETE /v20180820/jobs/example/tagging HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 83AE43425D964105
x-amz-id-2: e625fea2cef3db810a9f8b76812551a4ddcc43dad9e9bb07ec6b8360ab8818ba
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>83AE43425D964105</RequestId>
  <HostId>e625fea2cef3db810a9f8b76812551a4ddcc43dad9e9bb07ec6b8360ab8818ba</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 7aaf875126d1b73047f70a057a74d9434bcdfabe6e26d3b00ff31931f945822b
Content-Length: 206
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: F1B085F3146666E0
x-amz-id-2: 61b863e947073c3b0ab93eb6e8d8bb5e2d46a13857891ff4acf3f86517dd80c9
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>F1B085F3146666E0</RequestId>
  <HostId>61b863e947073c3b0ab93eb6e8d8bb5e2d46a13857891ff4acf3f86517dd80c9</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeletePublicAccessBlock

This operation is not supported by directory buckets.

```http
DELETE /v20180820/configuration/publicAccessBlock HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 920C23971526A2F3
x-amz-id-2: 2c63f4d56bbdda69c777973e556266c190df1bcb1f76e42f990bb286f506ed21
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>920C23971526A2F3</RequestId>
  <HostId>2c63f4d56bbdda69c777973e556266c190df1bcb1f76e42f990bb286f506ed21</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization. See [the walkthrough](#9-deletepublicaccessblock) for a successful call.

### DeleteStorageLensConfiguration

This operation is not supported by directory buckets.

```http
DELETE /v20180820/storagelens/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 2287CDDCB8567095
x-amz-id-2: 73fbc468e997b869459ba1dc4a7d35effdc069ebfe2dfecd0a7fa58a24b76f0d
content-length: 222
date: Wed, 16 Dec 2026 09:58:28 GMT

<Error>
  <Code>AccessDenied</Code>
  <Message>Access Denied</Message>
  <AccountId>example</AccountId>
  <RequestId>2287CDDCB8567095</RequestId>
  <HostId>73fbc468e997b869459ba1dc4a7d35effdc069ebfe2dfecd0a7fa58a24b76f0d</HostId>
</Error>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteStorageLensConfigurationTagging

This operation is not supported by directory buckets.

```http
DELETE /v20180820/storagelens/example/tagging HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 525CB424E6EC791F
x-amz-id-2: b58b7edf217ee871658136715e0ccdb6b64781b4da4896ec054b4003026be17c
content-length: 222
date: Wed, 16 Dec 2026 09:58:28 GMT

<Error>
  <Code>AccessDenied</Code>
  <Message>Access Denied</Message>
  <AccountId>example</AccountId>
  <RequestId>525CB424E6EC791F</RequestId>
  <HostId>b58b7edf217ee871658136715e0ccdb6b64781b4da4896ec054b4003026be17c</HostId>
</Error>
```

`403` `AccessDenied`: the request was refused by authorization.

### DeleteStorageLensGroup

Deletes an existing S3 Storage Lens group.

```http
DELETE /v20180820/storagelensgroup/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 3B99131BCFACF146
x-amz-id-2: 8027feef9f11f452bae8cc55496d941eaba7d4fecb86e1bce2feb3dfb45ec920
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>3B99131BCFACF146</RequestId>
  <HostId>8027feef9f11f452bae8cc55496d941eaba7d4fecb86e1bce2feb3dfb45ec920</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DescribeJob

Retrieves the configuration parameters and status for a Batch Operations job.

```http
GET /v20180820/jobs/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 5A856B052BD997D0
x-amz-id-2: 43ebdb0df79a76fa3c54d9caabeff6219d841e66cca6dd48b87d654108c20056
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>5A856B052BD997D0</RequestId>
  <HostId>43ebdb0df79a76fa3c54d9caabeff6219d841e66cca6dd48b87d654108c20056</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DescribeMultiRegionAccessPointOperation

This operation is not supported by directory buckets.

```http
GET /v20180820/async-requests/mrap/arn%3Aaws%3As3%3Aus-east-1%3A000000000000%3Aexample/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: BD7052C8FBFDC088
x-amz-id-2: 440a1aa2d0a94e1a64f789f1afffedf1c004996b71a15377abe01df4975a5703
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>BD7052C8FBFDC088</RequestId>
  <HostId>440a1aa2d0a94e1a64f789f1afffedf1c004996b71a15377abe01df4975a5703</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### DissociateAccessGrantsIdentityCenter

Dissociates the Amazon Web Services IAM Identity Center instance from the S3 Access Grants instance.

```http
DELETE /v20180820/accessgrantsinstance/identitycenter HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: A12DE530DC79D422
x-amz-id-2: 0e95fcb8a6bea438c17cca105fecf2777abb5df67b2b988f0979ba53fc555e30
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>A12DE530DC79D422</RequestId>
  <HostId>0e95fcb8a6bea438c17cca105fecf2777abb5df67b2b988f0979ba53fc555e30</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessGrant

Get the details of an access grant from your S3 Access Grants instance.

```http
GET /v20180820/accessgrantsinstance/grant/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: EA44F7C3DAEE6765
x-amz-id-2: c1b1d9c35c0c592a4e240ca54811bd373dac3c43e83cc51e74f7a3c44ee661f8
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>EA44F7C3DAEE6765</RequestId>
  <HostId>c1b1d9c35c0c592a4e240ca54811bd373dac3c43e83cc51e74f7a3c44ee661f8</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessGrantsInstance

Retrieves the S3 Access Grants instance for a Region in your account.

```http
GET /v20180820/accessgrantsinstance HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 01282432C1A049D0
x-amz-id-2: 95e3d96418bd095247243fd4d2cbbab2368f49532c6f8384187724382ceab43a
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>01282432C1A049D0</RequestId>
  <HostId>95e3d96418bd095247243fd4d2cbbab2368f49532c6f8384187724382ceab43a</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessGrantsInstanceForPrefix

Retrieve the S3 Access Grants instance that contains a particular prefix.

```http
GET /v20180820/accessgrantsinstance/prefix?s3prefix=example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 02E4905F1667965F
x-amz-id-2: 82eacfe6c32dfb6eceef2ccc50f9ab4c1f928212eabeb1be0bc6fdec238a21ea
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>02E4905F1667965F</RequestId>
  <HostId>82eacfe6c32dfb6eceef2ccc50f9ab4c1f928212eabeb1be0bc6fdec238a21ea</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessGrantsInstanceResourcePolicy

Returns the resource policy of the S3 Access Grants instance.

```http
GET /v20180820/accessgrantsinstance/resourcepolicy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 77978488B50600D7
x-amz-id-2: f37b88be0d816f2ea1c8bf98660ae0354b1cc94dcc0a5df881598269f476da7d
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>77978488B50600D7</RequestId>
  <HostId>f37b88be0d816f2ea1c8bf98660ae0354b1cc94dcc0a5df881598269f476da7d</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessGrantsLocation

Retrieves the details of a particular location registered in your S3 Access Grants instance.

```http
GET /v20180820/accessgrantsinstance/location/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 2A22A8917D11D63A
x-amz-id-2: bed1114f83709c4f0439a2a6d7db08bad4bec9e78dc06c5ba31bc09eb804bb0a
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>2A22A8917D11D63A</RequestId>
  <HostId>bed1114f83709c4f0439a2a6d7db08bad4bec9e78dc06c5ba31bc09eb804bb0a</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPoint

Returns configuration information about the specified access point.

```http
GET /v20180820/accesspoint/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 2AA24FADF4838459
x-amz-id-2: 5951e35175f20064ef3f2d5a0b412440e3c3d74089f5c70779f02dda132c6d72
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>2AA24FADF4838459</RequestId>
  <HostId>5951e35175f20064ef3f2d5a0b412440e3c3d74089f5c70779f02dda132c6d72</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization. See [the walkthrough](#5-getaccesspoint) for a successful call.

### GetAccessPointConfigurationForObjectLambda

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspointforobjectlambda/example/configuration HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: D11460F86D7121CA
x-amz-id-2: d63a274d5090568887dc3e4f7a498594334377d819a7171dbf0ded7fb5bcffa3
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>D11460F86D7121CA</RequestId>
  <HostId>d63a274d5090568887dc3e4f7a498594334377d819a7171dbf0ded7fb5bcffa3</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPointForObjectLambda

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspointforobjectlambda/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: E7B05FB5D3ECE78E
x-amz-id-2: 7519360a061f1120c8624d61bbd51a68d6dc986f622ce489b62f8c406e40b6e1
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>E7B05FB5D3ECE78E</RequestId>
  <HostId>7519360a061f1120c8624d61bbd51a68d6dc986f622ce489b62f8c406e40b6e1</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPointPolicy

Returns the access point policy associated with the specified access point.

```http
GET /v20180820/accesspoint/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 8DD7CE93F2184CAB
x-amz-id-2: 76ab41db95fbe517500fbb6d5a0dbc419c4457931436c53199b77e2a11222a60
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>8DD7CE93F2184CAB</RequestId>
  <HostId>76ab41db95fbe517500fbb6d5a0dbc419c4457931436c53199b77e2a11222a60</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPointPolicyForObjectLambda

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspointforobjectlambda/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 80898EEB8F5F278C
x-amz-id-2: f53ac6147355edd7786868d6c9e7dac71511a23950dbf68eeadb749d4fa58896
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>80898EEB8F5F278C</RequestId>
  <HostId>f53ac6147355edd7786868d6c9e7dac71511a23950dbf68eeadb749d4fa58896</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPointPolicyStatus

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspoint/example/policyStatus HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: EDE0133BBB4545F6
x-amz-id-2: 04b6e577ce86dff397b91d66fc9b0910f464356996bf781f5212f35edc9900fb
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>EDE0133BBB4545F6</RequestId>
  <HostId>04b6e577ce86dff397b91d66fc9b0910f464356996bf781f5212f35edc9900fb</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPointPolicyStatusForObjectLambda

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspointforobjectlambda/example/policyStatus HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 0BD829A373821338
x-amz-id-2: 06e2b3ad41f80d28ea58d43db4350b77b832f4743f91eef3fdbf3ee8ff0a68d8
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>0BD829A373821338</RequestId>
  <HostId>06e2b3ad41f80d28ea58d43db4350b77b832f4743f91eef3fdbf3ee8ff0a68d8</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetAccessPointScope

Returns the access point scope for a directory bucket.

```http
GET /v20180820/accesspoint/example/scope HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 56F2C1C5A2E8DCF8
x-amz-id-2: 479a26a66464d22a69556d4bbd66d88ca332159d6c555704f2435466f2586ca4
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>56F2C1C5A2E8DCF8</RequestId>
  <HostId>479a26a66464d22a69556d4bbd66d88ca332159d6c555704f2435466f2586ca4</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetBucket

Gets an Amazon S3 on Outposts bucket.

```http
GET /v20180820/bucket/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: D914D36C0082C074
x-amz-id-2: 21eefc30a15e594e838f50da19d3b06f249e7b06376fc11f145690ec084121d4
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>D914D36C0082C074</RequestId>
  <HostId>21eefc30a15e594e838f50da19d3b06f249e7b06376fc11f145690ec084121d4</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetBucketLifecycleConfiguration

This action gets an Amazon S3 on Outposts bucket's lifecycle configuration.

```http
GET /v20180820/bucket/example/lifecycleconfiguration HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: B55D405BB3C40232
x-amz-id-2: 97601ed456f27b142cd8e996a9979a720bcc77563c401f64fae4019ecd89edb9
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>B55D405BB3C40232</RequestId>
  <HostId>97601ed456f27b142cd8e996a9979a720bcc77563c401f64fae4019ecd89edb9</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetBucketPolicy

This action gets a bucket policy for an Amazon S3 on Outposts bucket.

```http
GET /v20180820/bucket/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 625AB00671A56D02
x-amz-id-2: f9588b7aa4cdfbc604585daf8553b9efaaaf77532bbd9937cc40281f01e77467
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>625AB00671A56D02</RequestId>
  <HostId>f9588b7aa4cdfbc604585daf8553b9efaaaf77532bbd9937cc40281f01e77467</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetBucketReplication

This operation gets an Amazon S3 on Outposts bucket's replication configuration.

```http
GET /v20180820/bucket/example/replication HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 9D49DF9D64F36E42
x-amz-id-2: b44e9d794f511149621fa051b1bc94e192bf751927d58ecaceb1ae5b0b6e4523
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>9D49DF9D64F36E42</RequestId>
  <HostId>b44e9d794f511149621fa051b1bc94e192bf751927d58ecaceb1ae5b0b6e4523</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetBucketTagging

This action gets an Amazon S3 on Outposts bucket's tags.

```http
GET /v20180820/bucket/example/tagging HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: A87BAF56A2E80B24
x-amz-id-2: 37d3369bd3290197cf52eb189afd4642b541717d7b67526a5bc81c4f7b8af769
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>A87BAF56A2E80B24</RequestId>
  <HostId>37d3369bd3290197cf52eb189afd4642b541717d7b67526a5bc81c4f7b8af769</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetBucketVersioning

This operation returns the versioning state for S3 on Outposts buckets only.

```http
GET /v20180820/bucket/example/versioning HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: D6ADA5F96DD3BA75
x-amz-id-2: 5557447cee0daaa72f42b68286bb4bc7ba6583822c415a61912a462bb2159563
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>D6ADA5F96DD3BA75</RequestId>
  <HostId>5557447cee0daaa72f42b68286bb4bc7ba6583822c415a61912a462bb2159563</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetDataAccess

Returns a temporary access credential from S3 Access Grants to the grantee or client application.

```http
GET /v20180820/accessgrantsinstance/dataaccess?target=example&permission=READ HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 795FA57C1C2EE928
x-amz-id-2: 668d184fd60f76c29cc16f7318b65d2a7708faf75ef953e861e3a0504a08b288
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>795FA57C1C2EE928</RequestId>
  <HostId>668d184fd60f76c29cc16f7318b65d2a7708faf75ef953e861e3a0504a08b288</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetJobTagging

Returns the tags on an S3 Batch Operations job.

```http
GET /v20180820/jobs/example/tagging HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 53656738A169AB6B
x-amz-id-2: d1e348018c12334ff6f5ef2d648f8c59610ab50b9f33d892ca032c3576f74d06
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>53656738A169AB6B</RequestId>
  <HostId>d1e348018c12334ff6f5ef2d648f8c59610ab50b9f33d892ca032c3576f74d06</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetMultiRegionAccessPoint

This operation is not supported by directory buckets.

```http
GET /v20180820/mrap/instances/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 173DFDE6AC459952
x-amz-id-2: 763489eaabb42e3b77a701bc3003ed432f352b817cbc23d4f94cffdf582cbb89
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>173DFDE6AC459952</RequestId>
  <HostId>763489eaabb42e3b77a701bc3003ed432f352b817cbc23d4f94cffdf582cbb89</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetMultiRegionAccessPointPolicy

This operation is not supported by directory buckets.

```http
GET /v20180820/mrap/instances/example/policy HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: F08BCF3B91B777A2
x-amz-id-2: 77e1b908d881c799077beb8d7d167259e87d85e4dd63d81349816d0d30e1c35a
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>F08BCF3B91B777A2</RequestId>
  <HostId>77e1b908d881c799077beb8d7d167259e87d85e4dd63d81349816d0d30e1c35a</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetMultiRegionAccessPointPolicyStatus

This operation is not supported by directory buckets.

```http
GET /v20180820/mrap/instances/example/policystatus HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: A11D104A32B43535
x-amz-id-2: e49f5473eaae0092f5a154ff19878bde632f5e5dccf7bf77997c5c087cec23eb
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>A11D104A32B43535</RequestId>
  <HostId>e49f5473eaae0092f5a154ff19878bde632f5e5dccf7bf77997c5c087cec23eb</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetMultiRegionAccessPointRoutes

This operation is not supported by directory buckets.

```http
GET /v20180820/mrap/instances/example/routes HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: EAE2683EB2BE5554
x-amz-id-2: 08651757e0c86cd707d01b7175658fbc56857f9cb3800a61d5f484de449f6421
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>EAE2683EB2BE5554</RequestId>
  <HostId>08651757e0c86cd707d01b7175658fbc56857f9cb3800a61d5f484de449f6421</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetPublicAccessBlock

This operation is not supported by directory buckets.

```http
GET /v20180820/configuration/publicAccessBlock HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 7DD1B2140640309F
x-amz-id-2: 873b34039a8d233f4d13a67cfb3b380924cbe7ee7dd59c3a5a01ae4cc291d2e3
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>7DD1B2140640309F</RequestId>
  <HostId>873b34039a8d233f4d13a67cfb3b380924cbe7ee7dd59c3a5a01ae4cc291d2e3</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization. See [the walkthrough](#2-getpublicaccessblock) for a successful call.

### GetStorageLensConfiguration

This operation is not supported by directory buckets.

```http
GET /v20180820/storagelens/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 5AE2DE5D4E0D80E0
x-amz-id-2: fa31c6c48252200e43e63b85597bba6c078998282350502d30143f7bfb646afe
content-length: 222
date: Wed, 16 Dec 2026 09:58:28 GMT

<Error>
  <Code>AccessDenied</Code>
  <Message>Access Denied</Message>
  <AccountId>example</AccountId>
  <RequestId>5AE2DE5D4E0D80E0</RequestId>
  <HostId>fa31c6c48252200e43e63b85597bba6c078998282350502d30143f7bfb646afe</HostId>
</Error>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetStorageLensConfigurationTagging

This operation is not supported by directory buckets.

```http
GET /v20180820/storagelens/example/tagging HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: B9B5CE1C9A33819A
x-amz-id-2: effd084fcef8b3db078550d30ab2638e6c07f6c193ece519f0ffcd3ec595e77a
content-length: 222
date: Wed, 16 Dec 2026 09:58:28 GMT

<Error>
  <Code>AccessDenied</Code>
  <Message>Access Denied</Message>
  <AccountId>example</AccountId>
  <RequestId>B9B5CE1C9A33819A</RequestId>
  <HostId>effd084fcef8b3db078550d30ab2638e6c07f6c193ece519f0ffcd3ec595e77a</HostId>
</Error>
```

`403` `AccessDenied`: the request was refused by authorization.

### GetStorageLensGroup

Retrieves the Storage Lens group configuration details.

```http
GET /v20180820/storagelensgroup/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: D06C1564021BFEAB
x-amz-id-2: d74588d1056558791db890bfd5e32c2b3a7841e3c39d29032d0b9e1c45b7f1a3
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>D06C1564021BFEAB</RequestId>
  <HostId>d74588d1056558791db890bfd5e32c2b3a7841e3c39d29032d0b9e1c45b7f1a3</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListAccessGrants

Returns the list of access grants in your S3 Access Grants instance.

```http
GET /v20180820/accessgrantsinstance/grants HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 2DEAD5AE53F4B019
x-amz-id-2: aa4a0dc0cd2fe6bb287c82379dcc8a0d73476de320d660ec8d70da7aabd6126d
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>2DEAD5AE53F4B019</RequestId>
  <HostId>aa4a0dc0cd2fe6bb287c82379dcc8a0d73476de320d660ec8d70da7aabd6126d</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListAccessGrantsInstances

Returns a list of S3 Access Grants instances.

```http
GET /v20180820/accessgrantsinstances HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: B533AB4BB1CF0149
x-amz-id-2: 1cbc6392f78a8621729163563dbd8a657cf48a8c2fdc84ab092189fa45b64035
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>B533AB4BB1CF0149</RequestId>
  <HostId>1cbc6392f78a8621729163563dbd8a657cf48a8c2fdc84ab092189fa45b64035</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListAccessGrantsLocations

Returns a list of the locations registered in your S3 Access Grants instance.

```http
GET /v20180820/accessgrantsinstance/locations HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: F9ABFD5CDFE40F0E
x-amz-id-2: 1a699ff01fad6fa9389e1b6fd7230d699e37a9387cba4ad3724d2b26b72f80dd
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>F9ABFD5CDFE40F0E</RequestId>
  <HostId>1a699ff01fad6fa9389e1b6fd7230d699e37a9387cba4ad3724d2b26b72f80dd</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListAccessPoints

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspoint HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 4DC7224C05EA56BC
x-amz-id-2: 8a75a7d41cd68daa18ed405c4702b21fc1c21e95f79637d3b8b86e44bb9bf6f0
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>4DC7224C05EA56BC</RequestId>
  <HostId>8a75a7d41cd68daa18ed405c4702b21fc1c21e95f79637d3b8b86e44bb9bf6f0</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization. See [the walkthrough](#6-listaccesspoints) for a successful call.

### ListAccessPointsForDirectoryBuckets

Returns a list of the access points that are owned by the Amazon Web Services account and that are associated with the specified directory bucket.

```http
GET /v20180820/accesspointfordirectory HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 821979BAB83AC3CF
x-amz-id-2: d4bea4aef82ce2ccb243fe4d9979998b9c81cb9d3c855dcc3892687bcbecc3e9
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>821979BAB83AC3CF</RequestId>
  <HostId>d4bea4aef82ce2ccb243fe4d9979998b9c81cb9d3c855dcc3892687bcbecc3e9</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListAccessPointsForObjectLambda

This operation is not supported by directory buckets.

```http
GET /v20180820/accesspointforobjectlambda HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 6ADF8B2E428476BA
x-amz-id-2: b3019eb3503974b0936c3eb6843e9440c09693d98ec2cd953c3411e6c21bb569
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>6ADF8B2E428476BA</RequestId>
  <HostId>b3019eb3503974b0936c3eb6843e9440c09693d98ec2cd953c3411e6c21bb569</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListCallerAccessGrants

Use this API to list the access grants that grant the caller access to Amazon S3 data through S3 Access Grants.

```http
GET /v20180820/accessgrantsinstance/caller/grants HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: DCBBF45317C1E0BE
x-amz-id-2: 51674a76cb6ba71efbacb675e7316a9767ec786af97f2e2bbbeb6a90280f03c7
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>DCBBF45317C1E0BE</RequestId>
  <HostId>51674a76cb6ba71efbacb675e7316a9767ec786af97f2e2bbbeb6a90280f03c7</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListJobs

Lists current S3 Batch Operations jobs as well as the jobs that have ended within the last 90 days for the Amazon Web Services account making the request.

```http
GET /v20180820/jobs HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: B6BF93C9F9A8B290
x-amz-id-2: 8c47a532cdd0ffb1f91507bf25a5b6dba1bc49fb0f015590d1e316fba8838ad7
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>B6BF93C9F9A8B290</RequestId>
  <HostId>8c47a532cdd0ffb1f91507bf25a5b6dba1bc49fb0f015590d1e316fba8838ad7</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListMultiRegionAccessPoints

This operation is not supported by directory buckets.

```http
GET /v20180820/mrap/instances HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 8404A5084665C026
x-amz-id-2: ee758f8b7fe429e0150c47d7bda17fb04633285a46dab0a85d1b1ed5ca171a65
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>8404A5084665C026</RequestId>
  <HostId>ee758f8b7fe429e0150c47d7bda17fb04633285a46dab0a85d1b1ed5ca171a65</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListRegionalBuckets

This operation is not supported by directory buckets.

```http
GET /v20180820/bucket HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: F2AF6132DD41E709
x-amz-id-2: 116eaaa2c3931f3a0bfdd49192fc9ebf6c9c383f6f2faf9780b26d77fab708b9
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>F2AF6132DD41E709</RequestId>
  <HostId>116eaaa2c3931f3a0bfdd49192fc9ebf6c9c383f6f2faf9780b26d77fab708b9</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListStorageLensConfigurations

This operation is not supported by directory buckets.

```http
GET /v20180820/storagelens HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: E6AF4527270F1B52
x-amz-id-2: f60a523ce0af6972cce5ea062287fd9cb141edf3fbea7a9780476abe1e5769df
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>E6AF4527270F1B52</RequestId>
  <HostId>f60a523ce0af6972cce5ea062287fd9cb141edf3fbea7a9780476abe1e5769df</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListStorageLensGroups

Lists all the Storage Lens groups in the specified home Region.

```http
GET /v20180820/storagelensgroup HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 8D9DB1486931D0EB
x-amz-id-2: e8839fa924731b032fe60e8c7f37d52a55d6d5fb3db3b58a717f2482dbd43183
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>8D9DB1486931D0EB</RequestId>
  <HostId>e8839fa924731b032fe60e8c7f37d52a55d6d5fb3db3b58a717f2482dbd43183</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListTagsForResource

This operation allows you to list all of the tags for a specified resource.

```http
GET /v20180820/tags/arn%3Aaws%3As3%3Aus-east-1%3A000000000000%3Aexample/example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 5D49AF20A05AF779
x-amz-id-2: 423a528b7be4d0285a2d5a763f2fe5b3751e8972d829802c798c4a1269fcd6ab
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>5D49AF20A05AF779</RequestId>
  <HostId>423a528b7be4d0285a2d5a763f2fe5b3751e8972d829802c798c4a1269fcd6ab</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 1d9cfb44a751f0b6b972a9307eae43d602bee767dcc79b81db7cb18ee6b9e2c8
Content-Length: 175
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutAccessGrantsInstanceResourcePolicyRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Policy>example</Policy>
</PutAccessGrantsInstanceResourcePolicyRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: A9C8DBB41558DE3D
x-amz-id-2: eb27991b15d82332c213581c199eb05476ff189886de7e54733abb3f0b04668b
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>A9C8DBB41558DE3D</RequestId>
  <HostId>eb27991b15d82332c213581c199eb05476ff189886de7e54733abb3f0b04668b</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 99f76a6bd9ff6f3b6f457a771f061f6d365e28f93e70f2263fa4828e3b5b532c
Content-Length: 557
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: 37295630A91D5F17
x-amz-id-2: c96b019dbc4b164e7c84549ad59a3c39d24edded8822f9faa0d24a238fcdd622
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>37295630A91D5F17</RequestId>
  <HostId>c96b019dbc4b164e7c84549ad59a3c39d24edded8822f9faa0d24a238fcdd622</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 14c3017a772ff602647e9212cfcb75a475a72bcdfcd7feeb4d9e824b4c9bd7d7
Content-Length: 141
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutAccessPointPolicyRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Policy>example</Policy>
</PutAccessPointPolicyRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 87D9D1EE98DCE22D
x-amz-id-2: 023f351f67667235830d57698aa741d331e2a4cbba620ba7b993c617ea5bfb03
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>87D9D1EE98DCE22D</RequestId>
  <HostId>023f351f67667235830d57698aa741d331e2a4cbba620ba7b993c617ea5bfb03</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 3e24f0451a43b97ecc5c427aec848e26057125c4567d5be161da31fad1400c5c
Content-Length: 171
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutAccessPointPolicyForObjectLambdaRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Policy>example</Policy>
</PutAccessPointPolicyForObjectLambdaRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: CE24B0BE69AF05A5
x-amz-id-2: 675156f08f01f4d0c0fb8abb2183365798e9e2693400111a4641afb5dc2b166f
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>CE24B0BE69AF05A5</RequestId>
  <HostId>675156f08f01f4d0c0fb8abb2183365798e9e2693400111a4641afb5dc2b166f</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 37d75b4e6af0960d97f94f0114f1f0b054ddce471df188a62031f644e9603f3e
Content-Length: 130
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutAccessPointScopeRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Scope></Scope>
</PutAccessPointScopeRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 980ACFBC47536405
x-amz-id-2: 07d2fcd052e875e5386c392dd2e4ccb899c6cd207aaebd9f7ee3e015d7ed4f4a
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>980ACFBC47536405</RequestId>
  <HostId>07d2fcd052e875e5386c392dd2e4ccb899c6cd207aaebd9f7ee3e015d7ed4f4a</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutBucketLifecycleConfiguration

This action puts a lifecycle configuration to an Amazon S3 on Outposts bucket.

```http
PUT /v20180820/bucket/example/lifecycleconfiguration HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 1DC02032351B18DB
x-amz-id-2: c4bb3a5d4ba225ec70fa00ec9454c021b51d208b55f78e199bbc1d424a01a036
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>1DC02032351B18DB</RequestId>
  <HostId>c4bb3a5d4ba225ec70fa00ec9454c021b51d208b55f78e199bbc1d424a01a036</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 079b458de654494c5549d7afc917b54ffc9d778405c739d2704aeca46ad95154
Content-Length: 131
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PutBucketPolicyRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Policy>example</Policy>
</PutBucketPolicyRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 958068CEFD5B6EF7
x-amz-id-2: d007d4d3533c66d7c28bf0222efce35a117fbc7c90056df651328458d8c1b945
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>958068CEFD5B6EF7</RequestId>
  <HostId>d007d4d3533c66d7c28bf0222efce35a117fbc7c90056df651328458d8c1b945</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 094de3f57251d6273c70639c6c27f603d1212e2643c73159a3a834ee98160650
Content-Length: 258
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: 49CDB7DDACEAFDA1
x-amz-id-2: cea795258e201a8f8dbe91289157d1ad6eac9f251e4f18bbefe5bafa721bf535
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>49CDB7DDACEAFDA1</RequestId>
  <HostId>cea795258e201a8f8dbe91289157d1ad6eac9f251e4f18bbefe5bafa721bf535</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 999787729ef0066735a2e53ba0471e9533a4217f68ea2f12f818011a9eb28df3
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: 48DD0C4F42A537E0
x-amz-id-2: 21e83e409c824c464522917b7406cbc64ed05cd0a53c4b0ee66380d9a611c1e4
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>48DD0C4F42A537E0</RequestId>
  <HostId>21e83e409c824c464522917b7406cbc64ed05cd0a53c4b0ee66380d9a611c1e4</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: cef539f1061ca0f3dfd6571e9664d74ee4dd7b2a37c0e68a49f790d87488526d
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<VersioningConfiguration xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/"></VersioningConfiguration>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 9A335D72CCC93A8D
x-amz-id-2: 0cedc16a1d69b7daa60e5e8c6c0eca1ce013948720aca48fd167a0246fa5c06a
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>9A335D72CCC93A8D</RequestId>
  <HostId>0cedc16a1d69b7daa60e5e8c6c0eca1ce013948720aca48fd167a0246fa5c06a</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 68954567a5b7343e3a394f0ef5140e416cd4cb71b3f6bee03d1d1354f9a763ad
Content-Length: 173
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: 91FD93EC6A442EF4
x-amz-id-2: c512cab0db7dfc470db7e885a62634fa342f1d8cb2336a04e4035b25bc393e89
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>91FD93EC6A442EF4</RequestId>
  <HostId>c512cab0db7dfc470db7e885a62634fa342f1d8cb2336a04e4035b25bc393e89</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: a04ccfee27959c11bfcaf38e2c1db1868e07d4b19f10b5d8960e3ea167a748e3
Content-Length: 236
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: 1A09354752FDB5B5
x-amz-id-2: 9993c2f64849df4ace427e5b4600a25003ce800d53695c91a94afd6b4b3db34c
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>1A09354752FDB5B5</RequestId>
  <HostId>9993c2f64849df4ace427e5b4600a25003ce800d53695c91a94afd6b4b3db34c</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 4b46fd2ff882032e233ea39366ce6bc48e2417cf0ccc3575a1477282e4290bda
Content-Length: 123
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<PublicAccessBlockConfiguration xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/"></PublicAccessBlockConfiguration>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: 1A3F9BA309F38EDE
x-amz-id-2: 07a42ff801856ea95ac2cd46b77004e871ec9ba548677dd1a9109a0a57d01524
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>1A3F9BA309F38EDE</RequestId>
  <HostId>07a42ff801856ea95ac2cd46b77004e871ec9ba548677dd1a9109a0a57d01524</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: d39a58987b851298b91abdfb2c085654b682e585a16724637fff12b397b3107c
Content-Length: 284
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: DC37CBBF4946F202
x-amz-id-2: 5f2dc31ac508df0cb90d2109ac1811efcd6e38eef61868f0857b939e75a4cd98
content-length: 222
date: Wed, 16 Dec 2026 09:58:28 GMT

<Error>
  <Code>AccessDenied</Code>
  <Message>Access Denied</Message>
  <AccountId>example</AccountId>
  <RequestId>DC37CBBF4946F202</RequestId>
  <HostId>5f2dc31ac508df0cb90d2109ac1811efcd6e38eef61868f0857b939e75a4cd98</HostId>
</Error>
```

`403` `AccessDenied`: the request was refused by authorization.

### PutStorageLensConfigurationTagging

This operation is not supported by directory buckets.

```http
PUT /v20180820/storagelens/example/tagging HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 889eab9fa17ee705acf85232aa60fb7ec4e8c458d8a184b2972d24c88c101778
Content-Length: 209
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: C058880934DEB853
x-amz-id-2: 87c228058417f152b80406bbbc2b4a504d01af3e104824efda14673842c15093
content-length: 222
date: Wed, 16 Dec 2026 09:58:28 GMT

<Error>
  <Code>AccessDenied</Code>
  <Message>Access Denied</Message>
  <AccountId>example</AccountId>
  <RequestId>C058880934DEB853</RequestId>
  <HostId>87c228058417f152b80406bbbc2b4a504d01af3e104824efda14673842c15093</HostId>
</Error>
```

`403` `AccessDenied`: the request was refused by authorization.

### SubmitMultiRegionAccessPointRoutes

This operation is not supported by directory buckets.

```http
PATCH /v20180820/mrap/instances/example/routes HTTP/1.1
Content-Type: application/xml
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 73c6d9f9e26de9659b99edd33138a58e6eb0ba014874575dc83286005f7dd619
Content-Length: 237
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: 75DCA37540DC30B3
x-amz-id-2: c1e071d66b3c2931854a26c2c74dd99d29de4ce331ea97a2946654c4769e4307
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>75DCA37540DC30B3</RequestId>
  <HostId>c1e071d66b3c2931854a26c2c74dd99d29de4ce331ea97a2946654c4769e4307</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 91903b549671f99632fb2e3acdac5c1e6a0b3b1cbde33b6ada2be29519fa6f19
Content-Length: 163
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: EBE3362BF759289C
x-amz-id-2: cdf171ca99ddb51e188054a46fa8c98613dd771b97c5672c722af311b6163075
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>EBE3362BF759289C</RequestId>
  <HostId>cdf171ca99ddb51e188054a46fa8c98613dd771b97c5672c722af311b6163075</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### UntagResource

This operation removes the specified user-defined tags from an S3 resource.

```http
DELETE /v20180820/tags/arn%3Aaws%3As3%3Aus-east-1%3A000000000000%3Aexample/example?tagKeys=example HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: B49085AF957F4596
x-amz-id-2: 5c6057eac2e16682aa641b7f2d6d3440a4765ea4ca2ebf27d4767cf2df6d615d
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>B49085AF957F4596</RequestId>
  <HostId>5c6057eac2e16682aa641b7f2d6d3440a4765ea4ca2ebf27d4767cf2df6d615d</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: a7bc06dd1319ca1d3c086011888e9a6c3227b72232fa7e8452337123ecd46847
Content-Length: 203
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

<UpdateAccessGrantsLocationRequest xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <IAMRoleArn>arn:aws:s3:us-east-1:000000000000:example/example</IAMRoleArn>
</UpdateAccessGrantsLocationRequest>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: FE05329C5442D678
x-amz-id-2: db3f9b6ec16a04908a9117d810eda478c0d514a5febc1f3eda5422b7617d570f
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>FE05329C5442D678</RequestId>
  <HostId>db3f9b6ec16a04908a9117d810eda478c0d514a5febc1f3eda5422b7617d570f</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### UpdateJobPriority

Updates an existing S3 Batch Operations job's priority.

```http
POST /v20180820/jobs/example/priority?priority=1 HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: B98C8243FADA9005
x-amz-id-2: a3e9ee2df0176cf0ff86e2815e192f1d8ccdec3f6f0808e9b2f20a9a0c982e45
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>B98C8243FADA9005</RequestId>
  <HostId>a3e9ee2df0176cf0ff86e2815e192f1d8ccdec3f6f0808e9b2f20a9a0c982e45</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### UpdateJobStatus

Updates the status for the specified job.

```http
POST /v20180820/jobs/example/status?requestedJobStatus=Cancelled HTTP/1.1
x-amz-account-id: example
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: application/xml
x-amz-request-id: F9FFC9A6E816055C
x-amz-id-2: 7a01a7bbc60f46f6427f377ab190eceaac11eb867e130b617fbf52e2fe050473
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>F9FFC9A6E816055C</RequestId>
  <HostId>7a01a7bbc60f46f6427f377ab190eceaac11eb867e130b617fbf52e2fe050473</HostId>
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
X-Amz-Date: 20261216T095828Z
x-amz-content-sha256: 75f251554501885ce63b5e6c635a06756d3384dfe7076df6616bf1fdae7de109
Content-Length: 195
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/s3/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-account-id;x-amz-content-sha256;x-amz-date, Signature=<signature>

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
x-amz-request-id: 80FB1B16380A0313
x-amz-id-2: 54cb25e03bd389850664c65a2ecc1a4ce384d1e166060e86dd1a31932efe1c3e
content-length: 330
date: Wed, 16 Dec 2026 09:58:28 GMT

<ErrorResponse xmlns="http://awss3control.amazonaws.com/doc/2018-08-20/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>Access Denied</Message>
    <AccountId>example</AccountId>
  </Error>
  <RequestId>80FB1B16380A0313</RequestId>
  <HostId>54cb25e03bd389850664c65a2ecc1a4ce384d1e166060e86dd1a31932efe1c3e</HostId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.
