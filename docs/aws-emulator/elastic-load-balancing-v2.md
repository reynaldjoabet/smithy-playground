# Elastic Load Balancing v2 (Application, Network and Gateway)

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `Elastic Load Balancing v2`
- **sigv4 signing name:** `elasticloadbalancing`
- **Endpoint prefix:** `elasticloadbalancing`
- **ARN namespace:** `elasticloadbalancing`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `elasticloadbalancing`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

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
X-Amz-Date: 20261203T155702Z
Content-Length: 187
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
content-length: 1338
date: Thu, 03 Dec 2026 15:57:02 GMT

<CreateLoadBalancerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <CreateLoadBalancerResult>
    <LoadBalancers>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <LoadBalancerArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:loadbalancer/app/docs-demo-alb/ea1adb16001438fd</LoadBalancerArn>
        <DNSName>127.0.0.1:32949</DNSName>
        <CanonicalHostedZoneId>Z35SXDOTRQ7X7K</CanonicalHostedZoneId>
        <CreatedTime>2026-12-03T15:57:02.10828Z</CreatedTime>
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
    <RequestId>850726a8-cf69-4a8d-bb6f-69bfe2707962</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 03 Dec 2026 15:57:02 GMT

<CreateTargetGroupResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <CreateTargetGroupResult>
    <TargetGroups>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <TargetGroupArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/7bddffdf4c9faeb2</TargetGroupArn>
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
    <RequestId>ccafbdd1-7038-4a2f-9dc8-8792ffdfe349</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 378
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateListener
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Aloadbalancer%2Fapp%2Fdocs-demo-alb%2Fea1adb16001438fd
&Protocol=HTTP
&Port=80
&DefaultActions.member.1.Type=forward
&DefaultActions.member.1.TargetGroupArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Atargetgroup%2Fdocs-demo-tg%2F7bddffdf4c9faeb2
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1204
date: Thu, 03 Dec 2026 15:57:02 GMT

<CreateListenerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <CreateListenerResult>
    <Listeners>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <ListenerArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:listener/app/docs-demo-alb/ea1adb16001438fd/9dbb2e6f0256234b</ListenerArn>
        <LoadBalancerArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:loadbalancer/app/docs-demo-alb/ea1adb16001438fd</LoadBalancerArn>
        <Port>80</Port>
        <Protocol>HTTP</Protocol>
        <Certificates></Certificates>
        <DefaultActions>
          <member>
            <Type>forward</Type>
            <TargetGroupArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/7bddffdf4c9faeb2</TargetGroupArn>
            <ForwardConfig>
              <TargetGroups>
                <member>
                  <TargetGroupArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/7bddffdf4c9faeb2</TargetGroupArn>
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
    <RequestId>f377cc77-4c07-4c08-806f-beb197b6245b</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 189
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2015-12-01
&LoadBalancerArns.member.1=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Aloadbalancer%2Fapp%2Fdocs-demo-alb%2Fea1adb16001438fd
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1344
date: Thu, 03 Dec 2026 15:57:02 GMT

<DescribeLoadBalancersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeLoadBalancersResult>
    <LoadBalancers>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <LoadBalancerArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:loadbalancer/app/docs-demo-alb/ea1adb16001438fd</LoadBalancerArn>
        <DNSName>127.0.0.1:32949</DNSName>
        <CanonicalHostedZoneId>Z35SXDOTRQ7X7K</CanonicalHostedZoneId>
        <CreatedTime>2026-12-03T15:57:02.10828Z</CreatedTime>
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
    <RequestId>c2582cfe-64d5-42c5-9947-cb9b4aa3fdee</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTargetGroup
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Atargetgroup%2Fdocs-demo-tg%2F7bddffdf4c9faeb2
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 742c755f-5717-491b-8d68-2798c5832dd5
content-length: 397
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ResourceInUse</Code>
    <Message>Target group &apos;arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/7bddffdf4c9faeb2&apos; is currently in use by a listener or a rule</Message>
  </Error>
  <RequestId>742c755f-5717-491b-8d68-2798c5832dd5</RequestId>
