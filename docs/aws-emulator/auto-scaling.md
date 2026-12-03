# Auto Scaling

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `Auto Scaling`
- **sigv4 signing name:** `autoscaling`
- **Endpoint prefix:** `autoscaling`
- **ARN namespace:** `autoscaling`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-03 (emulator 1.0.1031). Requests are signed with SigV4 for Region `us-east-1` and signing name `autoscaling`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

The AWS CLI and SDKs need nothing more than the environment variables from the [Docker setup](README.md#running-the-emulator-in-docker). With plain `curl`, which signs requests itself, this is `DescribeAutoScalingGroups`:

```sh
KEY=$(awk -F' *= *' '/aws_access_key_id/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
SECRET=$(awk -F' *= *' '/aws_secret_access_key/ {print $2}' ~/.aws/emulator/9297/emulator_credentials)
curl -sS --aws-sigv4 "aws:amz:us-east-1:autoscaling" --user "$KEY:$SECRET" \
  --cacert ~/.aws/emulator/9297/ca.pem \
  -X POST \
  -H 'Content-Type: application/x-www-form-urlencoded; charset=utf-8' \
  --data-binary 'Action=DescribeAutoScalingGroups&Version=2011-01-01' \
  'https://127.0.0.1:9297/'
```

## End-to-end walkthrough

Create an EC2 launch template and an Auto Scaling group from it, scale the group, then delete both. Each step is one real call; values such as ids and ARNs come from the responses of earlier steps.

### 1. CreateLaunchConfiguration

Launch configurations are refused, as they are for new AWS accounts: Auto Scaling groups are built from EC2 launch templates instead.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLaunchConfiguration
&Version=2011-01-01
&LaunchConfigurationName=docs-demo-lc
&ImageId=ami-0000000000000003c
&InstanceType=t3.micro
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 86f879b0-2c10-4e1c-bd71-6bcfd43b8c6f
content-length: 395
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>UnsupportedOperation</Code>
    <Message>The Launch Configuration creation operation is not available in your account. Use launch templates to create configuration templates for your Auto Scaling groups.</Message>
  </Error>
  <RequestId>86f879b0-2c10-4e1c-bd71-6bcfd43b8c6f</RequestId>
</ErrorResponse>
```

### 2. Amazon Elastic Compute Cloud: CreateLaunchTemplate

The launch template lives in EC2.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 217
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLaunchTemplate
&Version=2016-11-15
&ClientToken=7e8bd66e-2213-4817-9cdb-464cd474f9f2
&LaunchTemplateName=docs-demo-lt
&LaunchTemplateData.ImageId=ami-0000000000000003c
&LaunchTemplateData.InstanceType=t3.micro
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 625
date: Thu, 03 Dec 2026 15:56:35 GMT

<CreateLaunchTemplateResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <launchTemplate xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <launchTemplateId>lt-000000000000000df</launchTemplateId>
    <launchTemplateName>docs-demo-lt</launchTemplateName>
    <createTime>2026-12-03T15:56:35.839251Z</createTime>
    <createdBy>arn:aws:iam::000000000000:user/emulator</createdBy>
    <defaultVersionNumber>1</defaultVersionNumber>
    <latestVersionNumber>1</latestVersionNumber>
    <tagSet></tagSet>
    <operator>
      <managed>false</managed>
    </operator>
  </launchTemplate>
  <requestId>ca455ce9-0942-41cc-bf2c-1aabd90c8564</requestId>
</CreateLaunchTemplateResponse>
```

### 3. CreateAutoScalingGroup

Subnets are passed as one comma-separated string; success is an empty result.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 277
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=docs-demo-asg
&LaunchTemplate.LaunchTemplateId=lt-000000000000000df
&LaunchTemplate.Version=%24Latest
&MinSize=0
&MaxSize=2
&DesiredCapacity=0
&VPCZoneIdentifier=subnet-00000000000000007%2Csubnet-00000000000000009
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 279
date: Thu, 03 Dec 2026 15:56:35 GMT

<CreateAutoScalingGroupResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <CreateAutoScalingGroupResult></CreateAutoScalingGroupResult>
  <ResponseMetadata>
    <RequestId>eb6b6a03-7f71-4060-85ec-cc08646d9a82</RequestId>
  </ResponseMetadata>
</CreateAutoScalingGroupResponse>
```

### 4. SetDesiredCapacity

The group launches instances to reach the desired capacity.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetDesiredCapacity
&Version=2011-01-01
&AutoScalingGroupName=docs-demo-asg
&DesiredCapacity=1
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 263
date: Thu, 03 Dec 2026 15:56:35 GMT

<SetDesiredCapacityResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <SetDesiredCapacityResult></SetDesiredCapacityResult>
  <ResponseMetadata>
    <RequestId>1bd02af6-c1af-4686-899b-e0df0f761945</RequestId>
  </ResponseMetadata>
</SetDesiredCapacityResponse>
```

### 5. DescribeAutoScalingGroups

The group's sizes and the instances it holds.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingGroups
&Version=2011-01-01
&AutoScalingGroupNames.member.1=docs-demo-asg
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2790
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeAutoScalingGroupsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingGroupsResult>
    <AutoScalingGroups>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <AutoScalingGroupARN>arn:aws:autoscaling:us-east-1:000000000000:autoScalingGroup:00000001-0000-4000-8000-000000000001:autoScalingGroupName/docs-demo-asg</AutoScalingGroupARN>
        <LaunchTemplate>
          <LaunchTemplateId>lt-000000000000000df</LaunchTemplateId>
          <LaunchTemplateName>docs-demo-lt</LaunchTemplateName>
          <Version>$Latest</Version>
        </LaunchTemplate>
        <MinSize>0</MinSize>
        <MaxSize>2</MaxSize>
        <DesiredCapacity>1</DesiredCapacity>
        <DefaultCooldown>300</DefaultCooldown>
        <AvailabilityZones>
          <member>us-east-1a</member>
          <member>us-east-1b</member>
        </AvailabilityZones>
        <AvailabilityZoneIds>
          <member>use1-az1</member>
          <member>use1-az2</member>
        </AvailabilityZoneIds>
        <LoadBalancerNames></LoadBalancerNames>
        <TargetGroupARNs></TargetGroupARNs>
        <HealthCheckType>EC2</HealthCheckType>
        <HealthCheckGracePeriod>0</HealthCheckGracePeriod>
        <Instances>
          <member>
            <InstanceId>i-0267c506f833f2691</InstanceId>
            <InstanceType>t3.micro</InstanceType>
            <AvailabilityZone>us-east-1a</AvailabilityZone>
            <AvailabilityZoneId>use1-az1</AvailabilityZoneId>
            <LifecycleState>InService</LifecycleState>
            <HealthStatus>Healthy</HealthStatus>
            <LaunchTemplate>
              <LaunchTemplateId>lt-000000000000000df</LaunchTemplateId>
              <LaunchTemplateName>docs-demo-lt</LaunchTemplateName>
              <Version>1</Version>
            </LaunchTemplate>
            <ImageId>ami-0000000000000003c</ImageId>
            <ProtectedFromScaleIn>false</ProtectedFromScaleIn>
          </member>
        </Instances>
        <CreatedTime>2026-12-03T15:56:35.842015Z</CreatedTime>
        <SuspendedProcesses></SuspendedProcesses>
        <VPCZoneIdentifier>subnet-00000000000000007,subnet-00000000000000009</VPCZoneIdentifier>
        <EnabledMetrics></EnabledMetrics>
        <Tags></Tags>
        <TerminationPolicies>
          <member>Default</member>
        </TerminationPolicies>
        <NewInstancesProtectedFromScaleIn>false</NewInstancesProtectedFromScaleIn>
        <ServiceLinkedRoleARN>arn:aws:iam::000000000000:role/aws-service-role/autoscaling.amazonaws.com/AWSServiceRoleForAutoScaling</ServiceLinkedRoleARN>
        <TrafficSources></TrafficSources>
        <AvailabilityZoneDistribution>
          <CapacityDistributionStrategy>balanced-best-effort</CapacityDistributionStrategy>
        </AvailabilityZoneDistribution>
        <CapacityReservationSpecification>
          <CapacityReservationPreference>default</CapacityReservationPreference>
… (13 more lines)
```

### 6. DeleteAutoScalingGroup

A group that still has instances is refused unless the request forces it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=docs-demo-asg
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4b8d9b93-2d8d-4b61-9e6c-2134d0df5518
content-length: 345
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ResourceInUse</Code>
    <Message>You cannot delete an AutoScalingGroup while there are instances or pending Spot instance request(s) still in the group.</Message>
  </Error>
  <RequestId>4b8d9b93-2d8d-4b61-9e6c-2134d0df5518</RequestId>
</ErrorResponse>
```

### 7. DeleteAutoScalingGroup

`ForceDelete` terminates the group's instances with it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=docs-demo-asg
&ForceDelete=true
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 279
date: Thu, 03 Dec 2026 15:56:35 GMT

<DeleteAutoScalingGroupResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DeleteAutoScalingGroupResult></DeleteAutoScalingGroupResult>
  <ResponseMetadata>
    <RequestId>350194ea-5b98-4f82-a4c5-fd96fb694b56</RequestId>
  </ResponseMetadata>
</DeleteAutoScalingGroupResponse>
```

### 8. DescribeAutoScalingGroups

Poll until the group is gone.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingGroups
&Version=2011-01-01
&AutoScalingGroupNames.member.1=docs-demo-asg
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2827
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeAutoScalingGroupsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingGroupsResult>
    <AutoScalingGroups>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <AutoScalingGroupARN>arn:aws:autoscaling:us-east-1:000000000000:autoScalingGroup:00000001-0000-4000-8000-000000000001:autoScalingGroupName/docs-demo-asg</AutoScalingGroupARN>
        <LaunchTemplate>
          <LaunchTemplateId>lt-000000000000000df</LaunchTemplateId>
          <LaunchTemplateName>docs-demo-lt</LaunchTemplateName>
          <Version>$Latest</Version>
        </LaunchTemplate>
        <MinSize>0</MinSize>
        <MaxSize>0</MaxSize>
        <DesiredCapacity>0</DesiredCapacity>
        <DefaultCooldown>300</DefaultCooldown>
        <AvailabilityZones>
          <member>us-east-1a</member>
          <member>us-east-1b</member>
        </AvailabilityZones>
        <AvailabilityZoneIds>
          <member>use1-az1</member>
          <member>use1-az2</member>
        </AvailabilityZoneIds>
        <LoadBalancerNames></LoadBalancerNames>
        <TargetGroupARNs></TargetGroupARNs>
        <HealthCheckType>EC2</HealthCheckType>
        <HealthCheckGracePeriod>0</HealthCheckGracePeriod>
        <Instances>
          <member>
            <InstanceId>i-0267c506f833f2691</InstanceId>
            <InstanceType>t3.micro</InstanceType>
            <AvailabilityZone>us-east-1a</AvailabilityZone>
            <AvailabilityZoneId>use1-az1</AvailabilityZoneId>
            <LifecycleState>Terminating</LifecycleState>
            <HealthStatus>Healthy</HealthStatus>
            <LaunchTemplate>
              <LaunchTemplateId>lt-000000000000000df</LaunchTemplateId>
              <LaunchTemplateName>docs-demo-lt</LaunchTemplateName>
              <Version>1</Version>
            </LaunchTemplate>
            <ImageId>ami-0000000000000003c</ImageId>
            <ProtectedFromScaleIn>false</ProtectedFromScaleIn>
          </member>
        </Instances>
        <CreatedTime>2026-12-03T15:56:35.842015Z</CreatedTime>
        <SuspendedProcesses></SuspendedProcesses>
        <VPCZoneIdentifier>subnet-00000000000000007,subnet-00000000000000009</VPCZoneIdentifier>
        <EnabledMetrics></EnabledMetrics>
        <Status>Delete in progress</Status>
        <Tags></Tags>
        <TerminationPolicies>
          <member>Default</member>
        </TerminationPolicies>
        <NewInstancesProtectedFromScaleIn>false</NewInstancesProtectedFromScaleIn>
        <ServiceLinkedRoleARN>arn:aws:iam::000000000000:role/aws-service-role/autoscaling.amazonaws.com/AWSServiceRoleForAutoScaling</ServiceLinkedRoleARN>
        <TrafficSources></TrafficSources>
        <AvailabilityZoneDistribution>
          <CapacityDistributionStrategy>balanced-best-effort</CapacityDistributionStrategy>
        </AvailabilityZoneDistribution>
        <CapacityReservationSpecification>
… (14 more lines)
```

### 9. Amazon Elastic Compute Cloud: DeleteLaunchTemplate

Clean up the launch template.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLaunchTemplate
&Version=2016-11-15
&LaunchTemplateId=lt-000000000000000df
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 625
date: Thu, 03 Dec 2026 15:56:35 GMT

<DeleteLaunchTemplateResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <launchTemplate xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <launchTemplateId>lt-000000000000000df</launchTemplateId>
    <launchTemplateName>docs-demo-lt</launchTemplateName>
    <createTime>2026-12-03T15:56:35.839251Z</createTime>
    <createdBy>arn:aws:iam::000000000000:user/emulator</createdBy>
    <defaultVersionNumber>1</defaultVersionNumber>
    <latestVersionNumber>1</latestVersionNumber>
    <tagSet></tagSet>
    <operator>
      <managed>false</managed>
    </operator>
  </launchTemplate>
  <requestId>a3a18a76-8384-4261-8243-9a9ebe4e156b</requestId>
</DeleteLaunchTemplateResponse>
```

## Operations

Every operation of the model, each called once with placeholder values for its required members only (`example`, `1`, the first enum value, and so on), with the emulator's real answer. A placeholder rarely names a real resource, so most answers are the operation's validation or not-found error; that is still the exact response shape a client has to handle. Every request and response shows all of its headers, as in the walkthrough.

Of 68 operations, 16 accepted the placeholder call, 2 answer `501 NotImplemented`, and the rest refused it with a modelled error. Operations marked *Implemented as of emulator 1.0.595* answered `501` in 1.0.385 and were captured again on 2026-11-24.

### AttachInstances

Attaches one or more EC2 instances to the specified Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachInstances
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 31260943-0ed7-47cf-b84b-419a41338fc4
content-length: 297
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup: example not found</Message>
  </Error>
  <RequestId>31260943-0ed7-47cf-b84b-419a41338fc4</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AttachLoadBalancerTargetGroups

This API operation is superseded by AttachTrafficSources , which can attach multiple traffic sources types.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachLoadBalancerTargetGroups
&Version=2011-01-01
&AutoScalingGroupName=example
&TargetGroupARNs.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2428c138-7224-43e3-acf2-fcd005c490c3
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>2428c138-7224-43e3-acf2-fcd005c490c3</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AttachLoadBalancers

This API operation is superseded by AttachTrafficSources , which can attach multiple traffic sources types.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachLoadBalancers
&Version=2011-01-01
&AutoScalingGroupName=example
&LoadBalancerNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ac049daf-984b-482b-ba9a-bf00be7b52d5
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>ac049daf-984b-482b-ba9a-bf00be7b52d5</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AttachTrafficSources

Attaches one or more traffic sources to the specified Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachTrafficSources
&Version=2011-01-01
&AutoScalingGroupName=example
&TrafficSources.member.1.Identifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 37c96e2b-74d6-436e-9d8d-4d9ebb21fce4
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>37c96e2b-74d6-436e-9d8d-4d9ebb21fce4</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### BatchDeleteScheduledAction

Deletes one or more scheduled actions for the specified Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchDeleteScheduledAction
&Version=2011-01-01
&AutoScalingGroupName=example
&ScheduledActionNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 59f622e5-b2b0-470e-8506-c7fb6a4094b6
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>59f622e5-b2b0-470e-8506-c7fb6a4094b6</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### BatchPutScheduledUpdateGroupAction

Creates or updates one or more scheduled scaling actions for an Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchPutScheduledUpdateGroupAction
&Version=2011-01-01
&AutoScalingGroupName=example
&ScheduledUpdateGroupActions.member.1.ScheduledActionName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6da4082e-6079-4903-8b55-b05e31ddeb20
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>6da4082e-6079-4903-8b55-b05e31ddeb20</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CancelInstanceRefresh

Cancels an instance refresh or rollback that is in progress.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelInstanceRefresh
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9446538d-94ad-4a79-ae57-2c468d5b74b7
content-length: 308
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Auto Scaling group with name example not found</Message>
  </Error>
  <RequestId>9446538d-94ad-4a79-ae57-2c468d5b74b7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CompleteLifecycleAction

Completes the lifecycle action for the specified token or instance with the specified result.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CompleteLifecycleAction
&Version=2011-01-01
&LifecycleHookName=example
&AutoScalingGroupName=example
&LifecycleActionResult=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5def86dd-57af-40c2-9605-7b48ef6e2b13
content-length: 295
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;LifecycleActionResult&apos; must be one of: CONTINUE, ABANDON</Message>
  </Error>
  <RequestId>5def86dd-57af-40c2-9605-7b48ef6e2b13</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateAutoScalingGroup

We strongly recommend using a launch template when calling this operation to ensure full functionality for Amazon EC2 Auto Scaling and Amazon EC2.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=example
&MinSize=1
&MaxSize=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e841e7f0-5984-4e21-8e9d-179d50870ed3
content-length: 349
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid requests must contain either LaunchTemplate, LaunchConfigurationName, InstanceId or MixedInstancesPolicy parameter.</Message>
  </Error>
  <RequestId>e841e7f0-5984-4e21-8e9d-179d50870ed3</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-createautoscalinggroup) for a successful call.

### CreateLaunchConfiguration

Creates a launch configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLaunchConfiguration
&Version=2011-01-01
&LaunchConfigurationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7298b6ae-34c3-4593-92fd-906d7dda5212
content-length: 336
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid requests must contain either the InstanceID parameter or both the ImageId and InstanceType parameters.</Message>
  </Error>
  <RequestId>7298b6ae-34c3-4593-92fd-906d7dda5212</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateOrUpdateTags

Creates or updates tags for the specified Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateOrUpdateTags
&Version=2011-01-01
&Tags.member.1.Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: af90b97f-a3d5-47c8-bef8-02575d876218
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>af90b97f-a3d5-47c8-bef8-02575d876218</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteAutoScalingGroup

Deletes the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3a351781-a182-4fc7-b51e-0165510de6cf
content-length: 308
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup &apos;example&apos; not found</Message>
  </Error>
  <RequestId>3a351781-a182-4fc7-b51e-0165510de6cf</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deleteautoscalinggroup) for a successful call.

### DeleteLaunchConfiguration

Deletes the specified launch configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLaunchConfiguration
&Version=2011-01-01
&LaunchConfigurationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1ce15228-42f7-4bd9-812f-2585344ab643
content-length: 304
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Launch configuration name not found - Launch configuration example not found</Message>
  </Error>
  <RequestId>1ce15228-42f7-4bd9-812f-2585344ab643</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteLifecycleHook

Deletes the specified lifecycle hook.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLifecycleHook
&Version=2011-01-01
&LifecycleHookName=example
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c14f3f46-c384-4c38-b156-762b12bd0b6d
content-length: 311
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>No Lifecycle Hook found with name &apos;example&apos; for group &apos;example&apos;</Message>
  </Error>
  <RequestId>c14f3f46-c384-4c38-b156-762b12bd0b6d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteNotificationConfiguration

Deletes the specified notification.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNotificationConfiguration
&Version=2011-01-01
&AutoScalingGroupName=example
&TopicARN=arn%3Aaws%3Aautoscaling%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1e03d19c-f325-424b-b87f-86317c921225
content-length: 269
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - example</Message>
  </Error>
  <RequestId>1e03d19c-f325-424b-b87f-86317c921225</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeletePolicy

Deletes the specified scaling policy.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePolicy
&Version=2011-01-01
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 89cda00e-8685-4063-818d-491c3a609388
content-length: 303
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The AutoScaling Group name is required when specifying a policy by its name</Message>
  </Error>
  <RequestId>89cda00e-8685-4063-818d-491c3a609388</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteScheduledAction

Deletes the specified scheduled action.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteScheduledAction
&Version=2011-01-01
&AutoScalingGroupName=example
&ScheduledActionName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6e78b3db-695e-466a-9537-42ba8d7c8de7
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>6e78b3db-695e-466a-9537-42ba8d7c8de7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteTags

Deletes the specified tags.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTags
&Version=2011-01-01
&Tags.member.1.Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: adf229b2-b064-49db-9b44-82b3bb83a11a
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>adf229b2-b064-49db-9b44-82b3bb83a11a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteWarmPool

Deletes the warm pool for the specified Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteWarmPool
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ee008dc6-71a5-4afb-8629-6065ca51f975
content-length: 297
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>ee008dc6-71a5-4afb-8629-6065ca51f975</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeAccountLimits

Describes the current Amazon EC2 Auto Scaling resource quotas for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountLimits
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 717
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeAccountLimitsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAccountLimitsResult>
    <MaxNumberOfAutoScalingGroups>500</MaxNumberOfAutoScalingGroups>
    <MaxNumberOfLaunchConfigurations>200</MaxNumberOfLaunchConfigurations>
    <NumberOfAutoScalingGroups>1</NumberOfAutoScalingGroups>
    <NumberOfLaunchConfigurations>0</NumberOfLaunchConfigurations>
    <ThrottlingLimits xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
      <AccountMaxCallRate>
        <RefillRate>5.0</RefillRate>
        <BucketSize>30</BucketSize>
      </AccountMaxCallRate>
    </ThrottlingLimits>
  </DescribeAccountLimitsResult>
  <ResponseMetadata>
    <RequestId>485aa493-fbaa-43e1-a8e7-a451333ef0b3</RequestId>
  </ResponseMetadata>
</DescribeAccountLimitsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAccountSettings

Describes the current Amazon EC2 Auto Scaling account settings for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountSettings
&Version=2011-01-01
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 012b76b6-e777-4e4d-b07c-a092c08293e7
content-length: 313
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DescribeAccountSettings is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>012b76b6-e777-4e4d-b07c-a092c08293e7</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeAdjustmentTypes

Describes the available adjustment types for step scaling and simple scaling policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAdjustmentTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 577
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeAdjustmentTypesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAdjustmentTypesResult>
    <AdjustmentTypes>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <AdjustmentType>ChangeInCapacity</AdjustmentType>
      </member>
      <member>
        <AdjustmentType>ExactCapacity</AdjustmentType>
      </member>
      <member>
        <AdjustmentType>PercentChangeInCapacity</AdjustmentType>
      </member>
    </AdjustmentTypes>
  </DescribeAdjustmentTypesResult>
  <ResponseMetadata>
    <RequestId>3da1afbc-d15a-4039-95b5-90ce4e4140dd</RequestId>
  </ResponseMetadata>
</DescribeAdjustmentTypesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAutoScalingGroups

Gets information about the Auto Scaling groups in the account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingGroups
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2827
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeAutoScalingGroupsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingGroupsResult>
    <AutoScalingGroups>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <AutoScalingGroupARN>arn:aws:autoscaling:us-east-1:000000000000:autoScalingGroup:00000001-0000-4000-8000-000000000001:autoScalingGroupName/docs-demo-asg</AutoScalingGroupARN>
        <LaunchTemplate>
          <LaunchTemplateId>lt-000000000000000df</LaunchTemplateId>
          <LaunchTemplateName>docs-demo-lt</LaunchTemplateName>
          <Version>$Latest</Version>
        </LaunchTemplate>
        <MinSize>0</MinSize>
        <MaxSize>0</MaxSize>
        <DesiredCapacity>0</DesiredCapacity>
        <DefaultCooldown>300</DefaultCooldown>
        <AvailabilityZones>
          <member>us-east-1a</member>
          <member>us-east-1b</member>
        </AvailabilityZones>
        <AvailabilityZoneIds>
… (54 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values. See [the walkthrough](#5-describeautoscalinggroups) for a successful call.

### DescribeAutoScalingInstances

Gets information about the Auto Scaling instances in the account and Region.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingInstances
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 990
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeAutoScalingInstancesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingInstancesResult>
    <AutoScalingInstances>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <InstanceId>i-0267c506f833f2691</InstanceId>
        <InstanceType>t3.micro</InstanceType>
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <AvailabilityZone>us-east-1a</AvailabilityZone>
        <AvailabilityZoneId>use1-az1</AvailabilityZoneId>
        <LifecycleState>Terminating</LifecycleState>
        <HealthStatus>HEALTHY</HealthStatus>
        <LaunchTemplate>
          <LaunchTemplateId>lt-000000000000000df</LaunchTemplateId>
          <LaunchTemplateName>docs-demo-lt</LaunchTemplateName>
          <Version>1</Version>
        </LaunchTemplate>
        <ImageId>ami-0000000000000003c</ImageId>
        <ProtectedFromScaleIn>false</ProtectedFromScaleIn>
      </member>
    </AutoScalingInstances>
… (5 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeAutoScalingNotificationTypes

Describes the notification types that are supported by Amazon EC2 Auto Scaling.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingNotificationTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 770
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeAutoScalingNotificationTypesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingNotificationTypesResult>
    <AutoScalingNotificationTypes>
      <member>autoscaling:EC2_INSTANCE_LAUNCH</member>
      <member>autoscaling:EC2_INSTANCE_LAUNCH_ERROR</member>
      <member>autoscaling:EC2_INSTANCE_TERMINATE</member>
      <member>autoscaling:EC2_INSTANCE_TERMINATE_ERROR</member>
      <member>autoscaling:EC2_ROOT_VOLUME_REPLACEMENT</member>
      <member>autoscaling:EC2_ROOT_VOLUME_REPLACEMENT_ERROR</member>
      <member>autoscaling:TEST_NOTIFICATION</member>
    </AutoScalingNotificationTypes>
  </DescribeAutoScalingNotificationTypesResult>
  <ResponseMetadata>
    <RequestId>bebaafda-4599-496d-a86a-10833fc52cd1</RequestId>
  </ResponseMetadata>
</DescribeAutoScalingNotificationTypesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeInstanceRefreshes

Gets information about the instance refreshes for the specified Auto Scaling group from the previous six weeks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceRefreshes
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3a67f2de-1da5-4424-a424-58a7ac883bb7
content-length: 296
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>3a67f2de-1da5-4424-a424-58a7ac883bb7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeLaunchConfigurations

Gets information about the launch configurations in the account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLaunchConfigurations
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 348
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeLaunchConfigurationsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeLaunchConfigurationsResult>
    <LaunchConfigurations></LaunchConfigurations>
  </DescribeLaunchConfigurationsResult>
  <ResponseMetadata>
    <RequestId>ac9cec78-b4a9-4392-91d8-b25179e8912c</RequestId>
  </ResponseMetadata>
</DescribeLaunchConfigurationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLifecycleHookTypes

Describes the available types of lifecycle hooks.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLifecycleHookTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 440
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeLifecycleHookTypesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeLifecycleHookTypesResult>
    <LifecycleHookTypes>
      <member>autoscaling:EC2_INSTANCE_LAUNCHING</member>
      <member>autoscaling:EC2_INSTANCE_TERMINATING</member>
    </LifecycleHookTypes>
  </DescribeLifecycleHookTypesResult>
  <ResponseMetadata>
    <RequestId>afbdad9c-66c0-40ae-b36c-275120082a32</RequestId>
  </ResponseMetadata>
</DescribeLifecycleHookTypesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLifecycleHooks

Gets information about the lifecycle hooks for the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLifecycleHooks
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 312
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeLifecycleHooksResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeLifecycleHooksResult>
    <LifecycleHooks></LifecycleHooks>
  </DescribeLifecycleHooksResult>
  <ResponseMetadata>
    <RequestId>00d586c2-5772-4d06-8ebb-39a28ab40ade</RequestId>
  </ResponseMetadata>
</DescribeLifecycleHooksResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeLoadBalancerTargetGroups

This API operation is superseded by DescribeTrafficSources , which can describe multiple traffic sources types.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancerTargetGroups
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 332f89aa-223e-4a98-91d6-4cc42f9a6cc6
content-length: 321
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Could not find Auto Scaling group named &apos;example&apos;</Message>
  </Error>
  <RequestId>332f89aa-223e-4a98-91d6-4cc42f9a6cc6</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeLoadBalancers

This API operation is superseded by DescribeTrafficSources , which can describe multiple traffic sources types.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 75366f2e-2324-46f8-8c11-b91bb4545515
content-length: 321
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Could not find Auto Scaling group named &apos;example&apos;</Message>
  </Error>
  <RequestId>75366f2e-2324-46f8-8c11-b91bb4545515</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeMetricCollectionTypes

Describes the available CloudWatch metrics for Amazon EC2 Auto Scaling.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeMetricCollectionTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1894
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeMetricCollectionTypesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeMetricCollectionTypesResult>
    <Metrics>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <Metric>GroupMinSize</Metric>
      </member>
      <member>
        <Metric>GroupMaxSize</Metric>
      </member>
      <member>
        <Metric>GroupDesiredCapacity</Metric>
      </member>
      <member>
        <Metric>GroupInServiceInstances</Metric>
      </member>
      <member>
        <Metric>GroupInServiceCapacity</Metric>
      </member>
      <member>
        <Metric>GroupPendingInstances</Metric>
… (69 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeNotificationConfigurations

Gets information about the Amazon SNS notifications that are configured for one or more Auto Scaling groups.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNotificationConfigurations
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 384
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeNotificationConfigurationsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeNotificationConfigurationsResult>
    <NotificationConfigurations></NotificationConfigurations>
  </DescribeNotificationConfigurationsResult>
  <ResponseMetadata>
    <RequestId>367ba977-b87d-4da4-8145-6dca9ce1309b</RequestId>
  </ResponseMetadata>
</DescribeNotificationConfigurationsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribePolicies

Gets information about the scaling policies in the account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePolicies
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 290
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribePoliciesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribePoliciesResult>
    <ScalingPolicies></ScalingPolicies>
  </DescribePoliciesResult>
  <ResponseMetadata>
    <RequestId>48afba23-1a4c-4fad-8f7b-7eaa7197c394</RequestId>
  </ResponseMetadata>
</DescribePoliciesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeScalingActivities

Gets information about the scaling activities in the account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeScalingActivities
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2031
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeScalingActivitiesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeScalingActivitiesResult>
    <Activities>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <ActivityId>00000002-0000-4000-8000-000000000002</ActivityId>
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <Description>Deleting the Auto Scaling group: docs-demo-asg</Description>
        <Cause>At 2026-12-03T15:56:35Z a user request deleted the AutoScalingGroup, terminating 1 instance(s).</Cause>
        <StartTime>2026-12-03T15:56:35.848059Z</StartTime>
        <EndTime>2026-12-03T15:56:35.848059Z</EndTime>
        <StatusCode>Successful</StatusCode>
        <Progress>100</Progress>
        <AutoScalingGroupARN>arn:aws:autoscaling:us-east-1:000000000000:autoScalingGroup:00000001-0000-4000-8000-000000000001:autoScalingGroupName/docs-demo-asg</AutoScalingGroupARN>
      </member>
      <member>
        <ActivityId>00000001-0000-4000-8000-000000000001</ActivityId>
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <Description>Launching a new EC2 instance: i-0267c506f833f2691</Description>
        <Cause>At 2026-12-03T15:56:35Z a user request explicitly set group desired capacity changing the desired capacity from 0 to 1.  At 2026-12-03T15:56:35Z an instance was started in response to a difference between desired and actual capacity, increasing the capacity from 0 to 1.</Cause>
        <StartTime>2026-12-03T15:56:35.84375Z</StartTime>
… (12 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeScalingProcessTypes

Describes the scaling process types for use with the ResumeProcesses and SuspendProcesses APIs.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeScalingProcessTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 893
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeScalingProcessTypesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeScalingProcessTypesResult>
    <Processes>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <ProcessName>AZRebalance</ProcessName>
      </member>
      <member>
        <ProcessName>AddToLoadBalancer</ProcessName>
      </member>
      <member>
        <ProcessName>AlarmNotification</ProcessName>
      </member>
      <member>
        <ProcessName>HealthCheck</ProcessName>
      </member>
      <member>
        <ProcessName>InstanceRefresh</ProcessName>
      </member>
      <member>
        <ProcessName>Launch</ProcessName>
… (16 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeScheduledActions

Gets information about the scheduled actions that haven't run or that have not reached their end time.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeScheduledActions
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 346
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeScheduledActionsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeScheduledActionsResult>
    <ScheduledUpdateGroupActions></ScheduledUpdateGroupActions>
  </DescribeScheduledActionsResult>
  <ResponseMetadata>
    <RequestId>cdd675d6-8db2-4ce5-a7af-d98559d8e43d</RequestId>
  </ResponseMetadata>
</DescribeScheduledActionsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTags

Describes the specified tags.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTags
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 252
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeTagsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeTagsResult>
    <Tags></Tags>
  </DescribeTagsResult>
  <ResponseMetadata>
    <RequestId>ee4bb80e-19a5-48fd-b1ba-7185d84852fa</RequestId>
  </ResponseMetadata>
</DescribeTagsResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTerminationPolicyTypes

Describes the termination policies supported by Amazon EC2 Auto Scaling.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTerminationPolicyTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 625
date: Thu, 03 Dec 2026 15:56:35 GMT

<DescribeTerminationPolicyTypesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeTerminationPolicyTypesResult>
    <TerminationPolicyTypes>
      <member>AllocationStrategy</member>
      <member>ClosestToNextInstanceHour</member>
      <member>Default</member>
      <member>Lambda</member>
      <member>NewestInstance</member>
      <member>OldestInstance</member>
      <member>OldestLaunchConfiguration</member>
      <member>OldestLaunchTemplate</member>
    </TerminationPolicyTypes>
  </DescribeTerminationPolicyTypesResult>
  <ResponseMetadata>
    <RequestId>52d43d36-894e-4f96-b670-d8b7c2a4eb8c</RequestId>
  </ResponseMetadata>
</DescribeTerminationPolicyTypesResponse>
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeTrafficSources

Gets information about the traffic sources for the specified Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrafficSources
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 36329144-9ffd-4b5e-9b44-2191dc4cf8e4
content-length: 321
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Could not find Auto Scaling group named &apos;example&apos;</Message>
  </Error>
  <RequestId>36329144-9ffd-4b5e-9b44-2191dc4cf8e4</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeWarmPool

Gets information about a warm pool and its instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeWarmPool
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 33d221d4-06d5-485a-a0ae-e0d8f1b80a9f
content-length: 297
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>33d221d4-06d5-485a-a0ae-e0d8f1b80a9f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DetachInstances

Removes one or more instances from the specified Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachInstances
&Version=2011-01-01
&AutoScalingGroupName=example
&ShouldDecrementDesiredCapacity=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cb2e3429-f1b8-46b7-ada0-5184739ebc4f
content-length: 296
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>cb2e3429-f1b8-46b7-ada0-5184739ebc4f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DetachLoadBalancerTargetGroups

This API operation is superseded by DetachTrafficSources , which can detach multiple traffic sources types.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachLoadBalancerTargetGroups
&Version=2011-01-01
&AutoScalingGroupName=example
&TargetGroupARNs.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3018c6e4-352a-41eb-b182-276eea320e86
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>3018c6e4-352a-41eb-b182-276eea320e86</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DetachLoadBalancers

This API operation is superseded by DetachTrafficSources , which can detach multiple traffic sources types.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachLoadBalancers
&Version=2011-01-01
&AutoScalingGroupName=example
&LoadBalancerNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 17708cd1-9834-4628-abaa-9f13b8b8e546
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>17708cd1-9834-4628-abaa-9f13b8b8e546</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DetachTrafficSources

Detaches one or more traffic sources from the specified Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachTrafficSources
&Version=2011-01-01
&AutoScalingGroupName=example
&TrafficSources.member.1.Identifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 40acf21c-a004-4aa9-bfc4-6f675e6c623a
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>40acf21c-a004-4aa9-bfc4-6f675e6c623a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DisableMetricsCollection

Disables group metrics collection for the specified Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableMetricsCollection
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1af8b771-5205-4d26-b52b-906e19e14346
content-length: 251
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Group example not found</Message>
  </Error>
  <RequestId>1af8b771-5205-4d26-b52b-906e19e14346</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### EnableMetricsCollection

Enables group metrics collection for the specified Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableMetricsCollection
&Version=2011-01-01
&AutoScalingGroupName=example
&Granularity=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5ba0daa3-7fd7-4572-9555-b99818c20178
content-length: 251
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Group example not found</Message>
  </Error>
  <RequestId>5ba0daa3-7fd7-4572-9555-b99818c20178</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### EnterStandby

Moves the specified instances into the standby state.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnterStandby
&Version=2011-01-01
&AutoScalingGroupName=example
&ShouldDecrementDesiredCapacity=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c33e08fb-e2b6-4ad3-8161-695876bd0aa3
content-length: 296
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>c33e08fb-e2b6-4ad3-8161-695876bd0aa3</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ExecutePolicy

Executes the specified policy.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExecutePolicy
&Version=2011-01-01
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 27b4ced8-4e71-418f-aa43-f8d4986efd41
content-length: 303
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The AutoScaling Group name is required when specifying a policy by its name</Message>
  </Error>
  <RequestId>27b4ced8-4e71-418f-aa43-f8d4986efd41</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ExitStandby

Moves the specified instances out of the standby state.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExitStandby
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 828aad53-986e-47c6-9e3c-0a28111ad392
content-length: 296
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>828aad53-986e-47c6-9e3c-0a28111ad392</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### GetPredictiveScalingForecast

Retrieves the forecast data for a predictive scaling policy.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=GetPredictiveScalingForecast
&Version=2011-01-01
&AutoScalingGroupName=example
&PolicyName=example
&StartTime=2026-11-24T01%3A44%3A41Z
&EndTime=2026-11-24T01%3A44%3A41Z
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 75197e7f-b908-4286-b796-636c671f7b6d
content-length: 252
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Group example not found.</Message>
  </Error>
  <RequestId>75197e7f-b908-4286-b796-636c671f7b6d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### LaunchInstances

Launches a specified number of instances in an Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=LaunchInstances
&Version=2011-01-01
&AutoScalingGroupName=example
&RequestedCapacity=1
&ClientToken=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0cb6b635-6cf8-4080-bd28-a192c90209ba
content-length: 292
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>0cb6b635-6cf8-4080-bd28-a192c90209ba</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutAccountSetting

Modifies an account setting for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutAccountSetting
&Version=2011-01-01
&Name=example
&Value=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: c351db4a-a1a5-473f-84ed-c5b3cc6511dc
content-length: 307
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation PutAccountSetting is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>c351db4a-a1a5-473f-84ed-c5b3cc6511dc</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### PutLifecycleHook

Creates or updates a lifecycle hook for the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutLifecycleHook
&Version=2011-01-01
&LifecycleHookName=example
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cf11e862-635f-4bdf-99bf-2cc4cc60bebf
content-length: 297
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>cf11e862-635f-4bdf-99bf-2cc4cc60bebf</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutNotificationConfiguration

Configures an Auto Scaling group to send notifications when specified events take place.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 198
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutNotificationConfiguration
&Version=2011-01-01
&AutoScalingGroupName=example
&TopicARN=arn%3Aaws%3Aautoscaling%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&NotificationTypes.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 082a78bc-bff9-4894-9108-ac1836eea57b
content-length: 269
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - example</Message>
  </Error>
  <RequestId>082a78bc-bff9-4894-9108-ac1836eea57b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutScalingPolicy

Creates or updates a scaling policy for an Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutScalingPolicy
&Version=2011-01-01
&AutoScalingGroupName=example
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b7997e29-b382-4ed6-885f-9dc297b0ad7c
content-length: 251
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Group example not found</Message>
  </Error>
  <RequestId>b7997e29-b382-4ed6-885f-9dc297b0ad7c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutScheduledUpdateGroupAction

Creates or updates a scheduled scaling action for an Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutScheduledUpdateGroupAction
&Version=2011-01-01
&AutoScalingGroupName=example
&ScheduledActionName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a17da9dc-3310-445d-94fa-0d92a5f69f2c
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>a17da9dc-3310-445d-94fa-0d92a5f69f2c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutWarmPool

Creates or updates a warm pool for the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutWarmPool
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 66e9de3c-e7d2-47fe-9dcc-4c518226b56f
content-length: 297
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>66e9de3c-e7d2-47fe-9dcc-4c518226b56f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RecordLifecycleActionHeartbeat

Records a heartbeat for the lifecycle action associated with the specified token or instance.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RecordLifecycleActionHeartbeat
&Version=2011-01-01
&LifecycleHookName=example
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3b6e7910-95d5-44de-9aa1-d403799fd31e
content-length: 297
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>No Lifecycle Action found because no token or instance ID is provided</Message>
  </Error>
  <RequestId>3b6e7910-95d5-44de-9aa1-d403799fd31e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### ResumeProcesses

Resumes the specified suspended auto scaling processes, or all suspended process, for the specified Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResumeProcesses
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 407bc7a8-e908-4ab6-81ba-9ab067a9940b
content-length: 284
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - no such group: example</Message>
  </Error>
  <RequestId>407bc7a8-e908-4ab6-81ba-9ab067a9940b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RollbackInstanceRefresh

Cancels an instance refresh that is in progress and rolls back any changes that it made.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RollbackInstanceRefresh
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 784f13dd-7d65-45dd-affe-313f6d2fcd8d
content-length: 308
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Auto Scaling group with name example not found</Message>
  </Error>
  <RequestId>784f13dd-7d65-45dd-affe-313f6d2fcd8d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetDesiredCapacity

Sets the size of the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetDesiredCapacity
&Version=2011-01-01
&AutoScalingGroupName=example
&DesiredCapacity=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 429c66e6-d880-4e02-ab90-dffe852f56a7
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>429c66e6-d880-4e02-ab90-dffe852f56a7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#4-setdesiredcapacity) for a successful call.

### SetInstanceHealth

Sets the health status of the specified instance.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetInstanceHealth
&Version=2011-01-01
&InstanceId=example
&HealthStatus=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 845f5c6f-e994-4597-8336-74a2ce25c5c8
content-length: 283
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid instance health states are: [Healthy, Unhealthy].</Message>
  </Error>
  <RequestId>845f5c6f-e994-4597-8336-74a2ce25c5c8</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetInstanceProtection

Updates the instance protection settings of the specified instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetInstanceProtection
&Version=2011-01-01
&InstanceIds.member.1=example
&AutoScalingGroupName=example
&ProtectedFromScaleIn=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 38900e4b-81ef-49f0-ad4e-4dd225ecf86d
content-length: 296
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>38900e4b-81ef-49f0-ad4e-4dd225ecf86d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### StartInstanceRefresh

Starts an instance refresh.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartInstanceRefresh
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: dd062116-b7ec-43f5-aca5-fe714afe6fff
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>dd062116-b7ec-43f5-aca5-fe714afe6fff</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SuspendProcesses

Suspends the specified auto scaling processes, or all processes, for the specified Auto Scaling group.

*Implemented as of emulator 1.0.595 (captured 2026-11-24).*

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SuspendProcesses
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2294392b-e70d-4ffb-8af9-b23f773348e3
content-length: 284
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - no such group: example</Message>
  </Error>
  <RequestId>2294392b-e70d-4ffb-8af9-b23f773348e3</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### TerminateInstanceInAutoScalingGroup

Terminates the specified instance and optionally adjusts the desired group size.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateInstanceInAutoScalingGroup
&Version=2011-01-01
&ShouldDecrementDesiredCapacity=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 91046005-f6c7-40d8-8068-31de21941566
content-length: 307
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid requests must contain either the InstanceId or the InstanceIds parameter.</Message>
  </Error>
  <RequestId>91046005-f6c7-40d8-8068-31de21941566</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateAutoScalingGroup

We strongly recommend that all Auto Scaling groups use launch templates to ensure full functionality for Amazon EC2 Auto Scaling and Amazon EC2.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261203T155635Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261203/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 74e16254-40fb-4405-89b0-41cfb795a19f
content-length: 266
date: Thu, 03 Dec 2026 15:56:35 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>74e16254-40fb-4405-89b0-41cfb795a19f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

## How it works

### The path of a request

1. **Connection.** The client opens TLS to `127.0.0.1:9297`; the emulator's certificate is signed by the CA in `~/.aws/emulator/9297/ca.pem`, which is why the CLI and SDKs are pointed at that bundle.
2. **Routing.** One endpoint serves every emulated service. The emulator picks this one from the SigV4 credential scope (`…/us-east-1/autoscaling/aws4_request` in the `Authorization` header) and the operation from the request itself: `POST /` with a form-encoded body: `Action` names the operation, `Version` the API version, and every input member is a flattened key such as `Tags.member.1.Key`.
3. **Authentication.** The signature is verified against the emulator's credential store. The default credentials belong to IAM user `emulator` in account `000000000000`, the only account the emulator has.
4. **Validation.** The input is decoded and checked against the Smithy model (`@required`, lengths, patterns, ranges, enum values) before any handler runs; most of the errors in [Operations](#operations) are produced here.
5. **Handling.** The operation's handler applies the service's own rules and reads or writes the service's state.
6. **Response.** The result is serialized the way Auto Scaling answers in AWS: XML wrapped in `<OperationResponse><OperationResult>`. Errors captured on this page are an XML document rooted at `<ErrorResponse>`.

### Other services involved

The walkthrough also called [Amazon Elastic Compute Cloud](ec2.md). They are separate services behind the same endpoint, sharing one account and one in-memory engine, so a resource created through one is immediately visible to the other.
