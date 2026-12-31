# AWS CloudFormation

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `CloudFormation`
- **sigv4 signing name:** `cloudformation`
- **Endpoint prefix:** `cloudformation`
- **ARN namespace:** `cloudformation`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `cloudformation`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed. Every header is shown exactly as it went over the wire, in order: the client sends no `User-Agent`, and each response keeps all of the emulator's headers.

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
X-Amz-Date: 20261231T201354Z
Content-Length: 585
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ValidateTemplate
&Version=2010-05-15
&TemplateBody=%7B%22AWSTemplateFormatVersion%22%3A%222010-09-09%22%2C%22Description%22%3A%22docs%20demo%3A%20one%20SQS%20queue%22%2C%22Parameters%22%3A%7B%22QueueName%22%3A%7B%22Type%22%3A%22String%22%2C%22Default%22%3A%22docs-demo-cfn-queue%22%7D%7D%2C%22Resources%22%3A%7B%22Queue%22%3A%7B%22Type%22%3A%22AWS%3A%3ASQS%3A%3AQueue%22%2C%22Properties%22%3A%7B%22QueueName%22%3A%7B%22Ref%22%3A%22QueueName%22%7D%2C%22VisibilityTimeout%22%3A60%7D%7D%7D%2C%22Outputs%22%3A%7B%22QueueUrl%22%3A%7B%22Value%22%3A%7B%22Ref%22%3A%22Queue%22%7D%7D%7D%7D
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 519
date: Thu, 31 Dec 2026 20:13:54 GMT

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
    <RequestId>db97c5e2-e963-4d47-b160-5cf60fc881c6</RequestId>
  </ResponseMetadata>
</ValidateTemplateResponse>
```

### 2. CreateStack

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 750
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 31 Dec 2026 20:13:54 GMT

<CreateStackResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <CreateStackResult>
    <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/0a54a587-b650-39f7-a64d-80e7fb5756b7</StackId>
    <OperationId>7f14e291-b3c0-9a2a-1844-5fd3478a9315</OperationId>
  </CreateStackResult>
  <ResponseMetadata>
    <RequestId>d9cad85c-9eb1-4c56-ae22-f6901d624b60</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStacks
&Version=2010-05-15
&StackName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1425
date: Thu, 31 Dec 2026 20:13:54 GMT

<DescribeStacksResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeStacksResult>
    <Stacks>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/0a54a587-b650-39f7-a64d-80e7fb5756b7</StackId>
        <StackName>docs-demo</StackName>
        <Description>docs demo: one SQS queue</Description>
        <Parameters>
          <member>
            <ParameterKey>QueueName</ParameterKey>
            <ParameterValue>docs-demo-cfn-queue</ParameterValue>
          </member>
        </Parameters>
        <CreationTime>2026-12-31T20:13:54.345483Z</CreationTime>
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
            <OperationId>7f14e291-b3c0-9a2a-1844-5fd3478a9315</OperationId>
          </member>
        </LastOperations>
      </member>
    </Stacks>
  </DescribeStacksResult>
  <ResponseMetadata>
    <RequestId>9f624985-9be3-4b44-8872-64130331e611</RequestId>
  </ResponseMetadata>
</DescribeStacksResponse>
```

### 4. DescribeStackResources

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackResources
&Version=2010-05-15
&StackName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 315
date: Thu, 31 Dec 2026 20:13:54 GMT

<DescribeStackResourcesResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeStackResourcesResult>
    <StackResources></StackResources>
  </DescribeStackResourcesResult>
  <ResponseMetadata>
    <RequestId>c2b1db24-0bc1-46ec-961b-78cb62cc808e</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackEvents
&Version=2010-05-15
&StackName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2687
date: Thu, 31 Dec 2026 20:13:54 GMT

<DescribeStackEventsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeStackEventsResult>
    <StackEvents>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/0a54a587-b650-39f7-a64d-80e7fb5756b7</StackId>
        <EventId>8b7f50da-c941-e672-7378-51bac8878b42</EventId>
        <StackName>docs-demo</StackName>
        <OperationId>7f14e291-b3c0-9a2a-1844-5fd3478a9315</OperationId>
        <LogicalResourceId>Queue</LogicalResourceId>
        <PhysicalResourceId>https://127.0.0.1:9297/000000000000/docs-demo-cfn-queue</PhysicalResourceId>
        <ResourceType>AWS::SQS::Queue</ResourceType>
        <Timestamp>2026-12-31T20:13:54.345485Z</Timestamp>
        <ResourceStatus>CREATE_IN_PROGRESS</ResourceStatus>
        <ResourceStatusReason>Resource creation Initiated</ResourceStatusReason>
        <ResourceProperties>{&quot;QueueName&quot;:&quot;docs-demo-cfn-queue&quot;,&quot;VisibilityTimeout&quot;:60}</ResourceProperties>
        <ClientRequestToken>8dcae3dc-42ad-f59d-a87b-cce480d881a4</ClientRequestToken>
      </member>
      <member>
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/0a54a587-b650-39f7-a64d-80e7fb5756b7</StackId>
        <EventId>21a68183-51b2-331a-4286-c11497f027eb</EventId>
        <StackName>docs-demo</StackName>
        <OperationId>7f14e291-b3c0-9a2a-1844-5fd3478a9315</OperationId>
        <LogicalResourceId>Queue</LogicalResourceId>
        <PhysicalResourceId></PhysicalResourceId>
        <ResourceType>AWS::SQS::Queue</ResourceType>
        <Timestamp>2026-12-31T20:13:54.345484Z</Timestamp>
        <ResourceStatus>CREATE_IN_PROGRESS</ResourceStatus>
        <ResourceProperties>{&quot;QueueName&quot;:&quot;docs-demo-cfn-queue&quot;,&quot;VisibilityTimeout&quot;:60}</ResourceProperties>
        <ClientRequestToken>8dcae3dc-42ad-f59d-a87b-cce480d881a4</ClientRequestToken>
      </member>
      <member>
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/0a54a587-b650-39f7-a64d-80e7fb5756b7</StackId>
        <EventId>9cf8562c-4ade-1e2c-04b0-bbf307cbcc3a</EventId>
        <StackName>docs-demo</StackName>
        <OperationId>7f14e291-b3c0-9a2a-1844-5fd3478a9315</OperationId>
        <LogicalResourceId>docs-demo</LogicalResourceId>
        <PhysicalResourceId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/0a54a587-b650-39f7-a64d-80e7fb5756b7</PhysicalResourceId>
        <ResourceType>AWS::CloudFormation::Stack</ResourceType>
        <Timestamp>2026-12-31T20:13:54.345483Z</Timestamp>
        <ResourceStatus>CREATE_IN_PROGRESS</ResourceStatus>
        <ResourceStatusReason>User Initiated</ResourceStatusReason>
        <ClientRequestToken>8dcae3dc-42ad-f59d-a87b-cce480d881a4</ClientRequestToken>
      </member>
    </StackEvents>
  </DescribeStackEventsResult>
  <ResponseMetadata>
    <RequestId>e68db7cf-3489-43f4-983c-889ef1e2ad5c</RequestId>
  </ResponseMetadata>
