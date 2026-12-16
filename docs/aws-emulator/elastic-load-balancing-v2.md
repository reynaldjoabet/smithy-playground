# Elastic Load Balancing v2 (Application, Network and Gateway)

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `Elastic Load Balancing v2`
- **sigv4 signing name:** `elasticloadbalancing`
- **Endpoint prefix:** `elasticloadbalancing`
- **ARN namespace:** `elasticloadbalancing`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `elasticloadbalancing`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `DescribeLoadBalancers`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:elasticloadbalancing" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-www-form-urlencoded; charset=utf-8' \
  --data-binary 'Action=DescribeLoadBalancers&Version=2015-12-01' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create an Application Load Balancer with a target group and a listener in the default VPC. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateLoadBalancer

An ALB needs subnets in at least two Availability Zones; it starts in `provisioning`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095745Z
Content-Length: 187
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLoadBalancer
&Version=2015-12-01
&Name=docs-demo-alb
&Subnets.member.1=subnet-00000000000000007
&Subnets.member.2=subnet-00000000000000009
&Scheme=internet-facing
&Type=application
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1336
date: Wed, 16 Dec 2026 09:57:45 GMT

<CreateLoadBalancerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <CreateLoadBalancerResult>
    <LoadBalancers>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <LoadBalancerArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:loadbalancer/app/docs-demo-alb/ebb97b2b60025d4d</LoadBalancerArn>
        <DNSName>127.0.0.1:33149</DNSName>
        <CanonicalHostedZoneId>Z35SXDOTRQ7X7K</CanonicalHostedZoneId>
        <CreatedTime>2026-12-16T09:57:45.455Z</CreatedTime>
        <LoadBalancerName>docs-demo-alb</LoadBalancerName>
        <Scheme>internet-facing</Scheme>
        <VpcId>vpc-00000000000000001</VpcId>
        <State>
          <Code>provisioning</Code>
        </State>
        <Type>application</Type>
        <AvailabilityZones>
          <member>
            <ZoneName>us-east-1a</ZoneName>
            <SubnetId>subnet-00000000000000007</SubnetId>
            <LoadBalancerAddresses></LoadBalancerAddresses>
          </member>
          <member>
            <ZoneName>us-east-1b</ZoneName>
            <SubnetId>subnet-00000000000000009</SubnetId>
            <LoadBalancerAddresses></LoadBalancerAddresses>
          </member>
        </AvailabilityZones>
        <SecurityGroups>
          <member>sg-00000000000000013</member>
        </SecurityGroups>
        <IpAddressType>ipv4</IpAddressType>
        <EnablePrefixForIpv6SourceNat>off</EnablePrefixForIpv6SourceNat>
      </member>
    </LoadBalancers>
  </CreateLoadBalancerResult>
  <ResponseMetadata>
    <RequestId>1c75045e-8ea5-4b1c-b91e-7b83f3b8cd51</RequestId>
  </ResponseMetadata>
</CreateLoadBalancerResponse>
```

### 2. CreateTargetGroup

Targets register with the group, not with the load balancer.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095745Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTargetGroup
&Version=2015-12-01
&Name=docs-demo-tg
&Protocol=HTTP
&Port=80
&VpcId=vpc-00000000000000001
&HealthCheckPath=%2Fhealth
&TargetType=ip
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1207
date: Wed, 16 Dec 2026 09:57:45 GMT

<CreateTargetGroupResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <CreateTargetGroupResult>
    <TargetGroups>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <TargetGroupArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/ec4aa00b05f5a23b</TargetGroupArn>
        <TargetGroupName>docs-demo-tg</TargetGroupName>
        <Protocol>HTTP</Protocol>
        <Port>80</Port>
        <VpcId>vpc-00000000000000001</VpcId>
        <HealthCheckProtocol>HTTP</HealthCheckProtocol>
        <HealthCheckPort>traffic-port</HealthCheckPort>
        <HealthCheckEnabled>true</HealthCheckEnabled>
        <HealthCheckIntervalSeconds>30</HealthCheckIntervalSeconds>
        <HealthCheckTimeoutSeconds>5</HealthCheckTimeoutSeconds>
        <HealthyThresholdCount>5</HealthyThresholdCount>
        <UnhealthyThresholdCount>2</UnhealthyThresholdCount>
        <HealthCheckPath>/health</HealthCheckPath>
        <Matcher>
          <HttpCode>200</HttpCode>
        </Matcher>
        <LoadBalancerArns></LoadBalancerArns>
        <TargetType>ip</TargetType>
        <ProtocolVersion>HTTP1</ProtocolVersion>
        <IpAddressType>ipv4</IpAddressType>
      </member>
    </TargetGroups>
  </CreateTargetGroupResult>
  <ResponseMetadata>
    <RequestId>17a4c98e-8df8-4f17-82ea-b67119a8ead0</RequestId>
  </ResponseMetadata>
</CreateTargetGroupResponse>
```