</ErrorResponse>
```

### 6. DeleteListener

Remove the listener ...

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 183
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteListener
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Alistener%2Fapp%2Fdocs-demo-alb%2Fea1adb16001438fd%2F9dbb2e6f0256234b
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 256
date: Thu, 03 Dec 2026 15:57:02 GMT

<DeleteListenerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DeleteListenerResult></DeleteListenerResult>
  <ResponseMetadata>
    <RequestId>3e7597c9-6f93-46ae-9877-342485b17e61</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTargetGroup
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Atargetgroup%2Fdocs-demo-tg%2F7bddffdf4c9faeb2
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 268
date: Thu, 03 Dec 2026 15:57:02 GMT

<DeleteTargetGroupResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DeleteTargetGroupResult></DeleteTargetGroupResult>
  <ResponseMetadata>
    <RequestId>f682f950-65c0-4eed-885c-85b8ac47dd49</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 176
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancer
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Aloadbalancer%2Fapp%2Fdocs-demo-alb%2Fea1adb16001438fd
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 272
date: Thu, 03 Dec 2026 15:57:02 GMT

<DeleteLoadBalancerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DeleteLoadBalancerResult></DeleteLoadBalancerResult>
  <ResponseMetadata>
    <RequestId>7fa3f354-7869-45a2-8acb-edd0ef9bbcb0</RequestId>
  </ResponseMetadata>
</DeleteLoadBalancerResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 51 operations, 6 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.629* answered `501` in 1.0.595. Operations marked *Implemented as of emulator 1.0.595* answered `501` in 1.0.385 and were captured again on 2026-11-24.

### AddListenerCertificates

Adds the specified SSL server certificate to the certificate list for the specified HTTPS or TLS listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddListenerCertificates
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 305b12ef-8e50-4bbc-9b59-b2f0ac536578
content-length: 313
date: Thu, 03 Dec 2026 15:57:02 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;certificates&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>305b12ef-8e50-4bbc-9b59-b2f0ac536578</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AddTags

Adds the specified tags to the specified Elastic Load Balancing resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTags
&Version=2015-12-01
&ResourceArns.member.1=example
&Tags.member.1.Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: da9de506-af03-441c-9113-688a248e74f6
content-length: 325
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;example&apos; in ResourceArns is not the ARN of an Elastic Load Balancing resource</Message>
  </Error>
  <RequestId>da9de506-af03-441c-9113-688a248e74f6</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTrustStoreRevocations
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cc30a83f-ab6c-4238-838e-83950725a2b5
content-length: 347
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>cc30a83f-ab6c-4238-838e-83950725a2b5</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateListener

Creates a listener for the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 175
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateListener
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&DefaultActions.member.1.Type=forward
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 511398a4-535a-40f2-8400-db81a4207300
content-length: 351
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>511398a4-535a-40f2-8400-db81a4207300</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-createlistener) for a successful call.

### CreateLoadBalancer

Creates an Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLoadBalancer
&Version=2015-12-01
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 67c4a106-169a-4167-9f1a-7338a30fd819
content-length: 298
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidConfigurationRequest</Code>
    <Message>You must specify either Subnets or SubnetMappings</Message>
  </Error>
  <RequestId>67c4a106-169a-4167-9f1a-7338a30fd819</RequestId>
</ErrorResponse>
```

`400` `InvalidConfigurationRequest`. See [the walkthrough](#1-createloadbalancer) for a successful call.

### CreateRule

Creates a rule for the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 171
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRule
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Priority=1
&Actions.member.1.Type=forward
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8b9d2a61-470c-41bc-b25a-e5785b934516
content-length: 311
date: Thu, 03 Dec 2026 15:57:02 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;conditions&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>8b9d2a61-470c-41bc-b25a-e5785b934516</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateTargetGroup

Creates a target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTargetGroup
&Version=2015-12-01
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e7274f23-1d0d-4c0b-aea6-fd805cc3bdb0
content-length: 263
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>A VPC ID must be specified</Message>
  </Error>
  <RequestId>e7274f23-1d0d-4c0b-aea6-fd805cc3bdb0</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createtargetgroup) for a successful call.

### CreateTrustStore

Creates a trust store.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTrustStore
&Version=2015-12-01
&Name=example
&CaCertificatesBundleS3Bucket=example
&CaCertificatesBundleS3Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 995913e2-2909-4893-aa0f-2e57822bad23
content-length: 294
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>CaCertificatesBundleNotFound</Code>
    <Message>Provided CA certificate bundle was not found</Message>
  </Error>
  <RequestId>995913e2-2909-4893-aa0f-2e57822bad23</RequestId>
