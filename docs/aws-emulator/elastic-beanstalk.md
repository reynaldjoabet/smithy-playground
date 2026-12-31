# AWS Elastic Beanstalk

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `Elastic Beanstalk`
- **sigv4 signing name:** `elasticbeanstalk`
- **Endpoint prefix:** `elasticbeanstalk`
- **ARN namespace:** `elasticbeanstalk`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `elasticbeanstalk`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261231T201424Z
Content-Length: 93
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 31 Dec 2026 20:14:24 GMT

<CreateApplicationResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <CreateApplicationResult>
    <Application xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
      <ApplicationArn>arn:aws:elasticbeanstalk:us-east-1:000000000000:application/docs-demo</ApplicationArn>
      <ApplicationName>docs-demo</ApplicationName>
      <Description>docs demo</Description>
      <DateCreated>2026-12-31T20:14:24.339Z</DateCreated>
      <DateUpdated>2026-12-31T20:14:24.339Z</DateUpdated>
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
    <RequestId>9d4d9797-0d3c-4b81-9a25-9f019900b80a</RequestId>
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
X-Amz-Date: 20261231T201424Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAvailableSolutionStacks
&Version=2010-12-01
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 10654
date: Thu, 31 Dec 2026 20:14:24 GMT

<ListAvailableSolutionStacksResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <ListAvailableSolutionStacksResult>
    <SolutionStacks>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 11</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 10</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 9</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 8</member>
      <member>64bit Windows Server 2025 v2.20.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2025 v2.20.0 running IIS 10.0</member>
      <member>64bit Windows Server 2022 v2.18.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2022 v2.18.0 running IIS 10.0</member>
      <member>64bit Windows Server 2019 v2.16.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2019 v2.16.0 running IIS 10.0</member>
      <member>64bit Amazon Linux 2023 v4.2.0 running Docker</member>
      <member>64bit Amazon Linux 2023 v4.2.0 running ECS</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running Go 1</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 25</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 21</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 17</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 11</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 8</member>
      <member>64bit Amazon Linux 2023 v6.7.0 running Node.js 26</member>
      <member>64bit Amazon Linux 2023 v6.7.0 running Node.js 24</member>
      <member>64bit Amazon Linux 2023 v6.7.0 running Node.js 22</member>
      <member>64bit Amazon Linux 2023 v4.6.0 running PHP 8.6</member>
      <member>64bit Amazon Linux 2023 v4.6.0 running PHP 8.5</member>
      <member>64bit Amazon Linux 2023 v4.6.0 running PHP 8.4</member>
      <member>64bit Amazon Linux 2023 v4.6.0 running PHP 8.3</member>
      <member>64bit Amazon Linux 2023 v4.6.0 running PHP 8.2</member>
      <member>64bit Amazon Linux 2023 v4.7.0 running Python 3.15</member>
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
        <SolutionStackName>64bit Amazon Linux 2023 v3.5.0 running .NET 11</SolutionStackName>
        <PermittedFileTypes>
          <member>zip</member>
        </PermittedFileTypes>
      </member>
      <member>
        <SolutionStackName>64bit Amazon Linux 2023 v3.5.0 running .NET 10</SolutionStackName>
        <PermittedFileTypes>
          <member>zip</member>
        </PermittedFileTypes>
      </member>
      <member>
… (258 more lines)
```

### 3. CreateEnvironment

Without a version, the environment runs the platform's sample application.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201424Z
Content-Length: 231
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateEnvironment
&Version=2010-12-01
&ApplicationName=docs-demo
&EnvironmentName=docs-demo-prod
&SolutionStackName=64bit%20Amazon%20Linux%202023%20v4.6.0%20running%20PHP%208.3
&Tags.member.1.Key=app
&Tags.member.1.Value=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1215
date: Thu, 31 Dec 2026 20:14:24 GMT

<CreateEnvironmentResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <CreateEnvironmentResult>
    <EnvironmentName>docs-demo-prod</EnvironmentName>
    <EnvironmentId>e-580fdb6e79</EnvironmentId>
    <ApplicationName>docs-demo</ApplicationName>
    <SolutionStackName>64bit Amazon Linux 2023 v4.6.0 running PHP 8.3</SolutionStackName>
    <PlatformArn>arn:aws:elasticbeanstalk:us-east-1::platform/PHP 8.3 running on 64bit Amazon Linux 2023/4.6.0</PlatformArn>
    <DateCreated>2026-12-31T20:14:24.396Z</DateCreated>
    <DateUpdated>2026-12-31T20:14:24.396Z</DateUpdated>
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
    <RequestId>e7894c84-e093-4e3c-9cbf-7709532d9aba</RequestId>
  </ResponseMetadata>
</CreateEnvironmentResponse>
```

