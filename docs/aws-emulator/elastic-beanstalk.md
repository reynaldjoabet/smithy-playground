# AWS Elastic Beanstalk

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `Elastic Beanstalk`
- **sigv4 signing name:** `elasticbeanstalk`
- **Endpoint prefix:** `elasticbeanstalk`
- **ARN namespace:** `elasticbeanstalk`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `elasticbeanstalk`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `DescribeApplications`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:elasticbeanstalk" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-www-form-urlencoded; charset=utf-8' \
  --data-binary 'Action=DescribeApplications&Version=2010-12-01' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create an application and an environment on a platform the service lists, look at the environment's events, then terminate it and delete the application. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateApplication

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095741Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateApplication
&Version=2010-12-01
&ApplicationName=docs-demo
&Description=docs%20demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1059
date: Wed, 16 Dec 2026 09:57:41 GMT

<CreateApplicationResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <CreateApplicationResult>
    <Application xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
      <ApplicationArn>arn:aws:elasticbeanstalk:us-east-1:000000000000:application/docs-demo</ApplicationArn>
      <ApplicationName>docs-demo</ApplicationName>
      <Description>docs demo</Description>
      <DateCreated>2026-12-16T09:57:41.547Z</DateCreated>
      <DateUpdated>2026-12-16T09:57:41.547Z</DateUpdated>
      <Versions></Versions>
      <ConfigurationTemplates></ConfigurationTemplates>
      <ResourceLifecycleConfig>
        <VersionLifecycleConfig>
          <MaxCountRule>
            <Enabled>false</Enabled>
            <MaxCount>200</MaxCount>
            <DeleteSourceFromS3>false</DeleteSourceFromS3>
          </MaxCountRule>
          <MaxAgeRule>
            <Enabled>false</Enabled>
            <MaxAgeInDays>180</MaxAgeInDays>
            <DeleteSourceFromS3>false</DeleteSourceFromS3>
          </MaxAgeRule>
        </VersionLifecycleConfig>
      </ResourceLifecycleConfig>
    </Application>
  </CreateApplicationResult>
  <ResponseMetadata>
    <RequestId>3c93e2d4-e819-41e4-9bf4-9902000ed98b</RequestId>
  </ResponseMetadata>
</CreateApplicationResponse>
```

### 2. ListAvailableSolutionStacks

The platforms an environment can run on.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095741Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAvailableSolutionStacks
&Version=2010-12-01
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 10214
date: Wed, 16 Dec 2026 09:57:41 GMT

<ListAvailableSolutionStacksResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <ListAvailableSolutionStacksResult>
    <SolutionStacks>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 10</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 9</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 8</member>
      <member>64bit Windows Server 2025 v2.20.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2025 v2.20.0 running IIS 10.0</member>
      <member>64bit Windows Server 2022 v2.18.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2022 v2.18.0 running IIS 10.0</member>
      <member>64bit Windows Server 2019 v2.16.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2019 v2.16.0 running IIS 10.0</member>
      <member>64bit Windows Server 2016 v2.12.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2016 v2.12.0 running IIS 10.0</member>
      <member>64bit Amazon Linux 2023 v4.2.0 running Docker</member>
      <member>64bit Amazon Linux 2023 v4.2.0 running ECS</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running Go 1</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 25</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 21</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 17</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 11</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 8</member>
      <member>64bit Amazon Linux 2023 v6.7.0 running Node.js 24</member>
      <member>64bit Amazon Linux 2023 v6.7.0 running Node.js 22</member>
      <member>64bit Amazon Linux 2023 v4.6.0 running PHP 8.5</member>
      <member>64bit Amazon Linux 2023 v4.6.0 running PHP 8.4</member>
      <member>64bit Amazon Linux 2023 v4.6.0 running PHP 8.3</member>
      <member>64bit Amazon Linux 2023 v4.6.0 running PHP 8.2</member>
      <member>64bit Amazon Linux 2023 v4.7.0 running Python 3.14</member>
      <member>64bit Amazon Linux 2023 v4.7.0 running Python 3.13</member>
      <member>64bit Amazon Linux 2023 v4.7.0 running Python 3.12</member>
      <member>64bit Amazon Linux 2023 v4.7.0 running Python 3.11</member>
      <member>64bit Amazon Linux 2023 v3.6.0 running Ruby 4.0</member>
      <member>64bit Amazon Linux 2023 v3.6.0 running Ruby 3.4</member>
      <member>64bit Amazon Linux 2023 v3.6.0 running Ruby 3.3</member>
      <member>64bit Amazon Linux 2023 v5.4.0 running Tomcat 11 with Corretto 25</member>
      <member>64bit Amazon Linux 2023 v5.4.0 running Tomcat 11 with Corretto 21</member>
      <member>64bit Amazon Linux 2023 v5.4.0 running Tomcat 11 with Corretto 17</member>
      <member>64bit Amazon Linux 2023 v5.4.0 running Tomcat 10 with Corretto 21</member>
      <member>64bit Amazon Linux 2023 v5.4.0 running Tomcat 10 with Corretto 17</member>
      <member>64bit Amazon Linux 2023 v5.4.0 running Tomcat 9 with Corretto 17</member>
      <member>64bit Amazon Linux 2023 v5.4.0 running Tomcat 9 with Corretto 11</member>
      <member>64bit Amazon Linux 2023 v5.4.0 running Tomcat 9 with Corretto 8</member>
    </SolutionStacks>
    <SolutionStackDetails>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <SolutionStackName>64bit Amazon Linux 2023 v3.5.0 running .NET 10</SolutionStackName>
        <PermittedFileTypes>
          <member>zip</member>
        </PermittedFileTypes>
      </member>
      <member>
        <SolutionStackName>64bit Amazon Linux 2023 v3.5.0 running .NET 9</SolutionStackName>
        <PermittedFileTypes>
          <member>zip</member>
        </PermittedFileTypes>
      </member>
      <member>
        <SolutionStackName>64bit Amazon Linux 2023 v3.5.0 running .NET 8</SolutionStackName>
        <PermittedFileTypes>
… (244 more lines)
```