</DescribeStackEventsResponse>
```

### 6. DeleteStack

Deletes the queue too.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteStack
&Version=2010-05-15
&StackName=docs-demo
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 238
date: Thu, 31 Dec 2026 20:13:54 GMT

<DeleteStackResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DeleteStackResult></DeleteStackResult>
  <ResponseMetadata>
    <RequestId>b4767a7a-a961-41c7-b65b-c03135623cd5</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ActivateOrganizationsAccess
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a8a0a7c2-4fbd-4b53-9028-a635609fcb19
content-length: 311
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must have an organization setup before operating a SERVICE_MANAGED stack set</Message>
  </Error>
  <RequestId>a8a0a7c2-4fbd-4b53-9028-a635609fcb19</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ActivateType

Activates a public third-party extension, such as a resource or module, to make it available for use in stack templates in your current account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ActivateType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e542e690-f12b-4096-85d3-f0638c3a72ec
content-length: 347
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either PublicTypeArn, or both Type and TypeName, must be specified to identify the public extension to activate</Message>
  </Error>
  <RequestId>e542e690-f12b-4096-85d3-f0638c3a72ec</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### BatchDescribeTypeConfigurations

Returns configuration data for the specified CloudFormation extensions, from the CloudFormation registry in your current account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchDescribeTypeConfigurations
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: db1d9bcf-1a88-40a2-9e95-2fbb34988e44
content-length: 329
date: Thu, 31 Dec 2026 20:13:54 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;typeConfigurationIdentifiers&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>db1d9bcf-1a88-40a2-9e95-2fbb34988e44</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CancelUpdateStack

Cancels an update on the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelUpdateStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2c3193b6-24db-4e9a-8a2b-151128c9e0e4
content-length: 260
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack: example does not exist</Message>
  </Error>
  <RequestId>2c3193b6-24db-4e9a-8a2b-151128c9e0e4</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ContinueUpdateRollback

Continues rolling back a stack from UPDATE_ROLLBACK_FAILED to UPDATE_ROLLBACK_COMPLETE state.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ContinueUpdateRollback
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 99616428-59fd-4419-af02-8c1adcb73aee
content-length: 260
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack: example does not exist</Message>
  </Error>
  <RequestId>99616428-59fd-4419-af02-8c1adcb73aee</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateChangeSet

Creates a list of changes that will be applied to a stack so that you can review the changes before executing them.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateChangeSet
&Version=2010-05-15
&StackName=example
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 65d2e379-0f3d-4420-b612-511946875a74
content-length: 286
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>65d2e379-0f3d-4420-b612-511946875a74</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateGeneratedTemplate

Creates a template from existing resources that are not already managed with CloudFormation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 540
date: Thu, 31 Dec 2026 20:13:54 GMT

<CreateGeneratedTemplateResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <CreateGeneratedTemplateResult>
    <GeneratedTemplateId>arn:aws:cloudformation:us-east-1:000000000000:generatedtemplate/c13a541a-d4ec-b574-a0c8-d8c9ace5d6db</GeneratedTemplateId>
    <Arn>arn:aws:cloudformation:us-east-1:000000000000:generatedtemplate/c13a541a-d4ec-b574-a0c8-d8c9ace5d6db</Arn>
  </CreateGeneratedTemplateResult>
  <ResponseMetadata>
    <RequestId>3e49502b-0a9b-4e5b-a8fe-11f50aae3eb7</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4ad7c64f-24fa-4046-987f-e449a9eda627
content-length: 286
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>4ad7c64f-24fa-4046-987f-e449a9eda627</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#2-createstack) for a successful call.

### CreateStackInstances

Creates stack instances for the specified accounts, within the specified Amazon Web Services Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStackInstances
&Version=2010-05-15
&StackSetName=example
&Regions.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ad3c2166-cb94-4eb5-8fc9-5cde747b55e4
content-length: 307
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify at least one value for either Accounts or DeploymentTargets</Message>
  </Error>
  <RequestId>ad3c2166-cb94-4eb5-8fc9-5cde747b55e4</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateStackRefactor

Creates a refactor across multiple stacks, with the list of stacks and resources that are affected.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 45
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStackRefactor
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e5e83d37-f0b7-4e4a-96a6-762337b757aa
content-length: 317
date: Thu, 31 Dec 2026 20:13:54 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value null at &apos;stackDefinitions&apos; failed to satisfy constraint: Member must not be null</Message>
  </Error>
  <RequestId>e5e83d37-f0b7-4e4a-96a6-762337b757aa</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateStackSet

Creates a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3bc8f8be-6768-4ab4-9a92-b575ebea1874
content-length: 286
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>3bc8f8be-6768-4ab4-9a92-b575ebea1874</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeactivateOrganizationsAccess

Deactivates trusted access with Organizations.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeactivateOrganizationsAccess
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c3246a51-3de9-4296-b631-e9ac98bb0216
content-length: 311
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must have an organization setup before operating a SERVICE_MANAGED stack set</Message>
  </Error>
  <RequestId>c3246a51-3de9-4296-b631-e9ac98bb0216</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeactivateType

Deactivates a public third-party extension, such as a resource or module, or a CloudFormation Hook when you no longer use it.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeactivateType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 28867354-d565-4b26-8fd3-6bfe4df7d200
content-length: 317
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>28867354-d565-4b26-8fd3-6bfe4df7d200</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DeleteChangeSet

Deletes the specified change set.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteChangeSet
&Version=2010-05-15
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3296f0b8-d2d1-4ba0-9940-17afbfd21141
content-length: 313
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>StackName must be specified if ChangeSetName is not specified as an ARN: [example]</Message>
  </Error>
  <RequestId>3296f0b8-d2d1-4ba0-9940-17afbfd21141</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteGeneratedTemplate

Deleted a generated template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 286
date: Thu, 31 Dec 2026 20:13:54 GMT

<DeleteGeneratedTemplateResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DeleteGeneratedTemplateResult></DeleteGeneratedTemplateResult>
  <ResponseMetadata>
    <RequestId>5cec7438-bc53-4913-b791-35646d064214</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 238
date: Thu, 31 Dec 2026 20:13:54 GMT

<DeleteStackResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DeleteStackResult></DeleteStackResult>
  <ResponseMetadata>
    <RequestId>b9a32da7-8795-4966-8be3-f9cd34d0b6a2</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteStackInstances
&Version=2010-05-15
&StackSetName=example
&Regions.member.1=example
&RetainStacks=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f5df4cec-a232-442a-a0b2-7721eecb4530
content-length: 307
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify at least one value for either Accounts or DeploymentTargets</Message>
  </Error>
  <RequestId>f5df4cec-a232-442a-a0b2-7721eecb4530</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteStackSet

Deletes a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 250
date: Thu, 31 Dec 2026 20:13:54 GMT

<DeleteStackSetResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DeleteStackSetResult></DeleteStackSetResult>
  <ResponseMetadata>
    <RequestId>c0e325cf-307b-459f-81ca-20a253dde32f</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeregisterType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5dc0c4a4-09c7-40c2-ab38-644836ef0f1f
content-length: 317
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>5dc0c4a4-09c7-40c2-ab38-644836ef0f1f</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DescribeAccountLimits

Retrieves your account's CloudFormation limits, such as the maximum number of stacks that you can create in your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountLimits
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 566
date: Thu, 31 Dec 2026 20:13:54 GMT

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
    <RequestId>834a29d3-5ea8-4b5d-bc0f-c20b701e6a41</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeChangeSet
&Version=2010-05-15
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 58887def-6703-4375-bd66-374fd60f3eea
content-length: 313
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>StackName must be specified if ChangeSetName is not specified as an ARN: [example]</Message>
  </Error>
  <RequestId>58887def-6703-4375-bd66-374fd60f3eea</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeChangeSetHooks

Returns Hook-related information for the change set and a list of changes that CloudFormation makes when you run the change set.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeChangeSetHooks
&Version=2010-05-15
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 417f7bf0-5832-40ad-9226-801009b8c61f
content-length: 313
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>StackName must be specified if ChangeSetName is not specified as an ARN: [example]</Message>
  </Error>
  <RequestId>417f7bf0-5832-40ad-9226-801009b8c61f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeEvents

Returns CloudFormation events based on flexible query criteria.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeEvents
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9eb3a0c3-6f50-4894-ad3a-c3105975d402
content-length: 296
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>One of ChangeSetName, OperationId or StackName must be specified.</Message>
  </Error>
  <RequestId>9eb3a0c3-6f50-4894-ad3a-c3105975d402</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeGeneratedTemplate

Describes a generated template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 81
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: e8a29999-dd89-40e1-8128-23f06e6ebf27
content-length: 456
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>GeneratedTemplateNotFound</Code>
    <Message>Template with arn example does not exist (Service: CfnTemplateGenerationServiceLambda; Status Code: 400; Error Code: GeneratedTemplateNotFoundException; Request ID: e8a29999-dd89-40e1-8128-23f06e6ebf27; Proxy: null)</Message>
  </Error>
  <RequestId>e8a29999-dd89-40e1-8128-23f06e6ebf27</RequestId>
</ErrorResponse>
```