### 4. DescribeEnvironments

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201424Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEnvironments
&Version=2010-12-01
&EnvironmentNames.member.1=docs-demo-prod
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1273
date: Thu, 31 Dec 2026 20:14:24 GMT

<DescribeEnvironmentsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeEnvironmentsResult>
    <Environments>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <EnvironmentName>docs-demo-prod</EnvironmentName>
        <EnvironmentId>e-580fdb6e79</EnvironmentId>
        <ApplicationName>docs-demo</ApplicationName>
        <SolutionStackName>64bit Amazon Linux 2023 v4.6.0 running PHP 8.3</SolutionStackName>
        <PlatformArn>arn:aws:elasticbeanstalk:us-east-1::platform/PHP 8.3 running on 64bit Amazon Linux 2023/4.6.0</PlatformArn>
        <DateCreated>2026-12-31T20:14:24.396Z</DateCreated>
        <DateUpdated>2026-12-31T20:14:24.396Z</DateUpdated>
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
    <RequestId>ee4f5439-84da-4dcd-b7ae-eb0eeb1d1c65</RequestId>
  </ResponseMetadata>
</DescribeEnvironmentsResponse>
```

### 5. DescribeEvents

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201424Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2010-12-01
&ApplicationName=docs-demo
&MaxRecords=5
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1481
date: Thu, 31 Dec 2026 20:14:24 GMT

<DescribeEventsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeEventsResult>
    <Events>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <EventDate>2026-12-31T20:14:24.396Z</EventDate>
        <Message>createEnvironment is starting.</Message>
        <ApplicationName>docs-demo</ApplicationName>
        <EnvironmentName>docs-demo-prod</EnvironmentName>
        <PlatformArn>arn:aws:elasticbeanstalk:us-east-1::platform/PHP 8.3 running on 64bit Amazon Linux 2023/4.6.0</PlatformArn>
        <RequestId>1a8e9613-de1c-4a99-9920-b2c73461f447</RequestId>
        <Severity>INFO</Severity>
      </member>
      <member>
        <EventDate>2026-12-31T20:14:24.339Z</EventDate>
        <Message>createApplication completed successfully.</Message>
        <ApplicationName>docs-demo</ApplicationName>
        <RequestId>90f43acc-95ec-454d-b726-cefc6472ac21</RequestId>
        <Severity>INFO</Severity>
      </member>
      <member>
        <EventDate>2026-12-31T20:14:24.339Z</EventDate>
        <Message>Created new Application: docs-demo</Message>
        <ApplicationName>docs-demo</ApplicationName>
        <RequestId>90f43acc-95ec-454d-b726-cefc6472ac21</RequestId>
        <Severity>INFO</Severity>
      </member>
      <member>
        <EventDate>2026-12-31T20:14:24.339Z</EventDate>
        <Message>createApplication is starting.</Message>
        <ApplicationName>docs-demo</ApplicationName>
        <RequestId>90f43acc-95ec-454d-b726-cefc6472ac21</RequestId>
        <Severity>INFO</Severity>
      </member>
    </Events>
  </DescribeEventsResult>
  <ResponseMetadata>
    <RequestId>c423cf83-5c2f-42ed-8c35-907833484807</RequestId>
  </ResponseMetadata>
</DescribeEventsResponse>
```

### 6. TerminateEnvironment

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateEnvironment
&Version=2010-12-01
&EnvironmentName=docs-demo-prod
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1370
date: Thu, 31 Dec 2026 20:14:27 GMT

<TerminateEnvironmentResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <TerminateEnvironmentResult>
    <EnvironmentName>docs-demo-prod</EnvironmentName>
    <EnvironmentId>e-580fdb6e79</EnvironmentId>
    <ApplicationName>docs-demo</ApplicationName>
    <SolutionStackName>64bit Amazon Linux 2023 v4.6.0 running PHP 8.3</SolutionStackName>
    <PlatformArn>arn:aws:elasticbeanstalk:us-east-1::platform/PHP 8.3 running on 64bit Amazon Linux 2023/4.6.0</PlatformArn>
    <EndpointURL>awseb-e-580fdb6e79-stack-awsebloadbalancer-11b6548b8b844.us-east-1.elb.amazonaws.com</EndpointURL>
    <CNAME>127.0.0.1:45145</CNAME>
    <DateCreated>2026-12-31T20:14:24.396Z</DateCreated>
    <DateUpdated>2026-12-31T20:14:27.486Z</DateUpdated>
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
    <RequestId>9109363e-2b47-4dbb-95e1-652051ca88c2</RequestId>
  </ResponseMetadata>
</TerminateEnvironmentResponse>
```

### 7. DeleteApplication

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 31 Dec 2026 20:14:27 GMT

<DeleteApplicationResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DeleteApplicationResult></DeleteApplicationResult>
  <ResponseMetadata>
    <RequestId>f6ae308a-4ceb-4126-b145-b327823446d8</RequestId>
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
X-Amz-Date: 20261231T201427Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AbortEnvironmentUpdate
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 39689303-8ec8-45e3-83b6-454fc83ac2d6
content-length: 296
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>39689303-8ec8-45e3-83b6-454fc83ac2d6</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### ApplyEnvironmentManagedAction

Applies a scheduled managed action immediately.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 72
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ApplyEnvironmentManagedAction
&Version=2010-12-01
&ActionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 77b5a69f-896b-4731-b9df-cd298b812dee
content-length: 292
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either EnvironmentName or EnvironmentId.</Message>
  </Error>
  <RequestId>77b5a69f-896b-4731-b9df-cd298b812dee</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### AssociateEnvironmentOperationsRole

The operations role feature of Elastic Beanstalk is in beta release and is subject to change.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AssociateEnvironmentOperationsRole
&Version=2010-12-01
&EnvironmentName=example
&OperationsRole=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6c577946-e1c4-4b33-a808-4f54415a8410
content-length: 327
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Operations role ARN &apos;example&apos; isn&apos;t valid. Specify an existing IAM role.</Message>
  </Error>
  <RequestId>6c577946-e1c4-4b33-a808-4f54415a8410</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### CheckDNSAvailability

Checks if the specified CNAME is available.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CheckDNSAvailability
&Version=2010-12-01
&CNAMEPrefix=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 385
date: Thu, 31 Dec 2026 20:14:27 GMT

<CheckDNSAvailabilityResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <CheckDNSAvailabilityResult>
    <Available>true</Available>
    <FullyQualifiedCNAME>example.us-east-1.elasticbeanstalk.com</FullyQualifiedCNAME>
  </CheckDNSAvailabilityResult>
  <ResponseMetadata>
    <RequestId>7898c567-ff4f-428f-b66d-ac703b8fdc12</RequestId>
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
X-Amz-Date: 20261231T201427Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ComposeEnvironments
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d4932087-537d-4a60-81d2-f281ef1b6aab
content-length: 265
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>Application could not be found</Message>
  </Error>
  <RequestId>d4932087-537d-4a60-81d2-f281ef1b6aab</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateApplication

Creates an application that has one configuration template named default and no application versions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateApplication
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1019
date: Thu, 31 Dec 2026 20:14:27 GMT

<CreateApplicationResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <CreateApplicationResult>
    <Application xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
      <ApplicationArn>arn:aws:elasticbeanstalk:us-east-1:000000000000:application/example</ApplicationArn>
      <ApplicationName>example</ApplicationName>
      <DateCreated>2026-12-31T20:14:27.535Z</DateCreated>
      <DateUpdated>2026-12-31T20:14:27.535Z</DateUpdated>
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
X-Amz-Date: 20261231T201427Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateApplicationVersion
&Version=2010-12-01
&ApplicationName=example
&VersionLabel=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 849
date: Thu, 31 Dec 2026 20:14:27 GMT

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
      <DateCreated>2026-12-31T20:14:27.540Z</DateCreated>
      <DateUpdated>2026-12-31T20:14:27.540Z</DateUpdated>
      <Status>UNPROCESSED</Status>
    </ApplicationVersion>
  </CreateApplicationVersionResult>
  <ResponseMetadata>
    <RequestId>1060c808-fc37-44d7-85e2-fe52dc319dc2</RequestId>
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
X-Amz-Date: 20261231T201427Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateConfigurationTemplate
&Version=2010-12-01
&ApplicationName=example
&TemplateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: dc27620d-de5c-4108-950c-3c8bb928e3bf
content-length: 328
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either SolutionStackName, PlatformArn, EnvironmentId or SourceConfiguration.</Message>
  </Error>
  <RequestId>dc27620d-de5c-4108-950c-3c8bb928e3bf</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### CreateEnvironment

Launches an Elastic Beanstalk environment for the specified application using the specified configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateEnvironment
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 09a81852-68ee-45c9-a6ed-6c50b263c7fa
content-length: 310
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either Configuration Template name or Solution Stack name.</Message>
  </Error>
  <RequestId>09a81852-68ee-45c9-a6ed-6c50b263c7fa</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-createenvironment) for a successful call.

### CreatePlatformVersion

Create a new version of your custom platform.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreatePlatformVersion
&Version=2010-12-01
&PlatformName=example
&PlatformVersion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0fb1622e-727f-4b87-8862-3437076bd850
content-length: 305
date: Thu, 31 Dec 2026 20:14:27 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Value null at &apos;platformDefinitionBundle&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>0fb1622e-727f-4b87-8862-3437076bd850</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### CreateStorageLocation

Creates a bucket in Amazon S3 to store application versions, logs, and other files used by Elastic Beanstalk environments.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStorageLocation
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 341
date: Thu, 31 Dec 2026 20:14:27 GMT

<CreateStorageLocationResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <CreateStorageLocationResult>
    <S3Bucket>elasticbeanstalk-us-east-1-000000000000</S3Bucket>
  </CreateStorageLocationResult>
  <ResponseMetadata>
    <RequestId>828fd55c-c389-44c6-9096-4d5482ddd224</RequestId>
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
X-Amz-Date: 20261231T201427Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteApplication
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 265
date: Thu, 31 Dec 2026 20:14:27 GMT

<DeleteApplicationResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DeleteApplicationResult></DeleteApplicationResult>
  <ResponseMetadata>
    <RequestId>404d1781-eb77-48cb-bef9-a24f4f936f0c</RequestId>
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
X-Amz-Date: 20261231T201427Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteApplicationVersion
&Version=2010-12-01
&ApplicationName=example
&VersionLabel=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 293
date: Thu, 31 Dec 2026 20:14:27 GMT

<DeleteApplicationVersionResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DeleteApplicationVersionResult></DeleteApplicationVersionResult>
  <ResponseMetadata>
    <RequestId>3d4f43dc-3bad-42da-b423-2de52da6695c</RequestId>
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
X-Amz-Date: 20261231T201427Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteConfigurationTemplate
&Version=2010-12-01
&ApplicationName=example
&TemplateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4e8227b7-4c7a-4f95-a8eb-c91ebed7e2a6
content-length: 335
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>OperationInProgressFailure</Code>
    <Message>Cannot delete configuration template example because application example is being deleted.</Message>
  </Error>
  <RequestId>4e8227b7-4c7a-4f95-a8eb-c91ebed7e2a6</RequestId>
</ErrorResponse>
```

