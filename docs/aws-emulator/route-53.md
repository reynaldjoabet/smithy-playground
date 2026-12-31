# Amazon Route 53

## Wire protocol

- **Protocol:** `restXml`
- **SDK id:** `Route 53`
- **sigv4 signing name:** `route53`
- **Endpoint prefix:** `route53`
- **ARN namespace:** `route53`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `route53`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListHostedZones`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:route53" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  'https://127.0.0.1:9297/2013-04-01/hostedzone'
```

## End-to-end walkthrough

Create a hosted zone, add an A record, read it back, then delete both. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateHostedZone

Answers 201 with the zone, its change status and its four name servers.

**Request**

```http
POST /2013-04-01/hostedzone HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 216
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<CreateHostedZoneRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Name>docs-demo.example.com</Name>
  <CallerReference>docs-demo-2026-11-16</CallerReference>
</CreateHostedZoneRequest>
```

**Response**

```http
HTTP/1.1 201 Created
content-type: text/xml
location: https://localhost:9297/2013-04-01/hostedzone/ZV3AYFOKERMWYJ
x-amzn-requestid: 0bd9f312-0481-449e-bba0-227ccb9ab687
content-length: 1506
date: Thu, 31 Dec 2026 20:14:55 GMT

<CreateHostedZoneResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <HostedZone>
    <Id>/hostedzone/ZV3AYFOKERMWYJ</Id>
    <Name>docs-demo.example.com.</Name>
    <CallerReference>docs-demo-2026-11-16</CallerReference>
    <Config>
      <PrivateZone>false</PrivateZone>
      <HostedZoneTier>STANDARD</HostedZoneTier>
    </Config>
    <ResourceRecordSetCount>2</ResourceRecordSetCount>
    <Features>
      <AcceleratedRecoveryStatus>DISABLED</AcceleratedRecoveryStatus>
      <ChangeHistory>
        <Status>DISABLED</Status>
      </ChangeHistory>
      <ChangeGuardrails>
        <ChangeGuardrail>
          <Name>NS_OCCLUSION_CHECK</Name>
          <Status>DISABLED</Status>
        </ChangeGuardrail>
        <ChangeGuardrail>
          <Name>NS_DELEGATION_AUTHORITY_CHECK</Name>
          <Status>ENABLED</Status>
        </ChangeGuardrail>
        <ChangeGuardrail>
          <Name>NS_FORMAT_CHECK</Name>
          <Status>ENABLED</Status>
        </ChangeGuardrail>
        <ChangeGuardrail>
          <Name>ALIAS_TARGET_CHECK</Name>
          <Status>DISABLED</Status>
        </ChangeGuardrail>
        <ChangeGuardrail>
          <Name>ACTIVE_RECORD_CHECK</Name>
          <Status>DISABLED</Status>
        </ChangeGuardrail>
        <ChangeGuardrail>
          <Name>ACTIVE_DELEGATION_CHECK</Name>
          <Status>DISABLED</Status>
        </ChangeGuardrail>
      </ChangeGuardrails>
    </Features>
  </HostedZone>
  <ChangeInfo>
    <Id>/change/C1E3E8G9VJOP6E</Id>
    <Status>PENDING</Status>
    <SubmittedAt>2026-12-31T20:14:55.766Z</SubmittedAt>
  </ChangeInfo>
  <DelegationSet>
    <NameServers>
      <NameServer>ns-2009.awsdns-23.com</NameServer>
      <NameServer>ns-655.awsdns-43.net</NameServer>
      <NameServer>ns-1247.awsdns-39.org</NameServer>
      <NameServer>ns-1365.awsdns-30.co.uk</NameServer>
    </NameServers>
  </DelegationSet>
</CreateHostedZoneResponse>
```

### 2. ChangeResourceRecordSets

Record changes are sent as a batch in an XML body; the response is a change id in `PENDING`.

**Request**

```http
POST /2013-04-01/hostedzone/ZV3AYFOKERMWYJ/rrset HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 427
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<ChangeResourceRecordSetsRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <ChangeBatch>
    <Changes>
      <Change>
        <Action>UPSERT</Action>
        <ResourceRecordSet>
          <Name>www.docs-demo.example.com</Name>
          <Type>A</Type>
          <TTL>300</TTL>
          <ResourceRecords>
            <ResourceRecord>
              <Value>192.0.2.10</Value>
            </ResourceRecord>
          </ResourceRecords>
        </ResourceRecordSet>
      </Change>
    </Changes>
  </ChangeBatch>
</ChangeResourceRecordSetsRequest>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: ffe963ef-ec93-42bf-b5c2-b1fa4a9dce7b
content-length: 253
date: Thu, 31 Dec 2026 20:14:55 GMT

<ChangeResourceRecordSetsResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <ChangeInfo>
    <Id>/change/CNSYNAZKQ3TOJ7</Id>
    <Status>PENDING</Status>
    <SubmittedAt>2026-12-31T20:14:55.81Z</SubmittedAt>
  </ChangeInfo>
</ChangeResourceRecordSetsResponse>
```

### 3. GetChange

Poll the change until it reports `INSYNC`, meaning it has reached every Route 53 name server.

*The emulator was asked 2 times, about two seconds apart; the last exchange is shown.*

**Request**

```http
GET /2013-04-01/change/CNSYNAZKQ3TOJ7 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: abd95971-28df-40cb-b163-3d17837762cc
content-length: 222
date: Thu, 31 Dec 2026 20:14:55 GMT

<GetChangeResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <ChangeInfo>
    <Id>/change/CNSYNAZKQ3TOJ7</Id>
    <Status>INSYNC</Status>
    <SubmittedAt>2026-12-31T20:14:55.81Z</SubmittedAt>
  </ChangeInfo>
</GetChangeResponse>
```

### 4. ListResourceRecordSets

The zone holds the SOA and NS records Route 53 created plus the new A record.

**Request**

