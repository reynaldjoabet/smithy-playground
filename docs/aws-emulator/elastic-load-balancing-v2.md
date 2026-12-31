# Elastic Load Balancing v2 (Application, Network and Gateway)

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `Elastic Load Balancing v2`
- **sigv4 signing name:** `elasticloadbalancing`
- **Endpoint prefix:** `elasticloadbalancing`
- **ARN namespace:** `elasticloadbalancing`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `elasticloadbalancing`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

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
X-Amz-Date: 20261231T201427Z
Content-Length: 187
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLoadBalancer
&Version=2015-12-01
&Name=docs-demo-alb
&Subnets.member.1=subnet-0000002cf1aed32e1
&Subnets.member.2=subnet-0000002cf1b098ac3
&Scheme=internet-facing
&Type=application
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1336
date: Thu, 31 Dec 2026 20:14:28 GMT

<CreateLoadBalancerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <CreateLoadBalancerResult>
    <LoadBalancers>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <LoadBalancerArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:loadbalancer/app/docs-demo-alb/a46516b410e81591</LoadBalancerArn>
        <DNSName>127.0.0.1:40927</DNSName>
        <CanonicalHostedZoneId>Z35SXDOTRQ7X7K</CanonicalHostedZoneId>
        <CreatedTime>2026-12-31T20:14:27.995Z</CreatedTime>
        <LoadBalancerName>docs-demo-alb</LoadBalancerName>
        <Scheme>internet-facing</Scheme>
        <VpcId>vpc-0000002cf1a8dcdaf</VpcId>
        <State>
          <Code>provisioning</Code>
        </State>
        <Type>application</Type>
        <AvailabilityZones>
          <member>
            <ZoneName>us-east-1a</ZoneName>
            <SubnetId>subnet-0000002cf1aed32e1</SubnetId>
            <LoadBalancerAddresses></LoadBalancerAddresses>
          </member>
          <member>
            <ZoneName>us-east-1b</ZoneName>
            <SubnetId>subnet-0000002cf1b098ac3</SubnetId>
            <LoadBalancerAddresses></LoadBalancerAddresses>
          </member>
        </AvailabilityZones>
        <SecurityGroups>
          <member>sg-0000002cf1ba94f64</member>
        </SecurityGroups>
        <IpAddressType>ipv4</IpAddressType>
        <EnablePrefixForIpv6SourceNat>off</EnablePrefixForIpv6SourceNat>
      </member>
    </LoadBalancers>
  </CreateLoadBalancerResult>
  <ResponseMetadata>
    <RequestId>14d4bffe-3c30-427f-8ede-2b208fc6c05f</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTargetGroup
&Version=2015-12-01
&Name=docs-demo-tg
&Protocol=HTTP
&Port=80
&VpcId=vpc-0000002cf1a8dcdaf
&HealthCheckPath=%2Fhealth
&TargetType=ip
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1207
date: Thu, 31 Dec 2026 20:14:28 GMT

<CreateTargetGroupResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <CreateTargetGroupResult>
    <TargetGroups>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <TargetGroupArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/1e1c923d70076c08</TargetGroupArn>
        <TargetGroupName>docs-demo-tg</TargetGroupName>
        <Protocol>HTTP</Protocol>
        <Port>80</Port>
        <VpcId>vpc-0000002cf1a8dcdaf</VpcId>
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
    <RequestId>2e56237e-3023-442c-8ca6-a70746a2b5ef</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 378
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateListener
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Aloadbalancer%2Fapp%2Fdocs-demo-alb%2Fa46516b410e81591
&Protocol=HTTP
&Port=80
&DefaultActions.member.1.Type=forward
&DefaultActions.member.1.TargetGroupArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Atargetgroup%2Fdocs-demo-tg%2F1e1c923d70076c08
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1204
date: Thu, 31 Dec 2026 20:14:28 GMT

<CreateListenerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <CreateListenerResult>
    <Listeners>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <ListenerArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:listener/app/docs-demo-alb/a46516b410e81591/8d5eca8238604fdd</ListenerArn>
        <LoadBalancerArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:loadbalancer/app/docs-demo-alb/a46516b410e81591</LoadBalancerArn>
        <Port>80</Port>
        <Protocol>HTTP</Protocol>
        <Certificates></Certificates>
        <DefaultActions>
          <member>
            <Type>forward</Type>
            <TargetGroupArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/1e1c923d70076c08</TargetGroupArn>
            <ForwardConfig>
              <TargetGroups>
                <member>
                  <TargetGroupArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/1e1c923d70076c08</TargetGroupArn>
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
    <RequestId>961a9b48-15c2-4732-be42-f747f8780394</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 189
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2015-12-01
&LoadBalancerArns.member.1=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Aloadbalancer%2Fapp%2Fdocs-demo-alb%2Fa46516b410e81591
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1342
date: Thu, 31 Dec 2026 20:14:28 GMT

<DescribeLoadBalancersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeLoadBalancersResult>
    <LoadBalancers>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
        <LoadBalancerArn>arn:aws:elasticloadbalancing:us-east-1:000000000000:loadbalancer/app/docs-demo-alb/a46516b410e81591</LoadBalancerArn>
        <DNSName>127.0.0.1:40927</DNSName>
        <CanonicalHostedZoneId>Z35SXDOTRQ7X7K</CanonicalHostedZoneId>
        <CreatedTime>2026-12-31T20:14:27.995Z</CreatedTime>
        <LoadBalancerName>docs-demo-alb</LoadBalancerName>
        <Scheme>internet-facing</Scheme>
        <VpcId>vpc-0000002cf1a8dcdaf</VpcId>
        <State>
          <Code>active</Code>
        </State>
        <Type>application</Type>
        <AvailabilityZones>
          <member>
            <ZoneName>us-east-1a</ZoneName>
            <SubnetId>subnet-0000002cf1aed32e1</SubnetId>
            <LoadBalancerAddresses></LoadBalancerAddresses>
          </member>
          <member>
            <ZoneName>us-east-1b</ZoneName>
            <SubnetId>subnet-0000002cf1b098ac3</SubnetId>
            <LoadBalancerAddresses></LoadBalancerAddresses>
          </member>
        </AvailabilityZones>
        <SecurityGroups>
          <member>sg-0000002cf1ba94f64</member>
        </SecurityGroups>
        <IpAddressType>ipv4</IpAddressType>
        <EnablePrefixForIpv6SourceNat>off</EnablePrefixForIpv6SourceNat>
      </member>
    </LoadBalancers>
  </DescribeLoadBalancersResult>
  <ResponseMetadata>
    <RequestId>7a0b5a1e-38c0-4944-9265-4dc2fb763124</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTargetGroup
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Atargetgroup%2Fdocs-demo-tg%2F1e1c923d70076c08
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9b8b81c4-1bef-4318-a777-ed9f78e28313
content-length: 397
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ResourceInUse</Code>
    <Message>Target group &apos;arn:aws:elasticloadbalancing:us-east-1:000000000000:targetgroup/docs-demo-tg/1e1c923d70076c08&apos; is currently in use by a listener or a rule</Message>
  </Error>
  <RequestId>9b8b81c4-1bef-4318-a777-ed9f78e28313</RequestId>
