# AWS CloudFormation

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `CloudFormation`
- **sigv4 signing name:** `cloudformation`
- **Endpoint prefix:** `cloudformation`
- **ARN namespace:** `cloudformation`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `cloudformation`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `ListStacks`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:cloudformation" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-www-form-urlencoded; charset=utf-8' \
  --data-binary 'Action=ListStacks&Version=2010-05-15' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Validate a template, create a stack from it (one SQS queue), read the stack, its resources and events, then delete it. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. ValidateTemplate

The template's parameters and description.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 585
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ValidateTemplate
&Version=2010-05-15
&TemplateBody=%7B%22AWSTemplateFormatVersion%22%3A%222010-09-09%22%2C%22Description%22%3A%22docs%20demo%3A%20one%20SQS%20queue%22%2C%22Parameters%22%3A%7B%22QueueName%22%3A%7B%22Type%22%3A%22String%22%2C%22Default%22%3A%22docs-demo-cfn-queue%22%7D%7D%2C%22Resources%22%3A%7B%22Queue%22%3A%7B%22Type%22%3A%22AWS%3A%3ASQS%3A%3AQueue%22%2C%22Properties%22%3A%7B%22QueueName%22%3A%7B%22Ref%22%3A%22QueueName%22%7D%2C%22VisibilityTimeout%22%3A60%7D%7D%7D%2C%22Outputs%22%3A%7B%22QueueUrl%22%3A%7B%22Value%22%3A%7B%22Ref%22%3A%22Queue%22%7D%7D%7D%7D
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 519
date: Thu, 03 Dec 2026 17:02:14 GMT

<ValidateTemplateResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ValidateTemplateResult>
    <Parameters>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <ParameterKey>QueueName</ParameterKey>
        <DefaultValue>docs-demo-cfn-queue</DefaultValue>
        <NoEcho>false</NoEcho>
      </member>
    </Parameters>
    <Description>docs demo: one SQS queue</Description>
  </ValidateTemplateResult>
  <ResponseMetadata>
    <RequestId>bfb0b077-13c6-452e-ac9e-0fee5c38cf27</RequestId>
  </ResponseMetadata>
</ValidateTemplateResponse>
```

### 2. CreateStack

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 750
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStack
&Version=2010-05-15
&StackName=docs-demo
&TemplateBody=%7B%22AWSTemplateFormatVersion%22%3A%222010-09-09%22%2C%22Description%22%3A%22docs%20demo%3A%20one%20SQS%20queue%22%2C%22Parameters%22%3A%7B%22QueueName%22%3A%7B%22Type%22%3A%22String%22%2C%22Default%22%3A%22docs-demo-cfn-queue%22%7D%7D%2C%22Resources%22%3A%7B%22Queue%22%3A%7B%22Type%22%3A%22AWS%3A%3ASQS%3A%3AQueue%22%2C%22Properties%22%3A%7B%22QueueName%22%3A%7B%22Ref%22%3A%22QueueName%22%7D%2C%22VisibilityTimeout%22%3A60%7D%7D%7D%2C%22Outputs%22%3A%7B%22QueueUrl%22%3A%7B%22Value%22%3A%7B%22Ref%22%3A%22Queue%22%7D%7D%7D%7D
&Parameters.member.1.ParameterKey=QueueName
&Parameters.member.1.ParameterValue=docs-demo-cfn-queue
&Tags.member.1.Key=app
&Tags.member.1.Value=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 418
date: Thu, 03 Dec 2026 17:02:14 GMT

<CreateStackResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <CreateStackResult>
    <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/a4a3be5e-a95b-74cf-ee86-8a0a4220549c</StackId>
    <OperationId>565a7e80-9794-8874-be4b-ec6f4263401e</OperationId>
  </CreateStackResult>
  <ResponseMetadata>
    <RequestId>ebe883a9-dfed-4a7d-94aa-7f0245b2a10b</RequestId>
  </ResponseMetadata>
</CreateStackResponse>
```

### 3. DescribeStacks

`StackStatus` and the outputs, once the stack is complete.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStacks
&Version=2010-05-15
&StackName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1517
date: Thu, 03 Dec 2026 17:02:14 GMT

<DescribeStacksResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeStacksResult>
    <Stacks>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/a4a3be5e-a95b-74cf-ee86-8a0a4220549c</StackId>
        <StackName>docs-demo</StackName>
        <Description>docs demo: one SQS queue</Description>
        <Parameters>
          <member>
            <ParameterKey>QueueName</ParameterKey>
            <ParameterValue>docs-demo-cfn-queue</ParameterValue>
          </member>
        </Parameters>
        <CreationTime>2026-12-03T17:02:14.02829Z</CreationTime>
        <RollbackConfiguration></RollbackConfiguration>
        <StackStatus>CREATE_COMPLETE</StackStatus>
        <DisableRollback>false</DisableRollback>
        <DeploymentConfig>
          <Mode>STANDARD</Mode>
          <DisableRollback>false</DisableRollback>
        </DeploymentConfig>
        <NotificationARNs></NotificationARNs>
        <Outputs>
          <member>
            <OutputKey>QueueUrl</OutputKey>
            <OutputValue>https://127.0.0.1:9297/000000000000/docs-demo-cfn-queue</OutputValue>
          </member>
        </Outputs>
        <Tags>
          <member>
            <Key>app</Key>
            <Value>docs-demo</Value>
          </member>
        </Tags>
        <EnableTerminationProtection>false</EnableTerminationProtection>
        <DriftInformation>
          <StackDriftStatus>NOT_CHECKED</StackDriftStatus>
        </DriftInformation>
        <LastOperations>
          <member>
            <OperationType>CREATE_STACK</OperationType>
            <OperationId>565a7e80-9794-8874-be4b-ec6f4263401e</OperationId>
          </member>
        </LastOperations>
      </member>
    </Stacks>
  </DescribeStacksResult>
  <ResponseMetadata>
    <RequestId>b1b56e3f-8c8c-4dc8-93b7-586c0819c62b</RequestId>
  </ResponseMetadata>
