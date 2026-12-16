# AWS CloudFormation

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `CloudFormation`
- **sigv4 signing name:** `cloudformation`
- **Endpoint prefix:** `cloudformation`
- **ARN namespace:** `cloudformation`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `cloudformation`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261216T095638Z
Content-Length: 585
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ValidateTemplate
&Version=2010-05-15
&TemplateBody=%7B%22AWSTemplateFormatVersion%22%3A%222010-09-09%22%2C%22Description%22%3A%22docs%20demo%3A%20one%20SQS%20queue%22%2C%22Parameters%22%3A%7B%22QueueName%22%3A%7B%22Type%22%3A%22String%22%2C%22Default%22%3A%22docs-demo-cfn-queue%22%7D%7D%2C%22Resources%22%3A%7B%22Queue%22%3A%7B%22Type%22%3A%22AWS%3A%3ASQS%3A%3AQueue%22%2C%22Properties%22%3A%7B%22QueueName%22%3A%7B%22Ref%22%3A%22QueueName%22%7D%2C%22VisibilityTimeout%22%3A60%7D%7D%7D%2C%22Outputs%22%3A%7B%22QueueUrl%22%3A%7B%22Value%22%3A%7B%22Ref%22%3A%22Queue%22%7D%7D%7D%7D
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 519
date: Wed, 16 Dec 2026 09:56:38 GMT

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
    <RequestId>82ed6c89-c5e2-42cc-9ade-890216ac48c8</RequestId>
  </ResponseMetadata>
</ValidateTemplateResponse>
```

### 2. CreateStack

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 750
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Wed, 16 Dec 2026 09:56:38 GMT

<CreateStackResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <CreateStackResult>
    <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/48bde82c-8509-5d27-e317-03ee6c81ceb6</StackId>
    <OperationId>75aad78c-dfbd-aa67-5ce5-3a9695fd5fd4</OperationId>
  </CreateStackResult>
  <ResponseMetadata>
    <RequestId>fe3df40b-17bc-4881-b04b-cabe5cee5afd</RequestId>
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
X-Amz-Date: 20261216T095638Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStacks
&Version=2010-05-15
&StackName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1425
date: Wed, 16 Dec 2026 09:56:38 GMT

<DescribeStacksResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeStacksResult>
    <Stacks>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/48bde82c-8509-5d27-e317-03ee6c81ceb6</StackId>
        <StackName>docs-demo</StackName>
        <Description>docs demo: one SQS queue</Description>
        <Parameters>
          <member>
            <ParameterKey>QueueName</ParameterKey>
            <ParameterValue>docs-demo-cfn-queue</ParameterValue>
          </member>
        </Parameters>
        <CreationTime>2026-12-16T09:56:38.745633Z</CreationTime>
        <RollbackConfiguration></RollbackConfiguration>
        <StackStatus>CREATE_IN_PROGRESS</StackStatus>
        <StackStatusReason>User Initiated</StackStatusReason>
        <DisableRollback>false</DisableRollback>
        <DeploymentConfig>
          <Mode>STANDARD</Mode>
          <DisableRollback>false</DisableRollback>
        </DeploymentConfig>
        <NotificationARNs></NotificationARNs>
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
            <OperationId>75aad78c-dfbd-aa67-5ce5-3a9695fd5fd4</OperationId>
          </member>
        </LastOperations>
      </member>
    </Stacks>
  </DescribeStacksResult>
  <ResponseMetadata>
    <RequestId>8e3c1073-d0c1-45cb-b9de-1ee59b0d4aa0</RequestId>
  </ResponseMetadata>
</DescribeStacksResponse>
```

### 4. DescribeStackResources

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackResources
&Version=2010-05-15
&StackName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 315
date: Wed, 16 Dec 2026 09:56:38 GMT

<DescribeStackResourcesResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeStackResourcesResult>
    <StackResources></StackResources>
  </DescribeStackResourcesResult>
  <ResponseMetadata>
    <RequestId>123b2138-1b0f-4a26-9be2-7f912bf2a1bb</RequestId>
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
X-Amz-Date: 20261216T095638Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackEvents
&Version=2010-05-15
&StackName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 3598
date: Wed, 16 Dec 2026 09:56:38 GMT

<DescribeStackEventsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeStackEventsResult>
    <StackEvents>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/48bde82c-8509-5d27-e317-03ee6c81ceb6</StackId>
        <EventId>f44d3f7f-4d7e-f654-bc0d-be23b591217b</EventId>
        <StackName>docs-demo</StackName>
        <OperationId>75aad78c-dfbd-aa67-5ce5-3a9695fd5fd4</OperationId>
        <LogicalResourceId>Queue</LogicalResourceId>
        <PhysicalResourceId>https://127.0.0.1:9297/000000000000/docs-demo-cfn-queue</PhysicalResourceId>
        <ResourceType>AWS::SQS::Queue</ResourceType>
        <Timestamp>2026-12-16T09:56:38.745636Z</Timestamp>
        <ResourceStatus>CREATE_IN_PROGRESS</ResourceStatus>
        <ResourceStatusReason>Eventual consistency check initiated</ResourceStatusReason>
        <ResourceProperties>{&quot;QueueName&quot;:&quot;docs-demo-cfn-queue&quot;,&quot;VisibilityTimeout&quot;:60}</ResourceProperties>
        <ClientRequestToken>611150f7-5c07-8657-a426-4a5e890149aa</ClientRequestToken>
        <DetailedStatus>CONFIGURATION_COMPLETE</DetailedStatus>
      </member>
      <member>
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/48bde82c-8509-5d27-e317-03ee6c81ceb6</StackId>
        <EventId>4beb0d0c-9ff5-2704-48c1-d63dde0eeda8</EventId>
        <StackName>docs-demo</StackName>
        <OperationId>75aad78c-dfbd-aa67-5ce5-3a9695fd5fd4</OperationId>
        <LogicalResourceId>Queue</LogicalResourceId>
        <PhysicalResourceId>https://127.0.0.1:9297/000000000000/docs-demo-cfn-queue</PhysicalResourceId>
        <ResourceType>AWS::SQS::Queue</ResourceType>
        <Timestamp>2026-12-16T09:56:38.745635Z</Timestamp>
        <ResourceStatus>CREATE_IN_PROGRESS</ResourceStatus>
        <ResourceStatusReason>Resource creation Initiated</ResourceStatusReason>
        <ResourceProperties>{&quot;QueueName&quot;:&quot;docs-demo-cfn-queue&quot;,&quot;VisibilityTimeout&quot;:60}</ResourceProperties>
        <ClientRequestToken>611150f7-5c07-8657-a426-4a5e890149aa</ClientRequestToken>
      </member>
      <member>
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/48bde82c-8509-5d27-e317-03ee6c81ceb6</StackId>
        <EventId>a887c8af-ac06-4f8c-bf8f-0c8377c248ae</EventId>
        <StackName>docs-demo</StackName>
        <OperationId>75aad78c-dfbd-aa67-5ce5-3a9695fd5fd4</OperationId>
        <LogicalResourceId>Queue</LogicalResourceId>
        <PhysicalResourceId></PhysicalResourceId>
        <ResourceType>AWS::SQS::Queue</ResourceType>
        <Timestamp>2026-12-16T09:56:38.745634Z</Timestamp>
        <ResourceStatus>CREATE_IN_PROGRESS</ResourceStatus>
        <ResourceProperties>{&quot;QueueName&quot;:&quot;docs-demo-cfn-queue&quot;,&quot;VisibilityTimeout&quot;:60}</ResourceProperties>
        <ClientRequestToken>611150f7-5c07-8657-a426-4a5e890149aa</ClientRequestToken>
      </member>
      <member>
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/48bde82c-8509-5d27-e317-03ee6c81ceb6</StackId>
        <EventId>4481b749-5ff4-e1d5-d3da-c93a268b1fe3</EventId>
        <StackName>docs-demo</StackName>
        <OperationId>75aad78c-dfbd-aa67-5ce5-3a9695fd5fd4</OperationId>
        <LogicalResourceId>docs-demo</LogicalResourceId>
        <PhysicalResourceId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/48bde82c-8509-5d27-e317-03ee6c81ceb6</PhysicalResourceId>
        <ResourceType>AWS::CloudFormation::Stack</ResourceType>
        <Timestamp>2026-12-16T09:56:38.745633Z</Timestamp>
        <ResourceStatus>CREATE_IN_PROGRESS</ResourceStatus>
        <ResourceStatusReason>User Initiated</ResourceStatusReason>
        <ClientRequestToken>611150f7-5c07-8657-a426-4a5e890149aa</ClientRequestToken>
      </member>
    </StackEvents>
  </DescribeStackEventsResult>