`400` `OperationInProgressFailure`.

### DeleteEnvironmentConfiguration

Deletes the draft configuration associated with the running environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteEnvironmentConfiguration
&Version=2010-12-01
&ApplicationName=example
&EnvironmentName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d7920098-ef3d-4ad6-9170-2d558abf423d
content-length: 303
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>No Environment found for EnvironmentName = &apos;example&apos;.</Message>
  </Error>
  <RequestId>d7920098-ef3d-4ad6-9170-2d558abf423d</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### DeletePlatformVersion

Deletes the specified version of a custom platform.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePlatformVersion
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5ae57332-3bdd-436a-8a66-4d2cdedf133c
content-length: 270
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify a PlatformArn.</Message>
  </Error>
  <RequestId>5ae57332-3bdd-436a-8a66-4d2cdedf133c</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### DescribeAccountAttributes

Returns attributes related to Elastic Beanstalk that are associated with the calling Amazon Web Services account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountAttributes
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 786
date: Thu, 31 Dec 2026 20:14:27 GMT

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
X-Amz-Date: 20261231T201427Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeApplicationVersions
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 348
date: Thu, 31 Dec 2026 20:14:27 GMT

<DescribeApplicationVersionsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeApplicationVersionsResult>
    <ApplicationVersions></ApplicationVersions>
  </DescribeApplicationVersionsResult>
  <ResponseMetadata>
    <RequestId>0ca2525b-8776-4aae-b220-45453ed729c4</RequestId>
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
X-Amz-Date: 20261231T201427Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeApplications
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1771
date: Thu, 31 Dec 2026 20:14:27 GMT

<DescribeApplicationsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeApplicationsResult>
    <Applications>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <ApplicationArn>arn:aws:elasticbeanstalk:us-east-1:000000000000:application/docs-demo</ApplicationArn>
        <ApplicationName>docs-demo</ApplicationName>
        <Description>docs demo</Description>
        <DateCreated>2026-12-31T20:14:24.339Z</DateCreated>
        <DateUpdated>2026-12-31T20:14:24.339Z</DateUpdated>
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
X-Amz-Date: 20261231T201427Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeConfigurationOptions
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 50136fc3-c0bd-48a3-aca2-1033eba8113d
content-length: 336
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either a TemplateName, an EnvironmentName, a SolutionStackName or a PlatformArn.</Message>
  </Error>
  <RequestId>50136fc3-c0bd-48a3-aca2-1033eba8113d</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### DescribeConfigurationSettings

Returns a description of the settings for the specified configuration set, that is, either a configuration template or the configuration set associated with a running environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeConfigurationSettings
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6bb5e106-9e82-4c69-bf9d-157b0efef683
content-length: 300
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either a TemplateName or an EnvironmentName.</Message>
  </Error>
  <RequestId>6bb5e106-9e82-4c69-bf9d-157b0efef683</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### DescribeEnvironmentHealth

Returns information about the overall health of the specified environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEnvironmentHealth
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c54b66b4-52e0-40f6-a5fe-aaeac8631aa5
content-length: 292
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either EnvironmentName or EnvironmentId.</Message>
  </Error>
  <RequestId>c54b66b4-52e0-40f6-a5fe-aaeac8631aa5</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DescribeEnvironmentManagedActionHistory

Lists an environment's completed and failed managed actions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEnvironmentManagedActionHistory
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 255d825a-527e-4a74-83ea-ed77160161b3
content-length: 292
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either EnvironmentName or EnvironmentId.</Message>
  </Error>
  <RequestId>255d825a-527e-4a74-83ea-ed77160161b3</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DescribeEnvironmentManagedActions

Lists an environment's upcoming and in-progress managed actions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 59
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEnvironmentManagedActions
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d5024279-4a1d-4bc8-97c2-5a02093fbe81
content-length: 292
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either EnvironmentName or EnvironmentId.</Message>
  </Error>
  <RequestId>d5024279-4a1d-4bc8-97c2-5a02093fbe81</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DescribeEnvironmentResources

Returns Amazon Web Services resources for this environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEnvironmentResources
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 10bb8832-8353-4a71-93bf-60cc7654e733
content-length: 296
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>10bb8832-8353-4a71-93bf-60cc7654e733</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### DescribeEnvironments

Returns descriptions for existing environments.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEnvironments
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1416
date: Thu, 31 Dec 2026 20:14:27 GMT

<DescribeEnvironmentsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeEnvironmentsResult>
    <Environments>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <EnvironmentName>docs-demo-prod</EnvironmentName>
        <EnvironmentId>e-580fdb6e79</EnvironmentId>
        <ApplicationName>docs-demo</ApplicationName>
        <SolutionStackName>64bit Amazon Linux 2023 v4.6.0 running PHP 8.3</SolutionStackName>
        <PlatformArn>arn:aws:elasticbeanstalk:us-east-1::platform/PHP 8.3 running on 64bit Amazon Linux 2023/4.6.0</PlatformArn>
        <EndpointURL>awseb-e-580fdb6e79-stack-awsebloadbalancer-11b6548b8b844.us-east-1.elb.amazonaws.com</EndpointURL>
        <CNAME>127.0.0.1:45145</CNAME>
        <DateCreated>2026-12-31T20:14:24.396Z</DateCreated>
        <DateUpdated>2026-12-31T20:14:27.486Z</DateUpdated>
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
X-Amz-Date: 20261231T201427Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 4393
date: Thu, 31 Dec 2026 20:14:27 GMT

<DescribeEventsResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <DescribeEventsResult>
    <Events>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <EventDate>2026-12-31T20:14:27.567Z</EventDate>
        <Message>deleteApplication is starting.</Message>
        <ApplicationName>example</ApplicationName>
        <RequestId>95829e20-aed8-4193-9d26-dfb615af8101</RequestId>
        <Severity>INFO</Severity>
      </member>
      <member>
        <EventDate>2026-12-31T20:14:27.540Z</EventDate>
        <Message>createApplicationVersion completed successfully.</Message>
        <ApplicationName>example</ApplicationName>
        <VersionLabel>example</VersionLabel>
        <RequestId>fa62647f-c9f7-4d4d-8df0-ce016829cabc</RequestId>
        <Severity>INFO</Severity>
      </member>
      <member>
        <EventDate>2026-12-31T20:14:27.540Z</EventDate>