</DescribeStacksResponse>
```

### 4. DescribeStackResources

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackResources
&Version=2010-05-15
&StackName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 923
date: Thu, 03 Dec 2026 17:02:14 GMT

<DescribeStackResourcesResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeStackResourcesResult>
    <StackResources>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <StackName>docs-demo</StackName>
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/a4a3be5e-a95b-74cf-ee86-8a0a4220549c</StackId>
        <LogicalResourceId>Queue</LogicalResourceId>
        <PhysicalResourceId>https://127.0.0.1:9297/000000000000/docs-demo-cfn-queue</PhysicalResourceId>
        <ResourceType>AWS::SQS::Queue</ResourceType>
        <Timestamp>2026-12-03T17:02:14.27829Z</Timestamp>
        <ResourceStatus>CREATE_COMPLETE</ResourceStatus>
        <DriftInformation>
          <StackResourceDriftStatus>NOT_CHECKED</StackResourceDriftStatus>
        </DriftInformation>
      </member>
    </StackResources>
  </DescribeStackResourcesResult>
  <ResponseMetadata>
    <RequestId>65894486-d511-43fe-8fa1-b495fb514541</RequestId>
  </ResponseMetadata>
</DescribeStackResourcesResponse>
```

### 5. DescribeStackEvents

Newest first.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackEvents
&Version=2010-05-15
&StackName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 5068
date: Thu, 03 Dec 2026 17:02:14 GMT

<DescribeStackEventsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeStackEventsResult>
    <StackEvents>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/a4a3be5e-a95b-74cf-ee86-8a0a4220549c</StackId>
        <EventId>8af65ff1-303f-4e4e-e60c-dc3c32589ad3</EventId>
        <StackName>docs-demo</StackName>
        <OperationId>565a7e80-9794-8874-be4b-ec6f4263401e</OperationId>
        <LogicalResourceId>docs-demo</LogicalResourceId>
        <PhysicalResourceId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/a4a3be5e-a95b-74cf-ee86-8a0a4220549c</PhysicalResourceId>
        <ResourceType>AWS::CloudFormation::Stack</ResourceType>
        <Timestamp>2026-12-03T17:02:14.52829Z</Timestamp>
        <ResourceStatus>CREATE_COMPLETE</ResourceStatus>
        <ClientRequestToken>75abe333-39c1-d1bb-6129-1548389644e5</ClientRequestToken>
      </member>
      <member>
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/a4a3be5e-a95b-74cf-ee86-8a0a4220549c</StackId>
        <EventId>5daed206-41eb-6d16-3555-9b78f5c9760b</EventId>
        <StackName>docs-demo</StackName>
        <OperationId>565a7e80-9794-8874-be4b-ec6f4263401e</OperationId>
        <LogicalResourceId>Queue</LogicalResourceId>
        <PhysicalResourceId>https://127.0.0.1:9297/000000000000/docs-demo-cfn-queue</PhysicalResourceId>
        <ResourceType>AWS::SQS::Queue</ResourceType>
        <Timestamp>2026-12-03T17:02:14.27829Z</Timestamp>
        <ResourceStatus>CREATE_COMPLETE</ResourceStatus>
        <ResourceProperties>{&quot;QueueName&quot;:&quot;docs-demo-cfn-queue&quot;,&quot;VisibilityTimeout&quot;:60}</ResourceProperties>
        <ClientRequestToken>75abe333-39c1-d1bb-6129-1548389644e5</ClientRequestToken>
      </member>
      <member>
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/a4a3be5e-a95b-74cf-ee86-8a0a4220549c</StackId>
        <EventId>480b4f59-6cae-bf55-63d8-11132cd0b2bf</EventId>
        <StackName>docs-demo</StackName>
        <OperationId>565a7e80-9794-8874-be4b-ec6f4263401e</OperationId>
        <LogicalResourceId>Queue</LogicalResourceId>
        <PhysicalResourceId>https://127.0.0.1:9297/000000000000/docs-demo-cfn-queue</PhysicalResourceId>
        <ResourceType>AWS::SQS::Queue</ResourceType>
        <Timestamp>2026-12-03T17:02:14.028293Z</Timestamp>
        <ResourceStatus>CREATE_IN_PROGRESS</ResourceStatus>
        <ResourceStatusReason>Eventual consistency check initiated</ResourceStatusReason>
        <ResourceProperties>{&quot;QueueName&quot;:&quot;docs-demo-cfn-queue&quot;,&quot;VisibilityTimeout&quot;:60}</ResourceProperties>
        <ClientRequestToken>75abe333-39c1-d1bb-6129-1548389644e5</ClientRequestToken>
        <DetailedStatus>CONFIGURATION_COMPLETE</DetailedStatus>
      </member>
      <member>
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/a4a3be5e-a95b-74cf-ee86-8a0a4220549c</StackId>
        <EventId>a03b709a-2ff7-ddf5-020c-bae0789e0fab</EventId>
        <StackName>docs-demo</StackName>
        <OperationId>565a7e80-9794-8874-be4b-ec6f4263401e</OperationId>
        <LogicalResourceId>Queue</LogicalResourceId>
        <PhysicalResourceId>https://127.0.0.1:9297/000000000000/docs-demo-cfn-queue</PhysicalResourceId>
        <ResourceType>AWS::SQS::Queue</ResourceType>
        <Timestamp>2026-12-03T17:02:14.028292Z</Timestamp>
        <ResourceStatus>CREATE_IN_PROGRESS</ResourceStatus>
        <ResourceStatusReason>Resource creation Initiated</ResourceStatusReason>
        <ResourceProperties>{&quot;QueueName&quot;:&quot;docs-demo-cfn-queue&quot;,&quot;VisibilityTimeout&quot;:60}</ResourceProperties>
        <ClientRequestToken>75abe333-39c1-d1bb-6129-1548389644e5</ClientRequestToken>
      </member>
      <member>
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/a4a3be5e-a95b-74cf-ee86-8a0a4220549c</StackId>
        <EventId>f4e3d645-711a-6da4-8b23-d121671e1262</EventId>