### 3. CreateEnvironment

Without a version, the environment runs the platform's sample application.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095741Z
Content-Length: 235
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateEnvironment
&Version=2010-12-01
&ApplicationName=docs-demo
&EnvironmentName=docs-demo-prod
&SolutionStackName=64bit%20Amazon%20Linux%202023%20v4.7.0%20running%20Python%203.14
&Tags.member.1.Key=app
&Tags.member.1.Value=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1223
date: Wed, 16 Dec 2026 09:57:41 GMT

<CreateEnvironmentResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <CreateEnvironmentResult>
    <EnvironmentName>docs-demo-prod</EnvironmentName>
    <EnvironmentId>e-f9a6fbd1e1</EnvironmentId>
    <ApplicationName>docs-demo</ApplicationName>
    <SolutionStackName>64bit Amazon Linux 2023 v4.7.0 running Python 3.14</SolutionStackName>
    <PlatformArn>arn:aws:elasticbeanstalk:us-east-1::platform/Python 3.14 running on 64bit Amazon Linux 2023/4.7.0</PlatformArn>
    <DateCreated>2026-12-16T09:57:41.561Z</DateCreated>
    <DateUpdated>2026-12-16T09:57:41.561Z</DateUpdated>
    <Status>Launching</Status>
    <AbortableOperationInProgress>false</AbortableOperationInProgress>
    <Health>Grey</Health>
    <HealthStatus>Pending</HealthStatus>
    <Tier xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
      <Name>WebServer</Name>
      <Type>Standard</Type>
      <Version>1.0</Version>
    </Tier>
    <EnvironmentLinks></EnvironmentLinks>
    <EnvironmentArn>arn:aws:elasticbeanstalk:us-east-1:000000000000:environment/docs-demo/docs-demo-prod</EnvironmentArn>
    <MinCapacityEnabled>false</MinCapacityEnabled>
    <Alerts></Alerts>
  </CreateEnvironmentResult>
  <ResponseMetadata>
    <RequestId>408b72d2-1614-46cb-aa9d-6e629f3dae4f</RequestId>
  </ResponseMetadata>
</CreateEnvironmentResponse>
```

### 4. DescribeEnvironments

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095741Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEnvironments
&Version=2010-12-01
&EnvironmentNames.member.1=docs-demo-prod
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1281
date: Wed, 16 Dec 2026 09:57:41 GMT

<DescribeEnvironmentsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeEnvironmentsResult>
    <Environments>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <EnvironmentName>docs-demo-prod</EnvironmentName>
        <EnvironmentId>e-f9a6fbd1e1</EnvironmentId>
        <ApplicationName>docs-demo</ApplicationName>
        <SolutionStackName>64bit Amazon Linux 2023 v4.7.0 running Python 3.14</SolutionStackName>
        <PlatformArn>arn:aws:elasticbeanstalk:us-east-1::platform/Python 3.14 running on 64bit Amazon Linux 2023/4.7.0</PlatformArn>
        <DateCreated>2026-12-16T09:57:41.561Z</DateCreated>
        <DateUpdated>2026-12-16T09:57:41.561Z</DateUpdated>
        <Status>Launching</Status>
        <AbortableOperationInProgress>false</AbortableOperationInProgress>
        <Health>Grey</Health>
        <HealthStatus>Pending</HealthStatus>
        <Tier>
          <Name>WebServer</Name>
          <Type>Standard</Type>
          <Version>1.0</Version>
        </Tier>
        <EnvironmentLinks></EnvironmentLinks>
        <EnvironmentArn>arn:aws:elasticbeanstalk:us-east-1:000000000000:environment/docs-demo/docs-demo-prod</EnvironmentArn>
        <MinCapacityEnabled>false</MinCapacityEnabled>
        <Alerts></Alerts>
      </member>
    </Environments>
  </DescribeEnvironmentsResult>
  <ResponseMetadata>
    <RequestId>8c450ac2-a62e-4ae0-8ae1-857eaabdadc2</RequestId>
  </ResponseMetadata>
</DescribeEnvironmentsResponse>
```

### 5. DescribeEvents

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095741Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2010-12-01
&ApplicationName=docs-demo
&MaxRecords=5
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1485
date: Wed, 16 Dec 2026 09:57:41 GMT

<DescribeEventsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeEventsResult>
    <Events>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <EventDate>2026-12-16T09:57:41.561Z</EventDate>
        <Message>createEnvironment is starting.</Message>
        <ApplicationName>docs-demo</ApplicationName>
        <EnvironmentName>docs-demo-prod</EnvironmentName>
        <PlatformArn>arn:aws:elasticbeanstalk:us-east-1::platform/Python 3.14 running on 64bit Amazon Linux 2023/4.7.0</PlatformArn>
        <RequestId>6617582e-f4a0-4d0a-9013-8ef22f8fa838</RequestId>
        <Severity>INFO</Severity>
      </member>
      <member>
        <EventDate>2026-12-16T09:57:41.547Z</EventDate>
        <Message>createApplication completed successfully.</Message>
        <ApplicationName>docs-demo</ApplicationName>
        <RequestId>f95b0c6d-a181-4b0a-82bb-0084f7737bb9</RequestId>
        <Severity>INFO</Severity>
      </member>
      <member>
        <EventDate>2026-12-16T09:57:41.547Z</EventDate>
        <Message>Created new Application: docs-demo</Message>
        <ApplicationName>docs-demo</ApplicationName>
        <RequestId>f95b0c6d-a181-4b0a-82bb-0084f7737bb9</RequestId>
        <Severity>INFO</Severity>
      </member>
      <member>
        <EventDate>2026-12-16T09:57:41.547Z</EventDate>
        <Message>createApplication is starting.</Message>
        <ApplicationName>docs-demo</ApplicationName>
        <RequestId>f95b0c6d-a181-4b0a-82bb-0084f7737bb9</RequestId>
        <Severity>INFO</Severity>
      </member>
    </Events>
  </DescribeEventsResult>
  <ResponseMetadata>
    <RequestId>08befd2b-18a7-4ac7-ba0f-ddc401f94d35</RequestId>
  </ResponseMetadata>
</DescribeEventsResponse>
```

### 6. TerminateEnvironment

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateEnvironment
&Version=2010-12-01
&EnvironmentName=docs-demo-prod
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1421
date: Wed, 16 Dec 2026 09:57:44 GMT

<TerminateEnvironmentResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <TerminateEnvironmentResult>
    <EnvironmentName>docs-demo-prod</EnvironmentName>
    <EnvironmentId>e-f9a6fbd1e1</EnvironmentId>
    <ApplicationName>docs-demo</ApplicationName>
    <SolutionStackName>64bit Amazon Linux 2023 v4.7.0 running Python 3.14</SolutionStackName>
    <PlatformArn>arn:aws:elasticbeanstalk:us-east-1::platform/Python 3.14 running on 64bit Amazon Linux 2023/4.7.0</PlatformArn>
    <EndpointURL>awseb-e-f9a6fbd1e1-stack-awsebloadbalancer-ec7f5b858a6d4.us-east-1.elb.amazonaws.com</EndpointURL>
    <CNAME>docs-demo-prod.eba-ef9a6fbd.us-east-1.elasticbeanstalk.com</CNAME>
    <DateCreated>2026-12-16T09:57:41.561Z</DateCreated>
    <DateUpdated>2026-12-16T09:57:44.612Z</DateUpdated>
    <Status>Terminating</Status>
    <AbortableOperationInProgress>false</AbortableOperationInProgress>
    <Health>Grey</Health>
    <HealthStatus>Pending</HealthStatus>
    <Tier xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
      <Name>WebServer</Name>
      <Type>Standard</Type>
      <Version>1.0</Version>
    </Tier>
    <EnvironmentLinks></EnvironmentLinks>
    <EnvironmentArn>arn:aws:elasticbeanstalk:us-east-1:000000000000:environment/docs-demo/docs-demo-prod</EnvironmentArn>
    <MinCapacityEnabled>false</MinCapacityEnabled>
    <Alerts></Alerts>
  </TerminateEnvironmentResult>
  <ResponseMetadata>
    <RequestId>ba02b0a0-af08-4409-afc6-7273e6ae1816</RequestId>
  </ResponseMetadata>
</TerminateEnvironmentResponse>
```

### 7. DeleteApplication

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteApplication
&Version=2010-12-01
&ApplicationName=docs-demo
&TerminateEnvByForce=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 265
date: Wed, 16 Dec 2026 09:57:44 GMT

<DeleteApplicationResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DeleteApplicationResult></DeleteApplicationResult>
  <ResponseMetadata>
    <RequestId>be55ed65-11c3-463f-b6a0-8ea5ffb74cbf</RequestId>
  </ResponseMetadata>
</DeleteApplicationResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 47 operations, 15 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### AbortEnvironmentUpdate

Cancels in-progress environment configuration update or application version deployment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AbortEnvironmentUpdate
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4d817a15-1630-465d-a174-83b5a328e806
content-length: 296
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>4d817a15-1630-465d-a174-83b5a328e806</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### ApplyEnvironmentManagedAction

Applies a scheduled managed action immediately.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ApplyEnvironmentManagedAction
&Version=2010-12-01
&ActionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 88e3ba42-b9cf-428d-bcaa-d4b47ffcfb3c
content-length: 292
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either EnvironmentName or EnvironmentId.</Message>
  </Error>
  <RequestId>88e3ba42-b9cf-428d-bcaa-d4b47ffcfb3c</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### AssociateEnvironmentOperationsRole

