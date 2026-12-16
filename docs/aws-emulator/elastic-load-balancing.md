# Elastic Load Balancing (Classic)

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `Elastic Load Balancing`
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
  --data-binary 'Action=DescribeLoadBalancers&Version=2012-06-01' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create a Classic Load Balancer, configure its health check, then delete it. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateLoadBalancer

Classic load balancers are addressed by name, not ARN. The DNS name that comes back is a local address and port the emulator opened for this load balancer.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 301
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLoadBalancer
&Version=2012-06-01
&LoadBalancerName=docs-demo-clb
&Listeners.member.1.Protocol=HTTP
&Listeners.member.1.LoadBalancerPort=80
&Listeners.member.1.InstanceProtocol=HTTP
&Listeners.member.1.InstancePort=8080
&AvailabilityZones.member.1=us-east-1a
&AvailabilityZones.member.2=us-east-1b
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 339
date: Wed, 16 Dec 2026 09:57:46 GMT

<CreateLoadBalancerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <CreateLoadBalancerResult>
    <DNSName>docs-demo-clb-1329120722.us-east-1.elb.localhost</DNSName>
  </CreateLoadBalancerResult>
  <ResponseMetadata>
    <RequestId>028a670d-18c4-4838-ab93-b0bbd18a3e81</RequestId>
  </ResponseMetadata>
</CreateLoadBalancerResponse>
```

### 2. ConfigureHealthCheck

The health check target is `PROTOCOL:PORT/path`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 227
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ConfigureHealthCheck
&Version=2012-06-01
&LoadBalancerName=docs-demo-clb
&HealthCheck.Target=HTTP%3A8080%2Fhealth
&HealthCheck.Interval=30
&HealthCheck.Timeout=5
&HealthCheck.UnhealthyThreshold=2
&HealthCheck.HealthyThreshold=3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 463
date: Wed, 16 Dec 2026 09:57:46 GMT

<ConfigureHealthCheckResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <ConfigureHealthCheckResult>
    <HealthCheck>
      <Target>HTTP:8080/health</Target>
      <Interval>30</Interval>
      <Timeout>5</Timeout>
      <UnhealthyThreshold>2</UnhealthyThreshold>
      <HealthyThreshold>3</HealthyThreshold>
    </HealthCheck>
  </ConfigureHealthCheckResult>
  <ResponseMetadata>
    <RequestId>e496daec-d0d8-473b-bfed-e2c6a4533385</RequestId>
  </ResponseMetadata>
</ConfigureHealthCheckResponse>
```

### 3. DescribeLoadBalancers

Listeners, health check and zones.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2012-06-01
&LoadBalancerNames.member.1=docs-demo-clb
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1547
date: Wed, 16 Dec 2026 09:57:46 GMT

<DescribeLoadBalancersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <DescribeLoadBalancersResult>
    <LoadBalancerDescriptions>
      <member>
        <LoadBalancerName>docs-demo-clb</LoadBalancerName>
        <DNSName>docs-demo-clb-1329120722.us-east-1.elb.localhost</DNSName>
        <CanonicalHostedZoneName>docs-demo-clb-1329120722.us-east-1.elb.localhost</CanonicalHostedZoneName>
        <CanonicalHostedZoneNameID>Z35SXDOTRQ7X7K</CanonicalHostedZoneNameID>
        <ListenerDescriptions>
          <member>
            <Listener>
              <Protocol>HTTP</Protocol>
              <LoadBalancerPort>80</LoadBalancerPort>
              <InstanceProtocol>HTTP</InstanceProtocol>
              <InstancePort>8080</InstancePort>
            </Listener>
            <PolicyNames></PolicyNames>
          </member>
        </ListenerDescriptions>
        <Policies>
          <AppCookieStickinessPolicies></AppCookieStickinessPolicies>
          <LBCookieStickinessPolicies></LBCookieStickinessPolicies>
          <OtherPolicies></OtherPolicies>
        </Policies>
        <BackendServerDescriptions></BackendServerDescriptions>
        <AvailabilityZones>
          <member>us-east-1a</member>
          <member>us-east-1b</member>
        </AvailabilityZones>
        <Subnets></Subnets>
        <Instances></Instances>
        <HealthCheck>
          <Target>HTTP:8080/health</Target>
          <Interval>30</Interval>
          <Timeout>5</Timeout>
          <UnhealthyThreshold>2</UnhealthyThreshold>
          <HealthyThreshold>3</HealthyThreshold>
        </HealthCheck>
        <SecurityGroups></SecurityGroups>
        <CreatedTime>2026-12-16T09:57:46.928386Z</CreatedTime>
        <Scheme>internet-facing</Scheme>
      </member>
    </LoadBalancerDescriptions>
  </DescribeLoadBalancersResult>
  <ResponseMetadata>
    <RequestId>b7313cc5-fb0e-4fdf-af32-e98baaed37fc</RequestId>
  </ResponseMetadata>