… (29 more lines)
```

### 6. DeleteStack

Deletes the queue too.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteStack
&Version=2010-05-15
&StackName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 238
date: Thu, 03 Dec 2026 17:02:14 GMT

<DeleteStackResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DeleteStackResult></DeleteStackResult>
  <ResponseMetadata>
    <RequestId>6085b2fe-8e86-4ce0-90da-28c241d3a5e6</RequestId>
  </ResponseMetadata>
</DeleteStackResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 92 operations, 15 accepted the placeholder call, 1 answer `501 NotImplemented`, and the rest refused it with a modelled error.

### ActivateOrganizationsAccess

Activate trusted access with Organizations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ActivateOrganizationsAccess
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a35b070d-9a53-4c85-bcf4-ed0819f581f4
content-length: 311
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must have an organization setup before operating a SERVICE_MANAGED stack set</Message>
  </Error>
  <RequestId>a35b070d-9a53-4c85-bcf4-ed0819f581f4</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ActivateType

Activates a public third-party extension, such as a resource or module, to make it available for use in stack templates in your current account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ActivateType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a9e3e9a7-4139-4b53-b477-158387173652
content-length: 347
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either PublicTypeArn, or both Type and TypeName, must be specified to identify the public extension to activate</Message>
  </Error>
  <RequestId>a9e3e9a7-4139-4b53-b477-158387173652</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### BatchDescribeTypeConfigurations

Returns configuration data for the specified CloudFormation extensions, from the CloudFormation registry in your current account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchDescribeTypeConfigurations
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3c0e8643-5ed2-4235-9525-0b766f6cf154
content-length: 329
date: Thu, 03 Dec 2026 17:02:14 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;typeConfigurationIdentifiers&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>3c0e8643-5ed2-4235-9525-0b766f6cf154</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CancelUpdateStack

Cancels an update on the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelUpdateStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c7ebc4c4-3be6-4768-92c8-0780d4a91965
content-length: 260
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack: example does not exist</Message>
  </Error>
  <RequestId>c7ebc4c4-3be6-4768-92c8-0780d4a91965</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ContinueUpdateRollback

Continues rolling back a stack from UPDATE_ROLLBACK_FAILED to UPDATE_ROLLBACK_COMPLETE state.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ContinueUpdateRollback
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3fab9c36-2630-4e54-b0f2-167e7d4f39fb
content-length: 260
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack: example does not exist</Message>
  </Error>
  <RequestId>3fab9c36-2630-4e54-b0f2-167e7d4f39fb</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateChangeSet

Creates a list of changes that will be applied to a stack so that you can review the changes before executing them.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateChangeSet
&Version=2010-05-15
&StackName=example
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 62656fcf-57c7-4cad-812c-2a10ace3f416
content-length: 286
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>62656fcf-57c7-4cad-812c-2a10ace3f416</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateGeneratedTemplate

Creates a template from existing resources that are not already managed with CloudFormation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 540
date: Thu, 03 Dec 2026 17:02:14 GMT

<CreateGeneratedTemplateResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <CreateGeneratedTemplateResult>
    <GeneratedTemplateId>arn:aws:cloudformation:us-east-1:000000000000:generatedtemplate/03e1515d-9aa0-e347-bd26-a8e4c165162a</GeneratedTemplateId>
    <Arn>arn:aws:cloudformation:us-east-1:000000000000:generatedtemplate/03e1515d-9aa0-e347-bd26-a8e4c165162a</Arn>
  </CreateGeneratedTemplateResult>
  <ResponseMetadata>
    <RequestId>f07c01f1-1610-4661-a6a4-24e9faecb0ad</RequestId>
  </ResponseMetadata>
</CreateGeneratedTemplateResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### CreateStack

Creates a stack as specified in the template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e49ad5bb-01de-43d5-9448-7beee4af21a4
content-length: 283
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either TemplateBody or TemplateURL must be specified</Message>
  </Error>
  <RequestId>e49ad5bb-01de-43d5-9448-7beee4af21a4</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createstack) for a successful call.

### CreateStackInstances

Creates stack instances for the specified accounts, within the specified Amazon Web Services Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStackInstances
&Version=2010-05-15
&StackSetName=example
&Regions.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fc9aee8d-5b7e-404c-9124-021fd078fb7f
content-length: 307
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify at least one value for either Accounts or DeploymentTargets</Message>
  </Error>
  <RequestId>fc9aee8d-5b7e-404c-9124-021fd078fb7f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateStackRefactor

Creates a refactor across multiple stacks, with the list of stacks and resources that are affected.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStackRefactor
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e44e0729-e594-4228-96c9-0aed889bab1b
content-length: 317
date: Thu, 03 Dec 2026 17:02:14 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;stackDefinitions&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>e44e0729-e594-4228-96c9-0aed889bab1b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateStackSet

Creates a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 050fb587-9bdb-4791-8587-6886d89714b6
content-length: 283
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either TemplateBody or TemplateURL must be specified</Message>
  </Error>
  <RequestId>050fb587-9bdb-4791-8587-6886d89714b6</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeactivateOrganizationsAccess

Deactivates trusted access with Organizations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeactivateOrganizationsAccess
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1ee3686a-078d-4812-a8b9-098fb9fe0b0f
content-length: 311
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must have an organization setup before operating a SERVICE_MANAGED stack set</Message>
  </Error>
  <RequestId>1ee3686a-078d-4812-a8b9-098fb9fe0b0f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeactivateType

Deactivates a public third-party extension, such as a resource or module, or a CloudFormation Hook when you no longer use it.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeactivateType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: be94617a-1531-4dd4-885a-31129fcb59f6
content-length: 317
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>be94617a-1531-4dd4-885a-31129fcb59f6</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DeleteChangeSet

Deletes the specified change set.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteChangeSet
&Version=2010-05-15
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 12abc69e-c043-4754-8e8c-931159ee1311
content-length: 313
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>StackName must be specified if ChangeSetName is not specified as an ARN: [example]</Message>
  </Error>
  <RequestId>12abc69e-c043-4754-8e8c-931159ee1311</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteGeneratedTemplate

Deleted a generated template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 286
date: Thu, 03 Dec 2026 17:02:14 GMT

<DeleteGeneratedTemplateResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DeleteGeneratedTemplateResult></DeleteGeneratedTemplateResult>
  <ResponseMetadata>
    <RequestId>2ff05353-e8cc-4c1d-a299-faab7a144e07</RequestId>
  </ResponseMetadata>
</DeleteGeneratedTemplateResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteStack

Deletes a specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 238
date: Thu, 03 Dec 2026 17:02:14 GMT

<DeleteStackResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DeleteStackResult></DeleteStackResult>
  <ResponseMetadata>
    <RequestId>85eed938-3939-40b2-9b42-7890145c9f13</RequestId>
  </ResponseMetadata>
</DeleteStackResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeleteStackInstances

Deletes stack instances for the specified accounts, in the specified Amazon Web Services Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteStackInstances
&Version=2010-05-15
&StackSetName=example
&Regions.member.1=example
&RetainStacks=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9d4786e4-d506-4f5b-8b84-b84434449ac0
content-length: 307
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify at least one value for either Accounts or DeploymentTargets</Message>
  </Error>
  <RequestId>9d4786e4-d506-4f5b-8b84-b84434449ac0</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteStackSet

Deletes a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 250
date: Thu, 03 Dec 2026 17:02:14 GMT

<DeleteStackSetResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DeleteStackSetResult></DeleteStackSetResult>
  <ResponseMetadata>
    <RequestId>1292279e-9d71-475e-9e7c-81a56b6f811d</RequestId>
  </ResponseMetadata>
</DeleteStackSetResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DeregisterType

Marks an extension or extension version as DEPRECATED in the CloudFormation registry, removing it from active use.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d0f34c56-c4dc-497c-9b03-848baf16ca71
content-length: 317
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>d0f34c56-c4dc-497c-9b03-848baf16ca71</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DescribeAccountLimits

Retrieves your account's CloudFormation limits, such as the maximum number of stacks that you can create in your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountLimits
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 566
date: Thu, 03 Dec 2026 17:02:14 GMT

<DescribeAccountLimitsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeAccountLimitsResult>
    <AccountLimits>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <Name>StackLimit</Name>
        <Value>2000</Value>
      </member>
      <member>
        <Name>StackOutputsLimit</Name>
        <Value>200</Value>
      </member>
      <member>
        <Name>ConcurrentResourcesLimit</Name>
        <Value>8500</Value>
      </member>
    </AccountLimits>
  </DescribeAccountLimitsResult>
  <ResponseMetadata>
    <RequestId>0e38dec2-d649-41ab-a1c8-b190d6bf974b</RequestId>
  </ResponseMetadata>
… (1 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeChangeSet

Returns the inputs for the change set and a list of changes that CloudFormation will make if you execute the change set.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeChangeSet
&Version=2010-05-15
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 725370fc-3e0d-4dd7-9bce-3edf7824319e
content-length: 313
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>StackName must be specified if ChangeSetName is not specified as an ARN: [example]</Message>
  </Error>
  <RequestId>725370fc-3e0d-4dd7-9bce-3edf7824319e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeChangeSetHooks

Returns Hook-related information for the change set and a list of changes that CloudFormation makes when you run the change set.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeChangeSetHooks
&Version=2010-05-15
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 91b40736-8a2e-4b8b-8724-b12f8b8b4296
content-length: 313
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>StackName must be specified if ChangeSetName is not specified as an ARN: [example]</Message>
  </Error>
  <RequestId>91b40736-8a2e-4b8b-8724-b12f8b8b4296</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeEvents

Returns CloudFormation events based on flexible query criteria.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e7234b4a-5537-45a1-b3c5-36112640b158
content-length: 296
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>One of ChangeSetName, OperationId or StackName must be specified.</Message>
  </Error>
  <RequestId>e7234b4a-5537-45a1-b3c5-36112640b158</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeGeneratedTemplate

Describes a generated template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a3bfa509-fd82-42d8-98a3-f5d0935dd8e4
content-length: 456
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>GeneratedTemplateNotFound</Code>
    <Message>Template with arn example does not exist (Service: CfnTemplateGenerationServiceLambda; Status Code: 400; Error Code: GeneratedTemplateNotFoundException; Request ID: a3bfa509-fd82-42d8-98a3-f5d0935dd8e4; Proxy: null)</Message>
  </Error>
  <RequestId>a3bfa509-fd82-42d8-98a3-f5d0935dd8e4</RequestId>
</ErrorResponse>
```