`404` `GeneratedTemplateNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeOrganizationsAccess

Retrieves information about the account's OrganizationAccess status.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeOrganizationsAccess
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0d00dec9-582f-4440-a93c-ae83a14bfdf5
content-length: 311
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must have an organization setup before operating a SERVICE_MANAGED stack set</Message>
  </Error>
  <RequestId>0d00dec9-582f-4440-a93c-ae83a14bfdf5</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribePublisher

Returns information about a CloudFormation extension publisher.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePublisher
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 02baf042-1f53-4dcd-b19b-3bfb5bdd2ab1
content-length: 373
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>The account [000000000000] is not registered as a publisher, if you want to describe a specific publisher, please specify the publisherID</Message>
  </Error>
  <RequestId>02baf042-1f53-4dcd-b19b-3bfb5bdd2ab1</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DescribeResourceScan

Describes details of a resource scan.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeResourceScan
&Version=2010-05-15
&ResourceScanId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 341f0ca2-88e9-457c-906f-5655f864f455
content-length: 468
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resourceScanId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[a-z0-9-]+:cloudformation:[a-z0-9-]+:[0-9]{12}:resourceScan/[a-z0-9-]+</Message>
  </Error>
  <RequestId>341f0ca2-88e9-457c-906f-5655f864f455</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackDriftDetectionStatus

Returns information about a stack drift detection operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 89
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackDriftDetectionStatus
&Version=2010-05-15
&StackDriftDetectionId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b60f782f-c00e-4b3f-8d02-d4f63174e198
content-length: 284
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack drift detection result [example] does not exist</Message>
  </Error>
  <RequestId>b60f782f-c00e-4b3f-8d02-d4f63174e198</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackEvents

Returns all stack related events for a specified stack in reverse chronological order.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackEvents
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c8c0fd65-25f6-4201-b362-9b72da66569c
content-length: 261
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>c8c0fd65-25f6-4201-b362-9b72da66569c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#5-describestackevents) for a successful call.

### DescribeStackInstance

Returns the stack instance that's associated with the specified StackSet, Amazon Web Services account, and Amazon Web Services Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 125
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackInstance
&Version=2010-05-15
&StackSetName=example
&StackInstanceAccount=example
&StackInstanceRegion=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cd1322fb-e4d3-4bbd-a4f1-99babd25bfcb
content-length: 370
date: Thu, 31 Dec 2026 20:13:54 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;stackInstanceAccount&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9]{12}</Message>
  </Error>
  <RequestId>cd1322fb-e4d3-4bbd-a4f1-99babd25bfcb</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackRefactor

Describes the stack refactor status.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackRefactor
&Version=2010-05-15
&StackRefactorId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: ee4f5258-767c-4ba1-ba03-9af4e80f38e5
content-length: 285
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackRefactorNotFoundException</Code>
    <Message>Stack refactor [example] does not exist</Message>
  </Error>
  <RequestId>ee4f5258-767c-4ba1-ba03-9af4e80f38e5</RequestId>
</ErrorResponse>
```