</ErrorResponse>
```

`400` `CaCertificatesBundleNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteListener

Deletes the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteListener
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c0a8d9ac-bddd-407b-a2e4-e0a2b3fd3ff4
content-length: 346
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid listener ARN</Message>
  </Error>
  <RequestId>c0a8d9ac-bddd-407b-a2e4-e0a2b3fd3ff4</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-deletelistener) for a successful call.

### DeleteLoadBalancer

Deletes the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancer
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fa0b3a57-53d6-4bd6-aeff-27d7de977937
content-length: 351
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>fa0b3a57-53d6-4bd6-aeff-27d7de977937</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#8-deleteloadbalancer) for a successful call.

### DeleteRule

Deletes the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRule
&Version=2015-12-01
&RuleArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a7c045d2-0a30-42eb-9b7d-1e11f6a56195
content-length: 330
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>RuleNotFound</Code>
    <Message>Rule &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>a7c045d2-0a30-42eb-9b7d-1e11f6a56195</RequestId>
</ErrorResponse>
```

`400` `RuleNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSharedTrustStoreAssociation

Deletes a shared trust store association.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 249
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSharedTrustStoreAssociation
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ResourceArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 34747cc3-4b7f-4dcc-acb6-85a421e35605
content-length: 347
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>34747cc3-4b7f-4dcc-acb6-85a421e35605</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTargetGroup

Deletes the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTargetGroup
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: da022a37-bc55-48c5-a634-dc1aeb7b0d6d
content-length: 350
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>da022a37-bc55-48c5-a634-dc1aeb7b0d6d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deletetargetgroup) for a successful call.

### DeleteTrustStore

Deletes a trust store.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTrustStore
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a33071f6-63b2-44aa-bea7-bd09f24ef608
content-length: 347
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>a33071f6-63b2-44aa-bea7-bd09f24ef608</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeregisterTargets

Deregisters the specified targets from the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 168
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterTargets
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Targets.member.1.Id=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 24325f88-9d0d-4961-9c20-d06e2a4a80a8
content-length: 350
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>24325f88-9d0d-4961-9c20-d06e2a4a80a8</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeAccountLimits

Describes the current Elastic Load Balancing resource limits for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountLimits
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2966
date: Thu, 03 Dec 2026 15:57:02 GMT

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
X-Amz-Date: 20261203T155702Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityReservation
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 50595a56-337d-4767-8227-18e39ab0f3f6
content-length: 351
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>50595a56-337d-4767-8227-18e39ab0f3f6</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeListenerAttributes

Describes the attributes for the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeListenerAttributes
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 182e2171-4f52-422a-86d3-51851f796092
content-length: 346
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid listener ARN</Message>
  </Error>
  <RequestId>182e2171-4f52-422a-86d3-51851f796092</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeListenerCertificates

Describes the default certificate and the certificate list for the specified HTTPS or TLS listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeListenerCertificates
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 914e2492-ad12-4913-b787-7fb5159226f8
content-length: 346
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid listener ARN</Message>
  </Error>
  <RequestId>914e2492-ad12-4913-b787-7fb5159226f8</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeListeners

Describes the specified listeners or the listeners for the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeListeners
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 291
date: Thu, 03 Dec 2026 15:57:02 GMT

<DescribeListenersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeListenersResult>
    <Listeners></Listeners>
  </DescribeListenersResult>
  <ResponseMetadata>
    <RequestId>f86b1fd5-6ebc-404e-a079-0d5387ccaec7</RequestId>
  </ResponseMetadata>
</DescribeListenersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLoadBalancerAttributes

Describes the attributes for the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancerAttributes
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9dc2287b-2437-4990-b8ae-4cf033259748
content-length: 340
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; must be in ARN format</Message>
  </Error>
  <RequestId>9dc2287b-2437-4990-b8ae-4cf033259748</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeLoadBalancers

Describes the specified load balancers or all of your load balancers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 315
date: Thu, 03 Dec 2026 15:57:02 GMT

<DescribeLoadBalancersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeLoadBalancersResult>
    <LoadBalancers></LoadBalancers>
  </DescribeLoadBalancersResult>
  <ResponseMetadata>
    <RequestId>e3dc9fc2-4563-4f08-ad5a-57a77320a0fd</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeRules
&Version=2015-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4a328691-72fe-4ebd-be9d-05ec945441b0
content-length: 297
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify either listener rule ARNs or a listener ARN</Message>
  </Error>
  <RequestId>4a328691-72fe-4ebd-be9d-05ec945441b0</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeSSLPolicies

Describes the specified policies or all policies used for SSL negotiation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSSLPolicies
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 56373
date: Thu, 03 Dec 2026 15:57:02 GMT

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
X-Amz-Date: 20261203T155702Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTags
&Version=2015-12-01
&ResourceArns.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 68fe79d7-479c-4b56-95b4-e5ca40fcc0a7
content-length: 325
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;example&apos; in ResourceArns is not the ARN of an Elastic Load Balancing resource</Message>
  </Error>
  <RequestId>68fe79d7-479c-4b56-95b4-e5ca40fcc0a7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeTargetGroupAttributes

Describes the attributes for the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTargetGroupAttributes
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 748c73d8-bf45-430c-a2aa-ca6151989226
content-length: 340
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; must be in ARN format</Message>
  </Error>
  <RequestId>748c73d8-bf45-430c-a2aa-ca6151989226</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeTargetGroups

Describes the specified target groups or all of your target groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTargetGroups
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 309
date: Thu, 03 Dec 2026 15:57:02 GMT

<DescribeTargetGroupsResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeTargetGroupsResult>
    <TargetGroups></TargetGroups>
  </DescribeTargetGroupsResult>
  <ResponseMetadata>
    <RequestId>663ca804-c8d6-4272-bfc9-ef4428044aa9</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTargetHealth
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cc8412b2-d930-4d49-b5b6-6370a7c649c5
content-length: 350
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>cc8412b2-d930-4d49-b5b6-6370a7c649c5</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeTrustStoreAssociations

Describes all resources associated with the specified trust store.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrustStoreAssociations
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 82c7d0c1-c2e2-4454-9579-c5a413b1a022
content-length: 347
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>82c7d0c1-c2e2-4454-9579-c5a413b1a022</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrustStoreRevocations
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4c991e3d-233f-498e-bcd7-fd40b254563a
content-length: 347
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>4c991e3d-233f-498e-bcd7-fd40b254563a</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeTrustStores

Describes all trust stores for the specified account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrustStores
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 303
date: Thu, 03 Dec 2026 15:57:02 GMT

<DescribeTrustStoresResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeTrustStoresResult>
    <TrustStores></TrustStores>
  </DescribeTrustStoresResult>
  <ResponseMetadata>
    <RequestId>3eeaade2-b740-4bbd-99b7-214207a5a2a4</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetResourcePolicy
&Version=2015-12-01
&ResourceArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 857223d7-2e1e-4d3b-8280-8853782d8a30
content-length: 281
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The specified resource type is not supported</Message>
  </Error>
  <RequestId>857223d7-2e1e-4d3b-8280-8853782d8a30</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTrustStoreCaCertificatesBundle
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 31b9cfbd-a856-4448-82a9-a533ef666a22
content-length: 347
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>31b9cfbd-a856-4448-82a9-a533ef666a22</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 167
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTrustStoreRevocationContent
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&RevocationId=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 45b0da42-787d-4be6-a705-3e97fe71a1a9
content-length: 347
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>45b0da42-787d-4be6-a705-3e97fe71a1a9</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyCapacityReservation

Modifies the capacity reservation of the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 149
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCapacityReservation
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7407937a-8523-4d72-b089-1dd52eaa2ef6
content-length: 351
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>7407937a-8523-4d72-b089-1dd52eaa2ef6</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyIpPools

[Application Load Balancers] Modify the IP pool associated to a load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpPools
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2651fd68-bcab-4351-bb98-2b32064ba658
content-length: 351
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>2651fd68-bcab-4351-bb98-2b32064ba658</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyListener

Replaces the specified properties of the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyListener
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2c614102-69ff-4c3f-8b61-a61f684f026d
content-length: 346
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid listener ARN</Message>
  </Error>
  <RequestId>2c614102-69ff-4c3f-8b61-a61f684f026d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyListenerAttributes

Modifies the specified attributes of the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyListenerAttributes
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ac12bc5e-d202-41dd-a03d-3be81d659f0e
content-length: 311
date: Thu, 03 Dec 2026 15:57:02 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;attributes&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>ac12bc5e-d202-41dd-a03d-3be81d659f0e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyLoadBalancerAttributes

Modifies the specified attributes of the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyLoadBalancerAttributes
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d9854e56-cba5-488d-8d48-35bdd20e351a
content-length: 311
date: Thu, 03 Dec 2026 15:57:02 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;attributes&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>d9854e56-cba5-488d-8d48-35bdd20e351a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyRule

Replaces the specified properties of the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyRule
&Version=2015-12-01
&RuleArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 00ee6f18-4caf-40b2-bc22-f56b51171f5c
content-length: 330
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>RuleNotFound</Code>
    <Message>Rule &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>00ee6f18-4caf-40b2-bc22-f56b51171f5c</RequestId>
</ErrorResponse>
```

`400` `RuleNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyTargetGroup

Modifies the health checks used when evaluating the health state of the targets in the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTargetGroup
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c776974f-1e1d-495d-9be5-25d296182b51
content-length: 350
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>c776974f-1e1d-495d-9be5-25d296182b51</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyTargetGroupAttributes

Modifies the specified attributes of the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTargetGroupAttributes
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 664c2224-a8d4-4997-b0b9-3cf09024a49a
content-length: 311
date: Thu, 03 Dec 2026 15:57:02 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;attributes&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>664c2224-a8d4-4997-b0b9-3cf09024a49a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyTrustStore

Update the ca certificate bundle for the specified trust store.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 209
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTrustStore
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&CaCertificatesBundleS3Bucket=example
&CaCertificatesBundleS3Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7c70618c-a68f-43b1-a8b0-32e0529a44f1
content-length: 347
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>7c70618c-a68f-43b1-a8b0-32e0529a44f1</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RegisterTargets

Registers the specified targets with the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterTargets
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Targets.member.1.Id=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e46dbd3a-6259-42b6-bb6a-f5693f1e72d6
content-length: 350
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>e46dbd3a-6259-42b6-bb6a-f5693f1e72d6</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RemoveListenerCertificates

Removes the specified certificate from the certificate list for the specified HTTPS or TLS listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveListenerCertificates
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1cb04ea1-c824-449a-bd28-0cff83328e1e
content-length: 313
date: Thu, 03 Dec 2026 15:57:02 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;certificates&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>1cb04ea1-c824-449a-bd28-0cff83328e1e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RemoveTags

Removes the specified tags from the specified Elastic Load Balancing resources.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTags
&Version=2015-12-01
&ResourceArns.member.1=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9d5d569e-9cb3-42fd-9f3f-c92a6f1fffd8
content-length: 325
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;example&apos; in ResourceArns is not the ARN of an Elastic Load Balancing resource</Message>
  </Error>
  <RequestId>9d5d569e-9cb3-42fd-9f3f-c92a6f1fffd8</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTrustStoreRevocations
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&RevocationIds.member.1=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 24d173a2-7f6e-4216-8a26-1c8cf1790a11
content-length: 347
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>24d173a2-7f6e-4216-8a26-1c8cf1790a11</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SetIpAddressType

Sets the type of IP addresses used by the subnets of the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetIpAddressType
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&IpAddressType=ipv4
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8c5288ae-7d5f-4798-b937-08f5868147ef
content-length: 351
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>8c5288ae-7d5f-4798-b937-08f5868147ef</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetRulePriorities

Sets the priorities of the specified rules.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetRulePriorities
&Version=2015-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 67dedc66-fd85-45d8-b2b2-a1951b2ead22
content-length: 315
date: Thu, 03 Dec 2026 15:57:02 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;rulePriorities&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>67dedc66-fd85-45d8-b2b2-a1951b2ead22</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetSecurityGroups

Associates the specified security groups with the specified Application Load Balancer or Network Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 173
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSecurityGroups
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&SecurityGroups.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f57dd997-9495-481a-8617-af0af25515ec
content-length: 351
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>f57dd997-9495-481a-8617-af0af25515ec</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetSubnets

Enables the Availability Zones for the specified public subnets for the specified Application Load Balancer, Network Load Balancer or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSubnets
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b4c7f054-6e7b-4dd4-8280-db7a336f7e67
content-length: 351
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>b4c7f054-6e7b-4dd4-8280-db7a336f7e67</RequestId>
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
