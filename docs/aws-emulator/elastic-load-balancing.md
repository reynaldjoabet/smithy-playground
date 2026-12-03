# Elastic Load Balancing (Classic)

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `Elastic Load Balancing`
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
X-Amz-Date: 20261203T155702Z
Content-Length: 301
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
content-length: 306
date: Thu, 03 Dec 2026 15:57:02 GMT

<CreateLoadBalancerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <CreateLoadBalancerResult>
    <DNSName>127.0.0.1:40087</DNSName>
  </CreateLoadBalancerResult>
  <ResponseMetadata>
    <RequestId>bd561b7d-d081-4982-b832-6b559c23549e</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 227
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
content-length: 529
date: Thu, 03 Dec 2026 15:57:02 GMT

<ConfigureHealthCheckResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <ConfigureHealthCheckResult>
    <HealthCheck xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
      <Target>HTTP:8080/health</Target>
      <Interval>30</Interval>
      <Timeout>5</Timeout>
      <UnhealthyThreshold>2</UnhealthyThreshold>
      <HealthyThreshold>3</HealthyThreshold>
    </HealthCheck>
  </ConfigureHealthCheckResult>
  <ResponseMetadata>
    <RequestId>31ffd2ee-bb96-4558-b994-617456b3cb7b</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2012-06-01
&LoadBalancerNames.member.1=docs-demo-clb
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1547
date: Thu, 03 Dec 2026 15:57:02 GMT

<DescribeLoadBalancersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <DescribeLoadBalancersResult>
    <LoadBalancerDescriptions>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
        <LoadBalancerName>docs-demo-clb</LoadBalancerName>
        <DNSName>127.0.0.1:40087</DNSName>
        <CanonicalHostedZoneName>127.0.0.1:40087</CanonicalHostedZoneName>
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
        <CreatedTime>2026-12-03T15:57:02.943952Z</CreatedTime>
        <Scheme>internet-facing</Scheme>
      </member>
    </LoadBalancerDescriptions>
  </DescribeLoadBalancersResult>
  <ResponseMetadata>
    <RequestId>ea147dbc-baff-441b-8f23-b4e563e64eeb</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancer
&Version=2012-06-01
&LoadBalancerName=docs-demo-clb
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 272
date: Thu, 03 Dec 2026 15:57:02 GMT

<DeleteLoadBalancerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <DeleteLoadBalancerResult></DeleteLoadBalancerResult>
  <ResponseMetadata>
    <RequestId>7f014705-49b8-4631-b771-e470cf1bed56</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2012-06-01
&LoadBalancerNames.member.1=docs-demo-clb
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a4b6d30b-7a4f-445d-8994-a44e904be2e7
content-length: 306
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;docs-demo-clb&apos;</Message>
  </Error>
  <RequestId>a4b6d30b-7a4f-445d-8994-a44e904be2e7</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AddTags
&Version=2012-06-01
&LoadBalancerNames.member.1=example
&Tags.member.1.Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ac9dabd0-d267-4ce3-bf6e-829483261ba0
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>ac9dabd0-d267-4ce3-bf6e-829483261ba0</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ApplySecurityGroupsToLoadBalancer

Associates one or more security groups with your load balancer in a virtual private cloud (VPC).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ApplySecurityGroupsToLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
&SecurityGroups.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: da0f80b7-f6b7-4918-9e8f-1ed171485955
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>da0f80b7-f6b7-4918-9e8f-1ed171485955</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### AttachLoadBalancerToSubnets

Adds one or more subnets to the set of configured subnets for the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 103
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachLoadBalancerToSubnets
&Version=2012-06-01
&LoadBalancerName=example
&Subnets.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cdfc38cb-fb0f-407b-8592-8ad42d449195
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>cdfc38cb-fb0f-407b-8592-8ad42d449195</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ConfigureHealthCheck

Specifies the health check settings to use when evaluating the health state of your EC2 instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 207
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: d5dd9134-2fa0-4f57-b07c-6d262bfdb07b
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>HealthCheck Target must begin with one of HTTP, TCP, HTTPS, SSL</Message>
  </Error>
  <RequestId>d5dd9134-2fa0-4f57-b07c-6d262bfdb07b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-configurehealthcheck) for a successful call.

### CreateAppCookieStickinessPolicy

Generates a stickiness policy with sticky session lifetimes that follow that of an application-generated cookie.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 120
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAppCookieStickinessPolicy
&Version=2012-06-01
&LoadBalancerName=example
&PolicyName=example
&CookieName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b077f643-469d-49b8-bed6-23bf65227eb5
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>b077f643-469d-49b8-bed6-23bf65227eb5</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateLBCookieStickinessPolicy

Generates a stickiness policy with sticky session lifetimes controlled by the lifetime of the browser (user-agent) or a specified expiration period.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLBCookieStickinessPolicy
&Version=2012-06-01
&LoadBalancerName=example
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3cbc6343-5ebb-4fa3-90d5-34c110ee4afb
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>3cbc6343-5ebb-4fa3-90d5-34c110ee4afb</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### CreateLoadBalancer