`404` `StackRefactorNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeStackResource

Returns a description of the specified resource in the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackResource
&Version=2010-05-15
&StackName=example
&LogicalResourceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 842edc0f-d3e9-4b6e-ab2d-5b88bf8ea46f
content-length: 271
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack &apos;example&apos; does not exist</Message>
  </Error>
  <RequestId>842edc0f-d3e9-4b6e-ab2d-5b88bf8ea46f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackResourceDrifts

Returns drift information for the resources that have been checked for drift in the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackResourceDrifts
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c8a382c4-95d4-4b74-86e8-e70d56bbaca1
content-length: 261
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>c8a382c4-95d4-4b74-86e8-e70d56bbaca1</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeStackResources

Returns Amazon Web Services resource descriptions for running and deleted stacks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackResources
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4bca79e7-a10e-42bf-bcfa-1ead6e3097f9
content-length: 288
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either StackName or PhysicalResourceId must be specified.</Message>
  </Error>
  <RequestId>4bca79e7-a10e-42bf-bcfa-1ead6e3097f9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-describestackresources) for a successful call.

### DescribeStackSet

Returns the description of the specified StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 63
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 9f6df117-f6ca-4ed3-acd9-8f388bf75f06
content-length: 267
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>9f6df117-f6ca-4ed3-acd9-8f388bf75f06</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeStackSetOperation

Returns the description of the specified StackSet operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStackSetOperation
&Version=2010-05-15
&StackSetName=example
&OperationId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 37563424-80f5-4b18-ac1a-c266f582f1db
content-length: 267
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>37563424-80f5-4b18-ac1a-c266f582f1db</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### DescribeStacks

Returns the description for the specified stack; if no stack name was specified, then it returns the description for all the stacks created.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 40
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeStacks
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 267
date: Thu, 31 Dec 2026 20:13:54 GMT

<DescribeStacksResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <DescribeStacksResult>
    <Stacks></Stacks>
  </DescribeStacksResult>
  <ResponseMetadata>
    <RequestId>8993d54a-56d6-425a-b8c7-27a214b82812</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b8fea23d-98ec-41d7-9339-ef153c9e0277
content-length: 317
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>b8fea23d-98ec-41d7-9339-ef153c9e0277</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DescribeTypeRegistration

Returns information about an extension's registration, including its current status and type and version identifiers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTypeRegistration
&Version=2010-05-15
&RegistrationToken=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 66b24cf9-eb2e-4e53-b5e9-841e5ff9d3af
content-length: 251
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>UUID is invalid</Message>
  </Error>
  <RequestId>66b24cf9-eb2e-4e53-b5e9-841e5ff9d3af</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### DetectStackDrift

Detects whether a stack's actual configuration differs, or has drifted, from its expected configuration, as defined in the stack template and any values specified as template parameters.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetectStackDrift
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 749e81ff-1afe-4eaa-8fab-5d87c024a965
content-length: 261
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>749e81ff-1afe-4eaa-8fab-5d87c024a965</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DetectStackResourceDrift

Returns information about whether a resource's actual configuration differs, or has drifted, from its expected configuration, as defined in the stack template and any values specified as template parameters.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 94
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetectStackResourceDrift
&Version=2010-05-15
&StackName=example
&LogicalResourceId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a419b625-2e61-4036-a5e9-431199709e91
content-length: 261
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>a419b625-2e61-4036-a5e9-431199709e91</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DetectStackSetDrift

Detect drift on a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetectStackSetDrift
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 13fbdd7c-bda8-4534-bb26-659a7f67f964
content-length: 267
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>13fbdd7c-bda8-4534-bb26-659a7f67f964</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### EstimateTemplateCost

Returns the estimated monthly cost of a template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 46
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EstimateTemplateCost
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c1cbd51b-89ee-45d2-a50d-2456b9aef898
content-length: 286
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>c1cbd51b-89ee-45d2-a50d-2456b9aef898</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ExecuteChangeSet

Updates a stack using the input information that was provided when the specified change set was created.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 64
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExecuteChangeSet
&Version=2010-05-15
&ChangeSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: aa4535ab-f4ad-4ab8-9480-b9ba3290dd81
content-length: 313
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>StackName must be specified if ChangeSetName is not specified as an ARN: [example]</Message>
  </Error>
  <RequestId>aa4535ab-f4ad-4ab8-9480-b9ba3290dd81</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ExecuteStackRefactor

Executes the stack refactor operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExecuteStackRefactor
&Version=2010-05-15
&StackRefactorId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 97073de5-e86c-4686-bcc8-93751c50aaa2
content-length: 270
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack refactor [example] does not exist</Message>
  </Error>
  <RequestId>97073de5-e86c-4686-bcc8-93751c50aaa2</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetGeneratedTemplate

Retrieves a generated template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: aae511e9-6b03-4f4f-8392-92c0d87e2da0
content-length: 456
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>GeneratedTemplateNotFound</Code>
    <Message>Template with arn example does not exist (Service: CfnTemplateGenerationServiceLambda; Status Code: 400; Error Code: GeneratedTemplateNotFoundException; Request ID: aae511e9-6b03-4f4f-8392-92c0d87e2da0; Proxy: null)</Message>
  </Error>
  <RequestId>aae511e9-6b03-4f4f-8392-92c0d87e2da0</RequestId>
</ErrorResponse>
```