The operations role feature of Elastic Beanstalk is in beta release and is subject to change.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateEnvironmentOperationsRole
&Version=2010-12-01
&EnvironmentName=example
&OperationsRole=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2ec9eac8-8436-4e67-bbbd-99ab92cb819d
content-length: 327
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Operations role ARN &apos;example&apos; isn&apos;t valid. Specify an existing IAM role.</Message>
  </Error>
  <RequestId>2ec9eac8-8436-4e67-bbbd-99ab92cb819d</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CheckDNSAvailability

Checks if the specified CNAME is available.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CheckDNSAvailability
&Version=2010-12-01
&CNAMEPrefix=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 385
date: Wed, 16 Dec 2026 09:57:44 GMT

<CheckDNSAvailabilityResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <CheckDNSAvailabilityResult>
    <Available>true</Available>
    <FullyQualifiedCNAME>example.us-east-1.elasticbeanstalk.com</FullyQualifiedCNAME>
  </CheckDNSAvailabilityResult>
  <ResponseMetadata>
    <RequestId>f1f24ad0-753c-4760-b343-82fc3bfad5e3</RequestId>
  </ResponseMetadata>
</CheckDNSAvailabilityResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ComposeEnvironments

Create or update a group of environments that each run a separate component of a single application.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ComposeEnvironments
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6c896fa6-a6dd-4ad2-bce6-4848dda937ea
content-length: 265
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>Application could not be found</Message>
  </Error>
  <RequestId>6c896fa6-a6dd-4ad2-bce6-4848dda937ea</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateApplication

Creates an application that has one configuration template named default and no application versions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateApplication
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1019
date: Wed, 16 Dec 2026 09:57:44 GMT

<CreateApplicationResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <CreateApplicationResult>
    <Application xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
      <ApplicationArn>arn:aws:elasticbeanstalk:us-east-1:000000000000:application/example</ApplicationArn>
      <ApplicationName>example</ApplicationName>
      <DateCreated>2026-12-16T09:57:44.655Z</DateCreated>
      <DateUpdated>2026-12-16T09:57:44.655Z</DateUpdated>
      <Versions></Versions>
      <ConfigurationTemplates></ConfigurationTemplates>
      <ResourceLifecycleConfig>
        <VersionLifecycleConfig>
          <MaxCountRule>
            <Enabled>false</Enabled>
            <MaxCount>200</MaxCount>
            <DeleteSourceFromS3>false</DeleteSourceFromS3>
          </MaxCountRule>
          <MaxAgeRule>
            <Enabled>false</Enabled>
            <MaxAgeInDays>180</MaxAgeInDays>
            <DeleteSourceFromS3>false</DeleteSourceFromS3>
… (9 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateApplicationVersion

Creates an application version for the specified application.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateApplicationVersion
&Version=2010-12-01
&ApplicationName=example
&VersionLabel=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 849
date: Wed, 16 Dec 2026 09:57:44 GMT

<CreateApplicationVersionResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <CreateApplicationVersionResult>
    <ApplicationVersion xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
      <ApplicationVersionArn>arn:aws:elasticbeanstalk:us-east-1:000000000000:applicationversion/example/example</ApplicationVersionArn>
      <ApplicationName>example</ApplicationName>
      <VersionLabel>example</VersionLabel>
      <SourceBundle>
        <S3Bucket>elasticbeanstalk-us-east-1</S3Bucket>
        <S3Key>GenericSampleApplication</S3Key>
      </SourceBundle>
      <DateCreated>2026-12-16T09:57:44.662Z</DateCreated>
      <DateUpdated>2026-12-16T09:57:44.662Z</DateUpdated>
      <Status>UNPROCESSED</Status>
    </ApplicationVersion>
  </CreateApplicationVersionResult>
  <ResponseMetadata>
    <RequestId>527aefe2-fcf8-4670-a191-2ae10e41051d</RequestId>
  </ResponseMetadata>
</CreateApplicationVersionResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateConfigurationTemplate

Creates an Elastic Beanstalk configuration template, associated with a specific Elastic Beanstalk application.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateConfigurationTemplate
&Version=2010-12-01
&ApplicationName=example
&TemplateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: df67d5e9-bc59-4c19-a137-f3c49847938c
content-length: 328
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either SolutionStackName, PlatformArn, EnvironmentId or SourceConfiguration.</Message>
  </Error>
  <RequestId>df67d5e9-bc59-4c19-a137-f3c49847938c</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateEnvironment

Launches an Elastic Beanstalk environment for the specified application using the specified configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateEnvironment
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 010ec4e9-05cf-4b49-9633-6897a59b473d
content-length: 310
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either Configuration Template name or Solution Stack name.</Message>
  </Error>
  <RequestId>010ec4e9-05cf-4b49-9633-6897a59b473d</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-createenvironment) for a successful call.

### CreatePlatformVersion

Create a new version of your custom platform.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePlatformVersion
&Version=2010-12-01
&PlatformName=example
&PlatformVersion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8d02197e-912b-4832-bbf5-87788ac61995
content-length: 305
date: Wed, 16 Dec 2026 09:57:44 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Value null at &apos;platformDefinitionBundle&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>8d02197e-912b-4832-bbf5-87788ac61995</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### CreateStorageLocation