… (4 more lines)
```

### 6. DeleteStack

Deletes the queue too.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteStack
&Version=2010-05-15
&StackName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 238
date: Wed, 16 Dec 2026 09:56:38 GMT

<DeleteStackResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DeleteStackResult></DeleteStackResult>
  <ResponseMetadata>
    <RequestId>d2458740-83fb-4c48-a00b-cb3d6b56d64e</RequestId>
  </ResponseMetadata>
</DeleteStackResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 92 operations, 16 accepted the placeholder call, 0 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.1285* answered `501` in 1.0.1031.

### ActivateOrganizationsAccess

Activate trusted access with Organizations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ActivateOrganizationsAccess
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0a6eafe4-d6e0-45ec-8d4e-ee31809f70c3
content-length: 311
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must have an organization setup before operating a SERVICE_MANAGED stack set</Message>
  </Error>
  <RequestId>0a6eafe4-d6e0-45ec-8d4e-ee31809f70c3</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ActivateType

Activates a public third-party extension, such as a resource or module, to make it available for use in stack templates in your current account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ActivateType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 904a11dc-dd64-4d35-8332-1b7f80cd616b
content-length: 347
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either PublicTypeArn, or both Type and TypeName, must be specified to identify the public extension to activate</Message>
  </Error>
  <RequestId>904a11dc-dd64-4d35-8332-1b7f80cd616b</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### BatchDescribeTypeConfigurations

Returns configuration data for the specified CloudFormation extensions, from the CloudFormation registry in your current account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchDescribeTypeConfigurations
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 09afbf97-9626-4bd6-a1de-a38665959470
content-length: 329
date: Wed, 16 Dec 2026 09:56:38 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;typeConfigurationIdentifiers&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>09afbf97-9626-4bd6-a1de-a38665959470</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CancelUpdateStack

Cancels an update on the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelUpdateStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a1eb9ff9-291b-4863-bc32-f99a4d9b7dd3
content-length: 260
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack: example does not exist</Message>
  </Error>
  <RequestId>a1eb9ff9-291b-4863-bc32-f99a4d9b7dd3</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ContinueUpdateRollback

Continues rolling back a stack from UPDATE_ROLLBACK_FAILED to UPDATE_ROLLBACK_COMPLETE state.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ContinueUpdateRollback
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c8e25a63-3551-4eba-9f59-e530e51f8553
content-length: 260
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack: example does not exist</Message>
  </Error>
  <RequestId>c8e25a63-3551-4eba-9f59-e530e51f8553</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateChangeSet

Creates a list of changes that will be applied to a stack so that you can review the changes before executing them.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateChangeSet
&Version=2010-05-15
&StackName=example
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 64a2cb2e-0b35-4c28-9a8e-1f3b89f34399
content-length: 286
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>64a2cb2e-0b35-4c28-9a8e-1f3b89f34399</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateGeneratedTemplate

Creates a template from existing resources that are not already managed with CloudFormation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 540
date: Wed, 16 Dec 2026 09:56:38 GMT

<CreateGeneratedTemplateResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <CreateGeneratedTemplateResult>
    <GeneratedTemplateId>arn:aws:cloudformation:us-east-1:000000000000:generatedtemplate/3921e962-5dac-eb53-d60f-9fe4891de969</GeneratedTemplateId>
    <Arn>arn:aws:cloudformation:us-east-1:000000000000:generatedtemplate/3921e962-5dac-eb53-d60f-9fe4891de969</Arn>
  </CreateGeneratedTemplateResult>
  <ResponseMetadata>
    <RequestId>60277928-3784-4d25-a832-38f5c4bdee30</RequestId>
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
X-Amz-Date: 20261216T095638Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 77ad8eb5-472a-448f-8194-c07eb5eef3eb
content-length: 283
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either TemplateBody or TemplateURL must be specified</Message>
  </Error>
  <RequestId>77ad8eb5-472a-448f-8194-c07eb5eef3eb</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createstack) for a successful call.

### CreateStackInstances

Creates stack instances for the specified accounts, within the specified Amazon Web Services Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStackInstances
&Version=2010-05-15
&StackSetName=example
&Regions.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cfd8a4e2-e684-40db-8bcc-34dd5101b118
content-length: 307
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify at least one value for either Accounts or DeploymentTargets</Message>
  </Error>
  <RequestId>cfd8a4e2-e684-40db-8bcc-34dd5101b118</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateStackRefactor

Creates a refactor across multiple stacks, with the list of stacks and resources that are affected.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStackRefactor
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e370b657-c454-4cd1-bbe5-7480b6e39a7f
content-length: 317
date: Wed, 16 Dec 2026 09:56:38 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;stackDefinitions&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>e370b657-c454-4cd1-bbe5-7480b6e39a7f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateStackSet

Creates a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4fbbd932-d8d8-41de-9cb6-5696a78a763d
content-length: 283
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either TemplateBody or TemplateURL must be specified</Message>
  </Error>
  <RequestId>4fbbd932-d8d8-41de-9cb6-5696a78a763d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeactivateOrganizationsAccess

Deactivates trusted access with Organizations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeactivateOrganizationsAccess
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 565136ec-b516-4a80-8631-6affc66a2c0c
content-length: 311
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must have an organization setup before operating a SERVICE_MANAGED stack set</Message>
  </Error>
  <RequestId>565136ec-b516-4a80-8631-6affc66a2c0c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeactivateType

Deactivates a public third-party extension, such as a resource or module, or a CloudFormation Hook when you no longer use it.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeactivateType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: dc1a03e3-da06-4f76-ae74-feb35f54cbe6
content-length: 317
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>dc1a03e3-da06-4f76-ae74-feb35f54cbe6</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DeleteChangeSet

Deletes the specified change set.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteChangeSet
&Version=2010-05-15
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 84b453a3-00dd-4dd7-af90-74988365a7b7
content-length: 313
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>StackName must be specified if ChangeSetName is not specified as an ARN: [example]</Message>
  </Error>
  <RequestId>84b453a3-00dd-4dd7-af90-74988365a7b7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteGeneratedTemplate

Deleted a generated template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 286
date: Wed, 16 Dec 2026 09:56:38 GMT

<DeleteGeneratedTemplateResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DeleteGeneratedTemplateResult></DeleteGeneratedTemplateResult>
  <ResponseMetadata>
    <RequestId>08421f73-7632-4c32-98ac-616f37deaf83</RequestId>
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
X-Amz-Date: 20261216T095638Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 238
date: Wed, 16 Dec 2026 09:56:38 GMT

<DeleteStackResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DeleteStackResult></DeleteStackResult>
  <ResponseMetadata>
    <RequestId>5efec08f-67cd-448f-ac71-5186681607ad</RequestId>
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
X-Amz-Date: 20261216T095638Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteStackInstances
&Version=2010-05-15
&StackSetName=example
&Regions.member.1=example
&RetainStacks=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d8416df1-2f67-4c63-aff4-7980e11659cf
content-length: 307
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify at least one value for either Accounts or DeploymentTargets</Message>
  </Error>
  <RequestId>d8416df1-2f67-4c63-aff4-7980e11659cf</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteStackSet

Deletes a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 250
date: Wed, 16 Dec 2026 09:56:38 GMT

<DeleteStackSetResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DeleteStackSetResult></DeleteStackSetResult>
  <ResponseMetadata>
    <RequestId>e9b894c4-207c-4ac2-9b0d-380a90e89398</RequestId>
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
X-Amz-Date: 20261216T095638Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 280f8ebe-d515-47a7-85d3-e9f96276bd35
content-length: 317
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>280f8ebe-d515-47a7-85d3-e9f96276bd35</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DescribeAccountLimits

Retrieves your account's CloudFormation limits, such as the maximum number of stacks that you can create in your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountLimits
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 566
date: Wed, 16 Dec 2026 09:56:38 GMT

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
    <RequestId>c49dc8ec-87af-4aaf-aa2c-94f9a1a0e091</RequestId>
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
X-Amz-Date: 20261216T095638Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeChangeSet
&Version=2010-05-15
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9c68c1e8-e7b5-4116-b8de-68c35f5ad29f
content-length: 313
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>StackName must be specified if ChangeSetName is not specified as an ARN: [example]</Message>
  </Error>
  <RequestId>9c68c1e8-e7b5-4116-b8de-68c35f5ad29f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeChangeSetHooks

Returns Hook-related information for the change set and a list of changes that CloudFormation makes when you run the change set.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeChangeSetHooks
&Version=2010-05-15
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6e250dde-d094-4203-ab02-051ed16eae2c
content-length: 313
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>StackName must be specified if ChangeSetName is not specified as an ARN: [example]</Message>
  </Error>
  <RequestId>6e250dde-d094-4203-ab02-051ed16eae2c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeEvents

Returns CloudFormation events based on flexible query criteria.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 111a3487-10d0-4c76-9fda-31c4ddf0849b
content-length: 296
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>One of ChangeSetName, OperationId or StackName must be specified.</Message>
  </Error>
  <RequestId>111a3487-10d0-4c76-9fda-31c4ddf0849b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeGeneratedTemplate

Describes a generated template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: af71f5ad-8718-4058-a271-fb1fbccc1e7e
content-length: 456
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>GeneratedTemplateNotFound</Code>
    <Message>Template with arn example does not exist (Service: CfnTemplateGenerationServiceLambda; Status Code: 400; Error Code: GeneratedTemplateNotFoundException; Request ID: af71f5ad-8718-4058-a271-fb1fbccc1e7e; Proxy: null)</Message>
  </Error>
  <RequestId>af71f5ad-8718-4058-a271-fb1fbccc1e7e</RequestId>
</ErrorResponse>
```