`404` `GeneratedTemplateNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### GetHookResult

Retrieves detailed information and remediation guidance for a Hook invocation result.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetHookResult
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1db042bd-77b5-43f2-93f2-4812bcc24b00
content-length: 261
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>HookResultId must be specified</Message>
  </Error>
  <RequestId>1db042bd-77b5-43f2-93f2-4812bcc24b00</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetStackPolicy

Returns the stack policy for a specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetStackPolicy
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0c0ccbfe-f9f3-4964-abec-2dd8775a4aca
content-length: 260
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack: example does not exist</Message>
  </Error>
  <RequestId>0c0ccbfe-f9f3-4964-abec-2dd8775a4aca</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetTemplate

Returns the template body for a specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTemplate
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: edec03b0-83ea-49b1-bb10-2238b5151d6a
content-length: 282
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either StackName or ChangeSetName must be specified</Message>
  </Error>
  <RequestId>edec03b0-83ea-49b1-bb10-2238b5151d6a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetTemplateSummary

Returns information about a new or existing template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetTemplateSummary
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f4b6597d-6506-410e-b89f-6f1c005074c7
content-length: 304
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Exactly one of Template URL, Template Body, Stack Name must be specified.</Message>
  </Error>
  <RequestId>f4b6597d-6506-410e-b89f-6f1c005074c7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ImportStacksToStackSet

Import existing stacks into a new StackSets.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ImportStacksToStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9f334958-10b2-48a3-9c86-14aee92bfcd8
content-length: 279
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either StackIds or StackIdsUrl must be specified</Message>
  </Error>
  <RequestId>9f334958-10b2-48a3-9c86-14aee92bfcd8</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListChangeSets

Returns the ID and status of each active change set for a stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListChangeSets
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b19a52f0-a55d-42be-8db4-5688cf581ded
content-length: 261
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>b19a52f0-a55d-42be-8db4-5688cf581ded</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListExports

Lists all exported output values in the account and Region in which you call this action.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListExports
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 257
date: Thu, 31 Dec 2026 20:13:54 GMT

<ListExportsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListExportsResult>
    <Exports></Exports>
  </ListExportsResult>
  <ResponseMetadata>
    <RequestId>12fc7264-9a28-4516-ab57-f909209485be</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 48
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListGeneratedTemplates
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 305
date: Thu, 31 Dec 2026 20:13:54 GMT

<ListGeneratedTemplatesResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListGeneratedTemplatesResult>
    <Summaries></Summaries>
  </ListGeneratedTemplatesResult>
  <ResponseMetadata>
    <RequestId>aa3d7fc2-e9cb-438d-b16b-89646fa1ad54</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 41
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListHookResults
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 281
date: Thu, 31 Dec 2026 20:13:54 GMT

<ListHookResultsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListHookResultsResult>
    <HookResults></HookResults>
  </ListHookResultsResult>
  <ResponseMetadata>
    <RequestId>cc20889d-0340-41dd-8360-f70e1e8d96e3</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListImports
&Version=2010-05-15
&ExportName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4e189f01-37d6-4f8e-af40-0ccb0a4937a9
content-length: 273
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Export &apos;example&apos; does not exist.</Message>
  </Error>
  <RequestId>4e189f01-37d6-4f8e-af40-0ccb0a4937a9</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListResourceScanRelatedResources

Lists the related resources for a list of resources from a resource scan.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 239
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 52a26239-c46c-4118-bd11-f42065b9466a
content-length: 468
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resourceScanId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[a-z0-9-]+:cloudformation:[a-z0-9-]+:[0-9]{12}:resourceScan/[a-z0-9-]+</Message>
  </Error>
  <RequestId>52a26239-c46c-4118-bd11-f42065b9466a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListResourceScanResources

Lists the resources from a resource scan.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListResourceScanResources
&Version=2010-05-15
&ResourceScanId=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fc0f0ec7-f7af-47e6-8560-a343f7827837
content-length: 468
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;resourceScanId&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: arn:[a-z0-9-]+:cloudformation:[a-z0-9-]+:[0-9]{12}:resourceScan/[a-z0-9-]+</Message>
  </Error>
  <RequestId>fc0f0ec7-f7af-47e6-8560-a343f7827837</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListResourceScans

List the resource scans from newest to oldest.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListResourceScans
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 309
date: Thu, 31 Dec 2026 20:13:54 GMT

<ListResourceScansResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListResourceScansResult>
    <ResourceScanSummaries></ResourceScanSummaries>
  </ListResourceScansResult>
  <ResponseMetadata>
    <RequestId>a56dfb1f-f4f5-44df-9e8d-54cd814c572d</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 155
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 70e833fd-bdef-44ea-a084-7875bec8d02d
content-length: 370
date: Thu, 31 Dec 2026 20:13:54 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;example&apos; at &apos;stackInstanceAccount&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: [0-9]{12}</Message>
  </Error>
  <RequestId>70e833fd-bdef-44ea-a084-7875bec8d02d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListStackInstances

Returns summary information about stack instances that are associated with the specified StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 65
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackInstances
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 1c892349-d985-4da4-b61e-abca3e562ba6
content-length: 267
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>1c892349-d985-4da4-b61e-abca3e562ba6</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackRefactorActions

Lists the stack refactor actions that will be taken after calling the ExecuteStackRefactor action.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 74
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackRefactorActions
&Version=2010-05-15
&StackRefactorId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: de903cdd-7b73-4cac-94a5-4054812efe82
content-length: 285
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackRefactorNotFoundException</Code>
    <Message>Stack refactor [example] does not exist</Message>
  </Error>
  <RequestId>de903cdd-7b73-4cac-94a5-4054812efe82</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 44
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackRefactors
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 315
date: Thu, 31 Dec 2026 20:13:54 GMT

<ListStackRefactorsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListStackRefactorsResult>
    <StackRefactorSummaries></StackRefactorSummaries>
  </ListStackRefactorsResult>
  <ResponseMetadata>
    <RequestId>259ae455-0202-449a-aa45-9c9449e0387a</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackResources
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 51329241-5934-47b6-be88-79e494092076
content-length: 267
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack with id example does not exist</Message>
  </Error>
  <RequestId>51329241-5934-47b6-be88-79e494092076</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ListStackSetAutoDeploymentTargets

Returns summary information about deployment targets for a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackSetAutoDeploymentTargets
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 995a7d11-3443-45a7-90b5-0574809bbfc3
content-length: 267
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>995a7d11-3443-45a7-90b5-0574809bbfc3</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackSetOperationResults

Returns summary information about the results of a StackSet operation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 95
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackSetOperationResults
&Version=2010-05-15
&StackSetName=example
&OperationId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: b0ec3f4d-b2ab-42dd-adb6-26ff4b6e665d
content-length: 267
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>b0ec3f4d-b2ab-42dd-adb6-26ff4b6e665d</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackSetOperations

Returns summary information about operations performed on a StackSet.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackSetOperations
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 0b37c00a-3f6e-4198-8b0d-8ffc879d93ae
content-length: 267
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>0b37c00a-3f6e-4198-8b0d-8ffc879d93ae</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### ListStackSets

Returns summary information about StackSets that are associated with the user.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 39
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStackSets
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 269
date: Thu, 31 Dec 2026 20:13:54 GMT

<ListStackSetsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListStackSetsResult>
    <Summaries></Summaries>
  </ListStackSetsResult>
  <ResponseMetadata>
    <RequestId>c98ed353-184d-42fe-a11f-d89f58480605</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 36
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListStacks
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 955
date: Thu, 31 Dec 2026 20:13:54 GMT

<ListStacksResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListStacksResult>
    <StackSummaries>
      <member xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
        <StackId>arn:aws:cloudformation:us-east-1:000000000000:stack/docs-demo/0a54a587-b650-39f7-a64d-80e7fb5756b7</StackId>
        <StackName>docs-demo</StackName>
        <TemplateDescription>docs demo: one SQS queue</TemplateDescription>
        <CreationTime>2026-12-31T20:13:54.345483Z</CreationTime>
        <DeletionTime>2026-12-31T20:13:54.368076Z</DeletionTime>
        <StackStatus>DELETE_COMPLETE</StackStatus>
        <DriftInformation>
          <StackDriftStatus>NOT_CHECKED</StackDriftStatus>
        </DriftInformation>
        <LastOperations>
          <member>
            <OperationType>DELETE_STACK</OperationType>
            <OperationId>9faead93-0c6f-2092-b985-8dae9e85e837</OperationId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTypeRegistrations
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 325
date: Thu, 31 Dec 2026 20:13:54 GMT

<ListTypeRegistrationsResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListTypeRegistrationsResult>
    <RegistrationTokenList></RegistrationTokenList>
  </ListTypeRegistrationsResult>
  <ResponseMetadata>
    <RequestId>7b39bead-d000-4f6e-a45b-f4fd159cf301</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTypeVersions
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d37d7ff6-a6f6-4b06-bf7b-ad72a4c902c5
content-length: 317
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>d37d7ff6-a6f6-4b06-bf7b-ad72a4c902c5</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### ListTypes

Returns summary information about all extensions, including your private resource types, modules, and Hooks as well as all public extensions from Amazon Web Services and third-party publishers.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 35
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ListTypes
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 261
date: Thu, 31 Dec 2026 20:13:54 GMT

<ListTypesResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <ListTypesResult>
    <TypeSummaries></TypeSummaries>
  </ListTypesResult>
  <ResponseMetadata>
    <RequestId>a1dd31e9-fb09-4c3b-8959-baa8b948acf6</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 37
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PublishType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 27d699f9-554c-4215-a4b1-7b1354bbe056
content-length: 317
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>27d699f9-554c-4215-a4b1-7b1354bbe056</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### RecordHandlerProgress

Reports progress of a resource handler to CloudFormation.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RecordHandlerProgress
&Version=2010-05-15
&BearerToken=example
&OperationStatus=PENDING
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
content-length: 234
date: Thu, 31 Dec 2026 20:13:54 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>BearerToken &apos;example&apos; is invalid</Message>
  </Error>
  <RequestId>550a07f8-2114-fe78-e8ee-298eff2f4162</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RegisterPublisher

Registers your account as a publisher of public extensions in the CloudFormation registry.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterPublisher
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 71d26cc0-febc-4524-afb8-376161ca89d3
content-length: 424
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>AcceptTermsAndConditions must be true: the terms and conditions for publishing extensions in the CloudFormation registry have to be accepted to register as a publisher of public extensions</Message>
  </Error>
  <RequestId>71d26cc0-febc-4524-afb8-376161ca89d3</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### RegisterType

Registers an extension with the CloudFormation service.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RegisterType
&Version=2010-05-15
&TypeName=examplexxx
&SchemaHandlerPackage=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e860d513-fc17-4f6b-a8b8-97d06e9c40b1
content-length: 422
date: Thu, 31 Dec 2026 20:13:54 GMT

<?xml version="1.0"?>
<ErrorResponse>
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>1 validation error detected: Value &apos;examplexxx&apos; at &apos;typeName&apos; failed to satisfy constraint: Member must satisfy regular expression pattern: [A-Za-z0-9]{2,64}::[A-Za-z0-9]{2,64}::[A-Za-z0-9]{2,64}(::MODULE){0,1}</Message>
  </Error>
  <RequestId>e860d513-fc17-4f6b-a8b8-97d06e9c40b1</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RemoveAlias

Removes an alias from a stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RemoveAlias
&Version=2010-05-15
&AliasName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a165b272-4d54-4c1c-ab58-903cddad06af
content-length: 261
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Alias [example] does not exist</Message>
  </Error>
  <RequestId>a165b272-4d54-4c1c-ab58-903cddad06af</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RollbackStack

When specifying RollbackStack, you preserve the state of previously provisioned resources when an operation fails.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RollbackStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 39c82742-f4eb-47de-8350-19c813751779
content-length: 261
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>39c82742-f4eb-47de-8350-19c813751779</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetAlias

Assigns an alias to an existing stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetAlias
&Version=2010-05-15
&StackName=example
&AliasName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1813ff19-deab-4dbd-a70b-bc1c5bc571f1
content-length: 261
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>1813ff19-deab-4dbd-a70b-bc1c5bc571f1</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetStackPolicy

Sets a stack policy for a specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetStackPolicy
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7b7af5f2-0008-4de2-a60b-f4249bc27aad
content-length: 289
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either StackPolicyBody or StackPolicyURL must be specified</Message>
  </Error>
  <RequestId>7b7af5f2-0008-4de2-a60b-f4249bc27aad</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetTypeConfiguration

Specifies the configuration data for a CloudFormation extension, such as a resource or Hook, in the given account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 68
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetTypeConfiguration
&Version=2010-05-15
&Configuration=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 42e2e1a6-3722-4716-8745-cc8a26ebfa17
content-length: 321
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either TypeArn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>42e2e1a6-3722-4716-8745-cc8a26ebfa17</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### SetTypeDefaultVersion

Specify the default version of an extension.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetTypeDefaultVersion
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ff283beb-3a75-419c-9a6b-5bf25ac5ad87
content-length: 317
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>ff283beb-3a75-419c-9a6b-5bf25ac5ad87</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### SignalResource

Sends a signal to the specified resource with a success or failure status.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 116
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: b3c4be63-fff4-4fbd-a53b-b4a50dce2660
content-length: 259
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack example does not exist</Message>
  </Error>
  <RequestId>b3c4be63-fff4-4fbd-a53b-b4a50dce2660</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### StartResourceScan

Starts a scan of the resources in this account in this Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 43
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartResourceScan
&Version=2010-05-15
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 390
date: Thu, 31 Dec 2026 20:13:54 GMT

<StartResourceScanResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <StartResourceScanResult>
    <ResourceScanId>arn:aws:cloudformation:us-east-1:000000000000:resourceScan/0d6871ee-1858-9631-f5d4-f09085840516</ResourceScanId>
  </StartResourceScanResult>
  <ResponseMetadata>
    <RequestId>1b750f15-2b25-46c0-94df-c50dacec2a79</RequestId>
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
X-Amz-Date: 20261231T201354Z
Content-Length: 88
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StopStackSetOperation
&Version=2010-05-15
&StackSetName=example
&OperationId=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 69c9bf98-8d8e-4473-9a6d-c2c43f6a9cef
content-length: 267
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>StackSetNotFoundException</Code>
    <Message>StackSet example not found</Message>
  </Error>
  <RequestId>69c9bf98-8d8e-4473-9a6d-c2c43f6a9cef</RequestId>
</ErrorResponse>
```