Creates a bucket in Amazon S3 to store application versions, logs, and other files used by Elastic Beanstalk environments.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStorageLocation
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 341
date: Wed, 16 Dec 2026 09:57:44 GMT

<CreateStorageLocationResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <CreateStorageLocationResult>
    <S3Bucket>elasticbeanstalk-us-east-1-000000000000</S3Bucket>
  </CreateStorageLocationResult>
  <ResponseMetadata>
    <RequestId>8215be8d-4def-4514-aaf9-a3c2130fd024</RequestId>
  </ResponseMetadata>
</CreateStorageLocationResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteApplication

Deletes the specified application along with all associated versions and configurations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteApplication
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 265
date: Wed, 16 Dec 2026 09:57:44 GMT

<DeleteApplicationResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DeleteApplicationResult></DeleteApplicationResult>
  <ResponseMetadata>
    <RequestId>02821287-637c-4953-968f-02ba3a698030</RequestId>
  </ResponseMetadata>
</DeleteApplicationResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteApplicationVersion

Deletes the specified version from the specified application.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteApplicationVersion
&Version=2010-12-01
&ApplicationName=example
&VersionLabel=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 293
date: Wed, 16 Dec 2026 09:57:44 GMT

<DeleteApplicationVersionResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DeleteApplicationVersionResult></DeleteApplicationVersionResult>
  <ResponseMetadata>
    <RequestId>53cfcc55-5b98-4b1f-89c9-d936c30e348d</RequestId>
  </ResponseMetadata>
</DeleteApplicationVersionResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteConfigurationTemplate

Deletes the specified configuration template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteConfigurationTemplate
&Version=2010-12-01
&ApplicationName=example
&TemplateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3941e9fa-ed6c-41c2-9489-7adbedb5051b
content-length: 335
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>OperationInProgressFailure</Code>
    <Message>Cannot delete configuration template example because application example is being deleted.</Message>
  </Error>
  <RequestId>3941e9fa-ed6c-41c2-9489-7adbedb5051b</RequestId>