`404` `GeneratedTemplateNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeOrganizationsAccess

Retrieves information about the account's OrganizationAccess status.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeOrganizationsAccess
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 569dcefc-8b25-4c90-8ec3-4ebcb2ea7dee
content-length: 311
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must have an organization setup before operating a SERVICE_MANAGED stack set</Message>
  </Error>
  <RequestId>569dcefc-8b25-4c90-8ec3-4ebcb2ea7dee</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribePublisher

Returns information about a CloudFormation extension publisher.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePublisher
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 854814f9-0590-448e-a343-fbf1892b00ca
content-length: 373
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>The account [000000000000] is not registered as a publisher, if you want to describe a specific publisher, please specify the publisherID</Message>
  </Error>
  <RequestId>854814f9-0590-448e-a343-fbf1892b00ca</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DescribeResourceScan

Describes details of a resource scan.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeResourceScan
&Version=2010-05-15
&ResourceScanId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4ad94cd2-6cb9-4c3f-8b75-88efe32727b9
content-length: 468
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resourceScanId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[a-z0-9-]+:cloudformation:[a-z0-9-]+:[0-9]{12}:resourceScan/[a-z0-9-]+</Message>
  </Error>
  <RequestId>4ad94cd2-6cb9-4c3f-8b75-88efe32727b9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackDriftDetectionStatus

Returns information about a stack drift detection operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackDriftDetectionStatus
&Version=2010-05-15
&StackDriftDetectionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 98c6cb13-a5ba-448a-a5b2-5bad53ef32ef
content-length: 284
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack drift detection result [example] does not exist</Message>
  </Error>
  <RequestId>98c6cb13-a5ba-448a-a5b2-5bad53ef32ef</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackEvents

Returns all stack related events for a specified stack in reverse chronological order.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackEvents
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a69838f7-758b-4768-a587-ea58793dc85c
content-length: 261
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>a69838f7-758b-4768-a587-ea58793dc85c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-describestackevents) for a successful call.

### DescribeStackInstance

Returns the stack instance that's associated with the specified StackSet, Amazon Web Services account, and Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackInstance
&Version=2010-05-15
&StackSetName=example
&StackInstanceAccount=example
&StackInstanceRegion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5084b1f7-729e-4fe2-b3b9-b934c602de3a
content-length: 370
date: Wed, 16 Dec 2026 09:56:38 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;stackInstanceAccount&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9]{12}</Message>
  </Error>
  <RequestId>5084b1f7-729e-4fe2-b3b9-b934c602de3a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackRefactor

Describes the stack refactor status.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackRefactor
&Version=2010-05-15
&StackRefactorId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2ac798cd-afa2-4362-a70f-179d282cb511
content-length: 285
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackRefactorNotFoundException</Code>
    <Message>Stack refactor [example] does not exist</Message>
  </Error>
  <RequestId>2ac798cd-afa2-4362-a70f-179d282cb511</RequestId>
</ErrorResponse>
```