</DescribeLoadBalancersResponse>
```

### 4. DeleteLoadBalancer

Deletes the load balancer.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancer
&Version=2012-06-01
&LoadBalancerName=docs-demo-clb
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 272
date: Wed, 16 Dec 2026 09:57:46 GMT

<DeleteLoadBalancerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <DeleteLoadBalancerResult></DeleteLoadBalancerResult>
  <ResponseMetadata>
    <RequestId>7414d448-72b4-4e03-b24b-2ec5ab284988</RequestId>
  </ResponseMetadata>
</DeleteLoadBalancerResponse>
```

### 5. DescribeLoadBalancers

Now `LoadBalancerNotFound`.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2012-06-01
&LoadBalancerNames.member.1=docs-demo-clb
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c66051a9-f9f8-45dc-8ef1-9b0f862f8375
content-length: 306
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;docs-demo-clb&apos;</Message>
  </Error>
  <RequestId>c66051a9-f9f8-45dc-8ef1-9b0f862f8375</RequestId>
</ErrorResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 29 operations, 3 accepted the placeholder call, 4 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.595* answered `501` in 1.0.385 and were captured again on 2026-11-24.

### AddTags

Adds the specified tags to the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTags
&Version=2012-06-01
&LoadBalancerNames.member.1=example
&Tags.member.1.Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d018a2eb-9fca-42f8-95d0-39991cdc9ca2
content-length: 300
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>d018a2eb-9fca-42f8-95d0-39991cdc9ca2</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ApplySecurityGroupsToLoadBalancer

Associates one or more security groups with your load balancer in a virtual private cloud (VPC).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ApplySecurityGroupsToLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
&SecurityGroups.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 83942916-2a2e-4ebf-9e1b-208db35d91e7
content-length: 300
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>83942916-2a2e-4ebf-9e1b-208db35d91e7</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AttachLoadBalancerToSubnets

Adds one or more subnets to the set of configured subnets for the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachLoadBalancerToSubnets
&Version=2012-06-01
&LoadBalancerName=example
&Subnets.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 325af021-0306-4a23-ac26-6e4a8036f2c8
content-length: 300
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>325af021-0306-4a23-ac26-6e4a8036f2c8</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ConfigureHealthCheck

Specifies the health check settings to use when evaluating the health state of your EC2 instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 207
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ConfigureHealthCheck
&Version=2012-06-01
&LoadBalancerName=example
&HealthCheck.Target=example
&HealthCheck.Interval=5
&HealthCheck.Timeout=2
&HealthCheck.UnhealthyThreshold=2
&HealthCheck.HealthyThreshold=2
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 314c5361-3ea8-4c58-a162-cb78fa1b9538
content-length: 300
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>HealthCheck Target must begin with one of HTTP, TCP, HTTPS, SSL</Message>
  </Error>
  <RequestId>314c5361-3ea8-4c58-a162-cb78fa1b9538</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-configurehealthcheck) for a successful call.

### CreateAppCookieStickinessPolicy

Generates a stickiness policy with sticky session lifetimes that follow that of an application-generated cookie.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAppCookieStickinessPolicy
&Version=2012-06-01
&LoadBalancerName=example
&PolicyName=example
&CookieName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c3c5e009-248f-45ad-8e2b-d4a44e8f2a1a
content-length: 300
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>c3c5e009-248f-45ad-8e2b-d4a44e8f2a1a</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateLBCookieStickinessPolicy

Generates a stickiness policy with sticky session lifetimes controlled by the lifetime of the browser (user-agent) or a specified expiration period.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLBCookieStickinessPolicy
&Version=2012-06-01
&LoadBalancerName=example
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 53ab119b-0442-42c3-a87b-04dd9977ce06
content-length: 300
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>53ab119b-0442-42c3-a87b-04dd9977ce06</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateLoadBalancer

Creates a Classic Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 177
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
&Listeners.member.1.Protocol=example
&Listeners.member.1.LoadBalancerPort=1
&Listeners.member.1.InstancePort=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3fd169bf-b844-4fa7-96f8-201678c2aa2b
content-length: 299
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>at least one of AvailabilityZones or Subnets must be specified</Message>
  </Error>
  <RequestId>3fd169bf-b844-4fa7-96f8-201678c2aa2b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-createloadbalancer) for a successful call.

### CreateLoadBalancerListeners

Creates one or more listeners for the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 186
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLoadBalancerListeners
&Version=2012-06-01
&LoadBalancerName=example
&Listeners.member.1.Protocol=example
&Listeners.member.1.LoadBalancerPort=1
&Listeners.member.1.InstancePort=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a3eb8f17-939e-441f-a142-6aa620557ad6
content-length: 282
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Protocol must be one of HTTP, TCP, HTTPS, SSL</Message>
  </Error>
  <RequestId>a3eb8f17-939e-441f-a142-6aa620557ad6</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateLoadBalancerPolicy

Creates a policy with the specified attributes for the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 117
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLoadBalancerPolicy
&Version=2012-06-01
&LoadBalancerName=example
&PolicyName=example
&PolicyTypeName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 40029581-ab23-4f2a-8df2-3633a1327810
content-length: 300
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>PolicyTypeNotFound</Code>
    <Message>There is no LoadBalancerPolicyType named &apos;example&apos;</Message>
  </Error>
  <RequestId>40029581-ab23-4f2a-8df2-3633a1327810</RequestId>
</ErrorResponse>
```

`400` `PolicyTypeNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteLoadBalancer

Deletes the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 272
date: Wed, 16 Dec 2026 09:57:46 GMT

<DeleteLoadBalancerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <DeleteLoadBalancerResult></DeleteLoadBalancerResult>
  <ResponseMetadata>
    <RequestId>d06b147c-2352-4e1e-b236-7c9a9b1a75ce</RequestId>
  </ResponseMetadata>
</DeleteLoadBalancerResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#4-deleteloadbalancer) for a successful call.

### DeleteLoadBalancerListeners

Deletes the specified listeners from the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancerListeners
&Version=2012-06-01
&LoadBalancerName=example
&LoadBalancerPorts.member.1=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b3ccd79c-db31-43cf-a6e9-cb83661d9307
content-length: 300
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>b3ccd79c-db31-43cf-a6e9-cb83661d9307</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteLoadBalancerPolicy

Deletes the specified policy from the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095746Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancerPolicy
&Version=2012-06-01
&LoadBalancerName=example
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1fcbcc7b-3e40-446f-9e5a-b78eb6ca102f
content-length: 300
date: Wed, 16 Dec 2026 09:57:46 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>1fcbcc7b-3e40-446f-9e5a-b78eb6ca102f</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeregisterInstancesFromLoadBalancer

Deregisters the specified instances from the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterInstancesFromLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0a00a0d7-6498-48bd-80c0-84eb3c82238b
content-length: 309
date: Wed, 16 Dec 2026 09:57:47 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MalformedInput</Code>
    <Message>1 validation error detected: Value null at &apos;instances&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>0a00a0d7-6498-48bd-80c0-84eb3c82238b</RequestId>