```http
GET /2013-04-01/hostedzone/ZV3AYFOKERMWYJ/rrset HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 42e7fe80-76e6-46c6-86aa-e690cce8001d
content-length: 1101
date: Thu, 31 Dec 2026 20:14:55 GMT

<ListResourceRecordSetsResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <ResourceRecordSets>
    <ResourceRecordSet>
      <Name>docs-demo.example.com.</Name>
      <Type>NS</Type>
      <TTL>172800</TTL>
      <ResourceRecords>
        <ResourceRecord>
          <Value>ns-2009.awsdns-23.com.</Value>
        </ResourceRecord>
        <ResourceRecord>
          <Value>ns-655.awsdns-43.net.</Value>
        </ResourceRecord>
        <ResourceRecord>
          <Value>ns-1247.awsdns-39.org.</Value>
        </ResourceRecord>
        <ResourceRecord>
          <Value>ns-1365.awsdns-30.co.uk.</Value>
        </ResourceRecord>
      </ResourceRecords>
    </ResourceRecordSet>
    <ResourceRecordSet>
      <Name>docs-demo.example.com.</Name>
      <Type>SOA</Type>
      <TTL>900</TTL>
      <ResourceRecords>
        <ResourceRecord>
          <Value>ns-2009.awsdns-23.com. awsdns-hostmaster.amazon.com. 1 7200 900 1209600 86400</Value>
        </ResourceRecord>
      </ResourceRecords>
    </ResourceRecordSet>
    <ResourceRecordSet>
      <Name>www.docs-demo.example.com.</Name>
      <Type>A</Type>
      <TTL>300</TTL>
      <ResourceRecords>
        <ResourceRecord>
          <Value>192.0.2.10</Value>
        </ResourceRecord>
      </ResourceRecords>
    </ResourceRecordSet>
  </ResourceRecordSets>
  <IsTruncated>false</IsTruncated>
  <MaxItems>100</MaxItems>
</ListResourceRecordSetsResponse>
```

### 5. DeleteHostedZone

A zone that still holds records of its own is refused with `HostedZoneNotEmpty`.

**Request**

```http
DELETE /2013-04-01/hostedzone/ZV3AYFOKERMWYJ HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ba181bff-5dc0-4f82-8002-7346748ad10f
content-length: 397
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>HostedZoneNotEmpty</Code>
    <Message>The specified hosted zone contains resource record sets other than the default SOA and NS records and so cannot be deleted. Delete all non-default records and try again.</Message>
  </Error>
  <RequestId>ba181bff-5dc0-4f82-8002-7346748ad10f</RequestId>
</ErrorResponse>
```

### 6. ChangeResourceRecordSets

Delete the A record (the exact record must be repeated) ...

**Request**

```http
POST /2013-04-01/hostedzone/ZV3AYFOKERMWYJ/rrset HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 427
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<ChangeResourceRecordSetsRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <ChangeBatch>
    <Changes>
      <Change>
        <Action>DELETE</Action>
        <ResourceRecordSet>
          <Name>www.docs-demo.example.com</Name>
          <Type>A</Type>
          <TTL>300</TTL>
          <ResourceRecords>
            <ResourceRecord>
              <Value>192.0.2.10</Value>
            </ResourceRecord>
          </ResourceRecords>
        </ResourceRecordSet>
      </Change>
    </Changes>
  </ChangeBatch>
</ChangeResourceRecordSetsRequest>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 5ef76546-e544-422b-9d3e-38913bcb9a54
content-length: 254
date: Thu, 31 Dec 2026 20:14:55 GMT

<ChangeResourceRecordSetsResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <ChangeInfo>
    <Id>/change/COW3R8B5YCF0PJ</Id>
    <Status>PENDING</Status>
    <SubmittedAt>2026-12-31T20:14:55.821Z</SubmittedAt>
  </ChangeInfo>
</ChangeResourceRecordSetsResponse>
```

### 7. DeleteHostedZone

... and the zone deletes.

**Request**

```http
DELETE /2013-04-01/hostedzone/ZV3AYFOKERMWYJ HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 142a6445-9ecf-452c-91be-2cea6eb712f8
content-length: 238
date: Thu, 31 Dec 2026 20:14:55 GMT

<DeleteHostedZoneResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <ChangeInfo>
    <Id>/change/C303O47EXQX243</Id>
    <Status>PENDING</Status>
    <SubmittedAt>2026-12-31T20:14:55.823Z</SubmittedAt>
  </ChangeInfo>
</DeleteHostedZoneResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 71 operations, 16 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.1031* answered `501` in 1.0.629. Operations marked *Implemented as of emulator 1.0.629* answered `501` in 1.0.595. Operations marked *Implemented as of emulator 1.0.595* answered `501` in 1.0.385 and were captured again on 2026-11-24.

### ActivateKeySigningKey

Activates a key-signing key (KSK) so that it can be used for signing by DNSSEC.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST /2013-04-01/keysigningkey/example/example/activate HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a371f94b-97a1-4b1b-84c7-324bfd2883aa
content-length: 266
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchKeySigningKey</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>a371f94b-97a1-4b1b-84c7-324bfd2883aa</RequestId>
</ErrorResponse>
```

`404` `NoSuchKeySigningKey`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AssociateVPCWithHostedZone

Associates an Amazon VPC with a private hosted zone.

```http
POST /2013-04-01/hostedzone/example/associatevpc HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 153
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<AssociateVPCWithHostedZoneRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <VPC/>
</AssociateVPCWithHostedZoneRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: eb2c37f6-5105-4a8e-9477-b04ba1e45192
content-length: 279
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidVPCId</Code>
    <Message>Invalid VPC ID: &quot;&quot; is not a valid Amazon VPC ID</Message>
  </Error>
  <RequestId>eb2c37f6-5105-4a8e-9477-b04ba1e45192</RequestId>
</ErrorResponse>
```

`400` `InvalidVPCId`.

### ChangeCidrCollection

Creates, changes, or deletes CIDR blocks within a collection.

```http
POST /2013-04-01/cidrcollection/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 268
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<ChangeCidrCollectionRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Changes>
    <member>
      <LocationName>example</LocationName>
      <Action>PUT</Action>
      <CidrList>
        <Cidr>example</Cidr>
      </CidrList>
    </member>
  </Changes>
</ChangeCidrCollectionRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ecc151e3-4930-4dd3-a9cb-386aac62fe45
content-length: 437
date: Thu, 31 Dec 2026 20:14:55 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;id&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}</Message>
  </Error>
  <RequestId>ecc151e3-4930-4dd3-a9cb-386aac62fe45</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### ChangeResourceRecordSets

Creates, changes, or deletes a resource record set, which contains authoritative DNS information for a specified domain name or subdomain name.

```http
POST /2013-04-01/hostedzone/example/rrset HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 304
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<ChangeResourceRecordSetsRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <ChangeBatch>
    <Changes>
      <Change>
        <Action>CREATE</Action>
        <ResourceRecordSet>
          <Name>example</Name>
          <Type>SOA</Type>
        </ResourceRecordSet>
      </Change>
    </Changes>
  </ChangeBatch>
</ChangeResourceRecordSetsRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 06396902-b8a1-49bf-9f8b-c57674aae304
content-length: 431
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Invalid request: Expected exactly one of [AliasTarget, all of [TTL, and ResourceRecords], or TrafficPolicyInstanceId], but found none in Change with [Action=CREATE, Name=example., Type=SOA, SetIdentifier=null]</Message>
  </Error>
  <RequestId>06396902-b8a1-49bf-9f8b-c57674aae304</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-changeresourcerecordsets) for a successful call.

### ChangeTagsForResource

Adds, edits, or deletes tags for a health check or a hosted zone.

```http
POST /2013-04-01/tags/healthcheck/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 8334a880-a7b2-47ff-a2d1-179e5bf118cb
content-length: 273
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHealthCheck</Code>
    <Message>A health check with id example does not exist.</Message>
  </Error>
  <RequestId>8334a880-a7b2-47ff-a2d1-179e5bf118cb</RequestId>
</ErrorResponse>
```

`404` `NoSuchHealthCheck`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateCidrCollection

Creates a CIDR collection in the current Amazon Web Services account.

```http
POST /2013-04-01/cidrcollection HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 197
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<CreateCidrCollectionRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Name>example</Name>
  <CallerReference>example</CallerReference>
</CreateCidrCollectionRequest>
```

```http
HTTP/1.1 201 Created
content-type: text/xml
location: https://localhost:9297/2013-04-01/cidrcollection/06c6fa8c-d292-3d5a-441a-1e3937530fa0
x-amzn-requestid: 9cf2cfb6-446c-4bcb-adbe-694f48fbdbfe
content-length: 305
date: Thu, 31 Dec 2026 20:14:55 GMT

<CreateCidrCollectionResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Collection>
    <Arn>arn:aws:route53:::cidrcollection/06c6fa8c-d292-3d5a-441a-1e3937530fa0</Arn>
    <Id>06c6fa8c-d292-3d5a-441a-1e3937530fa0</Id>
    <Name>example</Name>
    <Version>1</Version>
  </Collection>
</CreateCidrCollectionResponse>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateHealthCheck

Creates a new health check.

```http
POST /2013-04-01/healthcheck HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 227
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<CreateHealthCheckRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <CallerReference>example</CallerReference>
  <HealthCheckConfig>
    <Type>HTTP</Type>
  </HealthCheckConfig>
</CreateHealthCheckRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: aa7bdda2-0cfa-49ab-a246-a2b874ef5c59
content-length: 345
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>Invalid request: a HTTP health check must specify HealthCheckConfig.IPAddress or HealthCheckConfig.FullyQualifiedDomainName</Message>
  </Error>
  <RequestId>aa7bdda2-0cfa-49ab-a246-a2b874ef5c59</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### CreateHostedZone

Creates a new public or private hosted zone.

```http
POST /2013-04-01/hostedzone HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 189
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<CreateHostedZoneRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Name>example</Name>
  <CallerReference>example</CallerReference>
</CreateHostedZoneRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 02adba3e-24c0-4d03-8fb8-97fa7d70eafc
content-length: 254
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidDomainName</Code>
    <Message>example is reserved by AWS!</Message>
  </Error>
  <RequestId>02adba3e-24c0-4d03-8fb8-97fa7d70eafc</RequestId>
</ErrorResponse>
```

`400` `InvalidDomainName`. See [the walkthrough](#1-createhostedzone) for a successful call.

### CreateKeySigningKey

Creates a new key-signing key (KSK) associated with a hosted zone.

```http
POST /2013-04-01/keysigningkey HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 360
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<CreateKeySigningKeyRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <CallerReference>example</CallerReference>
  <HostedZoneId>example</HostedZoneId>
  <KeyManagementServiceArn>arn:aws:route53:us-east-1:000000000000:example/example</KeyManagementServiceArn>
  <Name>example</Name>
  <Status>example</Status>
</CreateKeySigningKeyRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7945ff68-de43-4c46-b391-3a5a436aeaae
content-length: 341
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidKeySigningKeyStatus</Code>
    <Message>Key Signing Key cannot be created with status: &apos;example&apos;. Please use either ACTIVE or INACTIVE.</Message>
  </Error>
  <RequestId>7945ff68-de43-4c46-b391-3a5a436aeaae</RequestId>
</ErrorResponse>
```

`400` `InvalidKeySigningKeyStatus`.

### CreateQueryLoggingConfig

Creates a configuration for DNS query logging.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST /2013-04-01/queryloggingconfig HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 288
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<CreateQueryLoggingConfigRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <HostedZoneId>example</HostedZoneId>
  <CloudWatchLogsLogGroupArn>arn:aws:route53:us-east-1:000000000000:example/example</CloudWatchLogsLogGroupArn>
</CreateQueryLoggingConfigRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 18be08b5-cb97-46b8-980e-6356cef16c5e
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>18be08b5-cb97-46b8-980e-6356cef16c5e</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateReusableDelegationSet

Creates a delegation set (a group of four name servers) that can be reused by multiple hosted zones that were created by the same Amazon Web Services account.

```http
POST /2013-04-01/delegationset HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 191
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<CreateReusableDelegationSetRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <CallerReference>example</CallerReference>
</CreateReusableDelegationSetRequest>
```

```http
HTTP/1.1 201 Created
content-type: text/xml
location: https://localhost:9297/2013-04-01/delegationset/NNPXRF2H4JWGRS
x-amzn-requestid: 62559362-7535-4de6-b2e3-f19a5d69eba3
content-length: 450
date: Thu, 31 Dec 2026 20:14:55 GMT

<CreateReusableDelegationSetResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <DelegationSet>
    <Id>/delegationset/NNPXRF2H4JWGRS</Id>
    <CallerReference>example</CallerReference>
    <NameServers>
      <NameServer>ns-448.awsdns-60.com</NameServer>
      <NameServer>ns-946.awsdns-54.net</NameServer>
      <NameServer>ns-312.awsdns-53.org</NameServer>
      <NameServer>ns-1796.awsdns-61.co.uk</NameServer>
    </NameServers>
  </DelegationSet>
</CreateReusableDelegationSetResponse>
```

Accepted: the emulator answered `201 Created` even with placeholder values.

### CreateTrafficPolicy

Creates a traffic policy, which you use to create multiple DNS resource record sets for one domain name (such as example.com) or one subdomain name (such as www.example.com).

```http
POST /2013-04-01/trafficpolicy HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 181
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<CreateTrafficPolicyRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Name>example</Name>
  <Document>example</Document>
</CreateTrafficPolicyRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 04a095f9-2491-4dd6-887a-5c8b43e04bfb
content-length: 297
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidTrafficPolicyDocument</Code>
    <Message>The traffic policy document must be declared as valid JSON.</Message>
  </Error>
  <RequestId>04a095f9-2491-4dd6-887a-5c8b43e04bfb</RequestId>
</ErrorResponse>
```

`400` `InvalidTrafficPolicyDocument`.

### CreateTrafficPolicyInstance

Creates resource record sets in a specified hosted zone based on the settings in a specified traffic policy version.

```http
POST /2013-04-01/trafficpolicyinstance HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 305
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<CreateTrafficPolicyInstanceRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <HostedZoneId>example</HostedZoneId>
  <Name>example</Name>
  <TTL>0</TTL>
  <TrafficPolicyId>example</TrafficPolicyId>
  <TrafficPolicyVersion>1</TrafficPolicyVersion>
</CreateTrafficPolicyInstanceRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: bc102ed1-c0c2-43f5-8b6b-63d9e4e9d2ac
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>bc102ed1-c0c2-43f5-8b6b-63d9e4e9d2ac</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateTrafficPolicyVersion

Creates a new version of an existing traffic policy.

```http
POST /2013-04-01/trafficpolicy/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 175
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<CreateTrafficPolicyVersionRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Document>example</Document>
</CreateTrafficPolicyVersionRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ee53803c-71d7-47cf-af45-aec05959d7b5
content-length: 297
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidTrafficPolicyDocument</Code>
    <Message>The traffic policy document must be declared as valid JSON.</Message>
  </Error>
  <RequestId>ee53803c-71d7-47cf-af45-aec05959d7b5</RequestId>
</ErrorResponse>
```

`400` `InvalidTrafficPolicyDocument`.

### CreateVPCAssociationAuthorization

Authorizes the Amazon Web Services account that created a specified VPC to submit an AssociateVPCWithHostedZone request to associate the VPC with a specified hosted zone that was created by a different account.

```http
POST /2013-04-01/hostedzone/example/authorizevpcassociation HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 167
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<CreateVPCAssociationAuthorizationRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <VPC/>
</CreateVPCAssociationAuthorizationRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c685220c-9492-4f22-b8a2-ede0d884bd4e
content-length: 279
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidVPCId</Code>
    <Message>Invalid VPC ID: &quot;&quot; is not a valid Amazon VPC ID</Message>
  </Error>
  <RequestId>c685220c-9492-4f22-b8a2-ede0d884bd4e</RequestId>
</ErrorResponse>
```

`400` `InvalidVPCId`.

### DeactivateKeySigningKey

Deactivates a key-signing key (KSK) so that it will not be used for signing by DNSSEC.

```http
POST /2013-04-01/keysigningkey/example/example/deactivate HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b842198d-cba7-42bd-9df6-f491d76d225b
content-length: 266
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchKeySigningKey</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>b842198d-cba7-42bd-9df6-f491d76d225b</RequestId>
</ErrorResponse>
```

`404` `NoSuchKeySigningKey`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteCidrCollection

Deletes a CIDR collection in the current Amazon Web Services account.

```http
DELETE /2013-04-01/cidrcollection/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5e7f086f-a17a-4289-8394-956e3108ac1e
content-length: 437
date: Thu, 31 Dec 2026 20:14:55 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;id&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}</Message>
  </Error>
  <RequestId>5e7f086f-a17a-4289-8394-956e3108ac1e</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### DeleteHealthCheck