… (96 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstancesHealth

Retrieves detailed information about the health of instances in your Elastic Beanstalk environments.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstancesHealth
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 03778d8e-ca7a-4b81-a672-5909c6dec153
content-length: 292
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either EnvironmentName or EnvironmentId.</Message>
  </Error>
  <RequestId>03778d8e-ca7a-4b81-a672-5909c6dec153</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### DescribePlatformVersion

Describes a platform version.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePlatformVersion
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bcbc9180-19bd-430b-8b1f-eeb6dc3b8389
content-length: 270
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify a PlatformArn.</Message>
  </Error>
  <RequestId>bcbc9180-19bd-430b-8b1f-eeb6dc3b8389</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### DisassociateEnvironmentOperationsRole

The operations role feature of Elastic Beanstalk is in beta release and is subject to change.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisassociateEnvironmentOperationsRole
&Version=2010-12-01
&EnvironmentName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 88b47bec-4755-4255-b83e-1ca21eb3c5dc
content-length: 303
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>No Environment found for EnvironmentName = &apos;example&apos;.</Message>
  </Error>
  <RequestId>88b47bec-4755-4255-b83e-1ca21eb3c5dc</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### ListAvailableSolutionStacks

Returns a list of the available solution stack names, with the public version first and then in reverse chronological order.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListAvailableSolutionStacks
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 10654
date: Thu, 31 Dec 2026 20:14:27 GMT

<ListAvailableSolutionStacksResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <ListAvailableSolutionStacksResult>
    <SolutionStacks>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 11</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 10</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 9</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running .NET 8</member>
      <member>64bit Windows Server 2025 v2.20.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2025 v2.20.0 running IIS 10.0</member>
      <member>64bit Windows Server 2022 v2.18.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2022 v2.18.0 running IIS 10.0</member>
      <member>64bit Windows Server 2019 v2.16.0 running IIS 10.0</member>
      <member>64bit Windows Server Core 2019 v2.16.0 running IIS 10.0</member>
      <member>64bit Amazon Linux 2023 v4.2.0 running Docker</member>
      <member>64bit Amazon Linux 2023 v4.2.0 running ECS</member>
      <member>64bit Amazon Linux 2023 v3.5.0 running Go 1</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 25</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 21</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 17</member>
      <member>64bit Amazon Linux 2023 v4.5.0 running Corretto 11</member>
… (298 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListPlatformBranches

Lists the platform branches available for your account in an Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPlatformBranches
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 49015
date: Thu, 31 Dec 2026 20:14:27 GMT

<ListPlatformBranchesResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <ListPlatformBranchesResult>
    <PlatformBranchSummaryList>
      <member xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
        <PlatformName>.NET Core on Linux</PlatformName>
        <BranchName>.NET 11 running on 64bit Amazon Linux 2023</BranchName>
        <LifecycleState>Supported</LifecycleState>
        <BranchOrder>11400</BranchOrder>
        <SupportedTierList>
          <member>WebServer/Standard</member>
          <member>Worker/SQS/HTTP</member>
        </SupportedTierList>
      </member>
      <member>
        <PlatformName>.NET Core on Linux</PlatformName>
        <BranchName>.NET 10 running on 64bit Amazon Linux 2023</BranchName>
        <LifecycleState>Supported</LifecycleState>
        <BranchOrder>11300</BranchOrder>
        <SupportedTierList>
          <member>WebServer/Standard</member>
… (1596 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListPlatformVersions

Lists the platform versions available for your account in an Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListPlatformVersions
&Version=2010-12-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 38197
date: Thu, 31 Dec 2026 20:14:27 GMT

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
… (901 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTagsForResource

Return the tags applied to an Elastic Beanstalk resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 133
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTagsForResource
&Version=2010-12-01
&ResourceArn=arn%3Aaws%3Aelasticbeanstalk%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ea5b06a9-0449-49bd-9fb0-f8ce2d4e6641
content-length: 388
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ResourceTypeNotSupportedException</Code>
    <Message>Tags aren&apos;t supported for the resource type of the ARN &apos;arn:aws:elasticbeanstalk:us-east-1:000000000000:example/example&apos;.</Message>
  </Error>
  <RequestId>ea5b06a9-0449-49bd-9fb0-f8ce2d4e6641</RequestId>
</ErrorResponse>
```

`400` `ResourceTypeNotSupportedException`.

### RebuildEnvironment

Deletes and recreates all of the Amazon Web Services resources (for example: the Auto Scaling group, load balancer, etc.) for a specified environment and forces a restart.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RebuildEnvironment
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3545bf48-1e27-4a66-ac4a-2c70a12ce7fa
content-length: 296
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>3545bf48-1e27-4a66-ac4a-2c70a12ce7fa</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### RequestEnvironmentInfo

Initiates a request to compile the specified type of information of the deployed environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RequestEnvironmentInfo
&Version=2010-12-01
&InfoType=tail
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b49bf32b-46e8-499a-a894-d688ba5379d2
content-length: 292
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either EnvironmentName or EnvironmentId.</Message>
  </Error>
  <RequestId>b49bf32b-46e8-499a-a894-d688ba5379d2</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### RestartAppServer

Causes the environment to restart the application container server running on each Amazon EC2 instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RestartAppServer
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 378e0c12-ec4d-4268-a9a0-f060899f8948
content-length: 296
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>378e0c12-ec4d-4268-a9a0-f060899f8948</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### RetrieveEnvironmentInfo

Retrieves the compiled information from a RequestEnvironmentInfo request.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RetrieveEnvironmentInfo
&Version=2010-12-01
&InfoType=tail
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 75177b54-4e37-493c-879d-1c8f37303f08
content-length: 292
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>You must specify either EnvironmentName or EnvironmentId.</Message>
  </Error>
  <RequestId>75177b54-4e37-493c-879d-1c8f37303f08</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### SwapEnvironmentCNAMEs

Swaps the CNAMEs of two environments.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SwapEnvironmentCNAMEs
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6c4e3433-685c-424e-9158-e40e38b6b7c2
content-length: 308
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either SourceEnvironmentId or SourceEnvironmentName.</Message>
  </Error>
  <RequestId>6c4e3433-685c-424e-9158-e40e38b6b7c2</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### TerminateEnvironment

Terminates the specified environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateEnvironment
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1a1918b1-7c79-41a1-b2ba-275bb50988d6
content-length: 296
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>1a1918b1-7c79-41a1-b2ba-275bb50988d6</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation. See [the walkthrough](#6-terminateenvironment) for a successful call.

### UpdateApplication

Updates the specified application to have the specified properties.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 67
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateApplication
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1019
date: Thu, 31 Dec 2026 20:14:27 GMT

<UpdateApplicationResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <UpdateApplicationResult>
    <Application xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
      <ApplicationArn>arn:aws:elasticbeanstalk:us-east-1:000000000000:application/example</ApplicationArn>
      <ApplicationName>example</ApplicationName>
      <DateCreated>2026-12-31T20:14:27.535Z</DateCreated>
      <DateUpdated>2026-12-31T20:14:27.535Z</DateUpdated>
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
X-Amz-Date: 20261231T201427Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateApplicationResourceLifecycle
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f4109303-230c-4fc7-b9ab-83e632c6412d
content-length: 304
date: Thu, 31 Dec 2026 20:14:27 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Value null at &apos;resourceLifecycleConfig&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>f4109303-230c-4fc7-b9ab-83e632c6412d</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### UpdateApplicationVersion

Updates the specified application version to have the specified properties.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateApplicationVersion
&Version=2010-12-01
&ApplicationName=example
&VersionLabel=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: aa730457-a2cf-4898-b49e-3d4bd76c5241
content-length: 335
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>Application version with label &apos;example&apos; not found in application &apos;example&apos;</Message>
  </Error>
  <RequestId>aa730457-a2cf-4898-b49e-3d4bd76c5241</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### UpdateConfigurationTemplate

Updates the specified configuration template to have the specified properties or configuration option values.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateConfigurationTemplate
&Version=2010-12-01
&ApplicationName=example
&TemplateName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: faeb5585-23c9-4124-9f58-4a75bb4dd443
content-length: 306
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>InvalidParameterValue</Code>
    <Message>No Configuration Template named &apos;example/example&apos; found.</Message>
  </Error>
  <RequestId>faeb5585-23c9-4124-9f58-4a75bb4dd443</RequestId>
</ErrorResponse>
```

`400` `InvalidParameterValue`: the placeholder values failed the operation's input validation.

### UpdateEnvironment

Updates the environment description, deploys a new application version, updates the configuration settings to an entirely new configuration template, or updates select configuration option values in the running environment.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateEnvironment
&Version=2010-12-01
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 392518e4-effb-47ad-a8bc-4225066532c6
content-length: 296
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Must specify either EnvironmentId or EnvironmentName.</Message>
  </Error>
  <RequestId>392518e4-effb-47ad-a8bc-4225066532c6</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.

### UpdateTagsForResource

Update the list of tags applied to an Elastic Beanstalk resource.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 135
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateTagsForResource
&Version=2010-12-01
&ResourceArn=arn%3Aaws%3Aelasticbeanstalk%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cc016161-0fbf-4210-8441-640a8a440239
content-length: 285
date: Thu, 31 Dec 2026 20:14:27 GMT

<ErrorResponse xmlns="http://elasticbeanstalk.amazonaws.com/docs/2010-12-01/">
  <Error>
    <Type>Sender</Type>
    <Code>MissingParameter</Code>
    <Message>Specify at least one of TagsToAdd or TagsToRemove.</Message>
  </Error>
  <RequestId>cc016161-0fbf-4210-8441-640a8a440239</RequestId>
</ErrorResponse>
```

`400` `MissingParameter`: the placeholder values failed the operation's input validation.

### ValidateConfigurationSettings

Takes a set of configuration settings and either a configuration template or environment, and determines whether those values are valid.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201427Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/elasticbeanstalk/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ValidateConfigurationSettings
&Version=2010-12-01
&ApplicationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9a49c07f-296b-43af-ad3a-ad8b1a7601a3
content-length: 295
date: Thu, 31 Dec 2026 20:14:27 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>MissingRequiredParameter</Code>
    <Message>Value null at &apos;optionSettings&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>9a49c07f-296b-43af-ad3a-ad8b1a7601a3</RequestId>
</ErrorResponse>
```

`400` `MissingRequiredParameter`: the placeholder values failed the operation's input validation.