### 3. CreateListener

The listener forwards port 80 to the target group.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095745Z
Content-Length: 378
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateListener
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Aloadbalancer%2Fapp%2Fdocs-demo-alb%2Febb97b2b60025d4d
&Protocol=HTTP
&Port=80
&DefaultActions.member.1.Type=forward
&DefaultActions.member.1.TargetGroupArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Atargetgroup%2Fdocs-demo-tg%2Fec4aa00b05f5a23b
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1204
date: Wed, 16 Dec 2026 09:57:45 GMT

<CreateListenerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <CreateListenerResult>
    <Listeners>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <ListenerArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:listener/app/docs-demo-alb/ebb97b2b60025d4d/34954f06d9b9f085</ListenerArn>
        <LoadBalancerArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:loadbalancer/app/docs-demo-alb/ebb97b2b60025d4d</LoadBalancerArn>
        <Port>80</Port>
        <Protocol>HTTP</Protocol>
        <Certificates></Certificates>
        <DefaultActions>
          <member>
            <Type>forward</Type>
            <TargetGroupArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/ec4aa00b05f5a23b</TargetGroupArn>
            <ForwardConfig>
              <TargetGroups>
                <member>
                  <TargetGroupArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/ec4aa00b05f5a23b</TargetGroupArn>
                  <Weight>1</Weight>
                </member>
              </TargetGroups>
              <TargetGroupStickinessConfig>
                <Enabled>false</Enabled>
              </TargetGroupStickinessConfig>
            </ForwardConfig>
          </member>
        </DefaultActions>
      </member>
    </Listeners>
  </CreateListenerResult>
  <ResponseMetadata>
    <RequestId>088da55e-9ea2-4a8d-b182-bf3f2221bbac</RequestId>
  </ResponseMetadata>
</CreateListenerResponse>
```

### 4. DescribeLoadBalancers

The load balancer is now `active`. Its DNS name is a local address and port the emulator opened for it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 189
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2015-12-01
&LoadBalancerArns.member.1=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Aloadbalancer%2Fapp%2Fdocs-demo-alb%2Febb97b2b60025d4d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1342
date: Wed, 16 Dec 2026 09:57:46 GMT

<DescribeLoadBalancersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeLoadBalancersResult>
    <LoadBalancers>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <LoadBalancerArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:loadbalancer/app/docs-demo-alb/ebb97b2b60025d4d</LoadBalancerArn>
        <DNSName>127.0.0.1:33149</DNSName>
        <CanonicalHostedZoneId>Z35SXDOTRQ7X7K</CanonicalHostedZoneId>
        <CreatedTime>2026-12-16T09:57:45.455Z</CreatedTime>
        <LoadBalancerName>docs-demo-alb</LoadBalancerName>
        <Scheme>internet-facing</Scheme>
        <VpcId>vpc-00000000000000001</VpcId>
        <State>
          <Code>active</Code>
        </State>
        <Type>application</Type>
        <AvailabilityZones>
          <member>
            <ZoneName>us-east-1a</ZoneName>
            <SubnetId>subnet-00000000000000007</SubnetId>
            <LoadBalancerAddresses></LoadBalancerAddresses>
          </member>
          <member>
            <ZoneName>us-east-1b</ZoneName>
            <SubnetId>subnet-00000000000000009</SubnetId>
            <LoadBalancerAddresses></LoadBalancerAddresses>
          </member>
        </AvailabilityZones>
        <SecurityGroups>
          <member>sg-00000000000000013</member>
        </SecurityGroups>
        <IpAddressType>ipv4</IpAddressType>
        <EnablePrefixForIpv6SourceNat>off</EnablePrefixForIpv6SourceNat>
      </member>
    </LoadBalancers>
  </DescribeLoadBalancersResult>
  <ResponseMetadata>
    <RequestId>33825403-8e50-44c9-baa9-9b2a28e77434</RequestId>
  </ResponseMetadata>
</DescribeLoadBalancersResponse>
```

