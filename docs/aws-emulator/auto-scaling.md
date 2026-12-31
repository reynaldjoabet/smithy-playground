# Auto Scaling

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `Auto Scaling`
- **sigv4 signing name:** `autoscaling`
- **Endpoint prefix:** `autoscaling`
- **ARN namespace:** `autoscaling`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2027-01-01 (emulator 1.0.1528). Requests are signed with SigV4 for Region `us-east-1` and signing name `autoscaling`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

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
X-Amz-Date: 20261231T201352Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 7d5daeea-d216-467c-86b2-ac5050330d78
content-length: 395
date: Thu, 31 Dec 2026 20:13:52 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>UnsupportedOperation</Code>
    <Message>The Launch Configuration creation operation is not available in your account. Use launch templates to create configuration templates for your Auto Scaling groups.</Message>
  </Error>
  <RequestId>7d5daeea-d216-467c-86b2-ac5050330d78</RequestId>
</ErrorResponse>
```

### 2. Amazon Elastic Compute Cloud: CreateLaunchTemplate

The launch template lives in EC2.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201352Z
Content-Length: 217
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
content-length: 605
date: Thu, 31 Dec 2026 20:13:52 GMT

<CreateLaunchTemplateResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <launchTemplate xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <launchTemplateId>lt-0000002cf322a8c52</launchTemplateId>
    <launchTemplateName>docs-demo-lt</launchTemplateName>
    <createTime>2026-12-31T20:13:52.983Z</createTime>
    <createdBy>arn:aws:iam::000000000000:user/emulator</createdBy>
    <defaultVersionNumber>1</defaultVersionNumber>
    <latestVersionNumber>1</latestVersionNumber>
    <operator>
      <managed>false</managed>
    </operator>
  </launchTemplate>
  <requestId>75ddee4d-6a67-4e52-8008-aadd31254066</requestId>
</CreateLaunchTemplateResponse>
```

### 3. CreateAutoScalingGroup

Subnets are passed as one comma-separated string; success is an empty result.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201352Z
Content-Length: 277
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=docs-demo-asg
&LaunchTemplate.LaunchTemplateId=lt-0000002cf322a8c52
&LaunchTemplate.Version=%24Latest
&MinSize=0
&MaxSize=2
&DesiredCapacity=0
&VPCZoneIdentifier=subnet-0000002cf1aed32e1%2Csubnet-0000002cf1b098ac3
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 279
date: Thu, 31 Dec 2026 20:13:52 GMT

<CreateAutoScalingGroupResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <CreateAutoScalingGroupResult></CreateAutoScalingGroupResult>
  <ResponseMetadata>
    <RequestId>99393e7f-16cb-4301-8f86-1e65791f8b7a</RequestId>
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
X-Amz-Date: 20261231T201352Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 31 Dec 2026 20:13:52 GMT

<SetDesiredCapacityResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <SetDesiredCapacityResult></SetDesiredCapacityResult>
  <ResponseMetadata>
    <RequestId>536d2353-1872-46e5-98d4-d289eb50f1d6</RequestId>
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
X-Amz-Date: 20261231T201352Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingGroups
&Version=2011-01-01
&AutoScalingGroupNames.member.1=docs-demo-asg
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2787
date: Thu, 31 Dec 2026 20:13:52 GMT

<DescribeAutoScalingGroupsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingGroupsResult>
    <AutoScalingGroups>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <AutoScalingGroupARN>arn:aws:autoscaling:us-east-1:000000000000:autoScalingGroup:00000001-0000-4000-8000-000000000001:autoScalingGroupName/docs-demo-asg</AutoScalingGroupARN>
        <LaunchTemplate>
          <LaunchTemplateId>lt-0000002cf322a8c52</LaunchTemplateId>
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
            <InstanceId>i-01ee634e8350c7614</InstanceId>
            <InstanceType>t3.micro</InstanceType>
            <AvailabilityZone>us-east-1a</AvailabilityZone>
            <AvailabilityZoneId>use1-az1</AvailabilityZoneId>
            <LifecycleState>InService</LifecycleState>
            <HealthStatus>Healthy</HealthStatus>
            <LaunchTemplate>
              <LaunchTemplateId>lt-0000002cf322a8c52</LaunchTemplateId>
              <LaunchTemplateName>docs-demo-lt</LaunchTemplateName>
              <Version>1</Version>
            </LaunchTemplate>
            <ImageId>ami-0000000000000003c</ImageId>
            <ProtectedFromScaleIn>false</ProtectedFromScaleIn>
          </member>
        </Instances>
        <CreatedTime>2026-12-31T20:13:52.988Z</CreatedTime>
        <SuspendedProcesses></SuspendedProcesses>
        <VPCZoneIdentifier>subnet-0000002cf1aed32e1,subnet-0000002cf1b098ac3</VPCZoneIdentifier>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=docs-demo-asg
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2353744a-541f-41d3-80cf-75510adb7b2d
content-length: 345
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ResourceInUse</Code>
    <Message>You cannot delete an AutoScalingGroup while there are instances or pending Spot instance request(s) still in the group.</Message>
  </Error>
  <RequestId>2353744a-541f-41d3-80cf-75510adb7b2d</RequestId>