Creates a Classic Load Balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 177
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 194aae0b-3e00-4719-9760-0d7835062776
content-length: 299
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>at least one of AvailabilityZones or Subnets must be specified</Message>
  </Error>
  <RequestId>194aae0b-3e00-4719-9760-0d7835062776</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-createloadbalancer) for a successful call.

### CreateLoadBalancerListeners

Creates one or more listeners for the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 186
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 9c1a18ac-1f0a-4d28-8538-07cc8b95f901
content-length: 282
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Protocol must be one of HTTP, TCP, HTTPS, SSL</Message>
  </Error>
  <RequestId>9c1a18ac-1f0a-4d28-8538-07cc8b95f901</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateLoadBalancerPolicy

Creates a policy with the specified attributes for the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 117
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLoadBalancerPolicy
&Version=2012-06-01
&LoadBalancerName=example
&PolicyName=example
&PolicyTypeName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 40d2d1b0-c9fa-4caf-89ce-f1e431baf22d
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>PolicyTypeNotFound</Code>
    <Message>There is no LoadBalancerPolicyType named &apos;example&apos;</Message>
  </Error>
  <RequestId>40d2d1b0-c9fa-4caf-89ce-f1e431baf22d</RequestId>
</ErrorResponse>
```

`400` `PolicyTypeNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteLoadBalancer

Deletes the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 272
date: Thu, 03 Dec 2026 15:57:02 GMT

<DeleteLoadBalancerResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <DeleteLoadBalancerResult></DeleteLoadBalancerResult>
  <ResponseMetadata>
    <RequestId>a3675216-c97e-4c93-9250-769e29765373</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancerListeners
&Version=2012-06-01
&LoadBalancerName=example
&LoadBalancerPorts.member.1=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 80af88be-706d-4d7a-ae07-b185906c39ed
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>80af88be-706d-4d7a-ae07-b185906c39ed</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeleteLoadBalancerPolicy

Deletes the specified policy from the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLoadBalancerPolicy
&Version=2012-06-01
&LoadBalancerName=example
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1a0f4990-5dda-4359-ad0e-e1501a1f58c3
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>1a0f4990-5dda-4359-ad0e-e1501a1f58c3</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DeregisterInstancesFromLoadBalancer

Deregisters the specified instances from the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 86
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterInstancesFromLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c0627181-d77c-4c17-ae69-abaa99009a55
content-length: 309
date: Thu, 03 Dec 2026 15:57:02 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MalformedInput</Code>
    <Message>1 validation error detected: Value null at &apos;instances&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>c0627181-d77c-4c17-ae69-abaa99009a55</RequestId>
</ErrorResponse>
```

`400` `MalformedInput`: the placeholder values failed the operation's input validation.

### DescribeAccountLimits

Describes the current Elastic Load Balancing resource limits for your AWS account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountLimits
&Version=2012-06-01
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: f568ae04-8a71-4867-8504-bf77ec3dc7c7
content-length: 320
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DescribeAccountLimits is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>f568ae04-8a71-4867-8504-bf77ec3dc7c7</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeInstanceHealth

Describes the state of the specified instances with respect to the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceHealth
&Version=2012-06-01
&LoadBalancerName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 98fcd012-4f36-4382-b79c-523f8fd3e3b5
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>98fcd012-4f36-4382-b79c-523f8fd3e3b5</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeLoadBalancerAttributes

Describes the attributes for the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancerAttributes
&Version=2012-06-01
&LoadBalancerName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1f6b108e-bb91-402f-9d09-f11f72036447
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>1f6b108e-bb91-402f-9d09-f11f72036447</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeLoadBalancerPolicies

Describes the specified policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancerPolicies
&Version=2012-06-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 39073
date: Thu, 03 Dec 2026 15:57:02 GMT

<DescribeLoadBalancerPoliciesResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <DescribeLoadBalancerPoliciesResult>
    <PolicyDescriptions>
      <member xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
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
X-Amz-Date: 20261203T155702Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancerPolicyTypes
&Version=2012-06-01
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 7baa7f34-3453-4744-baba-40141486e759
content-length: 330
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DescribeLoadBalancerPolicyTypes is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>7baa7f34-3453-4744-baba-40141486e759</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeLoadBalancers

Describes the specified the load balancers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2012-06-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 337
date: Thu, 03 Dec 2026 15:57:02 GMT

<DescribeLoadBalancersResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <DescribeLoadBalancersResult>
    <LoadBalancerDescriptions></LoadBalancerDescriptions>
  </DescribeLoadBalancersResult>
  <ResponseMetadata>
    <RequestId>8ed4e2f6-c126-469b-960f-d29b2095534c</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 73
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTags
&Version=2012-06-01
&LoadBalancerNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 64d37116-1049-4c36-a418-abbef542afbe
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>64d37116-1049-4c36-a418-abbef542afbe</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DetachLoadBalancerFromSubnets

Removes the specified subnets from the set of configured subnets for the load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachLoadBalancerFromSubnets
&Version=2012-06-01
&LoadBalancerName=example
&Subnets.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 99eaab37-ecd7-4839-b4de-55fcee0c104a
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>99eaab37-ecd7-4839-b4de-55fcee0c104a</RequestId>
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
X-Amz-Date: 20261203T155702Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableAvailabilityZonesForLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
&AvailabilityZones.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5d8bf04e-65a2-4e44-8049-005c9d937fa3
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>5d8bf04e-65a2-4e44-8049-005c9d937fa3</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EnableAvailabilityZonesForLoadBalancer

Adds the specified Availability Zones to the set of Availability Zones for the specified load balancer in EC2-Classic or a default VPC.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 124
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableAvailabilityZonesForLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
&AvailabilityZones.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 354cd968-2b2b-433b-843f-eb0f5551be49
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>354cd968-2b2b-433b-843f-eb0f5551be49</RequestId>
</ErrorResponse>
```