`404` `StackRefactorNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeStackResource

Returns a description of the specified resource in the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackResource
&Version=2010-05-15
&StackName=example
&LogicalResourceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 497fbdee-7199-4cbc-9fec-2960b72f7134
content-length: 271
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack &apos;example&apos; does not exist</Message>
  </Error>
  <RequestId>497fbdee-7199-4cbc-9fec-2960b72f7134</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackResourceDrifts

Returns drift information for the resources that have been checked for drift in the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackResourceDrifts
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8107ba5f-87e5-43c5-958b-b1f970355c30
content-length: 261
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>8107ba5f-87e5-43c5-958b-b1f970355c30</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackResources

Returns Amazon Web Services resource descriptions for running and deleted stacks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackResources
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 097cac40-877d-49e7-a99a-6c31baf129c3
content-length: 288
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either StackName or PhysicalResourceId must be specified.</Message>
  </Error>
  <RequestId>097cac40-877d-49e7-a99a-6c31baf129c3</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-describestackresources) for a successful call.

### DescribeStackSet

Returns the description of the specified StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 191abad9-4776-46b9-b657-0005a55a8179
content-length: 267
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>191abad9-4776-46b9-b657-0005a55a8179</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeStackSetOperation

Returns the description of the specified StackSet operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackSetOperation
&Version=2010-05-15
&StackSetName=example
&OperationId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 5d140d37-192f-4c96-b3f4-d2a603d7d119
content-length: 267
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>5d140d37-192f-4c96-b3f4-d2a603d7d119</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeStacks

Returns the description for the specified stack; if no stack name was specified, then it returns the description for all the stacks created.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStacks
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 267
date: Wed, 16 Dec 2026 09:56:38 GMT

<DescribeStacksResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeStacksResult>
    <Stacks></Stacks>
  </DescribeStacksResult>
  <ResponseMetadata>
    <RequestId>22c6242c-0684-451a-8f73-eb4bcbc62b44</RequestId>
  </ResponseMetadata>
</DescribeStacksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeType

Returns detailed information about an extension from the CloudFormation registry in your current account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b3ae5c29-d5d0-4dc4-b9fa-5ed4e27141a2
content-length: 317
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>b3ae5c29-d5d0-4dc4-b9fa-5ed4e27141a2</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DescribeTypeRegistration

Returns information about an extension's registration, including its current status and type and version identifiers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTypeRegistration
&Version=2010-05-15
&RegistrationToken=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6449d74b-bacc-48e4-b581-48bd5972fd7c
content-length: 251
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>UUID is invalid</Message>
  </Error>
  <RequestId>6449d74b-bacc-48e4-b581-48bd5972fd7c</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DetectStackDrift

Detects whether a stack's actual configuration differs, or has drifted, from its expected configuration, as defined in the stack template and any values specified as template parameters.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetectStackDrift
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0392df19-7897-4e28-8185-d9362e281c74
content-length: 261
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>0392df19-7897-4e28-8185-d9362e281c74</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DetectStackResourceDrift

Returns information about whether a resource's actual configuration differs, or has drifted, from its expected configuration, as defined in the stack template and any values specified as template parameters.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetectStackResourceDrift
&Version=2010-05-15
&StackName=example
&LogicalResourceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d32c362d-51e2-40f6-9ef4-24a6f2ab4bee
content-length: 261
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>d32c362d-51e2-40f6-9ef4-24a6f2ab4bee</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DetectStackSetDrift

Detect drift on a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetectStackSetDrift
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 2bd665c0-9fed-4fdb-bca5-a9bd758db1a3
content-length: 267
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>2bd665c0-9fed-4fdb-bca5-a9bd758db1a3</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EstimateTemplateCost

Returns the estimated monthly cost of a template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EstimateTemplateCost
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3bf14065-a194-4c1d-9d4e-9306ce06dcf9
content-length: 283
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either TemplateBody or TemplateURL must be specified</Message>
  </Error>
  <RequestId>3bf14065-a194-4c1d-9d4e-9306ce06dcf9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ExecuteChangeSet

Updates a stack using the input information that was provided when the specified change set was created.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExecuteChangeSet
&Version=2010-05-15
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4726fc8c-e345-48b3-b1c6-e39075753022
content-length: 313
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>StackName must be specified if ChangeSetName is not specified as an ARN: [example]</Message>
  </Error>
  <RequestId>4726fc8c-e345-48b3-b1c6-e39075753022</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ExecuteStackRefactor

Executes the stack refactor operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExecuteStackRefactor
&Version=2010-05-15
&StackRefactorId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 34676d54-665d-4726-889b-0ac5f2e1d2f5
content-length: 270
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack refactor [example] does not exist</Message>
  </Error>
  <RequestId>34676d54-665d-4726-889b-0ac5f2e1d2f5</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetGeneratedTemplate

Retrieves a generated template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0e195506-d4f6-4261-a744-acce11a28b10
content-length: 456
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>GeneratedTemplateNotFound</Code>
    <Message>Template with arn example does not exist (Service: CfnTemplateGenerationServiceLambda; Status Code: 400; Error Code: GeneratedTemplateNotFoundException; Request ID: 0e195506-d4f6-4261-a744-acce11a28b10; Proxy: null)</Message>
  </Error>
  <RequestId>0e195506-d4f6-4261-a744-acce11a28b10</RequestId>
</ErrorResponse>
```