`404` `GeneratedTemplateNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeOrganizationsAccess

Retrieves information about the account's OrganizationAccess status.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeOrganizationsAccess
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 71cbbf35-2b43-4674-8b20-03e45acb09bb
content-length: 311
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must have an organization setup before operating a SERVICE_MANAGED stack set</Message>
  </Error>
  <RequestId>71cbbf35-2b43-4674-8b20-03e45acb09bb</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribePublisher

Returns information about a CloudFormation extension publisher.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePublisher
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ab747e21-b176-4075-b4bc-cc48072e3791
content-length: 373
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>The account [000000000000] is not registered as a publisher, if you want to describe a specific publisher, please specify the publisherID</Message>
  </Error>
  <RequestId>ab747e21-b176-4075-b4bc-cc48072e3791</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DescribeResourceScan

Describes details of a resource scan.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeResourceScan
&Version=2010-05-15
&ResourceScanId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e3576362-a6c8-4cec-9d3c-47ffdf139362
content-length: 468
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resourceScanId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[a-z0-9-]+:cloudformation:[a-z0-9-]+:[0-9]{12}:resourceScan/[a-z0-9-]+</Message>
  </Error>
  <RequestId>e3576362-a6c8-4cec-9d3c-47ffdf139362</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackDriftDetectionStatus

Returns information about a stack drift detection operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackDriftDetectionStatus
&Version=2010-05-15
&StackDriftDetectionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2e268d22-9dfd-4a1a-b081-84314eed456c
content-length: 284
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack drift detection result [example] does not exist</Message>
  </Error>
  <RequestId>2e268d22-9dfd-4a1a-b081-84314eed456c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackEvents

Returns all stack related events for a specified stack in reverse chronological order.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackEvents
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 66fcfd02-4dde-44cd-b96f-a1571e5bac97
content-length: 261
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>66fcfd02-4dde-44cd-b96f-a1571e5bac97</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-describestackevents) for a successful call.

### DescribeStackInstance

Returns the stack instance that's associated with the specified StackSet, Amazon Web Services account, and Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackInstance
&Version=2010-05-15
&StackSetName=example
&StackInstanceAccount=example
&StackInstanceRegion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6fa2b6bb-8d88-4250-b74e-03df99367b29
content-length: 372
date: Thu, 03 Dec 2026 17:02:14 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;stackInstanceAccount&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9]{12}$</Message>
  </Error>
  <RequestId>6fa2b6bb-8d88-4250-b74e-03df99367b29</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackRefactor

Describes the stack refactor status.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackRefactor
&Version=2010-05-15
&StackRefactorId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0eb27f22-4fa8-4b24-86f5-86fba390b0fd
content-length: 285
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackRefactorNotFoundException</Code>
    <Message>Stack refactor [example] does not exist</Message>
  </Error>
  <RequestId>0eb27f22-4fa8-4b24-86f5-86fba390b0fd</RequestId>
</ErrorResponse>
```