`404` `StackSetNotFoundException`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### TestType

Tests a registered extension to make sure it meets all necessary requirements for being published in the CloudFormation registry.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 34
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TestType
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0f626ee1-0a39-44c3-b279-5bec0febbf37
content-length: 317
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>CFNRegistryException</Code>
    <Message>Either Arn, or both Type and TypeName, must be specified to identify an extension</Message>
  </Error>
  <RequestId>0f626ee1-0a39-44c3-b279-5bec0febbf37</RequestId>
</ErrorResponse>
```

`400` `CFNRegistryException`.

### UpdateGeneratedTemplate

Updates a generated template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateGeneratedTemplate
&Version=2010-05-15
&GeneratedTemplateName=example
```

```http
HTTP/1.1 404 Not Found
content-type: text/xml
x-amzn-requestid: 6c3ce779-3adf-43a2-a7bb-4bf334657c93
content-length: 456
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>GeneratedTemplateNotFound</Code>
    <Message>Template with arn example does not exist (Service: CfnTemplateGenerationServiceLambda; Status Code: 400; Error Code: GeneratedTemplateNotFoundException; Request ID: 6c3ce779-3adf-43a2-a7bb-4bf334657c93; Proxy: null)</Message>
  </Error>
  <RequestId>6c3ce779-3adf-43a2-a7bb-4bf334657c93</RequestId>
</ErrorResponse>
```