`404` `GeneratedTemplateNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetHookResult

Retrieves detailed information and remediation guidance for a Hook invocation result.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetHookResult
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4a256901-fb9d-480e-bfb6-79e50880cab5
content-length: 261
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>HookResultId must be specified</Message>
  </Error>
  <RequestId>4a256901-fb9d-480e-bfb6-79e50880cab5</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetStackPolicy

Returns the stack policy for a specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetStackPolicy
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: aea8cefb-ae72-48a1-bc3d-a049f1e20f1e
content-length: 260
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack: example does not exist</Message>
  </Error>
  <RequestId>aea8cefb-ae72-48a1-bc3d-a049f1e20f1e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetTemplate

Returns the template body for a specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTemplate
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6eb67bb5-bc97-4967-b719-c4eccdc8fdc6
content-length: 282
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either StackName or ChangeSetName must be specified</Message>
  </Error>
  <RequestId>6eb67bb5-bc97-4967-b719-c4eccdc8fdc6</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetTemplateSummary

Returns information about a new or existing template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTemplateSummary
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d26054e9-1048-4c76-b867-86c3c9fbc751
content-length: 304
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Exactly one of Template URL, Template Body, Stack Name must be specified.</Message>
  </Error>
  <RequestId>d26054e9-1048-4c76-b867-86c3c9fbc751</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ImportStacksToStackSet

Import existing stacks into a new StackSets.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ImportStacksToStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c8d69bda-02f6-49ef-90dc-781e61a8fcdc
content-length: 279
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either StackIds or StackIdsUrl must be specified</Message>
  </Error>
  <RequestId>c8d69bda-02f6-49ef-90dc-781e61a8fcdc</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListChangeSets

Returns the ID and status of each active change set for a stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListChangeSets
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4277bfc6-02ab-413a-a385-b738c63627a2
content-length: 261
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>4277bfc6-02ab-413a-a385-b738c63627a2</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListExports

Lists all exported output values in the account and Region in which you call this action.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListExports
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 257
date: Wed, 16 Dec 2026 09:56:38 GMT

<ListExportsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListExportsResult>
    <Exports></Exports>
  </ListExportsResult>
  <ResponseMetadata>
    <RequestId>58f893fb-ca54-480a-828d-bd20f41f8391</RequestId>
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
X-Amz-Date: 20261216T095638Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListGeneratedTemplates
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 305
date: Wed, 16 Dec 2026 09:56:38 GMT

<ListGeneratedTemplatesResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListGeneratedTemplatesResult>
    <Summaries></Summaries>
  </ListGeneratedTemplatesResult>
  <ResponseMetadata>
    <RequestId>e20ccd11-bf5e-482d-a602-d5cc4d68200f</RequestId>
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
X-Amz-Date: 20261216T095638Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListHookResults
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 281
date: Wed, 16 Dec 2026 09:56:38 GMT

<ListHookResultsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListHookResultsResult>
    <HookResults></HookResults>
  </ListHookResultsResult>
  <ResponseMetadata>
    <RequestId>a0280917-7ef8-4433-bf72-4f0c9bf38331</RequestId>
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
X-Amz-Date: 20261216T095638Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListImports
&Version=2010-05-15
&ExportName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e91c4256-11a5-4d77-8fa9-92513017466c
content-length: 273
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Export &apos;example&apos; does not exist.</Message>
  </Error>
  <RequestId>e91c4256-11a5-4d77-8fa9-92513017466c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListResourceScanRelatedResources

Lists the related resources for a list of resources from a resource scan.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 239
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 9c465f0e-bf00-4a21-accb-a31bc4482b1c
content-length: 468
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resourceScanId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[a-z0-9-]+:cloudformation:[a-z0-9-]+:[0-9]{12}:resourceScan/[a-z0-9-]+</Message>
  </Error>
  <RequestId>9c465f0e-bf00-4a21-accb-a31bc4482b1c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListResourceScanResources

Lists the resources from a resource scan.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095638Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListResourceScanResources
&Version=2010-05-15
&ResourceScanId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c93f77ec-c946-48c4-8088-810772dff617
content-length: 468
date: Wed, 16 Dec 2026 09:56:38 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resourceScanId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[a-z0-9-]+:cloudformation:[a-z0-9-]+:[0-9]{12}:resourceScan/[a-z0-9-]+</Message>
  </Error>
  <RequestId>c93f77ec-c946-48c4-8088-810772dff617</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListResourceScans

List the resource scans from newest to oldest.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListResourceScans
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 309
date: Wed, 16 Dec 2026 09:56:39 GMT

<ListResourceScansResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListResourceScansResult>
    <ResourceScanSummaries></ResourceScanSummaries>
  </ListResourceScansResult>
  <ResponseMetadata>
    <RequestId>368219d0-e8d5-43af-b80e-df370b6de983</RequestId>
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
X-Amz-Date: 20261216T095639Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 41af00e1-39d4-486b-932b-147bf6065a3f
content-length: 370
date: Wed, 16 Dec 2026 09:56:39 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;stackInstanceAccount&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9]{12}</Message>
  </Error>
  <RequestId>41af00e1-39d4-486b-932b-147bf6065a3f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListStackInstances

Returns summary information about stack instances that are associated with the specified StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackInstances
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 01daf426-ac8a-4f4b-9c4e-3f9f5ac89163
content-length: 267
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>01daf426-ac8a-4f4b-9c4e-3f9f5ac89163</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackRefactorActions

Lists the stack refactor actions that will be taken after calling the ExecuteStackRefactor action.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackRefactorActions
&Version=2010-05-15
&StackRefactorId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 70622f99-b6bd-4005-a530-d6bb138d153f
content-length: 285
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackRefactorNotFoundException</Code>
    <Message>Stack refactor [example] does not exist</Message>
  </Error>
  <RequestId>70622f99-b6bd-4005-a530-d6bb138d153f</RequestId>
</ErrorResponse>
```