`404` `StackRefactorNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeStackResource

Returns a description of the specified resource in the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackResource
&Version=2010-05-15
&StackName=example
&LogicalResourceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b4aaa05f-f5c1-493a-a794-f75fed6452f2
content-length: 271
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack &apos;example&apos; does not exist</Message>
  </Error>
  <RequestId>b4aaa05f-f5c1-493a-a794-f75fed6452f2</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackResourceDrifts

Returns drift information for the resources that have been checked for drift in the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackResourceDrifts
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d99cdebc-9ca5-44a6-93f6-59050ca6fa8c
content-length: 261
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>d99cdebc-9ca5-44a6-93f6-59050ca6fa8c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackResources

Returns Amazon Web Services resource descriptions for running and deleted stacks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackResources
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 57e411d7-56ec-4f3d-85ef-e21ee5a49f4a
content-length: 288
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either StackName or PhysicalResourceId must be specified.</Message>
  </Error>
  <RequestId>57e411d7-56ec-4f3d-85ef-e21ee5a49f4a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-describestackresources) for a successful call.

### DescribeStackSet

Returns the description of the specified StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 3dfc4f43-0544-4478-ab98-48fb911abee3
content-length: 267
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>3dfc4f43-0544-4478-ab98-48fb911abee3</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeStackSetOperation

Returns the description of the specified StackSet operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackSetOperation
&Version=2010-05-15
&StackSetName=example
&OperationId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6eada997-a979-4c76-85fc-6507c51c76d7
content-length: 267
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>6eada997-a979-4c76-85fc-6507c51c76d7</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeStacks

Returns the description for the specified stack; if no stack name was specified, then it returns the description for all the stacks created.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStacks
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1573
date: Thu, 03 Dec 2026 17:02:14 GMT

<DescribeStacksResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeStacksResult>
    <Stacks>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/a4a3be5e-a95b-74cf-ee86-8a0a4220549c</StackId>
        <StackName>docs-demo</StackName>
        <Description>docs demo: one SQS queue</Description>
        <Parameters>
          <member>
            <ParameterKey>QueueName</ParameterKey>
            <ParameterValue>docs-demo-cfn-queue</ParameterValue>
          </member>
        </Parameters>
        <CreationTime>2026-12-03T17:02:14.02829Z</CreationTime>
        <RollbackConfiguration></RollbackConfiguration>
        <StackStatus>DELETE_IN_PROGRESS</StackStatus>
        <StackStatusReason>User Initiated</StackStatusReason>
        <DisableRollback>false</DisableRollback>
        <DeploymentConfig>
          <Mode>STANDARD</Mode>
… (32 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeType

Returns detailed information about an extension from the CloudFormation registry in your current account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 56081612-3472-4fb5-acc4-a4b312e1b0c2
content-length: 317
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>56081612-3472-4fb5-acc4-a4b312e1b0c2</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DescribeTypeRegistration

Returns information about an extension's registration, including its current status and type and version identifiers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTypeRegistration
&Version=2010-05-15
&RegistrationToken=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a7835252-96eb-42d5-bcd1-37f979452eaf
content-length: 251
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>UUID is invalid</Message>
  </Error>
  <RequestId>a7835252-96eb-42d5-bcd1-37f979452eaf</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DetectStackDrift

Detects whether a stack's actual configuration differs, or has drifted, from its expected configuration, as defined in the stack template and any values specified as template parameters.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetectStackDrift
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bc5754a5-35b1-4472-8e25-d1aab91d81d1
content-length: 261
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>bc5754a5-35b1-4472-8e25-d1aab91d81d1</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DetectStackResourceDrift

Returns information about whether a resource's actual configuration differs, or has drifted, from its expected configuration, as defined in the stack template and any values specified as template parameters.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetectStackResourceDrift
&Version=2010-05-15
&StackName=example
&LogicalResourceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0c4f5251-c10d-4639-9842-d1555d6aad4c
content-length: 261
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>0c4f5251-c10d-4639-9842-d1555d6aad4c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DetectStackSetDrift

Detect drift on a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetectStackSetDrift
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 64fde56d-b5af-4caa-8c50-d3fdef59912b
content-length: 267
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>64fde56d-b5af-4caa-8c50-d3fdef59912b</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EstimateTemplateCost

Returns the estimated monthly cost of a template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EstimateTemplateCost
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d59f15ac-8744-439b-9948-7c04420fd88a
content-length: 283
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either TemplateBody or TemplateURL must be specified</Message>
  </Error>
  <RequestId>d59f15ac-8744-439b-9948-7c04420fd88a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ExecuteChangeSet

Updates a stack using the input information that was provided when the specified change set was created.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExecuteChangeSet
&Version=2010-05-15
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4bfc4ee4-a22e-4cc5-90c8-c5cda5a4104c
content-length: 313
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>StackName must be specified if ChangeSetName is not specified as an ARN: [example]</Message>
  </Error>
  <RequestId>4bfc4ee4-a22e-4cc5-90c8-c5cda5a4104c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ExecuteStackRefactor

Executes the stack refactor operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExecuteStackRefactor
&Version=2010-05-15
&StackRefactorId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8b53733b-c391-49cc-bfed-02f7d61769f4
content-length: 270
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack refactor [example] does not exist</Message>
  </Error>
  <RequestId>8b53733b-c391-49cc-bfed-02f7d61769f4</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetGeneratedTemplate

Retrieves a generated template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 4afb5f09-08c9-4db4-baa8-c54e5cfb5235
content-length: 456
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>GeneratedTemplateNotFound</Code>
    <Message>Template with arn example does not exist (Service: CfnTemplateGenerationServiceLambda; Status Code: 400; Error Code: GeneratedTemplateNotFoundException; Request ID: 4afb5f09-08c9-4db4-baa8-c54e5cfb5235; Proxy: null)</Message>
  </Error>
  <RequestId>4afb5f09-08c9-4db4-baa8-c54e5cfb5235</RequestId>
</ErrorResponse>
```