`404` `GeneratedTemplateNotFound`: the placeholder identifiers name nothing that exists, so this is the operation's not-found error.

### UpdateStack

Updates a stack as specified in the template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateStack
&Version=2010-05-15
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0b1a0c0f-89ed-4c32-9fa2-daa7493fcd76
content-length: 286
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>0b1a0c0f-89ed-4c32-9fa2-daa7493fcd76</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateStackInstances

Updates the parameter values for stack instances for the specified accounts, within the specified Amazon Web Services Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 92
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateStackInstances
&Version=2010-05-15
&StackSetName=example
&Regions.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 141b3671-7d03-4be9-9531-0c20893c2bbb
content-length: 307
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>You must specify at least one value for either Accounts or DeploymentTargets</Message>
  </Error>
  <RequestId>141b3671-7d03-4be9-9531-0c20893c2bbb</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateStackSet

Updates the StackSet and associated stack instances in the specified accounts and Amazon Web Services Regions.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 61
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateStackSet
&Version=2010-05-15
&StackSetName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ae43217c-5026-4542-898c-488bc8fba0c8
content-length: 286
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>ae43217c-5026-4542-898c-488bc8fba0c8</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateTerminationProtection

Updates termination protection for the specified stack.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 105
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateTerminationProtection
&Version=2010-05-15
&EnableTerminationProtection=false
&StackName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ca6b1c84-a5d4-45bc-b29d-70d8feab6c28
content-length: 261
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Stack [example] does not exist</Message>
  </Error>
  <RequestId>ca6b1c84-a5d4-45bc-b29d-70d8feab6c28</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ValidateTemplate

Validates a specified template.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201354Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/cloudformation/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ValidateTemplate
&Version=2010-05-15
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4e6feb65-249d-4e85-9711-199fe6d71af3
content-length: 286
date: Thu, 31 Dec 2026 20:13:54 GMT

<ErrorResponse xmlns="http://cloudformation.amazonaws.com/doc/2010-05-15/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Either Template URL or Template Body must be specified.</Message>
  </Error>
  <RequestId>4e6feb65-249d-4e85-9711-199fe6d71af3</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#1-validatetemplate) for a successful call.