`404` `StackRefactorNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackRefactors

Lists all account stack refactor operations and their statuses.

*Implemented as of emulator 1.0.1285 (captured 2026-12-16).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackRefactors
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 315
date: Wed, 16 Dec 2026 09:56:39 GMT

<ListStackRefactorsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListStackRefactorsResult>
    <StackRefactorSummaries></StackRefactorSummaries>
  </ListStackRefactorsResult>
  <ResponseMetadata>
    <RequestId>33adc8db-f195-4fde-af71-14538c35acf0</RequestId>
  </ResponseMetadata>
</ListStackRefactorsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### ListStackResources

Returns descriptions of all resources of the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackResources
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bc41c4e6-779c-4bb1-9a6c-af275c30a3fb
content-length: 267
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack with id example does not exist</Message>
  </Error>
  <RequestId>bc41c4e6-779c-4bb1-9a6c-af275c30a3fb</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListStackSetAutoDeploymentTargets

Returns summary information about deployment targets for a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackSetAutoDeploymentTargets
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c7b06bb1-f24c-4e3b-8951-2c85434a4339
content-length: 267
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>c7b06bb1-f24c-4e3b-8951-2c85434a4339</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackSetOperationResults

Returns summary information about the results of a StackSet operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackSetOperationResults
&Version=2010-05-15
&StackSetName=example
&OperationId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: dffa8fd1-5bf3-407a-84ba-1231566a56c5
content-length: 267
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>dffa8fd1-5bf3-407a-84ba-1231566a56c5</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackSetOperations

Returns summary information about operations performed on a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackSetOperations
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 04b75709-1976-4e76-bea1-a45bb868747d
content-length: 267
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>04b75709-1976-4e76-bea1-a45bb868747d</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackSets

Returns summary information about StackSets that are associated with the user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackSets
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 269
date: Wed, 16 Dec 2026 09:56:39 GMT

<ListStackSetsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListStackSetsResult>
    <Summaries></Summaries>
  </ListStackSetsResult>
  <ResponseMetadata>
    <RequestId>32d578be-1934-4d06-a5d9-2215ebdda81e</RequestId>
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
X-Amz-Date: 20261216T095639Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStacks
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 955
date: Wed, 16 Dec 2026 09:56:39 GMT

<ListStacksResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListStacksResult>
    <StackSummaries>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/48bde82c-8509-5d27-e317-03ee6c81ceb6</StackId>
        <StackName>docs-demo</StackName>
        <TemplateDescription>docs demo: one SQS queue</TemplateDescription>
        <CreationTime>2026-12-16T09:56:38.745633Z</CreationTime>
        <DeletionTime>2026-12-16T09:56:38.821044Z</DeletionTime>
        <StackStatus>DELETE_COMPLETE</StackStatus>
        <DriftInformation>
          <StackDriftStatus>NOT_CHECKED</StackDriftStatus>
        </DriftInformation>
        <LastOperations>
          <member>
            <OperationType>DELETE_STACK</OperationType>
            <OperationId>99d16e21-29cd-fb3d-a361-499eeb0f243a</OperationId>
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
X-Amz-Date: 20261216T095639Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTypeRegistrations
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 325
date: Wed, 16 Dec 2026 09:56:39 GMT

<ListTypeRegistrationsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListTypeRegistrationsResult>
    <RegistrationTokenList></RegistrationTokenList>
  </ListTypeRegistrationsResult>
  <ResponseMetadata>
    <RequestId>c5be3705-c6ac-48ac-8fd9-ba888516a40d</RequestId>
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
X-Amz-Date: 20261216T095639Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTypeVersions
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c56f777e-e739-4b2d-b365-b4a4b761de9d
content-length: 317
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>c56f777e-e739-4b2d-b365-b4a4b761de9d</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### ListTypes

Returns summary information about all extensions, including your private resource types, modules, and Hooks as well as all public extensions from Amazon Web Services and third-party publishers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTypes
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 261
date: Wed, 16 Dec 2026 09:56:39 GMT

<ListTypesResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListTypesResult>
    <TypeSummaries></TypeSummaries>
  </ListTypesResult>
  <ResponseMetadata>
    <RequestId>f090799e-5b5c-44f6-8ffe-070fb91016f3</RequestId>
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
X-Amz-Date: 20261216T095639Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PublishType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: af0c40ea-db4f-47e1-bedf-fdc69bf8332c
content-length: 317
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>af0c40ea-db4f-47e1-bedf-fdc69bf8332c</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### RecordHandlerProgress

Reports progress of a resource handler to CloudFormation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RecordHandlerProgress
&Version=2010-05-15
&BearerToken=example
&OperationStatus=PENDING
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
content-length: 234
date: Wed, 16 Dec 2026 09:56:39 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>BearerToken &apos;example&apos; is invalid</Message>
  </Error>
  <RequestId>d290b724-65b5-e35b-50ee-ec726c070dc6</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RegisterPublisher

Registers your account as a publisher of public extensions in the CloudFormation registry.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterPublisher
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9d01fde2-08c3-4e5b-8c23-5b92a40b0a0c
content-length: 424
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>AcceptTermsAndConditions must be true: the terms and conditions for publishing extensions in the CloudFormation registry have to be accepted to register as a publisher of public extensions</Message>
  </Error>
  <RequestId>9d01fde2-08c3-4e5b-8c23-5b92a40b0a0c</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### RegisterType

Registers an extension with the CloudFormation service.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterType
&Version=2010-05-15
&TypeName=examplexxx
&SchemaHandlerPackage=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 43ad770c-dc37-439d-b5ce-1621ec29c724
content-length: 422
date: Wed, 16 Dec 2026 09:56:39 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;examplexxx&apos; at &apos;typeName&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: [A-Za-z0-9]{2,64}::[A-Za-z0-9]{2,64}::[A-Za-z0-9]{2,64}(::MODULE){0,1}</Message>
  </Error>
  <RequestId>43ad770c-dc37-439d-b5ce-1621ec29c724</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RemoveAlias

Removes an alias from a stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveAlias
&Version=2010-05-15
&AliasName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a22a98d0-8703-4823-969f-fe638700ae11
content-length: 261
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Alias [example] does not exist</Message>
  </Error>
  <RequestId>a22a98d0-8703-4823-969f-fe638700ae11</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RollbackStack

When specifying RollbackStack, you preserve the state of previously provisioned resources when an operation fails.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RollbackStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 73caed69-a2a1-4168-ad1a-ad2e59f9ff60
content-length: 261
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>73caed69-a2a1-4168-ad1a-ad2e59f9ff60</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetAlias

Assigns an alias to an existing stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetAlias
&Version=2010-05-15
&StackName=example
&AliasName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6825b345-0bfb-4998-b23e-7eb857938f44
content-length: 261
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>6825b345-0bfb-4998-b23e-7eb857938f44</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetStackPolicy

Sets a stack policy for a specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetStackPolicy
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 32eabd49-4fa4-4c99-bcca-53bf66f64354
content-length: 289
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either StackPolicyBody or StackPolicyURL must be specified</Message>
  </Error>
  <RequestId>32eabd49-4fa4-4c99-bcca-53bf66f64354</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetTypeConfiguration

Specifies the configuration data for a CloudFormation extension, such as a resource or Hook, in the given account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetTypeConfiguration
&Version=2010-05-15
&Configuration=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 435030ec-7440-42f5-84ce-884d2a23dddf
content-length: 321
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either TypeArn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>435030ec-7440-42f5-84ce-884d2a23dddf</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### SetTypeDefaultVersion

Specify the default version of an extension.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetTypeDefaultVersion
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3440a9e6-208d-47a0-8b35-c0485b276a57
content-length: 317
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>3440a9e6-208d-47a0-8b35-c0485b276a57</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### SignalResource

Sends a signal to the specified resource with a success or failure status.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: b69affcd-a912-40c1-a918-0f0ebe78f8be
content-length: 259
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack example does not exist</Message>
  </Error>
  <RequestId>b69affcd-a912-40c1-a918-0f0ebe78f8be</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### StartResourceScan

Starts a scan of the resources in this account in this Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartResourceScan
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 390
date: Wed, 16 Dec 2026 09:56:39 GMT

<StartResourceScanResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <StartResourceScanResult>
    <ResourceScanId>arn:aws:cloudformation:us-east-1:000000000000:resourceScan/d4a754b1-36e0-d2d5-ee76-a2aad3e57580</ResourceScanId>
  </StartResourceScanResult>
  <ResponseMetadata>
    <RequestId>00216c70-92d4-4d19-894a-dec4554aca2a</RequestId>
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
X-Amz-Date: 20261216T095639Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopStackSetOperation
&Version=2010-05-15
&StackSetName=example
&OperationId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1e7ba39d-36ea-4adc-b2aa-507af0ca493e
content-length: 267
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>1e7ba39d-36ea-4adc-b2aa-507af0ca493e</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TestType

Tests a registered extension to make sure it meets all necessary requirements for being published in the CloudFormation registry.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TestType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a9559c1a-5617-4980-8621-de89e1cf54ef
content-length: 317
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>a9559c1a-5617-4980-8621-de89e1cf54ef</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### UpdateGeneratedTemplate

Updates a generated template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: c431eec2-e22e-494a-8549-4a3c71720822
content-length: 456
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>GeneratedTemplateNotFound</Code>
    <Message>Template with arn example does not exist (Service: CfnTemplateGenerationServiceLambda; Status Code: 400; Error Code: GeneratedTemplateNotFoundException; Request ID: c431eec2-e22e-494a-8549-4a3c71720822; Proxy: null)</Message>
  </Error>
  <RequestId>c431eec2-e22e-494a-8549-4a3c71720822</RequestId>
</ErrorResponse>
```