</ErrorResponse>
```

`400` `OperationInProgressFailure`.

### DeleteEnvironmentConfiguration

Deletes the draft configuration associated with the running environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteEnvironmentConfiguration
&Version=2010-12-01
&ApplicationName=example
&EnvironmentName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d3735dbc-0625-4956-8cf6-e3dc91aced12
content-length: 303
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>No Environment found for EnvironmentName = &apos;example&apos;.</Message>
  </Error>
  <RequestId>d3735dbc-0625-4956-8cf6-e3dc91aced12</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeletePlatformVersion

Deletes the specified version of a custom platform.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePlatformVersion
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2b3d502e-7889-4ddc-ac62-4f65acecd61a
content-length: 270
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify a PlatformArn.</Message>
  </Error>
  <RequestId>2b3d502e-7889-4ddc-ac62-4f65acecd61a</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### DescribeAccountAttributes

Returns attributes related to Elastic Beanstalk that are associated with the calling Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountAttributes
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 786
date: Wed, 16 Dec 2026 09:57:44 GMT

<DescribeAccountAttributesResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeAccountAttributesResult>
    <ResourceQuotas xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
      <ApplicationQuota>
        <Maximum>75</Maximum>
      </ApplicationQuota>
      <ApplicationVersionQuota>
        <Maximum>1000</Maximum>
      </ApplicationVersionQuota>
      <EnvironmentQuota>
        <Maximum>200</Maximum>
      </EnvironmentQuota>
      <ConfigurationTemplateQuota>
        <Maximum>300</Maximum>
      </ConfigurationTemplateQuota>
      <CustomPlatformQuota>
        <Maximum>50</Maximum>
      </CustomPlatformQuota>
      <HealthGroupQuota>
        <Maximum>200</Maximum>
… (7 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeApplicationVersions

Retrieve a list of application versions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeApplicationVersions
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 348
date: Wed, 16 Dec 2026 09:57:44 GMT

<DescribeApplicationVersionsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeApplicationVersionsResult>
    <ApplicationVersions></ApplicationVersions>
  </DescribeApplicationVersionsResult>
  <ResponseMetadata>
    <RequestId>5d8aa2df-54e4-4c95-8a9a-a8a17dcaf5d2</RequestId>
  </ResponseMetadata>
</DescribeApplicationVersionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeApplications

Returns the descriptions of existing applications.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeApplications
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1771
date: Wed, 16 Dec 2026 09:57:44 GMT

<DescribeApplicationsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeApplicationsResult>
    <Applications>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <ApplicationArn>arn:aws:elasticbeanstalk:us-east-1:000000000000:application/docs-demo</ApplicationArn>
        <ApplicationName>docs-demo</ApplicationName>
        <Description>docs demo</Description>
        <DateCreated>2026-12-16T09:57:41.547Z</DateCreated>
        <DateUpdated>2026-12-16T09:57:41.547Z</DateUpdated>
        <Versions></Versions>
        <ConfigurationTemplates></ConfigurationTemplates>
        <ResourceLifecycleConfig>
          <VersionLifecycleConfig>
            <MaxCountRule>
              <Enabled>false</Enabled>
              <MaxCount>200</MaxCount>
              <DeleteSourceFromS3>false</DeleteSourceFromS3>
            </MaxCountRule>
            <MaxAgeRule>
              <Enabled>false</Enabled>
… (34 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeConfigurationOptions

Describes the configuration options that are used in a particular configuration template or environment, or that a specified solution stack defines.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeConfigurationOptions
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c5f3d309-8cf0-4eed-89e1-34fa68ec1f7d
content-length: 336
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either a TemplateName, an EnvironmentName, a SolutionStackName or a PlatformArn.</Message>
  </Error>
  <RequestId>c5f3d309-8cf0-4eed-89e1-34fa68ec1f7d</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### DescribeConfigurationSettings

Returns a description of the settings for the specified configuration set, that is, either a configuration template or the configuration set associated with a running environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeConfigurationSettings
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b5d3bac0-4987-4dbd-a8db-4fbc70b60b25
content-length: 300
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either a TemplateName or an EnvironmentName.</Message>
  </Error>
  <RequestId>b5d3bac0-4987-4dbd-a8db-4fbc70b60b25</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### DescribeEnvironmentHealth

Returns information about the overall health of the specified environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEnvironmentHealth
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bf5f6f8c-c09b-47c1-9f3c-104436d832c1
content-length: 292
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either EnvironmentName or EnvironmentId.</Message>
  </Error>
  <RequestId>bf5f6f8c-c09b-47c1-9f3c-104436d832c1</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DescribeEnvironmentManagedActionHistory

Lists an environment's completed and failed managed actions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEnvironmentManagedActionHistory
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2b5a2776-dbd2-4d4f-a3d9-1164fbe2e515
content-length: 292
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either EnvironmentName or EnvironmentId.</Message>
  </Error>
  <RequestId>2b5a2776-dbd2-4d4f-a3d9-1164fbe2e515</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DescribeEnvironmentManagedActions

Lists an environment's upcoming and in-progress managed actions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEnvironmentManagedActions
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8943fc22-e2c8-43ea-9d42-b9a3f3082478
content-length: 292
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either EnvironmentName or EnvironmentId.</Message>
  </Error>
  <RequestId>8943fc22-e2c8-43ea-9d42-b9a3f3082478</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DescribeEnvironmentResources

Returns Amazon Web Services resources for this environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEnvironmentResources
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4e182877-4b1f-4a71-9569-d4117f5476a0
content-length: 296
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>4e182877-4b1f-4a71-9569-d4117f5476a0</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### DescribeEnvironments

Returns descriptions for existing environments.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEnvironments
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1467
date: Wed, 16 Dec 2026 09:57:44 GMT

<DescribeEnvironmentsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeEnvironmentsResult>
    <Environments>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <EnvironmentName>docs-demo-prod</EnvironmentName>
        <EnvironmentId>e-f9a6fbd1e1</EnvironmentId>
        <ApplicationName>docs-demo</ApplicationName>
        <SolutionStackName>64bit Amazon Linux 2023 v4.7.0 running Python 3.14</SolutionStackName>
        <PlatformArn>arn:aws:elasticbeanstalk:us-east-1::platform/Python 3.14 running on 64bit Amazon Linux 2023/4.7.0</PlatformArn>
        <EndpointURL>awseb-e-f9a6fbd1e1-stack-awsebloadbalancer-ec7f5b858a6d4.us-east-1.elb.amazonaws.com</EndpointURL>
        <CNAME>docs-demo-prod.eba-ef9a6fbd.us-east-1.elasticbeanstalk.com</CNAME>
        <DateCreated>2026-12-16T09:57:41.561Z</DateCreated>
        <DateUpdated>2026-12-16T09:57:44.612Z</DateUpdated>
        <Status>Terminating</Status>
        <AbortableOperationInProgress>false</AbortableOperationInProgress>
        <Health>Grey</Health>
        <HealthStatus>Pending</HealthStatus>
        <Tier>
          <Name>WebServer</Name>
          <Type>Standard</Type>
… (13 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeEvents

Returns list of event descriptions matching criteria up to the last 6 weeks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 4405
date: Wed, 16 Dec 2026 09:57:44 GMT

<DescribeEventsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeEventsResult>
    <Events>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <EventDate>2026-12-16T09:57:44.721Z</EventDate>
        <Message>deleteApplication is starting.</Message>
        <ApplicationName>example</ApplicationName>
        <RequestId>5d6cd23f-af7d-4879-abe2-d13f0986fdcc</RequestId>
        <Severity>INFO</Severity>
      </member>
      <member>
        <EventDate>2026-12-16T09:57:44.663Z</EventDate>
        <Message>createApplicationVersion completed successfully.</Message>
        <ApplicationName>example</ApplicationName>
        <VersionLabel>example</VersionLabel>
        <RequestId>e84446b7-c36d-4e0a-91e9-138c1afd11cd</RequestId>
        <Severity>INFO</Severity>
      </member>
      <member>
        <EventDate>2026-12-16T09:57:44.663Z</EventDate>
… (96 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstancesHealth

Retrieves detailed information about the health of instances in your Elastic Beanstalk environments.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstancesHealth
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 989e7cbf-a555-484f-bad0-3a3aee71d7f1
content-length: 292
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either EnvironmentName or EnvironmentId.</Message>
  </Error>
  <RequestId>989e7cbf-a555-484f-bad0-3a3aee71d7f1</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DescribePlatformVersion

Describes a platform version.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePlatformVersion
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c5a6b0da-73cb-4405-8e49-5ad7c4897e85
content-length: 270
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify a PlatformArn.</Message>
  </Error>
  <RequestId>c5a6b0da-73cb-4405-8e49-5ad7c4897e85</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### DisassociateEnvironmentOperationsRole

The operations role feature of Elastic Beanstalk is in beta release and is subject to change.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateEnvironmentOperationsRole
&Version=2010-12-01
&EnvironmentName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7c0d0438-625d-4de0-98c3-b708a9d4a467
content-length: 303
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>No Environment found for EnvironmentName = &apos;example&apos;.</Message>
  </Error>
  <RequestId>7c0d0438-625d-4de0-98c3-b708a9d4a467</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ListAvailableSolutionStacks

Returns a list of the available solution stack names, with the public version first and then in reverse chronological order.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAvailableSolutionStacks
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 10214
date: Wed, 16 Dec 2026 09:57:44 GMT

<ListAvailableSolutionStacksResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <ListAvailableSolutionStacksResult>
    <SolutionStacks>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 10</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 9</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 8</member>
      <member>64bit Windows Server 2025 v2.20.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2025 v2.20.0 running IIS 10.0</member>
      <member>64bit Windows Server 2022 v2.18.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2022 v2.18.0 running IIS 10.0</member>
      <member>64bit Windows Server 2019 v2.16.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2019 v2.16.0 running IIS 10.0</member>
      <member>64bit Windows Server 2016 v2.12.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2016 v2.12.0 running IIS 10.0</member>
      <member>64bit Amazon Linux 2023 v4.2.0 running Docker</member>
      <member>64bit Amazon Linux 2023 v4.2.0 running ECS</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running Go 1</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 25</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 21</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 17</member>
… (284 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListPlatformBranches

Lists the platform branches available for your account in an Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPlatformBranches
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 47807
date: Wed, 16 Dec 2026 09:57:44 GMT

<ListPlatformBranchesResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <ListPlatformBranchesResult>
    <PlatformBranchSummaryList>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <PlatformName>.NET Core on Linux</PlatformName>
        <BranchName>.NET 10 running on 64bit Amazon Linux 2023</BranchName>
        <LifecycleState>Supported</LifecycleState>
        <BranchOrder>11300</BranchOrder>
        <SupportedTierList>
          <member>WebServer/Standard</member>
          <member>Worker/SQS/HTTP</member>
        </SupportedTierList>
      </member>
      <member>
        <PlatformName>.NET Core on Linux</PlatformName>
        <BranchName>.NET 9 running on 64bit Amazon Linux 2023</BranchName>
        <LifecycleState>Supported</LifecycleState>
        <BranchOrder>11200</BranchOrder>
        <SupportedTierList>
          <member>WebServer/Standard</member>
… (1556 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListPlatformVersions

Lists the platform versions available for your account in an Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPlatformVersions
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 71745
date: Wed, 16 Dec 2026 09:57:44 GMT

<ListPlatformVersionsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <ListPlatformVersionsResult>
    <PlatformSummaryList>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <PlatformArn>arn:aws:elasticbeanstalk:us-east-1::platform/.NET 10 running on 64bit Amazon Linux 2023/3.5.0</PlatformArn>
        <PlatformOwner>AWSElasticBeanstalk</PlatformOwner>
        <PlatformStatus>Ready</PlatformStatus>
        <PlatformCategory>.NET Core</PlatformCategory>
        <OperatingSystemName>Amazon Linux</OperatingSystemName>
        <OperatingSystemVersion>2023</OperatingSystemVersion>
        <SupportedTierList>
          <member>WebServer/Standard</member>
          <member>Worker/SQS/HTTP</member>
        </SupportedTierList>
        <SupportedAddonList>
          <member>Log/CloudWatch</member>
          <member>Log/S3</member>
          <member>Monitoring/Healthd</member>
          <member>WorkerDaemon/SQSD</member>
        </SupportedAddonList>
… (1717 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Return the tags applied to an Elastic Beanstalk resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTagsForResource
&Version=2010-12-01
&ResourceArn=arn%3Aaws%3Aelasticbeanstalk%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 61dea299-4e0e-4771-843c-89cc40fe12d3
content-length: 388
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ResourceTypeNotSupportedException</Code>
    <Message>Tags aren&apos;t supported for the resource type of the ARN &apos;arn:aws:elasticbeanstalk:us-east-1:000000000000:example/example&apos;.</Message>
  </Error>
  <RequestId>61dea299-4e0e-4771-843c-89cc40fe12d3</RequestId>
</ErrorResponse>
```