</ErrorResponse>
```

### 7. DeleteAutoScalingGroup

`ForceDelete` terminates the group's instances with it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Thu, 31 Dec 2026 20:13:53 GMT

<DeleteAutoScalingGroupResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DeleteAutoScalingGroupResult></DeleteAutoScalingGroupResult>
  <ResponseMetadata>
    <RequestId>1b2b7db1-d313-4a1f-b3ff-cf228dee56b6</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingGroups
&Version=2011-01-01
&AutoScalingGroupNames.member.1=docs-demo-asg
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2824
date: Thu, 31 Dec 2026 20:13:53 GMT

<DescribeAutoScalingGroupsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingGroupsResult>
    <AutoScalingGroups>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <AutoScalingGroupARN>arn:aws:autoscaling:us-east-1:000000000000:autoScalingGroup:00000001-0000-4000-8000-000000000001:autoScalingGroupName/docs-demo-asg</AutoScalingGroupARN>
        <LaunchTemplate>
          <LaunchTemplateId>lt-0000002cf322a8c52</LaunchTemplateId>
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
            <InstanceId>i-01ee634e8350c7614</InstanceId>
            <InstanceType>t3.micro</InstanceType>
            <AvailabilityZone>us-east-1a</AvailabilityZone>
            <AvailabilityZoneId>use1-az1</AvailabilityZoneId>
            <LifecycleState>Terminating</LifecycleState>
            <HealthStatus>Healthy</HealthStatus>
            <LaunchTemplate>
              <LaunchTemplateId>lt-0000002cf322a8c52</LaunchTemplateId>
              <LaunchTemplateName>docs-demo-lt</LaunchTemplateName>
              <Version>1</Version>
            </LaunchTemplate>
            <ImageId>ami-0000000000000003c</ImageId>
            <ProtectedFromScaleIn>false</ProtectedFromScaleIn>
          </member>
        </Instances>
        <CreatedTime>2026-12-31T20:13:52.988Z</CreatedTime>
        <SuspendedProcesses></SuspendedProcesses>
        <VPCZoneIdentifier>subnet-0000002cf1aed32e1,subnet-0000002cf1b098ac3</VPCZoneIdentifier>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLaunchTemplate
&Version=2016-11-15
&LaunchTemplateId=lt-0000002cf322a8c52
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 605
date: Thu, 31 Dec 2026 20:13:53 GMT

<DeleteLaunchTemplateResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <launchTemplate xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <launchTemplateId>lt-0000002cf322a8c52</launchTemplateId>
    <launchTemplateName>docs-demo-lt</launchTemplateName>
    <createTime>2026-12-31T20:13:52.983Z</createTime>
    <createdBy>arn:aws:iam::000000000000:user/emulator</createdBy>
    <defaultVersionNumber>1</defaultVersionNumber>
    <latestVersionNumber>1</latestVersionNumber>
    <operator>
      <managed>false</managed>
    </operator>
  </launchTemplate>
  <requestId>7c1676a4-9d93-4b7e-8d9d-0b73c56f1bfa</requestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachInstances
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b9c8e8cf-c731-4511-8ad1-c9996fe02910
content-length: 297
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup: example not found</Message>
  </Error>
  <RequestId>b9c8e8cf-c731-4511-8ad1-c9996fe02910</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AttachLoadBalancerTargetGroups

This API operation is superseded by AttachTrafficSources , which can attach multiple traffic sources types.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachLoadBalancerTargetGroups
&Version=2011-01-01
&AutoScalingGroupName=example
&TargetGroupARNs.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 54e2b7de-7419-4842-afce-dbed74401d58
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>54e2b7de-7419-4842-afce-dbed74401d58</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachLoadBalancers
&Version=2011-01-01
&AutoScalingGroupName=example
&LoadBalancerNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c5937c89-1769-44f6-888c-1925dc1e4d9c
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>c5937c89-1769-44f6-888c-1925dc1e4d9c</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachTrafficSources
&Version=2011-01-01
&AutoScalingGroupName=example
&TrafficSources.member.1.Identifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 703bee98-9dad-4cbc-b327-ac0ac4014f9d
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>703bee98-9dad-4cbc-b327-ac0ac4014f9d</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchDeleteScheduledAction
&Version=2011-01-01
&AutoScalingGroupName=example
&ScheduledActionNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bb7a1f11-4fbb-42cd-89dd-528d116edbb1
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>bb7a1f11-4fbb-42cd-89dd-528d116edbb1</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchPutScheduledUpdateGroupAction
&Version=2011-01-01
&AutoScalingGroupName=example
&ScheduledUpdateGroupActions.member.1.ScheduledActionName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 26e74c6c-c07f-4b27-be4c-512ab862b57a
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>26e74c6c-c07f-4b27-be4c-512ab862b57a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CancelInstanceRefresh

Cancels an instance refresh or rollback that is in progress.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelInstanceRefresh
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 10ff0bda-4387-43a2-ab0b-cc825d6faa1a
content-length: 308
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Auto Scaling group with name example not found</Message>
  </Error>
  <RequestId>10ff0bda-4387-43a2-ab0b-cc825d6faa1a</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CompleteLifecycleAction
&Version=2011-01-01
&LifecycleHookName=example
&AutoScalingGroupName=example
&LifecycleActionResult=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 942cc815-b552-4fd8-9495-3bea41e958af
content-length: 295
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;LifecycleActionResult&apos; must be one of: CONTINUE, ABANDON</Message>
  </Error>
  <RequestId>942cc815-b552-4fd8-9495-3bea41e958af</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateAutoScalingGroup

We strongly recommend using a launch template when calling this operation to ensure full functionality for Amazon EC2 Auto Scaling and Amazon EC2.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=example
&MinSize=1
&MaxSize=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1d7576ed-cb7f-4ed1-83b5-06c372734e2e
content-length: 349
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid requests must contain either LaunchTemplate, LaunchConfigurationName, InstanceId or MixedInstancesPolicy parameter.</Message>
  </Error>
  <RequestId>1d7576ed-cb7f-4ed1-83b5-06c372734e2e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-createautoscalinggroup) for a successful call.

### CreateLaunchConfiguration

Creates a launch configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLaunchConfiguration
&Version=2011-01-01
&LaunchConfigurationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 07091154-e3fe-483f-8ea9-6059b9674079
content-length: 336
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid requests must contain either the InstanceID parameter or both the ImageId and InstanceType parameters.</Message>
  </Error>
  <RequestId>07091154-e3fe-483f-8ea9-6059b9674079</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateOrUpdateTags
&Version=2011-01-01
&Tags.member.1.Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fdc42529-e66e-42da-b418-dcada0b18eae
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>fdc42529-e66e-42da-b418-dcada0b18eae</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteAutoScalingGroup

Deletes the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0e322ae7-ff43-4b78-bb2c-6fae50cd795d
content-length: 308
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup &apos;example&apos; not found</Message>
  </Error>
  <RequestId>0e322ae7-ff43-4b78-bb2c-6fae50cd795d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deleteautoscalinggroup) for a successful call.

### DeleteLaunchConfiguration

Deletes the specified launch configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLaunchConfiguration
&Version=2011-01-01
&LaunchConfigurationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a7c5ed93-edfa-45be-9e1f-065e388ad388
content-length: 304
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Launch configuration name not found - Launch configuration example not found</Message>
  </Error>
  <RequestId>a7c5ed93-edfa-45be-9e1f-065e388ad388</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteLifecycleHook

Deletes the specified lifecycle hook.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLifecycleHook
&Version=2011-01-01
&LifecycleHookName=example
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 95d19fa5-395b-4515-bb4e-3d8e79614e1c
content-length: 311
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>No Lifecycle Hook found with name &apos;example&apos; for group &apos;example&apos;</Message>
  </Error>
  <RequestId>95d19fa5-395b-4515-bb4e-3d8e79614e1c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteNotificationConfiguration

Deletes the specified notification.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNotificationConfiguration
&Version=2011-01-01
&AutoScalingGroupName=example
&TopicARN=arn%3Aaws%3Aautoscaling%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 84b011be-7573-4d49-ab8e-e14a57611ff8
content-length: 269
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - example</Message>
  </Error>
  <RequestId>84b011be-7573-4d49-ab8e-e14a57611ff8</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePolicy
&Version=2011-01-01
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5234492d-fa7e-48ab-97cd-a1ce9362b458
content-length: 303
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The AutoScaling Group name is required when specifying a policy by its name</Message>
  </Error>
  <RequestId>5234492d-fa7e-48ab-97cd-a1ce9362b458</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteScheduledAction
&Version=2011-01-01
&AutoScalingGroupName=example
&ScheduledActionName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a466fc23-15df-42ad-903e-8674c71c14c2
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>a466fc23-15df-42ad-903e-8674c71c14c2</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTags
&Version=2011-01-01
&Tags.member.1.Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8e199737-7fc5-4e40-a0c6-e8b41888f82a
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>8e199737-7fc5-4e40-a0c6-e8b41888f82a</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteWarmPool
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f6cbe26e-5077-43f6-93cb-c52c303dec88
content-length: 297
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>f6cbe26e-5077-43f6-93cb-c52c303dec88</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeAccountLimits

Describes the current Amazon EC2 Auto Scaling resource quotas for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountLimits
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 717
date: Thu, 31 Dec 2026 20:13:53 GMT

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
    <RequestId>375f213e-a697-4cb8-8cf3-f72e1f4f91a2</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountSettings
&Version=2011-01-01
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: a29d1c8b-6f14-43c2-b1a4-d4a51a6fb2a9
content-length: 313
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DescribeAccountSettings is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>a29d1c8b-6f14-43c2-b1a4-d4a51a6fb2a9</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeAdjustmentTypes

Describes the available adjustment types for step scaling and simple scaling policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAdjustmentTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 577
date: Thu, 31 Dec 2026 20:13:53 GMT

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
    <RequestId>ebf63939-9646-402f-9aba-e11f3f07ae75</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingGroups
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2824
date: Thu, 31 Dec 2026 20:13:53 GMT

<DescribeAutoScalingGroupsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingGroupsResult>
    <AutoScalingGroups>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <AutoScalingGroupARN>arn:aws:autoscaling:us-east-1:000000000000:autoScalingGroup:00000001-0000-4000-8000-000000000001:autoScalingGroupName/docs-demo-asg</AutoScalingGroupARN>
        <LaunchTemplate>
          <LaunchTemplateId>lt-0000002cf322a8c52</LaunchTemplateId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingInstances
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 990
date: Thu, 31 Dec 2026 20:13:53 GMT

<DescribeAutoScalingInstancesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingInstancesResult>
    <AutoScalingInstances>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <InstanceId>i-01ee634e8350c7614</InstanceId>
        <InstanceType>t3.micro</InstanceType>
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <AvailabilityZone>us-east-1a</AvailabilityZone>
        <AvailabilityZoneId>use1-az1</AvailabilityZoneId>
        <LifecycleState>Terminating</LifecycleState>
        <HealthStatus>HEALTHY</HealthStatus>
        <LaunchTemplate>
          <LaunchTemplateId>lt-0000002cf322a8c52</LaunchTemplateId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingNotificationTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 770
date: Thu, 31 Dec 2026 20:13:53 GMT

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
    <RequestId>bc180590-ad39-4ba1-80f3-0076651047e8</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceRefreshes
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f006c754-169e-4552-8c5b-6d54981595c0
content-length: 296
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>f006c754-169e-4552-8c5b-6d54981595c0</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeLaunchConfigurations

Gets information about the launch configurations in the account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLaunchConfigurations
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 348
date: Thu, 31 Dec 2026 20:13:53 GMT

<DescribeLaunchConfigurationsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeLaunchConfigurationsResult>
    <LaunchConfigurations></LaunchConfigurations>
  </DescribeLaunchConfigurationsResult>
  <ResponseMetadata>
    <RequestId>27363c0a-07df-4c9e-bf46-3da72c8d5804</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLifecycleHookTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 440
date: Thu, 31 Dec 2026 20:13:53 GMT

<DescribeLifecycleHookTypesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeLifecycleHookTypesResult>
    <LifecycleHookTypes>
      <member>autoscaling:EC2_INSTANCE_LAUNCHING</member>
      <member>autoscaling:EC2_INSTANCE_TERMINATING</member>
    </LifecycleHookTypes>
  </DescribeLifecycleHookTypesResult>
  <ResponseMetadata>
    <RequestId>c474e515-1035-49f1-99ad-b8ae3e20d316</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLifecycleHooks
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 312
date: Thu, 31 Dec 2026 20:13:53 GMT

<DescribeLifecycleHooksResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeLifecycleHooksResult>
    <LifecycleHooks></LifecycleHooks>
  </DescribeLifecycleHooksResult>
  <ResponseMetadata>
    <RequestId>945596f1-9b01-4e4f-b2df-28358c240803</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancerTargetGroups
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ba5bed3e-7a72-474b-8d1e-9eb5cf4f8e01
content-length: 321
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Could not find Auto Scaling group named &apos;example&apos;</Message>
  </Error>
  <RequestId>ba5bed3e-7a72-474b-8d1e-9eb5cf4f8e01</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 13c147c4-acbe-4453-a9c2-0853a447112e
content-length: 321
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Could not find Auto Scaling group named &apos;example&apos;</Message>
  </Error>
  <RequestId>13c147c4-acbe-4453-a9c2-0853a447112e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeMetricCollectionTypes

Describes the available CloudWatch metrics for Amazon EC2 Auto Scaling.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeMetricCollectionTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1894
date: Thu, 31 Dec 2026 20:13:53 GMT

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
X-Amz-Date: 20261231T201353Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNotificationConfigurations
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 384
date: Thu, 31 Dec 2026 20:13:53 GMT

<DescribeNotificationConfigurationsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeNotificationConfigurationsResult>
    <NotificationConfigurations></NotificationConfigurations>
  </DescribeNotificationConfigurationsResult>
  <ResponseMetadata>
    <RequestId>6548606b-b633-4bf2-8ea1-a9c0087d845e</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePolicies
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 290
date: Thu, 31 Dec 2026 20:13:53 GMT

<DescribePoliciesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribePoliciesResult>
    <ScalingPolicies></ScalingPolicies>
  </DescribePoliciesResult>
  <ResponseMetadata>
    <RequestId>7f53797c-a22d-4c45-99ed-a2b57bb31b85</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeScalingActivities
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2021
date: Thu, 31 Dec 2026 20:13:53 GMT

<DescribeScalingActivitiesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeScalingActivitiesResult>
    <Activities>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <ActivityId>00000002-0000-4000-8000-000000000002</ActivityId>
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <Description>Deleting the Auto Scaling group: docs-demo-asg</Description>
        <Cause>At 2026-12-31T20:13:53Z a user request deleted the AutoScalingGroup, terminating 1 instance(s).</Cause>
        <StartTime>2026-12-31T20:13:53.005Z</StartTime>
        <EndTime>2026-12-31T20:13:53.005Z</EndTime>
        <StatusCode>Successful</StatusCode>
        <Progress>100</Progress>
        <AutoScalingGroupARN>arn:aws:autoscaling:us-east-1:000000000000:autoScalingGroup:00000001-0000-4000-8000-000000000001:autoScalingGroupName/docs-demo-asg</AutoScalingGroupARN>
      </member>
      <member>
        <ActivityId>00000001-0000-4000-8000-000000000001</ActivityId>
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <Description>Launching a new EC2 instance: i-01ee634e8350c7614</Description>
        <Cause>At 2026-12-31T20:13:52Z a user request explicitly set group desired capacity changing the desired capacity from 0 to 1.  At 2026-12-31T20:13:52Z an instance was started in response to a difference between desired and actual capacity, increasing the capacity from 0 to 1.</Cause>
        <StartTime>2026-12-31T20:13:52.991Z</StartTime>
… (12 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeScalingProcessTypes

Describes the scaling process types for use with the ResumeProcesses and SuspendProcesses APIs.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeScalingProcessTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 893
date: Thu, 31 Dec 2026 20:13:53 GMT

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
X-Amz-Date: 20261231T201353Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeScheduledActions
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 346
date: Thu, 31 Dec 2026 20:13:53 GMT

<DescribeScheduledActionsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeScheduledActionsResult>
    <ScheduledUpdateGroupActions></ScheduledUpdateGroupActions>
  </DescribeScheduledActionsResult>
  <ResponseMetadata>
    <RequestId>0db0a37e-4ca9-4038-a236-7a1ecc19e64a</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTags
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 252
date: Thu, 31 Dec 2026 20:13:53 GMT

<DescribeTagsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeTagsResult>
    <Tags></Tags>
  </DescribeTagsResult>
  <ResponseMetadata>
    <RequestId>38f985a8-ab72-4e12-a254-73ff6addd1d9</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTerminationPolicyTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 625
date: Thu, 31 Dec 2026 20:13:53 GMT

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
    <RequestId>ae85eb8c-f0e6-4b9a-aa2d-30ecf5aee4d5</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrafficSources
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e286d811-a2a0-4dae-9dcb-62c66c96c49e
content-length: 321
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Could not find Auto Scaling group named &apos;example&apos;</Message>
  </Error>
  <RequestId>e286d811-a2a0-4dae-9dcb-62c66c96c49e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeWarmPool

Gets information about a warm pool and its instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeWarmPool
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 839e9fff-eaf2-41ed-b579-d0eb7ae081be
content-length: 297
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>839e9fff-eaf2-41ed-b579-d0eb7ae081be</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachInstances
&Version=2011-01-01
&AutoScalingGroupName=example
&ShouldDecrementDesiredCapacity=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 28d11ea9-149b-43ed-a898-5bdb6c6a502f
content-length: 296
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>28d11ea9-149b-43ed-a898-5bdb6c6a502f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DetachLoadBalancerTargetGroups

This API operation is superseded by DetachTrafficSources , which can detach multiple traffic sources types.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachLoadBalancerTargetGroups
&Version=2011-01-01
&AutoScalingGroupName=example
&TargetGroupARNs.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a152887a-7356-4b90-9f72-7517efadedb5
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>a152887a-7356-4b90-9f72-7517efadedb5</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachLoadBalancers
&Version=2011-01-01
&AutoScalingGroupName=example
&LoadBalancerNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fb4ede3a-e2f3-45b5-966d-16b2ede451a7
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>fb4ede3a-e2f3-45b5-966d-16b2ede451a7</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachTrafficSources
&Version=2011-01-01
&AutoScalingGroupName=example
&TrafficSources.member.1.Identifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 15f42519-451f-491d-b4aa-8a1b6aa85cb9
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>15f42519-451f-491d-b4aa-8a1b6aa85cb9</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableMetricsCollection
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 69e7718a-3a2a-4649-91ec-6efd87ce11f7
content-length: 251
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Group example not found</Message>
  </Error>
  <RequestId>69e7718a-3a2a-4649-91ec-6efd87ce11f7</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableMetricsCollection
&Version=2011-01-01
&AutoScalingGroupName=example
&Granularity=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8265fc6e-7fd5-447a-982e-79f916ef6bcb
content-length: 273
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid metrics granularity type is: [1Minute].</Message>
  </Error>
  <RequestId>8265fc6e-7fd5-447a-982e-79f916ef6bcb</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnterStandby
&Version=2011-01-01
&AutoScalingGroupName=example
&ShouldDecrementDesiredCapacity=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f0475eb1-7947-48f3-b11b-872b3acdccf5
content-length: 296
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>f0475eb1-7947-48f3-b11b-872b3acdccf5</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExecutePolicy
&Version=2011-01-01
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0ff35386-383d-4e4e-8903-d4c51c86983a
content-length: 303
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The AutoScaling Group name is required when specifying a policy by its name</Message>
  </Error>
  <RequestId>0ff35386-383d-4e4e-8903-d4c51c86983a</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExitStandby
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 0c7f951a-1d5a-46ff-8d93-95c95cc55139
content-length: 296
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>0c7f951a-1d5a-46ff-8d93-95c95cc55139</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 8d76d392-0b4a-4158-990e-98ce7981c023
content-length: 252
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Group example not found.</Message>
  </Error>
  <RequestId>8d76d392-0b4a-4158-990e-98ce7981c023</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=LaunchInstances
&Version=2011-01-01
&AutoScalingGroupName=example
&RequestedCapacity=1
&ClientToken=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ddfffcd5-bb04-4f77-8f63-1b7630499c81
content-length: 292
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>ddfffcd5-bb04-4f77-8f63-1b7630499c81</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutAccountSetting

Modifies an account setting for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutAccountSetting
&Version=2011-01-01
&Name=example
&Value=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: f93f8b69-1284-4a85-8651-38101a21c0e9
content-length: 307
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation PutAccountSetting is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>f93f8b69-1284-4a85-8651-38101a21c0e9</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### PutLifecycleHook

Creates or updates a lifecycle hook for the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutLifecycleHook
&Version=2011-01-01
&LifecycleHookName=example
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 8186dbb1-f938-469d-9f13-bf47c80543de
content-length: 297
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>8186dbb1-f938-469d-9f13-bf47c80543de</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutNotificationConfiguration

Configures an Auto Scaling group to send notifications when specified events take place.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 198
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutNotificationConfiguration
&Version=2011-01-01
&AutoScalingGroupName=example
&TopicARN=arn%3Aaws%3Aautoscaling%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&NotificationTypes.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 966cee19-cc8f-4fc8-825c-d5a4487be148
content-length: 281
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&quot;example&quot; is not a valid Notification Type.</Message>
  </Error>
  <RequestId>966cee19-cc8f-4fc8-825c-d5a4487be148</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutScalingPolicy

Creates or updates a scaling policy for an Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutScalingPolicy
&Version=2011-01-01
&AutoScalingGroupName=example
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: fbf1f2bd-6c21-472d-9959-10a9cd1c5242
content-length: 251
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Group example not found</Message>
  </Error>
  <RequestId>fbf1f2bd-6c21-472d-9959-10a9cd1c5242</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutScheduledUpdateGroupAction
&Version=2011-01-01
&AutoScalingGroupName=example
&ScheduledActionName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: b1f743a0-b3b2-46bb-8087-c8dc3e31c6ff
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>b1f743a0-b3b2-46bb-8087-c8dc3e31c6ff</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutWarmPool

Creates or updates a warm pool for the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutWarmPool
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3038a1ef-5fc8-4b17-adb2-0734ea024cb0
content-length: 297
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>3038a1ef-5fc8-4b17-adb2-0734ea024cb0</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RecordLifecycleActionHeartbeat
&Version=2011-01-01
&LifecycleHookName=example
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c6008bc5-b3c9-4303-9632-e000854849b2
content-length: 297
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>No Lifecycle Action found because no token or instance ID is provided</Message>
  </Error>
  <RequestId>c6008bc5-b3c9-4303-9632-e000854849b2</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResumeProcesses
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 50565364-0643-4742-b1c5-c3a99be04206
content-length: 284
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - no such group: example</Message>
  </Error>
  <RequestId>50565364-0643-4742-b1c5-c3a99be04206</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RollbackInstanceRefresh

Cancels an instance refresh that is in progress and rolls back any changes that it made.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RollbackInstanceRefresh
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9496d019-528a-4f71-9826-9ecdccc5654b
content-length: 308
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Auto Scaling group with name example not found</Message>
  </Error>
  <RequestId>9496d019-528a-4f71-9826-9ecdccc5654b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetDesiredCapacity

Sets the size of the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetDesiredCapacity
&Version=2011-01-01
&AutoScalingGroupName=example
&DesiredCapacity=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 801d8254-fd24-4cd0-ae5d-b92aef99c3b7
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>801d8254-fd24-4cd0-ae5d-b92aef99c3b7</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetInstanceHealth
&Version=2011-01-01
&InstanceId=example
&HealthStatus=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 870e3f30-82f2-4732-95e2-47ca95edc312
content-length: 283
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid instance health states are: [Healthy, Unhealthy].</Message>
  </Error>
  <RequestId>870e3f30-82f2-4732-95e2-47ca95edc312</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetInstanceProtection

Updates the instance protection settings of the specified instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetInstanceProtection
&Version=2011-01-01
&InstanceIds.member.1=example
&AutoScalingGroupName=example
&ProtectedFromScaleIn=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9ad29e29-9623-41bc-b6b4-9576e2e89f56
content-length: 296
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>9ad29e29-9623-41bc-b6b4-9576e2e89f56</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### StartInstanceRefresh

Starts an instance refresh.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartInstanceRefresh
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2d1cf22f-1885-49d0-bf29-54dcb8d6e8b5
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>2d1cf22f-1885-49d0-bf29-54dcb8d6e8b5</RequestId>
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
X-Amz-Date: 20261231T201353Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SuspendProcesses
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d2820bf4-82f3-49bd-a800-d9479797a70a
content-length: 284
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - no such group: example</Message>
  </Error>
  <RequestId>d2820bf4-82f3-49bd-a800-d9479797a70a</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### TerminateInstanceInAutoScalingGroup

Terminates the specified instance and optionally adjusts the desired group size.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateInstanceInAutoScalingGroup
&Version=2011-01-01
&ShouldDecrementDesiredCapacity=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7a086dbd-6bac-491b-9d22-70b8e27546de
content-length: 307
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid requests must contain either the InstanceId or the InstanceIds parameter.</Message>
  </Error>
  <RequestId>7a086dbd-6bac-491b-9d22-70b8e27546de</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateAutoScalingGroup

We strongly recommend that all Auto Scaling groups use launch templates to ensure full functionality for Amazon EC2 Auto Scaling and Amazon EC2.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261231T201353Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261231/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a43ae160-ed66-49e2-8600-f23628930e00
content-length: 266
date: Thu, 31 Dec 2026 20:13:53 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>a43ae160-ed66-49e2-8600-f23628930e00</RequestId>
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