</ErrorResponse>
```

### 6. DeleteListener

Remove the listener ...

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 183
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteListener
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Alistener%2Fapp%2Fdocs-demo-alb%2Fa46516b410e81591%2F8d5eca8238604fdd
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 256
date: Thu, 31 Dec 2026 20:14:28 GMT

<DeleteListenerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DeleteListenerResult></DeleteListenerResult>
  <ResponseMetadata>
    <RequestId>dcd8302d-a2ee-4b95-b2ee-71dfa3bcd9f6</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTargetGroup
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Atargetgroup%2Fdocs-demo-tg%2F1e1c923d70076c08
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 268
date: Thu, 31 Dec 2026 20:14:28 GMT

<DeleteTargetGroupResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DeleteTargetGroupResult></DeleteTargetGroupResult>
  <ResponseMetadata>
    <RequestId>09d791df-2278-4861-8476-ceb73b8ffc5a</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 176
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancer
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancing%3Aus-east-1%3A000000000000%3Aloadbalancer%2Fapp%2Fdocs-demo-alb%2Fa46516b410e81591
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 272
date: Thu, 31 Dec 2026 20:14:28 GMT

<DeleteLoadBalancerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DeleteLoadBalancerResult></DeleteLoadBalancerResult>
  <ResponseMetadata>
    <RequestId>a5dfa327-85ee-4bcc-80bf-dba67e38ca33</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddListenerCertificates
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3c937924-8ba5-40b2-8cf8-435ac1114057
content-length: 313
date: Thu, 31 Dec 2026 20:14:28 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;certificates&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>3c937924-8ba5-40b2-8cf8-435ac1114057</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AddTags

Adds the specified tags to the specified Elastic Load Balancing resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTags
&Version=2015-12-01
&ResourceArns.member.1=example
&Tags.member.1.Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e126ba44-1381-41ac-a4fa-71dbe176db61
content-length: 325
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;example&apos; in ResourceArns is not the ARN of an Elastic Load Balancing resource</Message>
  </Error>
  <RequestId>e126ba44-1381-41ac-a4fa-71dbe176db61</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTrustStoreRevocations
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 042a4e3a-0b22-421e-9225-4949cfa69ecc
content-length: 347
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>042a4e3a-0b22-421e-9225-4949cfa69ecc</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateListener

Creates a listener for the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 175
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateListener
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&DefaultActions.member.1.Type=forward
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 21a87008-91de-4f19-a35b-11ea7fc2ab15
content-length: 351
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>21a87008-91de-4f19-a35b-11ea7fc2ab15</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-createlistener) for a successful call.

### CreateLoadBalancer

Creates an Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLoadBalancer
&Version=2015-12-01
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 70585ee8-ba4c-4c8f-a3ff-50a51471bd0c
content-length: 298
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidConfigurationRequest</Code>
    <Message>You must specify either Subnets or SubnetMappings</Message>
  </Error>
  <RequestId>70585ee8-ba4c-4c8f-a3ff-50a51471bd0c</RequestId>
</ErrorResponse>
```

`400` `InvalidConfigurationRequest`. See [the walkthrough](#1-createloadbalancer) for a successful call.

### CreateRule

Creates a rule for the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 171
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateRule
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Priority=1
&Actions.member.1.Type=forward
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 075f3f73-004a-49ee-a09e-c4d4c5815c19
content-length: 311
date: Thu, 31 Dec 2026 20:14:28 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;conditions&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>075f3f73-004a-49ee-a09e-c4d4c5815c19</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateTargetGroup

Creates a target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTargetGroup
&Version=2015-12-01
&Name=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 56d265b4-cc60-45f8-9674-c1d9f2dd79c1
content-length: 263
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>A VPC ID must be specified</Message>
  </Error>
  <RequestId>56d265b4-cc60-45f8-9674-c1d9f2dd79c1</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createtargetgroup) for a successful call.

### CreateTrustStore

Creates a trust store.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateTrustStore
&Version=2015-12-01
&Name=example
&CaCertificatesBundleS3Bucket=example
&CaCertificatesBundleS3Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e570f9bb-0e68-47a8-8738-87b35bdeddcb
content-length: 294
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>CaCertificatesBundleNotFound</Code>
    <Message>Provided CA certificate bundle was not found</Message>
  </Error>
  <RequestId>e570f9bb-0e68-47a8-8738-87b35bdeddcb</RequestId>
</ErrorResponse>
```

`400` `CaCertificatesBundleNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteListener

Deletes the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteListener
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 646fd33f-7b3e-433d-b023-7907272e4d89
content-length: 346
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid listener ARN</Message>
  </Error>
  <RequestId>646fd33f-7b3e-433d-b023-7907272e4d89</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-deletelistener) for a successful call.

### DeleteLoadBalancer

Deletes the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 142
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancer
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2749d190-b74c-4483-8543-871729e7e363
content-length: 351
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>2749d190-b74c-4483-8543-871729e7e363</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#8-deleteloadbalancer) for a successful call.

### DeleteRule

Deletes the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteRule
&Version=2015-12-01
&RuleArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e707c091-8744-40ff-b9d7-8da4357232e9
content-length: 330
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>RuleNotFound</Code>
    <Message>Rule &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>e707c091-8744-40ff-b9d7-8da4357232e9</RequestId>
</ErrorResponse>
```

`400` `RuleNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteSharedTrustStoreAssociation

Deletes a shared trust store association.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 249
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteSharedTrustStoreAssociation
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&ResourceArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7035fde8-cb06-4249-9f0c-df0665c07793
content-length: 347
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>7035fde8-cb06-4249-9f0c-df0665c07793</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteTargetGroup

Deletes the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTargetGroup
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d9df5c58-f272-4633-8027-f2c04c05f496
content-length: 350
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>d9df5c58-f272-4633-8027-f2c04c05f496</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deletetargetgroup) for a successful call.

### DeleteTrustStore

Deletes a trust store.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 138
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTrustStore
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b9c4ca21-6dc5-43f1-af30-bf1ef3188a22
content-length: 347
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>b9c4ca21-6dc5-43f1-af30-bf1ef3188a22</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeregisterTargets

Deregisters the specified targets from the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 168
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterTargets
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Targets.member.1.Id=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: be97d9a8-f2cc-47d0-9694-20e2101534cb
content-length: 350
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>be97d9a8-f2cc-47d0-9694-20e2101534cb</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeAccountLimits

Describes the current Elastic Load Balancing resource limits for your Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountLimits
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2966
date: Thu, 31 Dec 2026 20:14:28 GMT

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
X-Amz-Date: 20261231T201428Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeCapacityReservation
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a1c057a7-3190-4f5c-a54d-47a46863162e
content-length: 351
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>a1c057a7-3190-4f5c-a54d-47a46863162e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeListenerAttributes

Describes the attributes for the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeListenerAttributes
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a32aee6a-5184-4af2-9015-0042722ca828
content-length: 346
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid listener ARN</Message>
  </Error>
  <RequestId>a32aee6a-5184-4af2-9015-0042722ca828</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeListenerCertificates

Describes the default certificate and the certificate list for the specified HTTPS or TLS listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 148
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeListenerCertificates
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b1251cbe-649a-4ac8-88f6-e2d47f4ef98e
content-length: 346
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid listener ARN</Message>
  </Error>
  <RequestId>b1251cbe-649a-4ac8-88f6-e2d47f4ef98e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeListeners

Describes the specified listeners or the listeners for the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeListeners
&Version=2015-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ab502dec-6673-47b2-9237-78c878c8fe49
content-length: 297
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify either listener ARNs or a load balancer ARN</Message>
  </Error>
  <RequestId>ab502dec-6673-47b2-9237-78c878c8fe49</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeLoadBalancerAttributes

Describes the attributes for the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancerAttributes
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e46da918-6c84-455b-8e01-54156d738af0
content-length: 340
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; must be in ARN format</Message>
  </Error>
  <RequestId>e46da918-6c84-455b-8e01-54156d738af0</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeLoadBalancers

Describes the specified load balancers or all of your load balancers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 315
date: Thu, 31 Dec 2026 20:14:28 GMT

<DescribeLoadBalancersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeLoadBalancersResult>
    <LoadBalancers></LoadBalancers>
  </DescribeLoadBalancersResult>
  <ResponseMetadata>
    <RequestId>760f2bc9-c393-488d-bb54-d5e1490a8301</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeRules
&Version=2015-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5c134942-b978-4dae-9299-4a1c5e20489a
content-length: 297
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify either listener rule ARNs or a listener ARN</Message>
  </Error>
  <RequestId>5c134942-b978-4dae-9299-4a1c5e20489a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeSSLPolicies

Describes the specified policies or all policies used for SSL negotiation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeSSLPolicies
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 56373
date: Thu, 31 Dec 2026 20:14:28 GMT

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
X-Amz-Date: 20261231T201428Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTags
&Version=2015-12-01
&ResourceArns.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f642bf9e-0f7b-4927-82af-23976a1c4a13
content-length: 325
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;example&apos; in ResourceArns is not the ARN of an Elastic Load Balancing resource</Message>
  </Error>
  <RequestId>f642bf9e-0f7b-4927-82af-23976a1c4a13</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeTargetGroupAttributes

Describes the attributes for the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTargetGroupAttributes
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8657ba2b-812b-4229-8021-dab2b80b6116
content-length: 340
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; must be in ARN format</Message>
  </Error>
  <RequestId>8657ba2b-812b-4229-8021-dab2b80b6116</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeTargetGroups

Describes the specified target groups or all of your target groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTargetGroups
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 309
date: Thu, 31 Dec 2026 20:14:28 GMT

<DescribeTargetGroupsResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeTargetGroupsResult>
    <TargetGroups></TargetGroups>
  </DescribeTargetGroupsResult>
  <ResponseMetadata>
    <RequestId>fd6d22cd-7931-4f32-a6a9-2eb0a126b685</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 143
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTargetHealth
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 640b66c7-b3df-47a5-bc88-955b508017b9
content-length: 350
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>640b66c7-b3df-47a5-bc88-955b508017b9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeTrustStoreAssociations

Describes all resources associated with the specified trust store.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrustStoreAssociations
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fbd7726c-b788-479e-b109-895cd3bad765
content-length: 347
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>fbd7726c-b788-479e-b109-895cd3bad765</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 151
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrustStoreRevocations
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6b56a039-b12c-49f5-8dd8-3e6fd5223add
content-length: 347
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>6b56a039-b12c-49f5-8dd8-3e6fd5223add</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeTrustStores

Describes all trust stores for the specified account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrustStores
&Version=2015-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 303
date: Thu, 31 Dec 2026 20:14:28 GMT

<DescribeTrustStoresResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <DescribeTrustStoresResult>
    <TrustStores></TrustStores>
  </DescribeTrustStoresResult>
  <ResponseMetadata>
    <RequestId>3abb4b99-f765-4822-8429-1f5b6d61c297</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetResourcePolicy
&Version=2015-12-01
&ResourceArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2e18ed5c-5e10-450a-a685-60362ca37cda
content-length: 281
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The specified resource type is not supported</Message>
  </Error>
  <RequestId>2e18ed5c-5e10-450a-a685-60362ca37cda</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTrustStoreCaCertificatesBundle
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fade02f8-6046-468e-9ee3-911ee5accbb3
content-length: 347
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>fade02f8-6046-468e-9ee3-911ee5accbb3</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 167
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTrustStoreRevocationContent
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&RevocationId=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: eab0f01e-596d-4e20-b127-039b76ec8f1f
content-length: 347
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>eab0f01e-596d-4e20-b127-039b76ec8f1f</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyCapacityReservation

Modifies the capacity reservation of the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 149
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyCapacityReservation
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f89cee14-9b62-4077-9521-1db17eaae015
content-length: 351
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>f89cee14-9b62-4077-9521-1db17eaae015</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyIpPools

[Application Load Balancers] Modify the IP pool associated to a load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 137
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyIpPools
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fbdc5769-2ee6-4b24-bf62-88153c3e6932
content-length: 351
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>fbdc5769-2ee6-4b24-bf62-88153c3e6932</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyListener

Replaces the specified properties of the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyListener
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3a944a2e-f5a0-40b1-aa94-2aedfb9c5063
content-length: 346
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid listener ARN</Message>
  </Error>
  <RequestId>3a944a2e-f5a0-40b1-aa94-2aedfb9c5063</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyListenerAttributes

Modifies the specified attributes of the specified listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 144
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyListenerAttributes
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bdbf4bf3-23a9-4bc0-bc20-00c2b4cc866e
content-length: 311
date: Thu, 31 Dec 2026 20:14:28 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;attributes&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>bdbf4bf3-23a9-4bc0-bc20-00c2b4cc866e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyLoadBalancerAttributes

Modifies the specified attributes of the specified Application Load Balancer, Network Load Balancer, or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 152
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyLoadBalancerAttributes
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6ae25fd4-6066-4512-b76d-82bbf6598009
content-length: 311
date: Thu, 31 Dec 2026 20:14:28 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;attributes&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>6ae25fd4-6066-4512-b76d-82bbf6598009</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyRule

Replaces the specified properties of the specified rule.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 126
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyRule
&Version=2015-12-01
&RuleArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b4ed10ef-0245-4c9f-8f81-69725bd4fbbf
content-length: 330
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>RuleNotFound</Code>
    <Message>Rule &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>b4ed10ef-0245-4c9f-8f81-69725bd4fbbf</RequestId>
</ErrorResponse>
```

`400` `RuleNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyTargetGroup

Modifies the health checks used when evaluating the health state of the targets in the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTargetGroup
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ad4e0c79-190d-48cd-b962-6d8a32ea49f4
content-length: 350
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>ad4e0c79-190d-48cd-b962-6d8a32ea49f4</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyTargetGroupAttributes

Modifies the specified attributes of the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 150
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTargetGroupAttributes
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7acd59d4-7ae9-4c2f-9134-2c859e191d7b
content-length: 311
date: Thu, 31 Dec 2026 20:14:28 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;attributes&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>7acd59d4-7ae9-4c2f-9134-2c859e191d7b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ModifyTrustStore

Update the ca certificate bundle for the specified trust store.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 209
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyTrustStore
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&CaCertificatesBundleS3Bucket=example
&CaCertificatesBundleS3Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 77281779-1809-41b0-b3ec-4b2a7116cf44
content-length: 347
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>77281779-1809-41b0-b3ec-4b2a7116cf44</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### RegisterTargets

Registers the specified targets with the specified target group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterTargets
&Version=2015-12-01
&TargetGroupArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&Targets.member.1.Id=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6f85747a-18e8-4d20-8f33-ab6140854f23
content-length: 350
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid target group ARN</Message>
  </Error>
  <RequestId>6f85747a-18e8-4d20-8f33-ab6140854f23</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RemoveListenerCertificates

Removes the specified certificate from the certificate list for the specified HTTPS or TLS listener.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 146
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveListenerCertificates
&Version=2015-12-01
&ListenerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b172741c-466c-4518-8ac6-da1601bbf026
content-length: 313
date: Thu, 31 Dec 2026 20:14:28 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;certificates&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>b172741c-466c-4518-8ac6-da1601bbf026</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RemoveTags

Removes the specified tags from the specified Elastic Load Balancing resources.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTags
&Version=2015-12-01
&ResourceArns.member.1=example
&TagKeys.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 629bb654-d225-4214-b9fe-945a1df62d59
content-length: 325
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;example&apos; in ResourceArns is not the ARN of an Elastic Load Balancing resource</Message>
  </Error>
  <RequestId>629bb654-d225-4214-b9fe-945a1df62d59</RequestId>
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
X-Amz-Date: 20261231T201428Z
Content-Length: 174
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTrustStoreRevocations
&Version=2015-12-01
&TrustStoreArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&RevocationIds.member.1=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: da7ac819-a075-4c42-b0f0-27ae45a3140d
content-length: 347
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>TrustStoreNotFound</Code>
    <Message>Trust store ARN &apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; not found</Message>
  </Error>
  <RequestId>da7ac819-a075-4c42-b0f0-27ae45a3140d</RequestId>
</ErrorResponse>
```

`400` `TrustStoreNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### SetIpAddressType

Sets the type of IP addresses used by the subnets of the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 159
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetIpAddressType
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&IpAddressType=ipv4
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1ef7a46e-24a3-4c8a-8a70-ca1749e1e585
content-length: 351
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>1ef7a46e-24a3-4c8a-8a70-ca1749e1e585</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetRulePriorities

Sets the priorities of the specified rules.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetRulePriorities
&Version=2015-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 27bfbf88-1ade-44aa-a7a5-3daae31b0982
content-length: 315
date: Thu, 31 Dec 2026 20:14:28 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;rulePriorities&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>27bfbf88-1ade-44aa-a7a5-3daae31b0982</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetSecurityGroups

Associates the specified security groups with the specified Application Load Balancer or Network Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 173
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSecurityGroups
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&SecurityGroups.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fe3f1e99-3834-4f25-a059-40c53b3f8d20
content-length: 351
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>fe3f1e99-3834-4f25-a059-40c53b3f8d20</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetSubnets

Enables the Availability Zones for the specified public subnets for the specified Application Load Balancer, Network Load Balancer or Gateway Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201428Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetSubnets
&Version=2015-12-01
&LoadBalancerArn=arn%3Aaws%3Aelasticloadbalancingv2%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5aceca5b-223d-4f99-832a-5eef0ff701fe
content-length: 351
date: Thu, 31 Dec 2026 20:14:28 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2015-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;arn:aws:elasticloadbalancingv2:us-east-1:000000000000:example/example&apos; is not a valid load balancer ARN</Message>
  </Error>
  <RequestId>5aceca5b-223d-4f99-832a-5eef0ff701fe</RequestId>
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