`404` `GeneratedTemplateNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetHookResult

Retrieves detailed information and remediation guidance for a Hook invocation result.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetHookResult
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 849844f1-2e1c-4b2d-b8b2-b2649183d3b5
content-length: 261
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>HookResultId must be specified</Message>
  </Error>
  <RequestId>849844f1-2e1c-4b2d-b8b2-b2649183d3b5</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetStackPolicy

Returns the stack policy for a specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetStackPolicy
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c6fa4ed8-9e05-425f-b79f-18cd33446d07
content-length: 260
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack: example does not exist</Message>
  </Error>
  <RequestId>c6fa4ed8-9e05-425f-b79f-18cd33446d07</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetTemplate

Returns the template body for a specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTemplate
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 02295b9a-096e-42c7-84ab-40a21cb67221
content-length: 282
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either StackName or ChangeSetName must be specified</Message>
  </Error>
  <RequestId>02295b9a-096e-42c7-84ab-40a21cb67221</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetTemplateSummary

Returns information about a new or existing template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTemplateSummary
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 88d1976f-5c00-4746-9f06-9ad7860c41e5
content-length: 304
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Exactly one of Template URL, Template Body, Stack Name must be specified.</Message>
  </Error>
  <RequestId>88d1976f-5c00-4746-9f06-9ad7860c41e5</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ImportStacksToStackSet

Import existing stacks into a new StackSets.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ImportStacksToStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0d74e832-d089-4cc6-8516-c71376653cfe
content-length: 279
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either StackIds or StackIdsUrl must be specified</Message>
  </Error>
  <RequestId>0d74e832-d089-4cc6-8516-c71376653cfe</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListChangeSets

Returns the ID and status of each active change set for a stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListChangeSets
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6fdf9898-5030-4eb3-b541-b80c0cc1033e
content-length: 261
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>6fdf9898-5030-4eb3-b541-b80c0cc1033e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListExports

Lists all exported output values in the account and Region in which you call this action.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListExports
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 257
date: Thu, 03 Dec 2026 17:02:14 GMT

<ListExportsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListExportsResult>
    <Exports></Exports>
  </ListExportsResult>
  <ResponseMetadata>
    <RequestId>f4f6664f-5f97-427f-98d0-e2a9f9a2cc45</RequestId>
  </ResponseMetadata>
</ListExportsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListGeneratedTemplates

Lists your generated templates in this Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListGeneratedTemplates
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 305
date: Thu, 03 Dec 2026 17:02:14 GMT

<ListGeneratedTemplatesResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListGeneratedTemplatesResult>
    <Summaries></Summaries>
  </ListGeneratedTemplatesResult>
  <ResponseMetadata>
    <RequestId>e5b1df8f-1041-4929-a9dd-677d3b697774</RequestId>
  </ResponseMetadata>
</ListGeneratedTemplatesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListHookResults

Returns summaries of invoked Hooks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListHookResults
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 281
date: Thu, 03 Dec 2026 17:02:14 GMT

<ListHookResultsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListHookResultsResult>
    <HookResults></HookResults>
  </ListHookResultsResult>
  <ResponseMetadata>
    <RequestId>b271c63c-64ce-4421-93f3-71deb05cd8c8</RequestId>
  </ResponseMetadata>
</ListHookResultsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListImports

Lists all stacks that are importing an exported output value.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListImports
&Version=2010-05-15
&ExportName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ba506ff7-a19d-442e-bdbb-c1009aec53aa
content-length: 273
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Export &apos;example&apos; does not exist.</Message>
  </Error>
  <RequestId>ba506ff7-a19d-442e-bdbb-c1009aec53aa</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListResourceScanRelatedResources

Lists the related resources for a list of resources from a resource scan.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 239
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListResourceScanRelatedResources
&Version=2010-05-15
&ResourceScanId=example
&Resources.member.1.ResourceType=example
&Resources.member.1.ResourceIdentifier.entry.1.key=example
&Resources.member.1.ResourceIdentifier.entry.1.value=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1d9f4045-1f07-4132-88c7-caaf2aedeba0
content-length: 468
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resourceScanId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[a-z0-9-]+:cloudformation:[a-z0-9-]+:[0-9]{12}:resourceScan/[a-z0-9-]+</Message>
  </Error>
  <RequestId>1d9f4045-1f07-4132-88c7-caaf2aedeba0</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListResourceScanResources

Lists the resources from a resource scan.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListResourceScanResources
&Version=2010-05-15
&ResourceScanId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e85b690b-2280-4ba6-98e1-fc2240535a10
content-length: 468
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resourceScanId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[a-z0-9-]+:cloudformation:[a-z0-9-]+:[0-9]{12}:resourceScan/[a-z0-9-]+</Message>
  </Error>
  <RequestId>e85b690b-2280-4ba6-98e1-fc2240535a10</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListResourceScans

List the resource scans from newest to oldest.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListResourceScans
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 309
date: Thu, 03 Dec 2026 17:02:14 GMT

<ListResourceScansResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListResourceScansResult>
    <ResourceScanSummaries></ResourceScanSummaries>
  </ListResourceScansResult>
  <ResponseMetadata>
    <RequestId>078e8691-03dd-4f93-b92d-fd778f8ac809</RequestId>
  </ResponseMetadata>
</ListResourceScansResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListStackInstanceResourceDrifts

Returns drift information for resources in a stack instance.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackInstanceResourceDrifts
&Version=2010-05-15
&StackSetName=example
&StackInstanceAccount=example
&StackInstanceRegion=example
&OperationId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 950ac7a8-5a83-476b-ac77-7644afaed910
content-length: 372
date: Thu, 03 Dec 2026 17:02:14 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;stackInstanceAccount&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ^[0-9]{12}$</Message>
  </Error>
  <RequestId>950ac7a8-5a83-476b-ac77-7644afaed910</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListStackInstances

Returns summary information about stack instances that are associated with the specified StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackInstances
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: bd55cdf9-108c-4fc2-8cf7-fba95e01638d
content-length: 267
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>bd55cdf9-108c-4fc2-8cf7-fba95e01638d</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackRefactorActions

Lists the stack refactor actions that will be taken after calling the ExecuteStackRefactor action.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackRefactorActions
&Version=2010-05-15
&StackRefactorId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e782e86c-feb1-4897-b3e3-95bfdeeb3e17
content-length: 285
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackRefactorNotFoundException</Code>
    <Message>Stack refactor [example] does not exist</Message>
  </Error>
  <RequestId>e782e86c-feb1-4897-b3e3-95bfdeeb3e17</RequestId>
</ErrorResponse>
```