`400` `ResourceTypeNotSupportedException`.

### RebuildEnvironment

Deletes and recreates all of the Amazon Web Services resources (for example: the Auto Scaling group, load balancer, etc.) for a specified environment and forces a restart.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebuildEnvironment
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bb731686-a8bf-468c-9037-8da0169e997d
content-length: 296
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>bb731686-a8bf-468c-9037-8da0169e997d</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### RequestEnvironmentInfo

Initiates a request to compile the specified type of information of the deployed environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RequestEnvironmentInfo
&Version=2010-12-01
&InfoType=tail
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 954bece3-9d1d-4976-a928-09eab7f3a9bd
content-length: 296
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>954bece3-9d1d-4976-a928-09eab7f3a9bd</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### RestartAppServer

Causes the environment to restart the application container server running on each Amazon EC2 instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestartAppServer
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b19ba147-7a74-423a-8a5b-df02693248b2
content-length: 296
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>b19ba147-7a74-423a-8a5b-df02693248b2</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### RetrieveEnvironmentInfo

Retrieves the compiled information from a RequestEnvironmentInfo request.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RetrieveEnvironmentInfo
&Version=2010-12-01
&InfoType=tail
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4f1a89e6-466d-4b0f-b743-d9e30e36854b
content-length: 296
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>4f1a89e6-466d-4b0f-b743-d9e30e36854b</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### SwapEnvironmentCNAMEs