Deletes a health check.

```http
DELETE /2013-04-01/healthcheck/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0ad15175-20f5-4a83-ad2f-c050fdfa77ab
content-length: 273
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHealthCheck</Code>
    <Message>A health check with id example does not exist.</Message>
  </Error>
  <RequestId>0ad15175-20f5-4a83-ad2f-c050fdfa77ab</RequestId>
</ErrorResponse>
```

`404` `NoSuchHealthCheck`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteHostedZone

Deletes a hosted zone.

```http
DELETE /2013-04-01/hostedzone/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e7370e03-51d2-455e-88d0-11a33b289d56
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>e7370e03-51d2-455e-88d0-11a33b289d56</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#7-deletehostedzone) for a successful call.

### DeleteKeySigningKey

Deletes a key-signing key (KSK).

```http
DELETE /2013-04-01/keysigningkey/example/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: affdf67b-c3a5-4820-990d-094cd46a67a6
content-length: 266
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchKeySigningKey</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>affdf67b-c3a5-4820-990d-094cd46a67a6</RequestId>
</ErrorResponse>
```

`404` `NoSuchKeySigningKey`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteQueryLoggingConfig

Deletes a configuration for DNS query logging.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
DELETE /2013-04-01/queryloggingconfig/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2676c3a1-0b51-418d-b846-cd25357d023f
content-length: 281
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchQueryLoggingConfig</Code>
    <Message>The query logging configuration does not exist.</Message>
  </Error>
  <RequestId>2676c3a1-0b51-418d-b846-cd25357d023f</RequestId>
</ErrorResponse>
```

`404` `NoSuchQueryLoggingConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteReusableDelegationSet

Deletes a reusable delegation set.

```http
DELETE /2013-04-01/delegationset/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0584fce8-0877-4e60-a5f2-aae67083af05
content-length: 236
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDelegationSet</Code>
    <Message>example</Message>
  </Error>
  <RequestId>0584fce8-0877-4e60-a5f2-aae67083af05</RequestId>
</ErrorResponse>
```

`400` `NoSuchDelegationSet`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTrafficPolicy

Deletes a traffic policy.

```http
DELETE /2013-04-01/trafficpolicy/example/1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6ea351ba-2652-4d55-a651-4bfa8d6510a4
content-length: 210
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchTrafficPolicy</Code>
  </Error>
  <RequestId>6ea351ba-2652-4d55-a651-4bfa8d6510a4</RequestId>
</ErrorResponse>
```

`404` `NoSuchTrafficPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTrafficPolicyInstance

Deletes a traffic policy instance and all of the resource record sets that Amazon Route 53 created when you created the instance.

```http
DELETE /2013-04-01/trafficpolicyinstance/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: eaae7cad-f2b7-414a-a094-28a557d9ba66
content-length: 218
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchTrafficPolicyInstance</Code>
  </Error>
  <RequestId>eaae7cad-f2b7-414a-a094-28a557d9ba66</RequestId>
</ErrorResponse>
```

`404` `NoSuchTrafficPolicyInstance`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteVPCAssociationAuthorization

Removes authorization to submit an AssociateVPCWithHostedZone request to associate a specified VPC with a hosted zone that was created by a different account.

