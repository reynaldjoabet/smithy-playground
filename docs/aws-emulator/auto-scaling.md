# Auto Scaling

## Wire protocol

- **Protocol:** `awsQuery`
- **SDK id:** `Auto Scaling`
- **sigv4 signing name:** `autoscaling`
- **Endpoint prefix:** `autoscaling`
- **ARN namespace:** `autoscaling`

## Calling the emulator

Every request and response on this page was sent to and returned by a running AWS Emulator at `https://127.0.0.1:9297` on 2026-12-16 (emulator 1.0.1285). Requests are signed with SigV4 for Region `us-east-1` and signing name `autoscaling`, using the credentials the emulator writes to `~/.aws/emulator/9297/emulator_credentials`; its certificate authority is `~/.aws/emulator/9297/ca.pem`. The access key, signatures and any secrets the emulator returned are replaced with placeholders such as `<redacted>`, and bodies are pretty-printed (form-encoded bodies are shown one parameter per line; on the wire they are a single `&`-joined line).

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
X-Amz-Date: 20261216T095636Z
Content-Length: 140
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: 53df8f7a-1ec8-4289-913e-fbfb135ef27f
content-length: 395
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>UnsupportedOperation</Code>
    <Message>The Launch Configuration creation operation is not available in your account. Use launch templates to create configuration templates for your Auto Scaling groups.</Message>
  </Error>
  <RequestId>53df8f7a-1ec8-4289-913e-fbfb135ef27f</RequestId>
</ErrorResponse>
```

### 2. Amazon Elastic Compute Cloud: CreateLaunchTemplate

The launch template lives in EC2.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 217
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
content-length: 608
date: Wed, 16 Dec 2026 09:56:36 GMT

<CreateLaunchTemplateResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <launchTemplate xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <launchTemplateId>lt-00000000000000089</launchTemplateId>
    <launchTemplateName>docs-demo-lt</launchTemplateName>
    <createTime>2026-12-16T09:56:36.238091Z</createTime>
    <createdBy>arn:aws:iam::000000000000:user/emulator</createdBy>
    <defaultVersionNumber>1</defaultVersionNumber>
    <latestVersionNumber>1</latestVersionNumber>
    <operator>
      <managed>false</managed>
    </operator>
  </launchTemplate>
  <requestId>3bb26ac7-d291-4e85-8656-aff169c60967</requestId>
</CreateLaunchTemplateResponse>
```

### 3. CreateAutoScalingGroup

Subnets are passed as one comma-separated string; success is an empty result.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 277
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=docs-demo-asg
&LaunchTemplate.LaunchTemplateId=lt-00000000000000089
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
date: Wed, 16 Dec 2026 09:56:36 GMT

<CreateAutoScalingGroupResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <CreateAutoScalingGroupResult></CreateAutoScalingGroupResult>
  <ResponseMetadata>
    <RequestId>c38ad737-d122-497a-861c-ca2490fa4faa</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Wed, 16 Dec 2026 09:56:36 GMT

<SetDesiredCapacityResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <SetDesiredCapacityResult></SetDesiredCapacityResult>
  <ResponseMetadata>
    <RequestId>b9d56f1c-158d-4c17-99ff-55e7752c2cd6</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingGroups
&Version=2011-01-01
&AutoScalingGroupNames.member.1=docs-demo-asg
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2790
date: Wed, 16 Dec 2026 09:56:36 GMT

<DescribeAutoScalingGroupsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingGroupsResult>
    <AutoScalingGroups>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <AutoScalingGroupARN>arn:aws:autoscaling:us-east-1:000000000000:autoScalingGroup:00000001-0000-4000-8000-000000000001:autoScalingGroupName/docs-demo-asg</AutoScalingGroupARN>
        <LaunchTemplate>
          <LaunchTemplateId>lt-00000000000000089</LaunchTemplateId>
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
            <InstanceId>i-01f8a646f4bd59cee</InstanceId>
            <InstanceType>t3.micro</InstanceType>
            <AvailabilityZone>us-east-1a</AvailabilityZone>
            <AvailabilityZoneId>use1-az1</AvailabilityZoneId>
            <LifecycleState>InService</LifecycleState>
            <HealthStatus>Healthy</HealthStatus>
            <LaunchTemplate>
              <LaunchTemplateId>lt-00000000000000089</LaunchTemplateId>
              <LaunchTemplateName>docs-demo-lt</LaunchTemplateName>
              <Version>1</Version>
            </LaunchTemplate>
            <ImageId>ami-0000000000000003c</ImageId>
            <ProtectedFromScaleIn>false</ProtectedFromScaleIn>
          </member>
        </Instances>
        <CreatedTime>2026-12-16T09:56:36.263752Z</CreatedTime>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=docs-demo-asg