</ErrorResponse>
```

`400` `MalformedInput`: the placeholder values failed the operation's input validation.

### DescribeAccountLimits

Describes the current Elastic Load Balancing resource limits for your AWS account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountLimits
&Version=2012-06-01
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 02268b7d-8a43-4c2d-b181-d72a04ede0ef
content-length: 320
date: Wed, 16 Dec 2026 09:57:47 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DescribeAccountLimits is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>02268b7d-8a43-4c2d-b181-d72a04ede0ef</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeInstanceHealth

Describes the state of the specified instances with respect to the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceHealth
&Version=2012-06-01
&LoadBalancerName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 43bd9bf5-8366-42ee-9a22-0a61d67aff3a
content-length: 300
date: Wed, 16 Dec 2026 09:57:47 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>43bd9bf5-8366-42ee-9a22-0a61d67aff3a</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeLoadBalancerAttributes

Describes the attributes for the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancerAttributes
&Version=2012-06-01
&LoadBalancerName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3d994062-6f8c-467f-9b8a-a6a634c1dd5c
content-length: 300
date: Wed, 16 Dec 2026 09:57:47 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>3d994062-6f8c-467f-9b8a-a6a634c1dd5c</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeLoadBalancerPolicies

Describes the specified policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancerPolicies
&Version=2012-06-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 39007
date: Wed, 16 Dec 2026 09:57:47 GMT

<DescribeLoadBalancerPoliciesResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <DescribeLoadBalancerPoliciesResult>
    <PolicyDescriptions>
      <member>
        <PolicyName>ELBSample-ELBSecurityPolicy-2016-08</PolicyName>
        <PolicyTypeName>SSLNegotiationPolicyType</PolicyTypeName>
        <PolicyAttributeDescriptions>
          <member>
            <AttributeName>Protocol-TLSv1</AttributeName>
            <AttributeValue>true</AttributeValue>
          </member>
          <member>
            <AttributeName>Protocol-SSLv3</AttributeName>
            <AttributeValue>false</AttributeValue>
          </member>
          <member>
            <AttributeName>Protocol-TLSv1.1</AttributeName>
            <AttributeValue>true</AttributeValue>
          </member>
          <member>
… (1463 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLoadBalancerPolicyTypes

Describes the specified load balancer policy types or all load balancer policy types.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancerPolicyTypes
&Version=2012-06-01
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 7acaed37-b017-45d0-aa73-d7aab61ccece
content-length: 330
date: Wed, 16 Dec 2026 09:57:47 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DescribeLoadBalancerPolicyTypes is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>7acaed37-b017-45d0-aa73-d7aab61ccece</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeLoadBalancers

Describes the specified the load balancers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2012-06-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 337
date: Wed, 16 Dec 2026 09:57:47 GMT

<DescribeLoadBalancersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <DescribeLoadBalancersResult>
    <LoadBalancerDescriptions></LoadBalancerDescriptions>
  </DescribeLoadBalancersResult>
  <ResponseMetadata>
    <RequestId>d47e7c4e-52e1-4fc7-a69e-09cabac17dfd</RequestId>
  </ResponseMetadata>
</DescribeLoadBalancersResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#3-describeloadbalancers) for a successful call.

### DescribeTags

Describes the tags associated with the specified load balancers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTags
&Version=2012-06-01
&LoadBalancerNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 56b65ca2-cb10-46ca-b6c4-c387ef4bd986
content-length: 300
date: Wed, 16 Dec 2026 09:57:47 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>56b65ca2-cb10-46ca-b6c4-c387ef4bd986</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DetachLoadBalancerFromSubnets

Removes the specified subnets from the set of configured subnets for the load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachLoadBalancerFromSubnets
&Version=2012-06-01
&LoadBalancerName=example
&Subnets.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b7f03b1c-3246-4500-ae4f-9bdd31c822f1
content-length: 300
date: Wed, 16 Dec 2026 09:57:47 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>b7f03b1c-3246-4500-ae4f-9bdd31c822f1</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DisableAvailabilityZonesForLoadBalancer

Removes the specified Availability Zones from the set of Availability Zones for the specified load balancer in EC2-Classic or a default VPC.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableAvailabilityZonesForLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
&AvailabilityZones.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d206bc6c-9b2d-4cb6-88e5-a83dd7416cf3
content-length: 300
date: Wed, 16 Dec 2026 09:57:47 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>d206bc6c-9b2d-4cb6-88e5-a83dd7416cf3</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableAvailabilityZonesForLoadBalancer

Adds the specified Availability Zones to the set of Availability Zones for the specified load balancer in EC2-Classic or a default VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableAvailabilityZonesForLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
&AvailabilityZones.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 651f1453-1423-493d-a224-d4f84d8fa0a2
content-length: 300
date: Wed, 16 Dec 2026 09:57:47 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>651f1453-1423-493d-a224-d4f84d8fa0a2</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyLoadBalancerAttributes

Modifies the attributes of the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyLoadBalancerAttributes
&Version=2012-06-01
&LoadBalancerName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 78dacba7-8f5a-4182-b5de-e3840037123b
content-length: 322
date: Wed, 16 Dec 2026 09:57:47 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MalformedInput</Code>
    <Message>1 validation error detected: Value null at &apos;loadBalancerAttributes&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>78dacba7-8f5a-4182-b5de-e3840037123b</RequestId>
</ErrorResponse>
```