```http
POST /2013-04-01/hostedzone/example/deauthorizevpcassociation HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 167
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<DeleteVPCAssociationAuthorizationRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <VPC/>
</DeleteVPCAssociationAuthorizationRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0b254e5c-64b2-4ab5-807b-e1ffc27dd8c6
content-length: 279
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidVPCId</Code>
    <Message>Invalid VPC ID: &quot;&quot; is not a valid Amazon VPC ID</Message>
  </Error>
  <RequestId>0b254e5c-64b2-4ab5-807b-e1ffc27dd8c6</RequestId>
</ErrorResponse>
```

`400` `InvalidVPCId`.

### DisableHostedZoneDNSSEC

Disables DNSSEC signing in a specific hosted zone.

```http
POST /2013-04-01/hostedzone/example/disable-dnssec HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6c88633b-9810-4b4b-a62f-8142effc0588
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>6c88633b-9810-4b4b-a62f-8142effc0588</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisassociateVPCFromHostedZone

Disassociates an Amazon Virtual Private Cloud (Amazon VPC) from an Amazon Route 53 private hosted zone.

```http
POST /2013-04-01/hostedzone/example/disassociatevpc HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<DisassociateVPCFromHostedZoneRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <VPC/>
</DisassociateVPCFromHostedZoneRequest>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 39cf9d07-7620-40b9-a366-7fbe44ec40a0
content-length: 279
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidVPCId</Code>
    <Message>Invalid VPC ID: &quot;&quot; is not a valid Amazon VPC ID</Message>
  </Error>
  <RequestId>39cf9d07-7620-40b9-a366-7fbe44ec40a0</RequestId>
</ErrorResponse>
```

`400` `InvalidVPCId`.

### EnableHostedZoneDNSSEC

Enables DNSSEC signing in a specific hosted zone.

```http
POST /2013-04-01/hostedzone/example/enable-dnssec HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 21968edb-a3b7-44a1-a862-732fd92b8a64
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>21968edb-a3b7-44a1-a862-732fd92b8a64</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetAccountLimit

Gets the specified limit for the current account, for example, the maximum number of health checks that you can create using the account.

```http
GET /2013-04-01/accountlimit/MAX_HEALTH_CHECKS_BY_OWNER HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: dfacb51d-1a80-4cc8-a4b7-a978dcc00e2a
content-length: 193
date: Thu, 31 Dec 2026 20:14:55 GMT

<GetAccountLimitResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Limit>
    <Type>MAX_HEALTH_CHECKS_BY_OWNER</Type>
    <Value>200</Value>
  </Limit>
  <Count>0</Count>
</GetAccountLimitResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetChange

Returns the current status of a change batch request.

```http
GET /2013-04-01/change/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1d1ee5b4-fe57-45e9-af7c-bb5a408ef988
content-length: 262
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchChange</Code>
    <Message>Could not find resource with ID: example</Message>
  </Error>
  <RequestId>1d1ee5b4-fe57-45e9-af7c-bb5a408ef988</RequestId>
</ErrorResponse>
```

`404` `NoSuchChange`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#3-getchange) for a successful call.

### GetCheckerIpRanges

Route 53 does not perform authorization for this API because it retrieves information that is already available to the public.

```http
GET /2013-04-01/checkeripranges HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: eb3f4353-7b37-4769-b099-9546ead302b6
content-length: 1169
date: Thu, 31 Dec 2026 20:14:55 GMT

<GetCheckerIpRangesResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <CheckerIpRanges>
    <member>15.177.2.0/23</member>
    <member>15.177.6.0/23</member>
    <member>15.177.10.0/23</member>
    <member>15.177.14.0/23</member>
    <member>15.177.18.0/23</member>
    <member>15.177.22.0/23</member>
    <member>15.177.26.0/23</member>
    <member>15.177.30.0/23</member>
    <member>15.177.34.0/23</member>
    <member>15.177.38.0/23</member>
    <member>15.177.42.0/23</member>
    <member>15.177.46.0/23</member>
    <member>15.177.50.0/23</member>
    <member>15.177.54.0/23</member>
    <member>15.177.58.0/23</member>
    <member>15.177.62.0/23</member>
    <member>54.183.255.160/32</member>
    <member>54.228.16.32/32</member>