```

**Response**

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9642f6a0-e806-490f-8ab5-89ff31c18480
content-length: 345
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ResourceInUse</Code>
    <Message>You cannot delete an AutoScalingGroup while there are instances or pending Spot instance request(s) still in the group.</Message>
  </Error>
  <RequestId>9642f6a0-e806-490f-8ab5-89ff31c18480</RequestId>
</ErrorResponse>
```

### 7. DeleteAutoScalingGroup

`ForceDelete` terminates the group's instances with it.

**Request**

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
date: Wed, 16 Dec 2026 09:56:36 GMT

<DeleteAutoScalingGroupResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DeleteAutoScalingGroupResult></DeleteAutoScalingGroupResult>
  <ResponseMetadata>
    <RequestId>0f7cd2fc-61be-408f-a8a2-38c8a50ed438</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 96
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingGroups
&Version=2011-01-01
&AutoScalingGroupNames.member.1=docs-demo-asg
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2827
date: Wed, 16 Dec 2026 09:56:36 GMT

<DescribeAutoScalingGroupsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingGroupsResult>
    <AutoScalingGroups>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <AutoScalingGroupARN>arn:aws:autoscaling:us-east-1:000000000000:autoScalingGroup:00000001-0000-4000-8000-000000000001:autoScalingGroupName/docs-demo-asg</AutoScalingGroupARN>
        <LaunchTemplate>
          <LaunchTemplateId>lt-00000000000000089</LaunchTemplateId>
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
            <InstanceId>i-01f8a646f4bd59cee</InstanceId>
            <InstanceType>t3.micro</InstanceType>
            <AvailabilityZone>us-east-1a</AvailabilityZone>
            <AvailabilityZoneId>use1-az1</AvailabilityZoneId>
            <LifecycleState>Terminating</LifecycleState>
            <HealthStatus>Healthy</HealthStatus>
            <LaunchTemplate>
              <LaunchTemplateId>lt-00000000000000089</LaunchTemplateId>
              <LaunchTemplateName>docs-demo-lt</LaunchTemplateName>
              <Version>1</Version>
            </LaunchTemplate>
            <ImageId>ami-0000000000000003c</ImageId>
            <ProtectedFromScaleIn>false</ProtectedFromScaleIn>
          </member>
        </Instances>
        <CreatedTime>2026-12-16T09:56:36.263752Z</CreatedTime>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 84
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/ec2/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLaunchTemplate
&Version=2016-11-15
&LaunchTemplateId=lt-00000000000000089
```

**Response**

```http
HTTP/1.1 200 OK
content-type: text/xml;charset=UTF-8
content-length: 608
date: Wed, 16 Dec 2026 09:56:36 GMT

<DeleteLaunchTemplateResponse xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
  <launchTemplate xmlns="http://ec2.amazonaws.com/doc/2016-11-15">
    <launchTemplateId>lt-00000000000000089</launchTemplateId>
    <launchTemplateName>docs-demo-lt</launchTemplateName>
    <createTime>2026-12-16T09:56:36.238091Z</createTime>
    <createdBy>arn:aws:iam::000000000000:user/emulator</createdBy>
    <defaultVersionNumber>1</defaultVersionNumber>
    <latestVersionNumber>1</latestVersionNumber>
    <operator>
      <managed>false</managed>
    </operator>
  </launchTemplate>
  <requestId>8f13ce8b-ab31-419f-8bf3-84054b80ea56</requestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachInstances
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 66e9076d-5a6a-42cc-804c-c59f00a98778
content-length: 297
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup: example not found</Message>
  </Error>
  <RequestId>66e9076d-5a6a-42cc-804c-c59f00a98778</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### AttachLoadBalancerTargetGroups