`404` `StackRefactorNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackRefactors

Lists all account stack refactor operations and their statuses.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackRefactors
&Version=2010-05-15
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: ceec6c21-ac47-42e0-a4fb-41a8711185b1
content-length: 311
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation ListStackRefactors is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>ceec6c21-ac47-42e0-a4fb-41a8711185b1</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### ListStackResources

Returns descriptions of all resources of the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackResources
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 76df2b52-dfda-4375-a622-0dd844fdf924
content-length: 267
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack with id example does not exist</Message>
  </Error>
  <RequestId>76df2b52-dfda-4375-a622-0dd844fdf924</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListStackSetAutoDeploymentTargets

Returns summary information about deployment targets for a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackSetAutoDeploymentTargets
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 53174427-c6bd-422b-a19c-556d93aee0d8
content-length: 267
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>53174427-c6bd-422b-a19c-556d93aee0d8</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackSetOperationResults

Returns summary information about the results of a StackSet operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackSetOperationResults
&Version=2010-05-15
&StackSetName=example
&OperationId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: a0b05aa2-922c-442a-9070-511bcfc683b4
content-length: 267
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>a0b05aa2-922c-442a-9070-511bcfc683b4</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackSetOperations

Returns summary information about operations performed on a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackSetOperations
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c54415d7-c8c6-4383-83e2-d8d4252bd452
content-length: 267
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>c54415d7-c8c6-4383-83e2-d8d4252bd452</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackSets

Returns summary information about StackSets that are associated with the user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackSets
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 269
date: Thu, 03 Dec 2026 17:02:14 GMT

<ListStackSetsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListStackSetsResult>
    <Summaries></Summaries>
  </ListStackSetsResult>
  <ResponseMetadata>
    <RequestId>5627ac92-c995-463f-a866-083c87772680</RequestId>
  </ResponseMetadata>
</ListStackSetsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListStacks

Returns the summary information for stacks whose status matches the specified StackStatusFilter.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStacks
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 954
date: Thu, 03 Dec 2026 17:02:14 GMT

<ListStacksResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListStacksResult>
    <StackSummaries>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/a4a3be5e-a95b-74cf-ee86-8a0a4220549c</StackId>
        <StackName>docs-demo</StackName>
        <TemplateDescription>docs demo: one SQS queue</TemplateDescription>
        <CreationTime>2026-12-03T17:02:14.02829Z</CreationTime>
        <StackStatus>DELETE_IN_PROGRESS</StackStatus>
        <StackStatusReason>User Initiated</StackStatusReason>
        <DriftInformation>
          <StackDriftStatus>NOT_CHECKED</StackDriftStatus>
        </DriftInformation>
        <LastOperations>
          <member>
            <OperationType>DELETE_STACK</OperationType>
            <OperationId>0c149201-0f4a-9633-eaf9-490d078a50f3</OperationId>
          </member>
        </LastOperations>
      </member>
… (6 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTypeRegistrations

Returns a list of registration tokens for the specified extension(s).

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTypeRegistrations
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 325
date: Thu, 03 Dec 2026 17:02:14 GMT

<ListTypeRegistrationsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListTypeRegistrationsResult>
    <RegistrationTokenList></RegistrationTokenList>
  </ListTypeRegistrationsResult>
  <ResponseMetadata>
    <RequestId>04b7e68c-5a59-4f5d-9e54-7c87962fcd8a</RequestId>
  </ResponseMetadata>
</ListTypeRegistrationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListTypeVersions

Returns summary information about the versions of an extension.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTypeVersions
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 061a35c8-53a7-4d89-9ae6-6568c229d34e
content-length: 317
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>061a35c8-53a7-4d89-9ae6-6568c229d34e</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### ListTypes

Returns summary information about all extensions, including your private resource types, modules, and Hooks as well as all public extensions from Amazon Web Services and third-party publishers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTypes
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 261
date: Thu, 03 Dec 2026 17:02:14 GMT

<ListTypesResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListTypesResult>
    <TypeSummaries></TypeSummaries>
  </ListTypesResult>
  <ResponseMetadata>
    <RequestId>f532d54a-b356-4838-8e0c-72add6f76e51</RequestId>
  </ResponseMetadata>
</ListTypesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### PublishType

Publishes the specified extension to the CloudFormation registry as a public extension in this Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PublishType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bf74103e-2940-45f4-8404-0ed15b202f76
content-length: 317
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>bf74103e-2940-45f4-8404-0ed15b202f76</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### RecordHandlerProgress

Reports progress of a resource handler to CloudFormation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RecordHandlerProgress
&Version=2010-05-15
&BearerToken=example
&OperationStatus=PENDING
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 621ebffe-8056-41e0-a7ea-3baa163d8039
content-length: 273
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>BearerToken &apos;example&apos; is invalid</Message>
  </Error>
  <RequestId>621ebffe-8056-41e0-a7ea-3baa163d8039</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RegisterPublisher

Registers your account as a publisher of public extensions in the CloudFormation registry.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterPublisher
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 689069c5-3afe-4fbc-ac6a-9e0e76eb766d
content-length: 424
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>AcceptTermsAndConditions must be true: the terms and conditions for publishing extensions in the CloudFormation registry have to be accepted to register as a publisher of public extensions</Message>
  </Error>
  <RequestId>689069c5-3afe-4fbc-ac6a-9e0e76eb766d</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### RegisterType

Registers an extension with the CloudFormation service.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterType
&Version=2010-05-15
&TypeName=examplexxx
&SchemaHandlerPackage=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7d604515-57a9-4c23-9917-c54f2f0c5ef7
content-length: 424
date: Thu, 03 Dec 2026 17:02:14 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;examplexxx&apos; at &apos;typeName&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: ^[A-Za-z0-9]{2,64}::[A-Za-z0-9]{2,64}::[A-Za-z0-9]{2,64}(::MODULE){0,1}$</Message>
  </Error>
  <RequestId>7d604515-57a9-4c23-9917-c54f2f0c5ef7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RemoveAlias

Removes an alias from a stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveAlias
&Version=2010-05-15
&AliasName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b8891e20-e692-4e3b-a004-b9da10a10e58
content-length: 261
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Alias [example] does not exist</Message>
  </Error>
  <RequestId>b8891e20-e692-4e3b-a004-b9da10a10e58</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RollbackStack

When specifying RollbackStack, you preserve the state of previously provisioned resources when an operation fails.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RollbackStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 681ac81b-c6ae-404a-9dd2-6e021da8a9fd
content-length: 261
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>681ac81b-c6ae-404a-9dd2-6e021da8a9fd</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetAlias

Assigns an alias to an existing stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetAlias
&Version=2010-05-15
&StackName=example
&AliasName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e78b2f6d-e1a6-417a-8147-71c13a945a30
content-length: 261
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>e78b2f6d-e1a6-417a-8147-71c13a945a30</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetStackPolicy

Sets a stack policy for a specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetStackPolicy
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2b9da9aa-62c2-472e-b386-d02e72416697
content-length: 289
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either StackPolicyBody or StackPolicyURL must be specified</Message>
  </Error>
  <RequestId>2b9da9aa-62c2-472e-b386-d02e72416697</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetTypeConfiguration

Specifies the configuration data for a CloudFormation extension, such as a resource or Hook, in the given account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetTypeConfiguration
&Version=2010-05-15
&Configuration=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 51324cdc-50bf-436c-bc6a-1555813b763b
content-length: 321
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either TypeArn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>51324cdc-50bf-436c-bc6a-1555813b763b</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### SetTypeDefaultVersion

Specify the default version of an extension.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetTypeDefaultVersion
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2eacd146-bec1-4735-b01b-3f4b0dc219b9
content-length: 317
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>2eacd146-bec1-4735-b01b-3f4b0dc219b9</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### SignalResource

Sends a signal to the specified resource with a success or failure status.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SignalResource
&Version=2010-05-15
&StackName=example
&LogicalResourceId=example
&UniqueId=example
&Status=SUCCESS
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3e3a2787-8d0d-46d4-85c8-2e2bd48bce6e
content-length: 259
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack example does not exist</Message>
  </Error>
  <RequestId>3e3a2787-8d0d-46d4-85c8-2e2bd48bce6e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### StartResourceScan

Starts a scan of the resources in this account in this Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartResourceScan
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 390
date: Thu, 03 Dec 2026 17:02:14 GMT

<StartResourceScanResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <StartResourceScanResult>
    <ResourceScanId>arn:aws:cloudformation:us-east-1:000000000000:resourceScan/b2c9e4c7-111e-7fe7-0bf8-e454f337de92</ResourceScanId>
  </StartResourceScanResult>
  <ResponseMetadata>
    <RequestId>70ff2c2a-c1c5-4381-a7ff-86e2e8e96ffe</RequestId>
  </ResponseMetadata>
</StartResourceScanResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### StopStackSetOperation

Stops an in-progress operation on a StackSet and its associated stack instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopStackSetOperation
&Version=2010-05-15
&StackSetName=example
&OperationId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 25695cda-832b-4857-9a14-01a8a65f9c60
content-length: 267
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>25695cda-832b-4857-9a14-01a8a65f9c60</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TestType

Tests a registered extension to make sure it meets all necessary requirements for being published in the CloudFormation registry.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TestType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6d965485-cd38-46e0-b62e-e4a88583e756
content-length: 317
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>6d965485-cd38-46e0-b62e-e4a88583e756</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### UpdateGeneratedTemplate

Updates a generated template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: bd89335e-aa40-48dc-b0d0-ad627d27ed8f
content-length: 456
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>GeneratedTemplateNotFound</Code>
    <Message>Template with arn example does not exist (Service: CfnTemplateGenerationServiceLambda; Status Code: 400; Error Code: GeneratedTemplateNotFoundException; Request ID: bd89335e-aa40-48dc-b0d0-ad627d27ed8f; Proxy: null)</Message>
  </Error>
  <RequestId>bd89335e-aa40-48dc-b0d0-ad627d27ed8f</RequestId>
</ErrorResponse>
```