`400` `MalformedInput`: the placeholder values failed the operation's input validation.

### RegisterInstancesWithLoadBalancer

Adds the specified instances to the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterInstancesWithLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c4add4fc-708e-4486-9ffb-efade16bbfaa
content-length: 309
date: Wed, 16 Dec 2026 09:57:47 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MalformedInput</Code>
    <Message>1 validation error detected: Value null at &apos;instances&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>c4add4fc-708e-4486-9ffb-efade16bbfaa</RequestId>
</ErrorResponse>
```

`400` `MalformedInput`: the placeholder values failed the operation's input validation.

### RemoveTags

Removes one or more tags from the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTags
&Version=2012-06-01
&LoadBalancerNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cfa86864-8c78-41fc-82d4-43b29c088c9c
content-length: 304
date: Wed, 16 Dec 2026 09:57:47 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MalformedInput</Code>
    <Message>1 validation error detected: Value null at &apos;tags&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>cfa86864-8c78-41fc-82d4-43b29c088c9c</RequestId>
</ErrorResponse>
```

`400` `MalformedInput`: the placeholder values failed the operation's input validation.

### SetLoadBalancerListenerSSLCertificate

Sets the certificate that terminates the specified listener's SSL connections.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetLoadBalancerListenerSSLCertificate
&Version=2012-06-01
&LoadBalancerName=example
&LoadBalancerPort=1
&SSLCertificateId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 18350e9f-b4e4-403e-bab2-d2db7eceb64c
content-length: 336
date: Wed, 16 Dec 2026 09:57:47 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation SetLoadBalancerListenerSSLCertificate is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>18350e9f-b4e4-403e-bab2-d2db7eceb64c</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### SetLoadBalancerPoliciesForBackendServer

Replaces the set of policies associated with the specified port on which the EC2 instance is listening with a new set of policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetLoadBalancerPoliciesForBackendServer
&Version=2012-06-01
&LoadBalancerName=example
&InstancePort=1
&PolicyNames.member.1=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: d7ef7963-3e15-4916-9c0c-81269ea1e55b
content-length: 338
date: Wed, 16 Dec 2026 09:57:47 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation SetLoadBalancerPoliciesForBackendServer is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>d7ef7963-3e15-4916-9c0c-81269ea1e55b</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### SetLoadBalancerPoliciesOfListener

Replaces the current set of policies for the specified load balancer port with the specified set of policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095747Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetLoadBalancerPoliciesOfListener
&Version=2012-06-01
&LoadBalancerName=example
&LoadBalancerPort=1
&PolicyNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3b66ee0e-9822-443b-ad6b-7c5a2f570e6b
content-length: 300
date: Wed, 16 Dec 2026 09:57:47 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>3b66ee0e-9822-443b-ad6b-7c5a2f570e6b</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/elasticloadbalancing/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with a form-encoded body: `Action` names the operation, `Version` the API version, and every input member is a flattened key such as `Tags.member.1.Key`.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Elastic Load Balancing (Classic) answers in AWS: XML wrapped in `<OperationResponse><OperationResult>`. Errors captured on this page are an XML document rooted at `<ErrorResponse>`.

### Local endpoints

Where AWS returns a regional hostname, the emulator returns a local address: the load balancer's DNS name is `127.0.0.1:<port>`, a port the emulator opened for that resource. Those addresses are local to the emulator; the [Docker setup](README.md#running-the-emulator-in-docker) publishes only port 9297, so from your machine only the API endpoint is reachable.