### 5. DeleteTargetGroup

A target group a listener still forwards to is in use: `ResourceInUse`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTargetGroup
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Atargetgroup%2Fdocs-demo-tg%2Fec4aa00b05f5a23b
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 88bcceff-36d6-4f0f-a823-c33223d876d2
content-length: 397
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ResourceInUse</Code>
    <Message>Target group &apos;arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/ec4aa00b05f5a23b&apos; is currently in use by a listener or a rule</Message>
  </Error>
  <RequestId>88bcceff-36d6-4f0f-a823-c33223d876d2</RequestId>
</ErrorResponse>
```

### 6. DeleteListener

Remove the listener ...

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 183
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteListener
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Alistener%2Fapp%2Fdocs-demo-alb%2Febb97b2b60025d4d%2F34954f06d9b9f085
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 256
date: Wed, 16 Dec 2026 09:57:46 GMT

<DeleteListenerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DeleteListenerResult></DeleteListenerResult>
  <ResponseMetadata>
    <RequestId>cc01d14c-b1e6-4122-9d9c-143db1727127</RequestId>
  </ResponseMetadata>
</DeleteListenerResponse>
```

### 7. DeleteTargetGroup

... then the target group ...

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTargetGroup
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Atargetgroup%2Fdocs-demo-tg%2Fec4aa00b05f5a23b
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 268
date: Wed, 16 Dec 2026 09:57:46 GMT

<DeleteTargetGroupResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DeleteTargetGroupResult></DeleteTargetGroupResult>
  <ResponseMetadata>
    <RequestId>99d91727-e871-41df-96db-a51e2b447ea3</RequestId>
  </ResponseMetadata>
</DeleteTargetGroupResponse>
```

### 8. DeleteLoadBalancer

... and the load balancer.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 176
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancer
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Aloadbalancer%2Fapp%2Fdocs-demo-alb%2Febb97b2b60025d4d
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 272
date: Wed, 16 Dec 2026 09:57:46 GMT

<DeleteLoadBalancerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DeleteLoadBalancerResult></DeleteLoadBalancerResult>
  <ResponseMetadata>
    <RequestId>65335b45-dc12-4496-bfaf-347b3409cd17</RequestId>
  </ResponseMetadata>
</DeleteLoadBalancerResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 51 operations, 5 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.629* answered `501` in 1.0.595. Operations marked *Implemented as of emulator 1.0.595* answered `501` in 1.0.385 and were captured again on 2026-11-24.

### AddListenerCertificates

Adds the specified SSL server certificate to the certificate list for the specified HTTPS or TLS listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddListenerCertificates
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7ce54262-a0fb-4829-90d0-fdc3c944d846
content-length: 313
date: Wed, 16 Dec 2026 09:57:46 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;certificates&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>7ce54262-a0fb-4829-90d0-fdc3c944d846</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AddTags

Adds the specified tags to the specified Elastic Load Balancing resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTags
&Version=2015-12-01
&ResourceArns.member.1=example
&Tags.member.1.Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2a83769e-e392-4aa7-abec-63f259a3000d
content-length: 325
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;example&apos; in ResourceArns is not the ARN of an Elastic Load Balancing resource</Message>
  </Error>
  <RequestId>2a83769e-e392-4aa7-abec-63f259a3000d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AddTrustStoreRevocations

Adds the specified revocation file to the specified trust store.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTrustStoreRevocations
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f63ae02b-8405-4e51-b985-c61843a08733
content-length: 347
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>f63ae02b-8405-4e51-b985-c61843a08733</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateListener

Creates a listener for the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 175
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateListener
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&DefaultActions.member.1.Type=forward
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b42b982f-6189-4d04-b5b3-81bf759a64e7
content-length: 351
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>b42b982f-6189-4d04-b5b3-81bf759a64e7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-createlistener) for a successful call.

### CreateLoadBalancer

Creates an Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLoadBalancer
&Version=2015-12-01
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8c4d6ab9-2869-4dbc-b49b-d615e389b0e1
content-length: 298
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidConfigurationRequest</Code>
    <Message>You must specify either Subnets or SubnetMappings</Message>
  </Error>
  <RequestId>8c4d6ab9-2869-4dbc-b49b-d615e389b0e1</RequestId>
</ErrorResponse>
```