`404` `GeneratedTemplateNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateStack

Updates a stack as specified in the template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 969c2e0e-5db0-417c-97e4-5327b47bf2dd
content-length: 286
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>969c2e0e-5db0-417c-97e4-5327b47bf2dd</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateStackInstances

Updates the parameter values for stack instances for the specified accounts, within the specified Amazon Web Services Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateStackInstances
&Version=2010-05-15
&StackSetName=example
&Regions.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a6cd8772-29d7-4421-a057-3ad88ebd42ec
content-length: 307
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify at least one value for either Accounts or DeploymentTargets</Message>
  </Error>
  <RequestId>a6cd8772-29d7-4421-a057-3ad88ebd42ec</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateStackSet

Updates the StackSet and associated stack instances in the specified accounts and Amazon Web Services Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 590771b1-24c3-41be-97d7-2be28e7360a7
content-length: 286
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>590771b1-24c3-41be-97d7-2be28e7360a7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateTerminationProtection

Updates termination protection for the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateTerminationProtection
&Version=2010-05-15
&EnableTerminationProtection=false
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 11a8bdfb-3618-4f0d-8a55-2e9b0c602ebe
content-length: 261
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>11a8bdfb-3618-4f0d-8a55-2e9b0c602ebe</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ValidateTemplate

Validates a specified template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095639Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ValidateTemplate
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 197c5fe7-c392-44bc-9b04-9482f03fc3de
content-length: 283
date: Wed, 16 Dec 2026 09:56:39 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either TemplateBody or TemplateURL must be specified</Message>
  </Error>
  <RequestId>197c5fe7-c392-44bc-9b04-9482f03fc3de</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-validatetemplate) for a successful call.