Swaps the CNAMEs of two environments.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SwapEnvironmentCNAMEs
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 074b9e86-baa8-4615-835f-068bae8bda77
content-length: 308
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either SourceEnvironmentId or SourceEnvironmentName.</Message>
  </Error>
  <RequestId>074b9e86-baa8-4615-835f-068bae8bda77</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### TerminateEnvironment

Terminates the specified environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateEnvironment
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: db815b13-840e-452c-b299-b640f39b9dce
content-length: 296
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>db815b13-840e-452c-b299-b640f39b9dce</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-terminateenvironment) for a successful call.

### UpdateApplication

Updates the specified application to have the specified properties.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateApplication
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1019
date: Wed, 16 Dec 2026 09:57:44 GMT

<UpdateApplicationResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <UpdateApplicationResult>
    <Application xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
      <ApplicationArn>arn:aws:elasticbeanstalk:us-east-1:000000000000:application/example</ApplicationArn>
      <ApplicationName>example</ApplicationName>
      <DateCreated>2026-12-16T09:57:44.655Z</DateCreated>
      <DateUpdated>2026-12-16T09:57:44.655Z</DateUpdated>
      <Versions></Versions>
      <ConfigurationTemplates></ConfigurationTemplates>
      <ResourceLifecycleConfig>
        <VersionLifecycleConfig>
          <MaxCountRule>
            <Enabled>false</Enabled>
            <MaxCount>200</MaxCount>
            <DeleteSourceFromS3>false</DeleteSourceFromS3>
          </MaxCountRule>
          <MaxAgeRule>
            <Enabled>false</Enabled>
            <MaxAgeInDays>180</MaxAgeInDays>
            <DeleteSourceFromS3>false</DeleteSourceFromS3>
… (9 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### UpdateApplicationResourceLifecycle

Modifies lifecycle settings for an application.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateApplicationResourceLifecycle
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1b800ecb-d861-471d-a9c2-7109f7d7c239
content-length: 304
date: Wed, 16 Dec 2026 09:57:44 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Value null at &apos;resourceLifecycleConfig&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>1b800ecb-d861-471d-a9c2-7109f7d7c239</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### UpdateApplicationVersion

Updates the specified application version to have the specified properties.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateApplicationVersion
&Version=2010-12-01
&ApplicationName=example
&VersionLabel=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0763f86c-6e76-441a-900a-088c2abdf876
content-length: 335
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Application version with label &apos;example&apos; not found in application &apos;example&apos;</Message>
  </Error>
  <RequestId>0763f86c-6e76-441a-900a-088c2abdf876</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### UpdateConfigurationTemplate

Updates the specified configuration template to have the specified properties or configuration option values.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateConfigurationTemplate
&Version=2010-12-01
&ApplicationName=example
&TemplateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ed981fcc-9615-44d1-aea7-390edd19f65d
content-length: 306
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>No Configuration Template named &apos;example/example&apos; found.</Message>
  </Error>
  <RequestId>ed981fcc-9615-44d1-aea7-390edd19f65d</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### UpdateEnvironment

Updates the environment description, deploys a new application version, updates the configuration settings to an entirely new configuration template, or updates select configuration option values in the running environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateEnvironment
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 32eda2cd-4168-4fd5-a133-eac45f6a2bae
content-length: 296
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>32eda2cd-4168-4fd5-a133-eac45f6a2bae</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### UpdateTagsForResource

Update the list of tags applied to an Elastic Beanstalk resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateTagsForResource
&Version=2010-12-01
&ResourceArn=arn%3Aaws%3Aelasticbeanstalk%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ca541a1c-c75b-4b62-bbf2-b01f6a5c6ea3
content-length: 285
date: Wed, 16 Dec 2026 09:57:44 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>Specify at least one of TagsToAdd or TagsToRemove.</Message>
  </Error>
  <RequestId>ca541a1c-c75b-4b62-bbf2-b01f6a5c6ea3</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ValidateConfigurationSettings

Takes a set of configuration settings and either a configuration template or environment, and determines whether those values are valid.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095744Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ValidateConfigurationSettings
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 84c0422d-cb41-4403-8ae6-82c625e59f5e
content-length: 295
date: Wed, 16 Dec 2026 09:57:44 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Value null at &apos;optionSettings&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>84c0422d-cb41-4403-8ae6-82c625e59f5e</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.