This API operation is superseded by AttachTrafficSources , which can attach multiple traffic sources types.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachLoadBalancerTargetGroups
&Version=2011-01-01
&AutoScalingGroupName=example
&TargetGroupARNs.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e68069d4-5457-4c75-aab2-defb351581fc
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>e68069d4-5457-4c75-aab2-defb351581fc</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachLoadBalancers
&Version=2011-01-01
&AutoScalingGroupName=example
&LoadBalancerNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 98dd61f1-3342-41c3-816e-e276f9d89fec
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>98dd61f1-3342-41c3-816e-e276f9d89fec</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=AttachTrafficSources
&Version=2011-01-01
&AutoScalingGroupName=example
&TrafficSources.member.1.Identifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7c1b3f5d-fc92-4ff4-aa71-7377e2dce606
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>7c1b3f5d-fc92-4ff4-aa71-7377e2dce606</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 119
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchDeleteScheduledAction
&Version=2011-01-01
&AutoScalingGroupName=example
&ScheduledActionNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1c6c9123-9707-4421-87e0-fcdb5e922c68
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>1c6c9123-9707-4421-87e0-fcdb5e922c68</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 154
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=BatchPutScheduledUpdateGroupAction
&Version=2011-01-01
&AutoScalingGroupName=example
&ScheduledUpdateGroupActions.member.1.ScheduledActionName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e849ad64-e7e2-4e3d-8001-96b39e2d9911
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>e849ad64-e7e2-4e3d-8001-96b39e2d9911</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CancelInstanceRefresh

Cancels an instance refresh or rollback that is in progress.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CancelInstanceRefresh
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 1b0f52ec-a5e2-4eea-b38d-aae0bd52c11a
content-length: 308
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Auto Scaling group with name example not found</Message>
  </Error>
  <RequestId>1b0f52ec-a5e2-4eea-b38d-aae0bd52c11a</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 134
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CompleteLifecycleAction
&Version=2011-01-01
&LifecycleHookName=example
&AutoScalingGroupName=example
&LifecycleActionResult=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 751e5751-854e-4123-87bb-c3a5ae807c22
content-length: 295
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>&apos;LifecycleActionResult&apos; must be one of: CONTINUE, ABANDON</Message>
  </Error>
  <RequestId>751e5751-854e-4123-87bb-c3a5ae807c22</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### CreateAutoScalingGroup

We strongly recommend using a launch template when calling this operation to ensure full functionality for Amazon EC2 Auto Scaling and Amazon EC2.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=example
&MinSize=1
&MaxSize=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 144d4244-f0ea-4bb2-bfc7-e6814274c89c
content-length: 349
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid requests must contain either LaunchTemplate, LaunchConfigurationName, InstanceId or MixedInstancesPolicy parameter.</Message>
  </Error>
  <RequestId>144d4244-f0ea-4bb2-bfc7-e6814274c89c</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#3-createautoscalinggroup) for a successful call.

### CreateLaunchConfiguration

Creates a launch configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateLaunchConfiguration
&Version=2011-01-01
&LaunchConfigurationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3dbf4cf8-dced-4c80-a072-b26330e41488
content-length: 336
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid requests must contain either the InstanceID parameter or both the ImageId and InstanceType parameters.</Message>
  </Error>
  <RequestId>3dbf4cf8-dced-4c80-a072-b26330e41488</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=CreateOrUpdateTags
&Version=2011-01-01
&Tags.member.1.Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 03c80a21-a83a-4f1f-86a8-62d76a3b465d
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>03c80a21-a83a-4f1f-86a8-62d76a3b465d</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteAutoScalingGroup

Deletes the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 000032d4-a575-47c2-9c43-65b099c18238
content-length: 308
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup &apos;example&apos; not found</Message>
  </Error>
  <RequestId>000032d4-a575-47c2-9c43-65b099c18238</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation. See [the walkthrough](#7-deleteautoscalinggroup) for a successful call.

### DeleteLaunchConfiguration

Deletes the specified launch configuration.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLaunchConfiguration
&Version=2011-01-01
&LaunchConfigurationName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9bfa7ebf-b904-43fe-94f4-6877e5c4f22b
content-length: 304
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Launch configuration name not found - Launch configuration example not found</Message>
  </Error>
  <RequestId>9bfa7ebf-b904-43fe-94f4-6877e5c4f22b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteLifecycleHook

Deletes the specified lifecycle hook.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 100
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteLifecycleHook
&Version=2011-01-01
&LifecycleHookName=example
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3f3e32d8-1c01-4839-a69d-c0eb81d11be7
content-length: 311
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>No Lifecycle Hook found with name &apos;example&apos; for group &apos;example&apos;</Message>
  </Error>
  <RequestId>3f3e32d8-1c01-4839-a69d-c0eb81d11be7</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DeleteNotificationConfiguration

Deletes the specified notification.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 166
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteNotificationConfiguration
&Version=2011-01-01
&AutoScalingGroupName=example
&TopicARN=arn%3Aaws%3Aautoscaling%3Aus-east-1%3A000000000000%3Aexample%2Fexample
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e58b4cdf-e547-433d-a6ce-6f6b926e3992
content-length: 269
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - example</Message>
  </Error>
  <RequestId>e58b4cdf-e547-433d-a6ce-6f6b926e3992</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 57
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeletePolicy
&Version=2011-01-01
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a296e87e-8b9d-446d-9b24-ec592ee4e4d9
content-length: 303
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The AutoScaling Group name is required when specifying a policy by its name</Message>
  </Error>
  <RequestId>a296e87e-8b9d-446d-9b24-ec592ee4e4d9</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteScheduledAction
&Version=2011-01-01
&AutoScalingGroupName=example
&ScheduledActionName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: bfb553ac-769d-4953-8fb4-7ff3aa8604c7
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>bfb553ac-769d-4953-8fb4-7ff3aa8604c7</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteTags
&Version=2011-01-01
&Tags.member.1.Key=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ff32433d-3df4-4491-82ae-51d3bd18a7ab
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>ff32433d-3df4-4491-82ae-51d3bd18a7ab</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 69
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DeleteWarmPool
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 6bc22456-c544-48c5-b02a-14b7ddacbcff
content-length: 297
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>6bc22456-c544-48c5-b02a-14b7ddacbcff</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeAccountLimits

Describes the current Amazon EC2 Auto Scaling resource quotas for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 47
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountLimits
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 717
date: Wed, 16 Dec 2026 09:56:36 GMT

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
    <RequestId>a23b5364-25d8-423b-8f48-8a192929aff4</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAccountSettings
&Version=2011-01-01
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: c85459fe-af7d-4eff-9a98-e02130a4591a
content-length: 313
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation DescribeAccountSettings is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>c85459fe-af7d-4eff-9a98-e02130a4591a</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### DescribeAdjustmentTypes

Describes the available adjustment types for step scaling and simple scaling policies.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 49
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAdjustmentTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 577
date: Wed, 16 Dec 2026 09:56:36 GMT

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
    <RequestId>2a696e40-010b-4597-9529-4b0a8931d67c</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingGroups
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2827
date: Wed, 16 Dec 2026 09:56:36 GMT

<DescribeAutoScalingGroupsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingGroupsResult>
    <AutoScalingGroups>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <AutoScalingGroupARN>arn:aws:autoscaling:us-east-1:000000000000:autoScalingGroup:00000001-0000-4000-8000-000000000001:autoScalingGroupName/docs-demo-asg</AutoScalingGroupARN>
        <LaunchTemplate>
          <LaunchTemplateId>lt-00000000000000089</LaunchTemplateId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingInstances
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 990
date: Wed, 16 Dec 2026 09:56:36 GMT

<DescribeAutoScalingInstancesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeAutoScalingInstancesResult>
    <AutoScalingInstances>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <InstanceId>i-01f8a646f4bd59cee</InstanceId>
        <InstanceType>t3.micro</InstanceType>
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <AvailabilityZone>us-east-1a</AvailabilityZone>
        <AvailabilityZoneId>use1-az1</AvailabilityZoneId>
        <LifecycleState>Terminating</LifecycleState>
        <HealthStatus>HEALTHY</HealthStatus>
        <LaunchTemplate>
          <LaunchTemplateId>lt-00000000000000089</LaunchTemplateId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 62
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeAutoScalingNotificationTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 770
date: Wed, 16 Dec 2026 09:56:36 GMT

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
    <RequestId>5e72aa8c-e5b5-47a0-8693-c67def0e3b44</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 80
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeInstanceRefreshes
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 4eb047c5-c509-4165-97f4-2fc6447f060f
content-length: 296
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>4eb047c5-c509-4165-97f4-2fc6447f060f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeLaunchConfigurations

Gets information about the launch configurations in the account and Region.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 54
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLaunchConfigurations
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 348
date: Wed, 16 Dec 2026 09:56:36 GMT

<DescribeLaunchConfigurationsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeLaunchConfigurationsResult>
    <LaunchConfigurations></LaunchConfigurations>
  </DescribeLaunchConfigurationsResult>
  <ResponseMetadata>
    <RequestId>07a8d9b7-952e-45fa-b156-e02cfdd8f438</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 52
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLifecycleHookTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 440
date: Wed, 16 Dec 2026 09:56:36 GMT

<DescribeLifecycleHookTypesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeLifecycleHookTypesResult>
    <LifecycleHookTypes>
      <member>autoscaling:EC2_INSTANCE_LAUNCHING</member>
      <member>autoscaling:EC2_INSTANCE_TERMINATING</member>
    </LifecycleHookTypes>
  </DescribeLifecycleHookTypesResult>
  <ResponseMetadata>
    <RequestId>ea9daaa8-7b58-4040-9006-46de4c5bd345</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLifecycleHooks
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 312
date: Wed, 16 Dec 2026 09:56:36 GMT

<DescribeLifecycleHooksResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeLifecycleHooksResult>
    <LifecycleHooks></LifecycleHooks>
  </DescribeLifecycleHooksResult>
  <ResponseMetadata>
    <RequestId>7ffc9f8d-241f-4fce-9c1f-55ea509965fb</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 87
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancerTargetGroups
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 3b37e77c-578a-4d49-a809-efe8ff649e77
content-length: 321
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Could not find Auto Scaling group named &apos;example&apos;</Message>
  </Error>
  <RequestId>3b37e77c-578a-4d49-a809-efe8ff649e77</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 76
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeLoadBalancers
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cdda4310-0698-4a99-9461-bb76107e44ac
content-length: 321
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Could not find Auto Scaling group named &apos;example&apos;</Message>
  </Error>
  <RequestId>cdda4310-0698-4a99-9461-bb76107e44ac</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeMetricCollectionTypes

Describes the available CloudWatch metrics for Amazon EC2 Auto Scaling.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 55
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeMetricCollectionTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 1894
date: Wed, 16 Dec 2026 09:56:36 GMT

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
X-Amz-Date: 20261216T095636Z
Content-Length: 60
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeNotificationConfigurations
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 384
date: Wed, 16 Dec 2026 09:56:36 GMT

<DescribeNotificationConfigurationsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeNotificationConfigurationsResult>
    <NotificationConfigurations></NotificationConfigurations>
  </DescribeNotificationConfigurationsResult>
  <ResponseMetadata>
    <RequestId>87f2e22b-7bf9-47cd-941e-21940723faf5</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 42
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribePolicies
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 290
date: Wed, 16 Dec 2026 09:56:36 GMT

<DescribePoliciesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribePoliciesResult>
    <ScalingPolicies></ScalingPolicies>
  </DescribePoliciesResult>
  <ResponseMetadata>
    <RequestId>3467c585-7ed0-4818-9a27-28f4b3682bbe</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 51
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeScalingActivities
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 2033
date: Wed, 16 Dec 2026 09:56:36 GMT

<DescribeScalingActivitiesResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeScalingActivitiesResult>
    <Activities>
      <member xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
        <ActivityId>00000002-0000-4000-8000-000000000002</ActivityId>
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <Description>Deleting the Auto Scaling group: docs-demo-asg</Description>
        <Cause>At 2026-12-16T09:56:36Z a user request deleted the AutoScalingGroup, terminating 1 instance(s).</Cause>
        <StartTime>2026-12-16T09:56:36.310048Z</StartTime>
        <EndTime>2026-12-16T09:56:36.310048Z</EndTime>
        <StatusCode>Successful</StatusCode>
        <Progress>100</Progress>
        <AutoScalingGroupARN>arn:aws:autoscaling:us-east-1:000000000000:autoScalingGroup:00000001-0000-4000-8000-000000000001:autoScalingGroupName/docs-demo-asg</AutoScalingGroupARN>
      </member>
      <member>
        <ActivityId>00000001-0000-4000-8000-000000000001</ActivityId>
        <AutoScalingGroupName>docs-demo-asg</AutoScalingGroupName>
        <Description>Launching a new EC2 instance: i-01f8a646f4bd59cee</Description>
        <Cause>At 2026-12-16T09:56:36Z a user request explicitly set group desired capacity changing the desired capacity from 0 to 1.  At 2026-12-16T09:56:36Z an instance was started in response to a difference between desired and actual capacity, increasing the capacity from 0 to 1.</Cause>
        <StartTime>2026-12-16T09:56:36.272671Z</StartTime>
… (12 more lines)
```

Accepted: the emulator answered `200 OK` even with placeholder values.

### DescribeScalingProcessTypes

Describes the scaling process types for use with the ResumeProcesses and SuspendProcesses APIs.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 53
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeScalingProcessTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 893
date: Wed, 16 Dec 2026 09:56:36 GMT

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
X-Amz-Date: 20261216T095636Z
Content-Length: 50
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeScheduledActions
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 346
date: Wed, 16 Dec 2026 09:56:36 GMT

<DescribeScheduledActionsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeScheduledActionsResult>
    <ScheduledUpdateGroupActions></ScheduledUpdateGroupActions>
  </DescribeScheduledActionsResult>
  <ResponseMetadata>
    <RequestId>e20e8a5b-1779-4f17-bf5d-6f76324febaf</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 38
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTags
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 252
date: Wed, 16 Dec 2026 09:56:36 GMT

<DescribeTagsResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <DescribeTagsResult>
    <Tags></Tags>
  </DescribeTagsResult>
  <ResponseMetadata>
    <RequestId>2e2f1c16-cddd-48c5-a700-327cbd90d541</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 56
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTerminationPolicyTypes
&Version=2011-01-01
```

```http
HTTP/1.1 200 OK
content-type: text/xml
content-length: 625
date: Wed, 16 Dec 2026 09:56:36 GMT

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
    <RequestId>6e9ffed2-1a2f-47e4-b80a-6c702a941baf</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeTrafficSources
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 2c4da66f-1d2b-4b57-beb7-67ee283e22d5
content-length: 321
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Could not find Auto Scaling group named &apos;example&apos;</Message>
  </Error>
  <RequestId>2c4da66f-1d2b-4b57-beb7-67ee283e22d5</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DescribeWarmPool

Gets information about a warm pool and its instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DescribeWarmPool
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 9b192c0c-b3bc-4db1-9e09-492a7ea0488c
content-length: 297
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>9b192c0c-b3bc-4db1-9e09-492a7ea0488c</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 107
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachInstances
&Version=2011-01-01
&AutoScalingGroupName=example
&ShouldDecrementDesiredCapacity=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ab70ddb8-e2f0-40ac-bf87-4024f6056c9b
content-length: 296
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>ab70ddb8-e2f0-40ac-bf87-4024f6056c9b</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### DetachLoadBalancerTargetGroups

This API operation is superseded by DetachTrafficSources , which can detach multiple traffic sources types.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachLoadBalancerTargetGroups
&Version=2011-01-01
&AutoScalingGroupName=example
&TargetGroupARNs.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: a30be01d-79b4-4946-8b2d-355cc3ea781d
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>a30be01d-79b4-4946-8b2d-355cc3ea781d</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 109
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachLoadBalancers
&Version=2011-01-01
&AutoScalingGroupName=example
&LoadBalancerNames.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5a8d99be-19d4-462b-9777-debc259603e6
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>5a8d99be-19d4-462b-9777-debc259603e6</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 118
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DetachTrafficSources
&Version=2011-01-01
&AutoScalingGroupName=example
&TrafficSources.member.1.Identifier=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 22e4286e-cd70-42c9-8981-c28c8cac2eb3
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>22e4286e-cd70-42c9-8981-c28c8cac2eb3</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 79
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=DisableMetricsCollection
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e8475d8c-772b-4cdb-b92f-f8f2c0407e01
content-length: 251
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Group example not found</Message>
  </Error>
  <RequestId>e8475d8c-772b-4cdb-b92f-f8f2c0407e01</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnableMetricsCollection
&Version=2011-01-01
&AutoScalingGroupName=example
&Granularity=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: ee0c15e7-a96f-418b-b20a-b1ad4d428be1
content-length: 273
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid metrics granularity type is: [1Minute].</Message>
  </Error>
  <RequestId>ee0c15e7-a96f-418b-b20a-b1ad4d428be1</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 104
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=EnterStandby
&Version=2011-01-01
&AutoScalingGroupName=example
&ShouldDecrementDesiredCapacity=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 782d4dbb-4378-4131-84a0-5189877ade6e
content-length: 296
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>782d4dbb-4378-4131-84a0-5189877ade6e</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 58
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExecutePolicy
&Version=2011-01-01
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 44f6e97b-e859-4c68-997f-bff59e45ad4d
content-length: 303
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>The AutoScaling Group name is required when specifying a policy by its name</Message>
  </Error>
  <RequestId>44f6e97b-e859-4c68-997f-bff59e45ad4d</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ExitStandby
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 15761f78-71e3-4c0f-acce-94d51c9de0d9
content-length: 296
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>15761f78-71e3-4c0f-acce-94d51c9de0d9</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 170
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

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
x-amzn-requestid: bd72574b-9f14-44ef-926b-848095325597
content-length: 252
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Group example not found.</Message>
  </Error>
  <RequestId>bd72574b-9f14-44ef-926b-848095325597</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 110
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=LaunchInstances
&Version=2011-01-01
&AutoScalingGroupName=example
&RequestedCapacity=1
&ClientToken=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 29a7c701-1ee5-43eb-a666-a5f4dc63c6e1
content-length: 292
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>29a7c701-1ee5-43eb-a666-a5f4dc63c6e1</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutAccountSetting

Modifies an account setting for your account.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutAccountSetting
&Version=2011-01-01
&Name=example
&Value=example
```

```http
HTTP/1.1 501 Not Implemented
content-type: text/xml
x-amzn-requestid: 225ca9f1-3a5e-4bad-94b5-f6314f0c5481
content-length: 307
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Receiver</Type>
    <Code>NotImplemented</Code>
    <Message>operation PutAccountSetting is scaffolded but not implemented in this emulator</Message>
  </Error>
  <RequestId>225ca9f1-3a5e-4bad-94b5-f6314f0c5481</RequestId>
</ErrorResponse>
```

Not implemented in the emulator yet: it answers `501 NotImplemented` for every request to this operation.

### PutLifecycleHook

Creates or updates a lifecycle hook for the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 97
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutLifecycleHook
&Version=2011-01-01
&LifecycleHookName=example
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: f92b5251-128f-482d-a41a-72a97b09e028
content-length: 297
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>f92b5251-128f-482d-a41a-72a97b09e028</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutNotificationConfiguration

Configures an Auto Scaling group to send notifications when specified events take place.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 198
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutNotificationConfiguration
&Version=2011-01-01
&AutoScalingGroupName=example
&TopicARN=arn%3Aaws%3Aautoscaling%3Aus-east-1%3A000000000000%3Aexample%2Fexample
&NotificationTypes.member.1=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c89ad737-f8d3-458c-8509-487a3cd8ec14
content-length: 304
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Invalid TopicARN: arn:aws:autoscaling:us-east-1:000000000000:example/example</Message>
  </Error>
  <RequestId>c89ad737-f8d3-458c-8509-487a3cd8ec14</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutScalingPolicy

Creates or updates a scaling policy for an Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 90
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutScalingPolicy
&Version=2011-01-01
&AutoScalingGroupName=example
&PolicyName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 907b82fb-1694-4b44-a7bb-51c7749b0cfc
content-length: 251
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Group example not found</Message>
  </Error>
  <RequestId>907b82fb-1694-4b44-a7bb-51c7749b0cfc</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 112
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutScheduledUpdateGroupAction
&Version=2011-01-01
&AutoScalingGroupName=example
&ScheduledActionName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: e2961968-00e8-4d67-84fd-3b517f694f5f
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>e2961968-00e8-4d67-84fd-3b517f694f5f</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### PutWarmPool

Creates or updates a warm pool for the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 66
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=PutWarmPool
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: c5869ebf-6cb6-4b54-80ec-4e814278d7ce
content-length: 297
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - No such Auto Scaling group: example</Message>
  </Error>
  <RequestId>c5869ebf-6cb6-4b54-80ec-4e814278d7ce</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 111
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RecordLifecycleActionHeartbeat
&Version=2011-01-01
&LifecycleHookName=example
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 5c0c3905-9f57-40fd-a8da-161147a24a39
content-length: 297
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>No Lifecycle Action found because no token or instance ID is provided</Message>
  </Error>
  <RequestId>5c0c3905-9f57-40fd-a8da-161147a24a39</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 70
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=ResumeProcesses
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 87eddf5c-b542-4d5d-a5f7-343788be5bbc
content-length: 284
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - no such group: example</Message>
  </Error>
  <RequestId>87eddf5c-b542-4d5d-a5f7-343788be5bbc</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### RollbackInstanceRefresh

Cancels an instance refresh that is in progress and rolls back any changes that it made.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 78
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=RollbackInstanceRefresh
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 96846525-d63c-4304-ac4d-4d78f03a4e5e
content-length: 308
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - Auto Scaling group with name example not found</Message>
  </Error>
  <RequestId>96846525-d63c-4304-ac4d-4d78f03a4e5e</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetDesiredCapacity

Sets the size of the specified Auto Scaling group.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 91
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetDesiredCapacity
&Version=2011-01-01
&AutoScalingGroupName=example
&DesiredCapacity=1
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 387de318-3951-44b4-bb2a-854156e20491
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>387de318-3951-44b4-bb2a-854156e20491</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 83
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetInstanceHealth
&Version=2011-01-01
&InstanceId=example
&HealthStatus=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 258c5fa0-d745-4cfb-9c86-c313f6ac0112
content-length: 283
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid instance health states are: [Healthy, Unhealthy].</Message>
  </Error>
  <RequestId>258c5fa0-d745-4cfb-9c86-c313f6ac0112</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### SetInstanceProtection

Updates the instance protection settings of the specified instances.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 132
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SetInstanceProtection
&Version=2011-01-01
&InstanceIds.member.1=example
&AutoScalingGroupName=example
&ProtectedFromScaleIn=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 7f26e242-ad85-402f-b847-7fc6713ee5f0
content-length: 296
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - AutoScalingGroup example not found</Message>
  </Error>
  <RequestId>7f26e242-ad85-402f-b847-7fc6713ee5f0</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### StartInstanceRefresh

Starts an instance refresh.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 75
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=StartInstanceRefresh
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: cf8c9f82-7221-41f5-bc51-d0c7200402a7
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>cf8c9f82-7221-41f5-bc51-d0c7200402a7</RequestId>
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
X-Amz-Date: 20261216T095636Z
Content-Length: 71
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=SuspendProcesses
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: 76c547f6-a247-4e3f-bd7a-ea167650a114
content-length: 284
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - no such group: example</Message>
  </Error>
  <RequestId>76c547f6-a247-4e3f-bd7a-ea167650a114</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### TerminateInstanceInAutoScalingGroup

Terminates the specified instance and optionally adjusts the desired group size.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 98
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=TerminateInstanceInAutoScalingGroup
&Version=2011-01-01
&ShouldDecrementDesiredCapacity=false
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: d63e99bf-bfe9-4ddb-afbf-2fca62c905c1
content-length: 307
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>Valid requests must contain either the InstanceId or the InstanceIds parameter.</Message>
  </Error>
  <RequestId>d63e99bf-bfe9-4ddb-afbf-2fca62c905c1</RequestId>
</ErrorResponse>
```

`400` `ValidationError`: the placeholder values failed the operation's input validation.

### UpdateAutoScalingGroup

We strongly recommend that all Auto Scaling groups use launch templates to ensure full functionality for Amazon EC2 Auto Scaling and Amazon EC2.

```http
POST / HTTP/1.1
Content-Type: application/x-www-form-urlencoded; charset=utf-8
Host: 127.0.0.1:9297
X-Amz-Date: 20261216T095636Z
Content-Length: 77
Authorization: AWS4-HMAC-SHA256 Credential=<access-key-id>/20261216/us-east-1/autoscaling/aws4_request, SignedHeaders=content-length;content-type;host;x-amz-date, Signature=<signature>

Action=UpdateAutoScalingGroup
&Version=2011-01-01
&AutoScalingGroupName=example
```

```http
HTTP/1.1 400 Bad Request
content-type: text/xml
x-amzn-requestid: dcf7a7db-3731-4ab1-ac3f-c3105273f602
content-length: 266
date: Wed, 16 Dec 2026 09:56:36 GMT

<ErrorResponse xmlns="http://autoscaling.amazonaws.com/doc/2011-01-01/">
  <Error>
    <Type>Sender</Type>
    <Code>ValidationError</Code>
    <Message>AutoScalingGroup name not found - null</Message>
  </Error>
  <RequestId>dcf7a7db-3731-4ab1-ac3f-c3105273f602</RequestId>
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