… (16 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetDNSSEC

Returns information about DNSSEC for a specific hosted zone, including the key-signing keys (KSKs) in the hosted zone.

```http
GET /2013-04-01/hostedzone/example/dnssec HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 51abb107-1b47-4ad1-8d93-8a07d2e45bf3
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>51abb107-1b47-4ad1-8d93-8a07d2e45bf3</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetGeoLocation

Gets information about whether a specified geographic location is supported for Amazon Route 53 geolocation resource record sets.

```http
GET /2013-04-01/geolocation HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4e5c2e3a-33e9-46d9-822c-89db40dbf6d2
content-length: 364
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>a geolocation is asked about by continentcode, by countrycode, or by countrycode and subdivisioncode together; this request names none of them</Message>
  </Error>
  <RequestId>4e5c2e3a-33e9-46d9-822c-89db40dbf6d2</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### GetHealthCheck

Gets information about a specified health check.

```http
GET /2013-04-01/healthcheck/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0fe04dd9-564d-4dba-8dc5-3ca6cd1cd01e
content-length: 273
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHealthCheck</Code>
    <Message>A health check with id example does not exist.</Message>
  </Error>
  <RequestId>0fe04dd9-564d-4dba-8dc5-3ca6cd1cd01e</RequestId>
</ErrorResponse>
```

`404` `NoSuchHealthCheck`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetHealthCheckCount

Retrieves the number of health checks that are associated with the current Amazon Web Services account.

```http
GET /2013-04-01/healthcheckcount HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 8d40a8c2-671d-4730-b77b-49434b8e6ff4
content-length: 151
date: Thu, 31 Dec 2026 20:14:55 GMT

<GetHealthCheckCountResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <HealthCheckCount>0</HealthCheckCount>
</GetHealthCheckCountResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetHealthCheckLastFailureReason

Gets the reason that a specified health check failed most recently.

```http
GET /2013-04-01/healthcheck/example/lastfailurereason HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: de6cc9f5-3a61-4a67-9149-dfa2597b2590
content-length: 273
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHealthCheck</Code>
    <Message>A health check with id example does not exist.</Message>
  </Error>
  <RequestId>de6cc9f5-3a61-4a67-9149-dfa2597b2590</RequestId>
</ErrorResponse>
```

`404` `NoSuchHealthCheck`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetHealthCheckStatus

Gets status of a specified health check.

```http
GET /2013-04-01/healthcheck/example/status HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 630a5eec-2121-405c-a13c-6d522522a4a5
content-length: 273
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHealthCheck</Code>
    <Message>A health check with id example does not exist.</Message>
  </Error>
  <RequestId>630a5eec-2121-405c-a13c-6d522522a4a5</RequestId>
</ErrorResponse>
```

`404` `NoSuchHealthCheck`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetHostedZone

Gets information about a specified hosted zone including the four name servers assigned to the hosted zone. returns the VPCs associated with the specified hosted zone and does not reflect the VPC associations by Route 53 Profiles.

```http
GET /2013-04-01/hostedzone/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 045201d7-6f3d-41ed-bc8d-4a176e8e5e3c
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>045201d7-6f3d-41ed-bc8d-4a176e8e5e3c</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetHostedZoneCount

Retrieves the number of hosted zones that are associated with the current Amazon Web Services account.

```http
GET /2013-04-01/hostedzonecount HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 5541cd62-a001-4a79-9897-eb713d905d90
content-length: 147
date: Thu, 31 Dec 2026 20:14:55 GMT

<GetHostedZoneCountResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <HostedZoneCount>0</HostedZoneCount>
</GetHostedZoneCountResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetHostedZoneLimit

Gets the specified limit for a specified hosted zone, for example, the maximum number of records that you can create in the hosted zone.

```http
GET /2013-04-01/hostedzonelimit/example/MAX_RRSETS_BY_ZONE HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ac87aad0-97c2-4c91-99dd-f9d3d682267e
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>ac87aad0-97c2-4c91-99dd-f9d3d682267e</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetQueryLoggingConfig

Gets information about a specified configuration for DNS query logging.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
GET /2013-04-01/queryloggingconfig/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: dfb09806-c153-4b24-b3f7-9d8fc93d8e80
content-length: 281
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchQueryLoggingConfig</Code>
    <Message>The query logging configuration does not exist.</Message>
  </Error>
  <RequestId>dfb09806-c153-4b24-b3f7-9d8fc93d8e80</RequestId>
</ErrorResponse>
```

`404` `NoSuchQueryLoggingConfig`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetReusableDelegationSet

Retrieves information about a specified reusable delegation set, including the four name servers that are assigned to the delegation set.

```http
GET /2013-04-01/delegationset/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8ffd9fc1-3dd6-4b9a-8fa7-f69fdfb688a8
content-length: 236
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDelegationSet</Code>
    <Message>example</Message>
  </Error>
  <RequestId>8ffd9fc1-3dd6-4b9a-8fa7-f69fdfb688a8</RequestId>
</ErrorResponse>
```

`400` `NoSuchDelegationSet`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetReusableDelegationSetLimit

Gets the maximum number of hosted zones that you can associate with the specified reusable delegation set.

```http
GET /2013-04-01/reusabledelegationsetlimit/example/MAX_ZONES_BY_REUSABLE_DELEGATION_SET HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 16db1f36-d7e3-4547-8df2-5d6a32c5a1e8
content-length: 236
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchDelegationSet</Code>
    <Message>example</Message>
  </Error>
  <RequestId>16db1f36-d7e3-4547-8df2-5d6a32c5a1e8</RequestId>
</ErrorResponse>
```

`400` `NoSuchDelegationSet`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetTrafficPolicy

Gets information about a specific traffic policy version.

```http
GET /2013-04-01/trafficpolicy/example/1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1d8edd3c-8d6c-44cf-b81b-2caf2f539e10
content-length: 210
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchTrafficPolicy</Code>
  </Error>
  <RequestId>1d8edd3c-8d6c-44cf-b81b-2caf2f539e10</RequestId>
</ErrorResponse>
```

`404` `NoSuchTrafficPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetTrafficPolicyInstance

Gets information about a specified traffic policy instance.

```http
GET /2013-04-01/trafficpolicyinstance/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c35504a8-a7b7-425b-ba43-9de4e4a4b43a
content-length: 218
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchTrafficPolicyInstance</Code>
  </Error>
  <RequestId>c35504a8-a7b7-425b-ba43-9de4e4a4b43a</RequestId>
</ErrorResponse>
```

`404` `NoSuchTrafficPolicyInstance`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetTrafficPolicyInstanceCount

Gets the number of traffic policy instances that are associated with the current Amazon Web Services account.

```http
GET /2013-04-01/trafficpolicyinstancecount HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 106f2878-5e1c-4dc6-8889-65f6de4882bd
content-length: 191
date: Thu, 31 Dec 2026 20:14:55 GMT

<GetTrafficPolicyInstanceCountResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <TrafficPolicyInstanceCount>0</TrafficPolicyInstanceCount>
</GetTrafficPolicyInstanceCountResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListCidrBlocks

Returns a paginated list of location objects and their CIDR blocks.

```http
GET /2013-04-01/cidrcollection/example/cidrblocks HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2734557c-9d66-46f9-b99b-aacbf07e88d7
content-length: 437
date: Thu, 31 Dec 2026 20:14:55 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;id&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}</Message>
  </Error>
  <RequestId>2734557c-9d66-46f9-b99b-aacbf07e88d7</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### ListCidrCollections

Returns a paginated list of CIDR collections in the Amazon Web Services account (metadata only).

```http
GET /2013-04-01/cidrcollection HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 3e737c5c-9ba1-4836-b903-3bb144330449
content-length: 330
date: Thu, 31 Dec 2026 20:14:55 GMT

<ListCidrCollectionsResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <CidrCollections>
    <member>
      <Arn>arn:aws:route53:::cidrcollection/06c6fa8c-d292-3d5a-441a-1e3937530fa0</Arn>
      <Id>06c6fa8c-d292-3d5a-441a-1e3937530fa0</Id>
      <Name>example</Name>
      <Version>1</Version>
    </member>
  </CidrCollections>
</ListCidrCollectionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListCidrLocations

Returns a paginated list of CIDR locations for the given collection (metadata only, does not include CIDR blocks).

```http
GET /2013-04-01/cidrcollection/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6155f839-4933-4434-8124-46500f9d1935
content-length: 437
date: Thu, 31 Dec 2026 20:14:55 GMT

<?xml version="1.0"?>
<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidInput</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;id&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}</Message>
  </Error>
  <RequestId>6155f839-4933-4434-8124-46500f9d1935</RequestId>
</ErrorResponse>
```

`400` `InvalidInput`: the placeholder values failed the operation's input validation.

### ListGeoLocations

Retrieves a list of supported geographic locations.

```http
GET /2013-04-01/geolocations HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: c9a6c4a2-24c1-453d-ab12-6e0d4a8bb051
content-length: 42276
date: Thu, 31 Dec 2026 20:14:55 GMT

<ListGeoLocationsResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <GeoLocationDetailsList>
    <GeoLocationDetails>
      <CountryCode>*</CountryCode>
      <CountryName>Default</CountryName>
    </GeoLocationDetails>
    <GeoLocationDetails>
      <CountryCode>AD</CountryCode>
      <CountryName>Andorra</CountryName>
    </GeoLocationDetails>
    <GeoLocationDetails>
      <CountryCode>AE</CountryCode>
      <CountryName>United Arab Emirates</CountryName>
    </GeoLocationDetails>
    <GeoLocationDetails>
      <CountryCode>AF</CountryCode>
      <CountryName>Afghanistan</CountryName>
    </GeoLocationDetails>
    <GeoLocationDetails>
      <CountryCode>AG</CountryCode>
… (1470 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListHealthChecks

Retrieve a list of the health checks that are associated with the current Amazon Web Services account.

```http
GET /2013-04-01/healthcheck HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 22b5910d-a07a-45f8-97fb-5b811bdc3efb
content-length: 209
date: Thu, 31 Dec 2026 20:14:55 GMT

<ListHealthChecksResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <HealthChecks></HealthChecks>
  <Marker></Marker>
  <IsTruncated>false</IsTruncated>
  <MaxItems>100</MaxItems>
</ListHealthChecksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListHostedZones

Retrieves a list of the public and private hosted zones that are associated with the current Amazon Web Services account.

```http
GET /2013-04-01/hostedzone HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 5e8a0555-7fd4-41e6-b198-cc9a10ecd83c
content-length: 205
date: Thu, 31 Dec 2026 20:14:55 GMT

<ListHostedZonesResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <HostedZones></HostedZones>
  <Marker></Marker>
  <IsTruncated>false</IsTruncated>
  <MaxItems>100</MaxItems>
</ListHostedZonesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListHostedZonesByName

Retrieves a list of your hosted zones in lexicographic order.

```http
GET /2013-04-01/hostedzonesbyname HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 62984eff-bca6-45ba-8e32-0978d5f89c7e
content-length: 200
date: Thu, 31 Dec 2026 20:14:55 GMT

<ListHostedZonesByNameResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <HostedZones></HostedZones>
  <IsTruncated>false</IsTruncated>
  <MaxItems>100</MaxItems>
</ListHostedZonesByNameResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListHostedZonesByVPC

Lists all the private hosted zones that a specified VPC is associated with, regardless of which Amazon Web Services account or Amazon Web Services service owns the hosted zones.

```http
GET /2013-04-01/hostedzonesbyvpc?vpcid=example&vpcregion=us-east-1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 403 Forbidden
content-type: text/xml
x-amzn-requestid: bab96f27-04aa-4fc2-bf52-55cfe6e9e710
content-length: 297
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>AccessDenied</Code>
    <Message>The VPC: example in region us-east-1 that you provided is not owned by you.</Message>
  </Error>
  <RequestId>bab96f27-04aa-4fc2-bf52-55cfe6e9e710</RequestId>
</ErrorResponse>
```

`403` `AccessDenied`: the request was refused by authorization.

### ListQueryLoggingConfigs

Lists the configurations for DNS query logging that are associated with the current Amazon Web Services account or the configuration that is associated with a specified hosted zone.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
GET /2013-04-01/queryloggingconfig HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 4e4641c4-5b52-4d24-ab2a-18b7f649ac42
content-length: 164
date: Thu, 31 Dec 2026 20:14:55 GMT

<ListQueryLoggingConfigsResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <QueryLoggingConfigs></QueryLoggingConfigs>
</ListQueryLoggingConfigsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListResourceRecordSets

Lists the resource record sets in a specified hosted zone.

```http
GET /2013-04-01/hostedzone/example/rrset HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: d492344a-f863-4ee2-b21c-8a46746d5def
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>d492344a-f863-4ee2-b21c-8a46746d5def</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error. See [the walkthrough](#4-listresourcerecordsets) for a successful call.

### ListReusableDelegationSets

Retrieves a list of the reusable delegation sets that are associated with the current Amazon Web Services account.

```http
GET /2013-04-01/delegationset HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 3b43d79f-a92c-480d-bf9f-62cd5fba7e0a
content-length: 554
date: Thu, 31 Dec 2026 20:14:55 GMT

<ListReusableDelegationSetsResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <DelegationSets>
    <DelegationSet>
      <Id>/delegationset/NNPXRF2H4JWGRS</Id>
      <CallerReference>example</CallerReference>
      <NameServers>
        <NameServer>ns-448.awsdns-60.com</NameServer>
        <NameServer>ns-946.awsdns-54.net</NameServer>
        <NameServer>ns-312.awsdns-53.org</NameServer>
        <NameServer>ns-1796.awsdns-61.co.uk</NameServer>
      </NameServers>
    </DelegationSet>
  </DelegationSets>
  <Marker></Marker>
  <IsTruncated>false</IsTruncated>
  <MaxItems>100</MaxItems>
</ListReusableDelegationSetsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Lists tags for one health check or hosted zone.

```http
GET /2013-04-01/tags/healthcheck/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: fbe25033-43a8-4d04-bfe8-4863e0031f67
content-length: 273
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHealthCheck</Code>
    <Message>A health check with id example does not exist.</Message>
  </Error>
  <RequestId>fbe25033-43a8-4d04-bfe8-4863e0031f67</RequestId>
</ErrorResponse>
```

`404` `NoSuchHealthCheck`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListTagsForResources

Lists tags for up to 10 health checks or hosted zones.

```http
POST /2013-04-01/tags/healthcheck HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 194
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<ListTagsForResourcesRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <ResourceIds>
    <ResourceId>example</ResourceId>
  </ResourceIds>
</ListTagsForResourcesRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 544e4ab4-e675-4dcd-a554-21a0f45c30eb
content-length: 273
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHealthCheck</Code>
    <Message>A health check with id example does not exist.</Message>
  </Error>
  <RequestId>544e4ab4-e675-4dcd-a554-21a0f45c30eb</RequestId>
</ErrorResponse>
```

`404` `NoSuchHealthCheck`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListTrafficPolicies

Gets information about the latest version for every traffic policy that is associated with the current Amazon Web Services account.

```http
GET /2013-04-01/trafficpolicies HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: 7d815a3c-9b53-4fd5-9a78-f841e639d385
content-length: 265
date: Thu, 31 Dec 2026 20:14:55 GMT

<ListTrafficPoliciesResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <TrafficPolicySummaries></TrafficPolicySummaries>
  <IsTruncated>false</IsTruncated>
  <TrafficPolicyIdMarker></TrafficPolicyIdMarker>
  <MaxItems>100</MaxItems>
</ListTrafficPoliciesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTrafficPolicyInstances

Gets information about the traffic policy instances that you created by using the current Amazon Web Services account.

```http
GET /2013-04-01/trafficpolicyinstances HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 200 OK
content-type: text/xml
x-amzn-requestid: af9211c3-66b4-4f1f-ac18-805f36c13811
content-length: 232
date: Thu, 31 Dec 2026 20:14:55 GMT

<ListTrafficPolicyInstancesResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <TrafficPolicyInstances></TrafficPolicyInstances>
  <IsTruncated>false</IsTruncated>
  <MaxItems>100</MaxItems>
</ListTrafficPolicyInstancesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTrafficPolicyInstancesByHostedZone

Gets information about the traffic policy instances that you created in a specified hosted zone.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
GET /2013-04-01/trafficpolicyinstances/hostedzone?id=example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4277fce2-8233-4d3b-a1ba-c4eed5dd738c
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>4277fce2-8233-4d3b-a1ba-c4eed5dd738c</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListTrafficPolicyInstancesByPolicy

Gets information about the traffic policy instances that you created by using a specify traffic policy version.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
GET /2013-04-01/trafficpolicyinstances/trafficpolicy?id=example&version=1 HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e2448be1-dc03-45c8-8d95-66e8fd51ee45
content-length: 210
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchTrafficPolicy</Code>
  </Error>
  <RequestId>e2448be1-dc03-45c8-8d95-66e8fd51ee45</RequestId>
</ErrorResponse>
```

`404` `NoSuchTrafficPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListTrafficPolicyVersions

Gets information about all of the versions for a specified traffic policy.

```http
GET /2013-04-01/trafficpolicies/example/versions HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ee7f01eb-89ac-4fc1-b266-bcd8bca040ef
content-length: 210
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchTrafficPolicy</Code>
  </Error>
  <RequestId>ee7f01eb-89ac-4fc1-b266-bcd8bca040ef</RequestId>
</ErrorResponse>
```

`404` `NoSuchTrafficPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListVPCAssociationAuthorizations

Gets a list of the VPCs that were created by other accounts and that can be associated with a specified hosted zone because you've submitted one or more CreateVPCAssociationAuthorization requests.

```http
GET /2013-04-01/hostedzone/example/authorizevpcassociation HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e05701ad-3320-4d25-b527-aedb585fbee4
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>e05701ad-3320-4d25-b527-aedb585fbee4</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TestDNSAnswer

Gets the value that Amazon Route 53 returns in response to a DNS request for a specified record name and type.

```http
GET /2013-04-01/testdnsanswer?hostedzoneid=example&recordname=example&recordtype=SOA HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 67580fa6-fa47-48ba-b7ff-28582cef33b6
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>67580fa6-fa47-48ba-b7ff-28582cef33b6</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateHealthCheck

Updates an existing health check.

```http
POST /2013-04-01/healthcheck/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4d909e76-4576-41f0-ba7d-7950192e146a
content-length: 273
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHealthCheck</Code>
    <Message>A health check with id example does not exist.</Message>
  </Error>
  <RequestId>4d909e76-4576-41f0-ba7d-7950192e146a</RequestId>
</ErrorResponse>
```

`404` `NoSuchHealthCheck`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateHostedZoneComment

Updates the comment for a specified hosted zone.

```http
POST /2013-04-01/hostedzone/example HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 760ad15f-9178-42e4-b2d3-b0babe169358
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>760ad15f-9178-42e4-b2d3-b0babe169358</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateHostedZoneFeatures

Updates the features configuration for a hosted zone.

```http
POST /2013-04-01/hostedzone/example/features HTTP/1.1
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=host;x-amz-date, Signature=<signature>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c2b55f13-8658-479b-8a6a-c2bba2c3e44f
content-length: 263
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchHostedZone</Code>
    <Message>No hosted zone found with ID: example</Message>
  </Error>
  <RequestId>c2b55f13-8658-479b-8a6a-c2bba2c3e44f</RequestId>
</ErrorResponse>
```

`404` `NoSuchHostedZone`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateTrafficPolicyComment

Updates the comment for a specified traffic policy version.

```http
POST /2013-04-01/trafficpolicy/example/1 HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 173
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<UpdateTrafficPolicyCommentRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Comment>example</Comment>
</UpdateTrafficPolicyCommentRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 169ae7c9-4d86-4cc0-a378-e39dd110a6d7
content-length: 210
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchTrafficPolicy</Code>
  </Error>
  <RequestId>169ae7c9-4d86-4cc0-a378-e39dd110a6d7</RequestId>
</ErrorResponse>
```

`404` `NoSuchTrafficPolicy`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateTrafficPolicyInstance

After you submit a UpdateTrafficPolicyInstance request, there's a brief delay while Route 53 creates the resource record sets that are specified in the traffic policy definition.

*Implemented as of emulator 1.0.1031 (captured 2026-12-03).*

```http
POST /2013-04-01/trafficpolicyinstance/example HTTP/1.1
Content-Type: application/xml
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201455Z
Content-Length: 249
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/route53/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

<?xml version="1.0" ?>
<UpdateTrafficPolicyInstanceRequest xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <TTL>0</TTL>
  <TrafficPolicyId>example</TrafficPolicyId>
  <TrafficPolicyVersion>1</TrafficPolicyVersion>
</UpdateTrafficPolicyInstanceRequest>
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6759a4ad-535f-490e-8689-2aeecdce9c3e
content-length: 218
date: Thu, 31 Dec 2026 20:14:55 GMT

<ErrorResponse xmlns="https://route53.amazonaws.com/doc/2013-04-01/">
  <Error>
    <Type>Sender</Type>
    <Code>NoSuchTrafficPolicyInstance</Code>
  </Error>
  <RequestId>6759a4ad-535f-490e-8689-2aeecdce9c3e</RequestId>
</ErrorResponse>
```

`404` `NoSuchTrafficPolicyInstance`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/route53/aws4_request` in the `Authorization` header) and the operation from the request itself: an HTTP method and path per operation, with identifiers in the path, options in the query string or headers, and a structured input as an XML body.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Amazon Route 53 answers in AWS: XML bodies and metadata in headers. Errors captured on this page are an XML document rooted at `<ErrorResponse>`.