`400` `InvalidConfigurationRequest`. See [the walkthrough](#1-createloadbalancer) for a successful call.

### CreateRule

Creates a rule for the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 171
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRule
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Priority=1
&Actions.member.1.Type=forward
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9c08b85a-ea1d-4eee-b6d4-1632849d2332
content-length: 311
date: Wed, 16 Dec 2026 09:57:46 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;conditions&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>9c08b85a-ea1d-4eee-b6d4-1632849d2332</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateTargetGroup

Creates a target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTargetGroup
&Version=2015-12-01
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bba0ef5a-f650-4464-a714-f7bfc324b45b
content-length: 263
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>A VPC ID must be specified</Message>
  </Error>
  <RequestId>bba0ef5a-f650-4464-a714-f7bfc324b45b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createtargetgroup) for a successful call.

### CreateTrustStore

Creates a trust store.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTrustStore
&Version=2015-12-01
&Name=example
&CaCertificatesBundleS3Bucket=example
&CaCertificatesBundleS3Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2799cacb-ca97-419f-8cad-50631cf1e24f
content-length: 294
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>CaCertificatesBundleNotFound</Code>
    <Message>Provided CA certificate bundle was not found</Message>
  </Error>
  <RequestId>2799cacb-ca97-419f-8cad-50631cf1e24f</RequestId>
</ErrorResponse>
```

`400` `CaCertificatesBundleNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteListener

Deletes the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteListener
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cb2e64d9-90ae-4a0d-9bb6-37079b3535c0
content-length: 346
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid listener ARN</Message>
  </Error>
  <RequestId>cb2e64d9-90ae-4a0d-9bb6-37079b3535c0</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-deletelistener) for a successful call.

### DeleteLoadBalancer

Deletes the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancer
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8949ab04-24ee-417c-b600-1de7ea434ee2
content-length: 351
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>8949ab04-24ee-417c-b600-1de7ea434ee2</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#8-deleteloadbalancer) for a successful call.

### DeleteRule

Deletes the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRule
&Version=2015-12-01
&RuleArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7bb787b9-88e4-4f8d-9dfd-7b80ca8e6392
content-length: 330
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>RuleNotFound</Code>
    <Message>Rule &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>7bb787b9-88e4-4f8d-9dfd-7b80ca8e6392</RequestId>
</ErrorResponse>
```

`400` `RuleNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSharedTrustStoreAssociation

Deletes a shared trust store association.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 249
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSharedTrustStoreAssociation
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ResourceArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 19727101-729f-42be-83a3-80de72e02c1b
content-length: 347
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>19727101-729f-42be-83a3-80de72e02c1b</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTargetGroup

Deletes the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTargetGroup
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 631c3c8b-4c18-41cc-be39-df37da9ab398
content-length: 350
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>631c3c8b-4c18-41cc-be39-df37da9ab398</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deletetargetgroup) for a successful call.

### DeleteTrustStore

Deletes a trust store.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTrustStore
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 79b44235-d951-4b50-8153-3587dfa25cb3
content-length: 347
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>79b44235-d951-4b50-8153-3587dfa25cb3</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeregisterTargets

Deregisters the specified targets from the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 168
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterTargets
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Targets.member.1.Id=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 544bc1c5-7f19-42f7-9391-54552c91d580
content-length: 350
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>544bc1c5-7f19-42f7-9391-54552c91d580</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeAccountLimits

Describes the current Elastic Load Balancing resource limits for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountLimits
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2966
date: Wed, 16 Dec 2026 09:57:46 GMT

<DescribeAccountLimitsResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeAccountLimitsResult>
    <Limits>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <Name>application-load-balancers</Name>
        <Max>1000</Max>
      </member>
      <member>
        <Name>application-load-balancer-capacity-units</Name>
        <Max>3000</Max>
      </member>
      <member>
        <Name>ca-certificates-per-trust-store</Name>
        <Max>25</Max>
      </member>
      <member>
        <Name>ca-certificates-subject-size-per-trust-store</Name>
        <Max>256</Max>
      </member>
      <member>