`404` `GeneratedTemplateNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateStack

Updates a stack as specified in the template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2d32da00-b5ff-4873-b257-ec675033e4e6
content-length: 286
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>2d32da00-b5ff-4873-b257-ec675033e4e6</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateStackInstances

Updates the parameter values for stack instances for the specified accounts, within the specified Amazon Web Services Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateStackInstances
&Version=2010-05-15
&StackSetName=example
&Regions.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d42bdf14-d10f-46f0-8b55-34279e4d5a12
content-length: 307
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify at least one value for either Accounts or DeploymentTargets</Message>
  </Error>
  <RequestId>d42bdf14-d10f-46f0-8b55-34279e4d5a12</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateStackSet

Updates the StackSet and associated stack instances in the specified accounts and Amazon Web Services Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0e83f8f1-50e6-486f-997b-3b50a63c2cfe
content-length: 286
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>0e83f8f1-50e6-486f-997b-3b50a63c2cfe</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateTerminationProtection

Updates termination protection for the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateTerminationProtection
&Version=2010-05-15
&EnableTerminationProtection=false
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0c491ffe-0cdd-49b3-a136-a19f5e03973f
content-length: 261
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>0c491ffe-0cdd-49b3-a136-a19f5e03973f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ValidateTemplate

Validates a specified template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T170214Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ValidateTemplate
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 210d30f0-5327-4f2e-aadf-3573042eb634
content-length: 283
date: Thu, 03 Dec 2026 17:02:14 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either TemplateBody or TemplateURL must be specified</Message>
  </Error>
  <RequestId>210d30f0-5327-4f2e-aadf-3573042eb634</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-validatetemplate) for a successful call.