`400` `LoadBalancerNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ModifyLoadBalancerAttributes

Modifies the attributes of the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ModifyLoadBalancerAttributes
&Version=2012-06-01
&LoadBalancerName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 23ec0959-655e-4624-9c58-53ce6a4f58f4
content-length: 322
date: Thu, 03 Dec 2026 15:57:02 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MalformedInput</Code>
    <Message>1 validation error detected: Value null at &apos;loadBalancerAttributes&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>23ec0959-655e-4624-9c58-53ce6a4f58f4</RequestId>
</ErrorResponse>
```

`400` `MalformedInput`: the placeholder values failed the operation's input validation.

### RegisterInstancesWithLoadBalancer

Adds the specified instances to the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterInstancesWithLoadBalancer
&Version=2012-06-01
&LoadBalancerName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 79c2c803-3540-4ff8-bf07-b4416540d2ae
content-length: 309
date: Thu, 03 Dec 2026 15:57:02 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MalformedInput</Code>
    <Message>1 validation error detected: Value null at &apos;instances&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>79c2c803-3540-4ff8-bf07-b4416540d2ae</RequestId>
</ErrorResponse>
```

`400` `MalformedInput`: the placeholder values failed the operation's input validation.

### RemoveTags

Removes one or more tags from the specified load balancer.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveTags
&Version=2012-06-01
&LoadBalancerNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 34a419d9-4049-4d1a-b31a-9507d759b4a8
content-length: 304
date: Thu, 03 Dec 2026 15:57:02 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MalformedInput</Code>
    <Message>1 validation error detected: Value null at &apos;tags&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>34a419d9-4049-4d1a-b31a-9507d759b4a8</RequestId>
</ErrorResponse>
```

`400` `MalformedInput`: the placeholder values failed the operation's input validation.

### SetLoadBalancerListenerSSLCertificate

Sets the certificate that terminates the specified listener's SSL connections.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetLoadBalancerListenerSSLCertificate
&Version=2012-06-01
&LoadBalancerName=example
&LoadBalancerPort=1
&SSLCertificateId=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: e953cce1-1173-4191-bf48-42ac5f872277
content-length: 336
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation SetLoadBalancerListenerSSLCertificate is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>e953cce1-1173-4191-bf48-42ac5f872277</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### SetLoadBalancerPoliciesForBackendServer

Replaces the set of policies associated with the specified port on which the EC2 instance is listening with a new set of policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetLoadBalancerPoliciesForBackendServer
&Version=2012-06-01
&LoadBalancerName=example
&InstancePort=1
&PolicyNames.member.1=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: e3ec9a1c-d5ae-4d34-b858-17915f7dd89c
content-length: 338
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation SetLoadBalancerPoliciesForBackendServer is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>e3ec9a1c-d5ae-4d34-b858-17915f7dd89c</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### SetLoadBalancerPoliciesOfListener

Replaces the current set of policies for the specified load balancer port with the specified set of policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155702Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/elasticloadbalancing/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetLoadBalancerPoliciesOfListener
&Version=2012-06-01
&LoadBalancerName=example
&LoadBalancerPort=1
&PolicyNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 73f6e071-33a4-4127-a249-a6cfbd508b9b
content-length: 300
date: Thu, 03 Dec 2026 15:57:02 GMT

<ErrorResponse xmlns="http://elasticloadbalancing.amazonaws.com/doc/2012-06-01/">
  <Error>
    <Type>Sender</Type>
    <Code>LoadBalancerNotFound</Code>
    <Message>There is no ACTIVE Load Balancer named &apos;example&apos;</Message>
  </Error>
  <RequestId>73f6e071-33a4-4127-a249-a6cfbd508b9b</RequestId>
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