… (121 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeCapacityReservation

Describes the capacity reservation status for the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityReservation
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 295fec55-e455-46fd-a0a3-b0ce4c49d614
content-length: 351
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>295fec55-e455-46fd-a0a3-b0ce4c49d614</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeListenerAttributes

Describes the attributes for the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeListenerAttributes
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5d44f506-1400-4494-b124-4b024096403f
content-length: 346
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid listener ARN</Message>
  </Error>
  <RequestId>5d44f506-1400-4494-b124-4b024096403f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeListenerCertificates

Describes the default certificate and the certificate list for the specified HTTPS or TLS listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeListenerCertificates
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5dfaf0d7-3d28-47cd-9c03-c7899dafce9e
content-length: 346
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid listener ARN</Message>
  </Error>
  <RequestId>5dfaf0d7-3d28-47cd-9c03-c7899dafce9e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeListeners

Describes the specified listeners or the listeners for the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeListeners
&Version=2015-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e07b5fa2-7a18-4d8a-801b-ae69f87bfa0b
content-length: 297
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify either listener ARNs or a load balancer ARN</Message>
  </Error>
  <RequestId>e07b5fa2-7a18-4d8a-801b-ae69f87bfa0b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeLoadBalancerAttributes

Describes the attributes for the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancerAttributes
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e09ffe55-f9ad-4d68-be97-1ba1736a9e22
content-length: 340
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; must be in ARN format</Message>
  </Error>
  <RequestId>e09ffe55-f9ad-4d68-be97-1ba1736a9e22</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeLoadBalancers

Describes the specified load balancers or all of your load balancers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 315
date: Wed, 16 Dec 2026 09:57:46 GMT

<DescribeLoadBalancersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeLoadBalancersResult>
    <LoadBalancers></LoadBalancers>
  </DescribeLoadBalancersResult>
  <ResponseMetadata>
    <RequestId>c2a94155-fdf1-4d16-a44f-e32d1da8004d</RequestId>
  </ResponseMetadata>
</DescribeLoadBalancersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#4-describeloadbalancers) for a successful call.

### DescribeRules

Describes the specified rules or the rules for the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeRules
&Version=2015-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9e25b5db-9e95-48dd-b507-72643249f5e9
content-length: 297
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify either listener rule ARNs or a listener ARN</Message>
  </Error>
  <RequestId>9e25b5db-9e95-48dd-b507-72643249f5e9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeSSLPolicies

Describes the specified policies or all policies used for SSL negotiation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSSLPolicies
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 56373
date: Wed, 16 Dec 2026 09:57:46 GMT

<DescribeSSLPoliciesResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeSSLPoliciesResult>
    <SslPolicies>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <SslProtocols>
          <member>TLSv1</member>
          <member>TLSv1.1</member>
          <member>TLSv1.2</member>
        </SslProtocols>
        <Ciphers>
          <member>
            <Name>ECDHE-ECDSA-AES128-GCM-SHA256</Name>
            <Priority>1</Priority>
          </member>
          <member>
            <Name>ECDHE-RSA-AES128-GCM-SHA256</Name>
            <Priority>2</Priority>
          </member>
          <member>
            <Name>ECDHE-ECDSA-AES128-SHA256</Name>
… (2903 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTags

Describes the tags for the specified Elastic Load Balancing resources.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTags
&Version=2015-12-01
&ResourceArns.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3d7ece1e-8a1d-4bf7-baae-ee591ec11b27
content-length: 325
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;example&apos; in ResourceArns is not the ARN of an Elastic Load Balancing resource</Message>
  </Error>
  <RequestId>3d7ece1e-8a1d-4bf7-baae-ee591ec11b27</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeTargetGroupAttributes

Describes the attributes for the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTargetGroupAttributes
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fc4abd09-7323-421f-9d59-6fd969c3bbda
content-length: 340
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; must be in ARN format</Message>
  </Error>
  <RequestId>fc4abd09-7323-421f-9d59-6fd969c3bbda</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeTargetGroups

Describes the specified target groups or all of your target groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTargetGroups
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 309
date: Wed, 16 Dec 2026 09:57:46 GMT

<DescribeTargetGroupsResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeTargetGroupsResult>
    <TargetGroups></TargetGroups>
  </DescribeTargetGroupsResult>
  <ResponseMetadata>
    <RequestId>a202f99e-e4d0-4c0d-a6cd-f3558a185afb</RequestId>
  </ResponseMetadata>
</DescribeTargetGroupsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTargetHealth

Describes the health of the specified targets or all of your targets.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTargetHealth
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2cd15ad8-d180-4a36-aafd-013f9ae0a8f7
content-length: 350
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>2cd15ad8-d180-4a36-aafd-013f9ae0a8f7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeTrustStoreAssociations

Describes all resources associated with the specified trust store.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrustStoreAssociations
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1cf8798b-099c-4458-aa06-c84c3e39378b
content-length: 347
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>1cf8798b-099c-4458-aa06-c84c3e39378b</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeTrustStoreRevocations

Describes the revocation files in use by the specified trust store or revocation files.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrustStoreRevocations
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2f31d0c7-c0ec-4cb2-aa0b-48f34c9c204c
content-length: 347
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>2f31d0c7-c0ec-4cb2-aa0b-48f34c9c204c</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeTrustStores

Describes all trust stores for the specified account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrustStores
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 303
date: Wed, 16 Dec 2026 09:57:46 GMT

<DescribeTrustStoresResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeTrustStoresResult>
    <TrustStores></TrustStores>
  </DescribeTrustStoresResult>
  <ResponseMetadata>
    <RequestId>940183c5-6173-49bd-863d-5e7fd8d5d59d</RequestId>
  </ResponseMetadata>
</DescribeTrustStoresResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### GetResourcePolicy

Retrieves the resource policy for a specified resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetResourcePolicy
&Version=2015-12-01
&ResourceArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8c566563-da42-4794-8865-ffafb3f0eade
content-length: 281
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The specified resource type is not supported</Message>
  </Error>
  <RequestId>8c566563-da42-4794-8865-ffafb3f0eade</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetTrustStoreCaCertificatesBundle

Retrieves the ca certificate bundle.

*Implemented as of emulator 1.0.629 (captured 2026-11-26).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTrustStoreCaCertificatesBundle
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0cd4bcd3-55e3-4661-a0af-b476259329a6
content-length: 347
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>0cd4bcd3-55e3-4661-a0af-b476259329a6</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetTrustStoreRevocationContent

Retrieves the specified revocation file.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 167
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTrustStoreRevocationContent
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&RevocationId=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fb3da08c-228f-4139-87fa-cfa39dc97074
content-length: 347
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>fb3da08c-228f-4139-87fa-cfa39dc97074</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyCapacityReservation

Modifies the capacity reservation of the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 149
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCapacityReservation
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8ec64fa3-d410-4a1b-81a6-ba2d075cb87a
content-length: 351
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>8ec64fa3-d410-4a1b-81a6-ba2d075cb87a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyIpPools

[Application Load Balancers] Modify the IP pool associated to a load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpPools
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0fb020c0-6a81-4d2d-810a-07862db987a3
content-length: 351
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>0fb020c0-6a81-4d2d-810a-07862db987a3</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyListener

Replaces the specified properties of the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyListener
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4f187bde-d203-4b7f-a330-6b385988d82b
content-length: 346
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid listener ARN</Message>
  </Error>
  <RequestId>4f187bde-d203-4b7f-a330-6b385988d82b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyListenerAttributes

Modifies the specified attributes of the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyListenerAttributes
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0532645b-72f3-4ce7-8ca7-34e73e80d9fd
content-length: 311
date: Wed, 16 Dec 2026 09:57:46 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;attributes&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>0532645b-72f3-4ce7-8ca7-34e73e80d9fd</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyLoadBalancerAttributes

Modifies the specified attributes of the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyLoadBalancerAttributes
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a51867cf-e2b6-4f4f-997c-cb7b4a2c2334
content-length: 311
date: Wed, 16 Dec 2026 09:57:46 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;attributes&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>a51867cf-e2b6-4f4f-997c-cb7b4a2c2334</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyRule

Replaces the specified properties of the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyRule
&Version=2015-12-01
&RuleArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d5349b44-3a3a-4c0f-bce3-afbd0e9cb072
content-length: 330
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>RuleNotFound</Code>
    <Message>Rule &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>d5349b44-3a3a-4c0f-bce3-afbd0e9cb072</RequestId>
</ErrorResponse>
```

`400` `RuleNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyTargetGroup

Modifies the health checks used when evaluating the health state of the targets in the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTargetGroup
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d8df4812-f65d-4081-b2bb-39104ac3193e
content-length: 350
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>d8df4812-f65d-4081-b2bb-39104ac3193e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyTargetGroupAttributes

Modifies the specified attributes of the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTargetGroupAttributes
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a1bdafc4-8d1e-46ef-8c01-d24fce56f864
content-length: 311
date: Wed, 16 Dec 2026 09:57:46 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;attributes&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>a1bdafc4-8d1e-46ef-8c01-d24fce56f864</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyTrustStore

Update the ca certificate bundle for the specified trust store.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 209
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTrustStore
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&CaCertificatesBundleS3Bucket=example
&CaCertificatesBundleS3Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 151c495f-40ff-404c-b06e-784fb8dede2c
content-length: 347
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>151c495f-40ff-404c-b06e-784fb8dede2c</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RegisterTargets

Registers the specified targets with the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterTargets
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Targets.member.1.Id=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 49f9e356-42a0-4f40-9464-49f5b9148b81
content-length: 350
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>49f9e356-42a0-4f40-9464-49f5b9148b81</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RemoveListenerCertificates

Removes the specified certificate from the certificate list for the specified HTTPS or TLS listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveListenerCertificates
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6bda8b34-59a4-417f-bdf7-0077cf3ed3d9
content-length: 313
date: Wed, 16 Dec 2026 09:57:46 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;certificates&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>6bda8b34-59a4-417f-bdf7-0077cf3ed3d9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RemoveTags

Removes the specified tags from the specified Elastic Load Balancing resources.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTags
&Version=2015-12-01
&ResourceArns.member.1=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a66653df-7492-4991-bdec-ec0b61df7216
content-length: 325
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;example&apos; in ResourceArns is not the ARN of an Elastic Load Balancing resource</Message>
  </Error>
  <RequestId>a66653df-7492-4991-bdec-ec0b61df7216</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RemoveTrustStoreRevocations

Removes the specified revocation file from the specified trust store.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTrustStoreRevocations
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&RevocationIds.member.1=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f0c0edd4-c760-49cb-a08f-49078aa80263
content-length: 347
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>f0c0edd4-c760-49cb-a08f-49078aa80263</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SetIpAddressType

Sets the type of IP addresses used by the subnets of the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetIpAddressType
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&IpAddressType=ipv4
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: eda82a8f-bfc8-4875-ae64-13b55436460c
content-length: 351
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>eda82a8f-bfc8-4875-ae64-13b55436460c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetRulePriorities

Sets the priorities of the specified rules.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetRulePriorities
&Version=2015-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f76bac0c-eb04-4bca-9b84-6ecf5e6cf84c
content-length: 315
date: Wed, 16 Dec 2026 09:57:46 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;rulePriorities&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>f76bac0c-eb04-4bca-9b84-6ecf5e6cf84c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetSecurityGroups

Associates the specified security groups with the specified Application Load Balancer or Network Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 173
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSecurityGroups
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&SecurityGroups.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 13e628c5-40d3-450a-927e-e201839542a9
content-length: 351
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>13e628c5-40d3-450a-927e-e201839542a9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetSubnets

Enables the Availability Zones for the specified public subnets for the specified Application Load Balancer, Network Load Balancer or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSubnets
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3d7c3cd8-c21c-4462-95f5-7fc7b696aaf9
content-length: 351
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>3d7c3cd8-c21c-4462-95f5-7fc7b696aaf9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/elasticloadbalancing/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with a form-encoded body: `Action` names the operation, `Version` the API version, and every input member is a flattened key such as `Tags.member.1.Key`.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Elastic Load Balancing v2 (Application, Network and Gateway) answers in AWS: XML wrapped in `<OperationResponse><OperationResult>`. Errors captured on this page are an XML document rooted at `<ErrorResponse>`.

### Local endpoints

Where AWS returns a regional hostname, the emulator returns a local address: the load balancer's DNS name is `127.0.0.1:<port>`, a port the emulator opened for that resource. Those addresses are local to the emulator; the [Docker setup](README.md#running-the-emulator-in-docker) publishes only port 9297, so from your machine only the API endpoint is reachable.
